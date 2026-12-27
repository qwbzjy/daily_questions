package com.wenbo.dailyquestions.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenbo.dailyquestions.backup.BackupException
import com.wenbo.dailyquestions.backup.BackupFile
import com.wenbo.dailyquestions.backup.BackupManager
import com.wenbo.dailyquestions.backup.ImportMode
import com.wenbo.dailyquestions.backup.ImportPreview
import com.wenbo.dailyquestions.backup.ImportStats
import com.wenbo.dailyquestions.data.QuestionRepository
import com.wenbo.dailyquestions.data.ReviewRepository
import com.wenbo.dailyquestions.data.SettingsRepository
import com.wenbo.dailyquestions.data.db.Question
import com.wenbo.dailyquestions.reminder.ReminderScheduler
import com.wenbo.dailyquestions.domain.DateProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupUiState(
    val busy: Boolean = false,
    val preview: ImportPreview? = null,
    val pendingFile: BackupFile? = null,
    val importMode: ImportMode = ImportMode.MERGE,
    val restoreSettings: Boolean = false,
    val result: ImportStats? = null,
    /** 导入备份中提醒开启，但本机没有通知权限时展示。 */
    val needsNotificationPermission: Boolean = false,
    val message: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel(
    private val questionRepository: QuestionRepository,
    private val reviewRepository: ReviewRepository,
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager,
    private val reminderScheduler: ReminderScheduler,
    private val appContext: android.content.Context,
    private val dateProvider: DateProvider = com.wenbo.dailyquestions.domain.SystemDateProvider,
) : ViewModel() {

    /** 设置页管理的是“明天”的问题。 */
    private val _targetDay = MutableStateFlow(dateProvider.today().plusDays(1).toEpochDay())
    val targetDay: StateFlow<Long> = _targetDay

    val questions: StateFlow<List<Question>> = _targetDay
        .flatMapLatest { questionRepository.observeByDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<com.wenbo.dailyquestions.data.AppSettings> =
        settingsRepository.settings
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                com.wenbo.dailyquestions.data.AppSettings(),
            )

    private val _backup = MutableStateFlow(BackupUiState())
    val backup: StateFlow<BackupUiState> = _backup.asStateFlow()

    // ---------- 问题管理 ----------

    fun addQuestion(text: String) {
        viewModelScope.launch { questionRepository.add(_targetDay.value, text) }
    }

    fun renameQuestion(id: String, text: String) {
        viewModelScope.launch { questionRepository.updateText(id, text) }
    }

    fun deleteQuestion(id: String) {
        viewModelScope.launch { questionRepository.delete(id) }
    }

    fun move(all: List<Question>, index: Int, delta: Int) {
        val target = index + delta
        if (index !in all.indices || target !in all.indices) return
        val reordered = all.toMutableList().apply {
            val item = removeAt(index)
            add(target, item)
        }
        viewModelScope.launch { questionRepository.reorder(reordered) }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            questionRepository.resetToDefaults(_targetDay.value)
            _backup.update { it.copy(message = "已恢复明天的默认三问") }
        }
    }

    // ---------- 提醒 ----------

    fun setReminder(enabled: Boolean) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            settingsRepository.setReminder(enabled, current.reminderHour, current.reminderMinute)
            if (enabled) {
                reminderScheduler.schedule(current.reminderHour, current.reminderMinute)
            } else {
                reminderScheduler.cancel()
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            settingsRepository.setReminder(current.reminderEnabled, hour, minute)
            if (current.reminderEnabled) reminderScheduler.schedule(hour, minute)
        }
    }

    // ---------- 主题 ----------

    fun setThemeMode(mode: com.wenbo.dailyquestions.data.ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    // ---------- 导出 ----------

    fun suggestedJsonName() = backupManager.suggestedJsonName()
    fun suggestedMarkdownName() = backupManager.suggestedMarkdownName()

    fun exportJson(uri: android.net.Uri) {
        viewModelScope.launch {
            _backup.update { it.copy(busy = true) }
            try {
                val count = backupManager.exportJson(uri)
                _backup.update { it.copy(busy = false, message = "已导出备份（$count 篇回顾）") }
            } catch (e: Exception) {
                _backup.update { it.copy(busy = false, message = e.message ?: "导出失败") }
            }
        }
    }

    fun exportMarkdown(uri: android.net.Uri) {
        viewModelScope.launch {
            _backup.update { it.copy(busy = true) }
            try {
                val count = backupManager.exportMarkdown(uri)
                _backup.update { it.copy(busy = false, message = "已导出 Markdown（$count 篇回顾）") }
            } catch (e: Exception) {
                _backup.update { it.copy(busy = false, message = e.message ?: "导出失败") }
            }
        }
    }

    // ---------- 导入 ----------

    fun loadImport(uri: android.net.Uri) {
        viewModelScope.launch {
            _backup.update { it.copy(busy = true) }
            try {
                val file = backupManager.readBackup(uri)
                _backup.update {
                    it.copy(
                        busy = false,
                        pendingFile = file,
                        preview = backupManager.preview(file),
                        importMode = ImportMode.MERGE,
                        restoreSettings = false,
                        result = null,
                    )
                }
            } catch (e: BackupException) {
                _backup.update { it.copy(busy = false, message = e.message ?: "无法读取备份") }
            } catch (e: Exception) {
                _backup.update { it.copy(busy = false, message = "无法读取备份") }
            }
        }
    }

    fun setImportMode(mode: ImportMode) = _backup.update { it.copy(importMode = mode) }

    fun setRestoreSettings(enabled: Boolean) = _backup.update { it.copy(restoreSettings = enabled) }

    fun dismissPreview() = _backup.update { it.copy(preview = null, pendingFile = null, result = null) }

    fun confirmImport(pendingContent: Map<Long, String> = emptyMap()) {
        val file = _backup.value.pendingFile ?: return
        val mode = _backup.value.importMode
        val restoreSettings = _backup.value.restoreSettings
        viewModelScope.launch {
            _backup.update { it.copy(busy = true) }
            try {
                val stats = backupManager.import(file, mode, restoreSettings, pendingContent)
                val needsPermission = restoreSettings &&
                    file.settings?.reminderEnabled == true &&
                    !ReminderScheduler.canPostNotifications(appContext)
                // 恢复提醒设置后重新安排系统闹钟
                val current = settingsRepository.settings.first()
                if (restoreSettings) {
                    if (current.reminderEnabled && !needsPermission) {
                        reminderScheduler.schedule(current.reminderHour, current.reminderMinute)
                    } else if (needsPermission) {
                        settingsRepository.setReminder(false, current.reminderHour, current.reminderMinute)
                        reminderScheduler.cancel()
                    } else {
                        reminderScheduler.cancel()
                    }
                }
                _backup.update {
                    it.copy(
                        busy = false,
                        preview = null,
                        pendingFile = null,
                        result = stats,
                        needsNotificationPermission = needsPermission,
                    )
                }
            } catch (e: Exception) {
                _backup.update { it.copy(busy = false, message = e.message ?: "导入失败，已回滚") }
            }
        }
    }

    fun consumeMessage() = _backup.update { it.copy(message = null) }

    fun dismissResult() = _backup.update {
        it.copy(result = null, needsNotificationPermission = false)
    }
}
