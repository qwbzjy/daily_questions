package com.wenbo.dailyquestions.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenbo.dailyquestions.data.QuestionRepository
import com.wenbo.dailyquestions.data.db.Question
import com.wenbo.dailyquestions.domain.DateProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 今日页：展示“明天要问自己的问题”。
 * [targetDay] 默认为明天；到第二天时问题自然成为当天的问题。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val repository: QuestionRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val _targetDay = MutableStateFlow(nextDay())
    val targetDay: StateFlow<Long> = _targetDay

    val questions: StateFlow<List<Question>> = _targetDay
        .flatMapLatest { repository.observeByDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun nextDay(): Long = dateProvider.today().plusDays(1).toEpochDay()

    /** 回到前台时刷新目标日期（跨天后自动指向新的“明天”）。 */
    fun refreshTargetDay() {
        val next = nextDay()
        if (_targetDay.value != next) _targetDay.value = next
    }

    fun moveUp(question: Question, all: List<Question>) = move(question, all, -1)

    fun moveDown(question: Question, all: List<Question>) = move(question, all, 1)

    fun delete(question: Question) {
        viewModelScope.launch { repository.delete(question.id) }
    }

    fun rename(question: Question, text: String) {
        viewModelScope.launch { repository.updateText(question.id, text) }
    }

    private fun move(question: Question, all: List<Question>, delta: Int) {
        val index = all.indexOfFirst { it.id == question.id }
        val target = index + delta
        if (index < 0 || target !in all.indices) return
        val reordered = all.toMutableList().apply {
            val item = removeAt(index)
            add(target, item)
        }
        viewModelScope.launch { repository.reorder(reordered) }
    }
}
