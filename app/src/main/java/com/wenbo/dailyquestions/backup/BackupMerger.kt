package com.wenbo.dailyquestions.backup

import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.data.db.Question
import java.time.LocalDate

enum class ImportMode { MERGE, REPLACE }

/**
 * 纯函数集合：把“备份 + 本机现状”合并成最终结果，方便单元测试。
 */
object BackupMerger {

    fun mergeQuestions(
        local: List<Question>,
        incoming: List<BackupQuestion>,
        now: Long,
    ): List<Question> {
        val result = local.toMutableList()
        var nextOrder = (local.maxOfOrNull { it.orderIndex } ?: -1) + 1
        incoming.forEach { candidate ->
            val text = candidate.text.trim()
            if (text.isEmpty()) return@forEach
            var id = candidate.id.ifBlank { java.util.UUID.randomUUID().toString() }
            var index = result.indexOfFirst { it.id == id }
            if (index < 0) {
                // 备份来自早期版本或其它设备时可能缺少 id：尝试按文本对齐到本机问题
                index = result.indexOfFirst { it.text == text }
                if (index >= 0) id = result[index].id
            }
            if (index < 0) {
                result.add(
                    Question(
                        id = id,
                        text = text,
                        orderIndex = nextOrder++,
                        createdAt = if (candidate.createdAt > 0) candidate.createdAt else now,
                        updatedAt = candidate.updatedAt.coerceAtLeast(0L),
                    ),
                )
            } else {
                val existing = result[index]
                if (candidate.updatedAt > existing.updatedAt) {
                    result[index] = existing.copy(text = text, updatedAt = candidate.updatedAt)
                }
            }
        }
        return result
    }

    /** 合并模式：同日期保留 updatedAt 较新的一方；时间相同保留本机。 */
    fun mergeReview(local: DailyReview?, incoming: BackupReview): DailyReview? {
        if (incoming.dateEpochDay < 0 || incoming.content.isBlank()) return null
        return when {
            local == null -> DailyReview(
                dateEpochDay = incoming.dateEpochDay,
                content = incoming.content,
                createdAt = if (incoming.createdAt > 0) incoming.createdAt else incoming.updatedAt,
                updatedAt = incoming.updatedAt,
            )
            incoming.updatedAt > local.updatedAt -> local.copy(
                content = incoming.content,
                updatedAt = incoming.updatedAt,
            )
            else -> null
        }
    }

    fun toQuestion(backup: BackupQuestion, index: Int, now: Long): Question = Question(
        id = backup.id.ifBlank { java.util.UUID.randomUUID().toString() },
        text = backup.text.trim(),
        orderIndex = index,
        createdAt = if (backup.createdAt > 0) backup.createdAt else now,
        updatedAt = backup.updatedAt,
    )

    fun toReview(backup: BackupReview): DailyReview = DailyReview(
        dateEpochDay = backup.dateEpochDay,
        content = backup.content,
        createdAt = if (backup.createdAt > 0) backup.createdAt else backup.updatedAt,
        updatedAt = backup.updatedAt,
    )
}

fun formatDateRange(range: ClosedRange<Long>?): String {
    if (range == null) return "无回顾"
    val start = LocalDate.ofEpochDay(range.start)
    val end = LocalDate.ofEpochDay(range.endInclusive)
    return if (start == end) "$start" else "$start ~ $end"
}
