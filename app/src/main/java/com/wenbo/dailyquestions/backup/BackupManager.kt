package com.wenbo.dailyquestions.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.wenbo.dailyquestions.data.SettingsRepository
import com.wenbo.dailyquestions.data.db.AppDatabase
import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.data.db.ReviewDao
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 导入导出唯一入口。
 * - JSON 为完整备份，可导入；
 * - Markdown 为只读导出。
 */
class BackupManager(
    private val context: Context,
    private val database: AppDatabase,
    private val settings: SettingsRepository,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val fileFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")

    fun suggestedJsonName(now: LocalDateTime = LocalDateTime.now()): String =
        "daily-questions-backup-${now.format(fileFormatter)}.json"

    fun suggestedMarkdownName(now: LocalDateTime = LocalDateTime.now()): String =
        "daily-questions-${now.format(fileFormatter)}.md"

    // ---------- 导出 ----------

    suspend fun exportJson(uri: Uri): Int {
        val questions = database.questionDao().getAll().map { it.toBackup() }
        val reviews = database.reviewDao().getNonEmpty().map { it.toBackup() }
        val appSettings = settings.settings.first()
        val file = BackupFile(
            appVersion = appVersion(),
            exportedAt = System.currentTimeMillis(),
            questions = questions,
            reviews = reviews,
            settings = BackupSettings(
                reminderEnabled = appSettings.reminderEnabled,
                reminderHour = appSettings.reminderHour,
                reminderMinute = appSettings.reminderMinute,
            ),
        )
        writeText(uri, json.encodeToString(file))
        return reviews.size
    }

    suspend fun exportMarkdown(uri: Uri): Int {
        val questions = database.questionDao().getAll()
        val reviews = database.reviewDao().getNonEmpty()
        writeText(
            uri,
            MarkdownFormatter.formatAll(questions, reviews, LocalDateTime.now()),
        )
        return reviews.size
    }

    // ---------- 读取与校验 ----------

    suspend fun readBackup(uri: Uri): BackupFile {
        val text = readText(uri)
        val file = try {
            json.decodeFromString<BackupFile>(text)
        } catch (e: SerializationException) {
            throw BackupException("不是有效的备份文件")
        } catch (e: IllegalArgumentException) {
            throw BackupException("不是有效的备份文件")
        }
        validate(file)
        return file
    }

    fun preview(file: BackupFile): ImportPreview {
        val days = file.reviews.filter { it.content.isNotBlank() }.map { it.dateEpochDay }
        val questionDays = file.questions
            .filter { it.text.isNotBlank() }
            .map { if (it.dateEpochDay >= 0) it.dateEpochDay else LocalDate.now().plusDays(1).toEpochDay() }
            .toSet()
        return ImportPreview(
            questionCount = file.questions.count { it.text.isNotBlank() },
            reviewCount = days.size,
            reviewDateRange = if (days.isEmpty()) null else days.min()..days.max(),
            settings = file.settings,
            questionDayCount = questionDays.size,
        )
    }

    private fun validate(file: BackupFile) {
        if (file.schemaVersion > BackupFile.CURRENT_SCHEMA_VERSION) {
            throw BackupException("备份文件版本过新，请先升级应用")
        }
        if (file.schemaVersion < 1) {
            throw BackupException("备份文件内容无效")
        }
        val today = LocalDate.now().toEpochDay()
        val invalidReview = file.reviews.any { it.dateEpochDay < 0 || it.dateEpochDay > today + 1 }
        if (invalidReview) throw BackupException("备份中包含无效日期")
        if (file.questions.any { it.text.length > MAX_QUESTION_LENGTH }) {
            throw BackupException("备份中的问题过长")
        }
        if (file.reviews.any { it.content.length > MAX_REVIEW_LENGTH }) {
            throw BackupException("备份中的回顾内容过长")
        }
    }

    // ---------- 导入 ----------

    /**
     * @param restoreSettings 是否同时恢复提醒设置；仅在用户主动勾选时才会传入。
     * @param pendingContent 当前编辑中的回顾（日期 -> 草稿），导入前先落库，避免丢失。
     */
    suspend fun import(
        file: BackupFile,
        mode: ImportMode,
        restoreSettings: Boolean,
        pendingContent: Map<Long, String> = emptyMap(),
    ): ImportStats {
        val stats = database.withTransaction {
            // 1. 先保存编辑器里的最新内容
            val reviewDao = database.reviewDao()
            pendingContent.forEach { (day, content) -> mergeOrInsertPending(reviewDao, day, content) }

            val now = System.currentTimeMillis()
            val questionDao = database.questionDao()
            var stats = ImportStats()


            // 2. 问题。旧版备份缺少所属日期，默认归入“明天”
            val fallbackDay = LocalDate.now().plusDays(1).toEpochDay()
            val validIncoming = file.questions
                .filter { it.text.isNotBlank() }
                .sortedWith(compareBy({ it.dateEpochDay }, { it.orderIndex }))
            if (mode == ImportMode.REPLACE) {
                questionDao.deleteAll()
                val orderedPerDay = mutableMapOf<Long, Int>()
                questionDao.upsertAll(
                    validIncoming.map { q ->
                        val day = if (q.dateEpochDay >= 0) q.dateEpochDay else fallbackDay
                        val position = orderedPerDay.getOrDefault(day, 0)
                        orderedPerDay[day] = position + 1
                        BackupMerger.toQuestion(q, position, now, fallbackDay)
                    },
                )
                stats = stats.copy(questionsAdded = validIncoming.size)
            } else {
                val local = questionDao.getAll()
                val merged = BackupMerger.mergeQuestions(local, validIncoming, now, fallbackDay)
                val localById = local.associateBy { it.id }
                questionDao.upsertAll(merged)
                stats = stats.copy(
                    questionsAdded = merged.count { it.id !in localById },
                    questionsUpdated = merged.count { q ->
                        localById[q.id]?.let { it.text != q.text } == true
                    },
                )
            }

            // 3. 回顾
            val validReviews = file.reviews.filter { it.content.isNotBlank() }
            if (mode == ImportMode.REPLACE) {
                val before = database.reviewDao().count()
                reviewDao.deleteAll()
                reviewDao.upsertAll(validReviews.map { BackupMerger.toReview(it) })
                stats = stats.copy(
                    reviewsAdded = validReviews.size,
                    reviewsRemoved = (before - validReviews.size).coerceAtLeast(0),
                )
            } else {
                var added = 0
                var updated = 0
                var skipped = 0
                validReviews.forEach { incoming ->
                    val local = reviewDao.getByDate(incoming.dateEpochDay)
                    val merged = BackupMerger.mergeReview(local, incoming)
                    if (merged == null) {
                        skipped++
                    } else {
                        reviewDao.upsert(merged)
                        if (local == null) added++ else updated++
                    }
                }
                stats = stats.copy(reviewsAdded = added, reviewsUpdated = updated, reviewsSkipped = skipped)
            }

            // 4. 提醒设置（可选）
            if (restoreSettings) {
                file.settings?.let { s ->
                    settings.setReminder(
                        enabled = s.reminderEnabled,
                        hour = s.reminderHour,
                        minute = s.reminderMinute,
                    )
                }
            }
            stats
        }
        // 导入后问题可能变化，确保后续不再重复播种默认问题
        settings.markQuestionsSeeded()
        return stats
    }

    private suspend fun mergeOrInsertPending(
        reviewDao: ReviewDao,
        day: Long,
        content: String,
    ) {
        if (content.isBlank()) return
        val existing = reviewDao.getByDate(day)
        if (existing?.content != content) {
            val now = System.currentTimeMillis()
            reviewDao.upsert(
                DailyReview(
                    dateEpochDay = day,
                    content = content,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                ),
            )
        }
    }

    // ---------- IO ----------

    private fun writeText(uri: Uri, text: String) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: throw BackupException("无法写入所选文件")
    }

    private fun readText(uri: Uri): String =
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: throw BackupException("无法读取所选文件")

    private fun appVersion(): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }

    companion object {
        const val MAX_QUESTION_LENGTH = 200
        const val MAX_REVIEW_LENGTH = 100_000
    }
}

class BackupException(message: String) : Exception(message)
