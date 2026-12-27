package com.wenbo.dailyquestions.backup

import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.data.db.Question
import java.time.LocalDate

enum class ImportMode { MERGE, REPLACE }

/**
 * 纯函数集合：把“备份 + 本机现状”合并成最终结果，方便单元测试。
 */
object BackupMerger {

    /**
     * 合并问题。问题按“所属日期”分组：
     * - 同一天内：按 id 合并，缺 id 时按文本对齐；
     * - 新增的日期：整组追加在既有问题之后。
     * 旧版备份的 [BackupQuestion.dateEpochDay] 为 -1，会归入 [fallbackDay]。
     */
    fun mergeQuestions(
        local: List<Question>,
        incoming: List<BackupQuestion>,
        now: Long,
        fallbackDay: Long = now,
    ): List<Question> {
        val result = local.toMutableList()
        val nextOrderByDay = local
            .groupBy { it.dateEpochDay }
            .mapValues { (_, list) -> (list.maxOfOrNull { it.orderIndex } ?: -1) + 1 }
            .toMutableMap()

        incoming
            .filter { it.text.isNotBlank() }
            .sortedWith(compareBy({ it.dateEpochDay }, { it.orderIndex }))
            .forEach { candidate ->
                val text = candidate.text.trim()
                val day = if (candidate.dateEpochDay >= 0) candidate.dateEpochDay else fallbackDay
                var id = candidate.id.ifBlank { java.util.UUID.randomUUID().toString() }
                var index = result.indexOfFirst { it.id == id }
                if (index < 0) {
                    // 缺少 id 或来自其它设备时，尝试在同一天内按文本对齐
                    index = result.indexOfFirst { it.dateEpochDay == day && it.text == text }
                    if (index >= 0) id = result[index].id
                }
                if (index < 0) {
                    result.add(
                        Question(
                            id = id,
                            dateEpochDay = day,
                            text = text,
                            orderIndex = nextOrderByDay.getOrDefault(day, 0),
                            createdAt = if (candidate.createdAt > 0) candidate.createdAt else now,
                            updatedAt = candidate.updatedAt.coerceAtLeast(0L),
                        ),
                    )
                    nextOrderByDay[day] = nextOrderByDay.getOrDefault(day, 0) + 1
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

    fun toQuestion(backup: BackupQuestion, index: Int, now: Long, fallbackDay: Long = now): Question =
        Question(
            id = backup.id.ifBlank { java.util.UUID.randomUUID().toString() },
            dateEpochDay = if (backup.dateEpochDay >= 0) backup.dateEpochDay else fallbackDay,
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
