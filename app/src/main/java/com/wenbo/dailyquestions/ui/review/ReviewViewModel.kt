package com.wenbo.dailyquestions.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenbo.dailyquestions.data.ReviewRepository
import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.domain.DateProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class SaveStatus { IDLE, SAVING, SAVED, ERROR }

data class EditorState(
    /** 当前正在编辑的日期。跨天时不会自动改变，避免打断输入。 */
    val dateEpochDay: Long = LocalDate.now().toEpochDay(),
    val text: String = "",
    val loaded: Boolean = false,
    val status: SaveStatus = SaveStatus.IDLE,
    val savedAt: Long? = null,
    /** 应用从后台恢复时发现日期已变化，用于展示“新的一天”提示。 */
    val newDayEpochDay: Long? = null,
    val deleteConfirm: Boolean = false,
    val message: String? = null,
)

/**
 * 每日回顾编辑器。
 * - 输入即保存（不再依赖防抖，降低进程被杀时丢字的概率）；
 * - 写操作串行化，保证后输入的内容不会先落库再被旧内容覆盖；
 * - 跨天不自动打断正在编辑的内容，由界面提示切换。
 */
class ReviewViewModel(
    private val repository: ReviewRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(EditorState(dateEpochDay = dateProvider.today().toEpochDay()))
    val state: StateFlow<EditorState> = _state.asStateFlow()

    val allReviews: StateFlow<List<DailyReview>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var writeQueue: Job = Job().apply { complete() }

    init {
        load(_state.value.dateEpochDay)
    }

    fun load(day: Long) {
        viewModelScope.launch {
            val existing = repository.getByDate(day)
            _state.value = EditorState(
                dateEpochDay = day,
                text = existing?.content ?: "",
                loaded = true,
                savedAt = existing?.updatedAt,
            )
        }
    }

    fun onTextChanged(text: String) {
        val day = _state.value.dateEpochDay
        _state.update { it.copy(text = text, status = SaveStatus.SAVING) }
        enqueueSave(day, text)
    }

    /** 串行写入：上一次写完后才写这一次，最后写入的必定是用户最新内容。 */
    private fun enqueueSave(day: Long, text: String) {
        val previous = writeQueue
        writeQueue = viewModelScope.launch {
            previous.join()
            try {
                val written = repository.save(day, text)
                if (written && day == _state.value.dateEpochDay) {
                    _state.update { it.copy(status = SaveStatus.SAVED, savedAt = System.currentTimeMillis()) }
                } else if (day == _state.value.dateEpochDay && _state.value.text == text) {
                    _state.update { it.copy(status = SaveStatus.SAVED) }
                }
            } catch (e: Exception) {
                if (day == _state.value.dateEpochDay) {
                    _state.update { it.copy(status = SaveStatus.ERROR) }
                }
            }
        }
    }

    fun onAppForeground() {
        val today = dateProvider.today().toEpochDay()
        val current = _state.value
        if (current.loaded && current.dateEpochDay != today && current.newDayEpochDay == null) {
            _state.update { it.copy(newDayEpochDay = today) }
        }
    }

    /** 用户确认进入新的一天。 */
    fun switchToNewDay() {
        val today = dateProvider.today().toEpochDay()
        _state.update { it.copy(newDayEpochDay = null) }
        load(today)
    }

    fun dismissNewDay() {
        _state.update { it.copy(newDayEpochDay = null) }
    }

    fun requestDelete() = _state.update { it.copy(deleteConfirm = true) }

    fun cancelDelete() = _state.update { it.copy(deleteConfirm = false) }

    fun confirmDelete() {
        val day = _state.value.dateEpochDay
        viewModelScope.launch {
            repository.delete(day)
            _state.update {
                it.copy(
                    text = "",
                    deleteConfirm = false,
                    status = SaveStatus.IDLE,
                    savedAt = null,
                    message = "已删除这天的回顾",
                )
            }
        }
    }

    fun openReview(day: Long) {
        if (day == _state.value.dateEpochDay) return
        load(day)
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    /** 供“今日”页与通知跳转使用：回到今天。 */
    fun goToday() {
        load(dateProvider.today().toEpochDay())
    }
}
