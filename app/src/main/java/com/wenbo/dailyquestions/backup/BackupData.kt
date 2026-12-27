package com.wenbo.dailyquestions.backup

import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.data.db.Question
import kotlinx.serialization.Serializable

/** 备份文件根结构。导入时只接受本 App 导出的格式。 */
@Serializable
data class BackupFile(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val app: String = APP_ID,
    val appVersion: String = "",
    val exportedAt: Long = 0L,
    val questions: List<BackupQuestion> = emptyList(),
    val reviews: List<BackupReview> = emptyList(),
    val settings: BackupSettings? = null,
) {
    companion object {
        const val APP_ID = "com.wenbo.dailyquestions"
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupQuestion(
    val id: String = "",
    /** 这组问题为哪一天准备（epochDay）。旧版备份没有该字段，导入时按导入当天处理。 */
    val dateEpochDay: Long = -1L,
    val text: String = "",
    val orderIndex: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

@Serializable
data class BackupReview(
    val dateEpochDay: Long = 0L,
    val content: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

@Serializable
data class BackupSettings(
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
)

fun Question.toBackup() = BackupQuestion(
    id = id,
    dateEpochDay = dateEpochDay,
    text = text,
    orderIndex = orderIndex,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun DailyReview.toBackup() = BackupReview(dateEpochDay, content, createdAt, updatedAt)

/** 一次导入前后的数量对比，用于结果页展示。 */
data class ImportStats(
    val questionsAdded: Int = 0,
    val questionsUpdated: Int = 0,
    val reviewsAdded: Int = 0,
    val reviewsUpdated: Int = 0,
    val reviewsSkipped: Int = 0,
    val reviewsRemoved: Int = 0,
)

data class ImportPreview(
    val questionCount: Int,
    val reviewCount: Int,
    val reviewDateRange: ClosedRange<Long>?,
    val settings: BackupSettings?,
    val questionDayCount: Int = 0,
)
