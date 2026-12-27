package com.wenbo.dailyquestions.backup

import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.data.db.Question
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 人类可读的 Markdown 导出（不支持导入）。 */
object MarkdownFormatter {

    private val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun formatAll(
        questions: List<Question>,
        reviews: List<DailyReview>,
        exportedAt: java.time.LocalDateTime,
    ): String = buildString {
        appendLine("# 每日提问与回顾")
        appendLine()
        appendLine("导出时间：${exportedAt.format(timeFormatter)}")
        appendLine()
        appendLine("## 当前问题")
        appendLine()
        if (questions.isEmpty()) {
            appendLine("_暂无问题_")
        } else {
            questions.forEachIndexed { index, q ->
                appendLine("${index + 1}. ${q.text}")
            }
        }
        appendLine()
        appendLine("## 每日回顾")
        appendLine()
        if (reviews.isEmpty()) {
            appendLine("_暂无回顾_")
            return@buildString
        }
        reviews.sortedBy { it.dateEpochDay }.forEach { review ->
            appendLine("### ${LocalDate.ofEpochDay(review.dateEpochDay)}")
            appendLine()
            appendLine(review.content.trimEnd())
            appendLine()
            appendLine("---")
            appendLine()
        }
    }
}
