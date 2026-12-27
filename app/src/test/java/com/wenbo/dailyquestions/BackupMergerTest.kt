package com.wenbo.dailyquestions

import com.wenbo.dailyquestions.backup.BackupMerger
import com.wenbo.dailyquestions.backup.BackupQuestion
import com.wenbo.dailyquestions.backup.BackupReview
import com.wenbo.dailyquestions.backup.MarkdownFormatter
import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.data.db.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class BackupMergerTest {

    @Test
    fun `merge keeps local review when local is newer`() {
        val local = DailyReview(10, "本机更新", 1, 200)
        val incoming = BackupReview(10, "备份旧内容", 1, 100)
        assertNull(BackupMerger.mergeReview(local, incoming))
    }

    @Test
    fun `merge replaces review when backup is newer`() {
        val local = DailyReview(10, "旧", 1, 100)
        val incoming = BackupReview(10, "新内容", 1, 200)
        val merged = BackupMerger.mergeReview(local, incoming)
        assertEquals("新内容", merged?.content)
        assertEquals(1L, merged?.createdAt)
    }

    @Test
    fun `merge inserts review when local missing`() {
        val incoming = BackupReview(11, "备份内容", 5, 100)
        val merged = BackupMerger.mergeReview(null, incoming)
        assertEquals("备份内容", merged?.content)
        assertEquals(5L, merged?.createdAt)
    }

    @Test
    fun `merge ignores blank review`() {
        assertNull(BackupMerger.mergeReview(null, BackupReview(12, "   ", 1, 1)))
    }

    @Test
    fun `merge equal timestamps keeps local`() {
        val local = DailyReview(13, "本机", 1, 100)
        assertNull(BackupMerger.mergeReview(local, BackupReview(13, "备份", 1, 100)))
    }

    @Test
    fun `merge questions appends new and updates newer existing`() {
        val day = 100L
        val local = listOf(
            Question("a", day, "旧问题", 0, 1, 10),
            Question("b", day, "保留", 1, 1, 10),
        )
        val incoming = listOf(
            BackupQuestion("a", day, "更新问题", 0, 1, 20),
            BackupQuestion("c", day, "新增问题", 2, 5, 5),
            BackupQuestion("b", day, "更旧", 1, 1, 1),
        )
        val merged = BackupMerger.mergeQuestions(local, incoming, now = 99)
        assertEquals(3, merged.size)
        assertEquals("更新问题", merged.first { it.id == "a" }.text)
        assertEquals("保留", merged.first { it.id == "b" }.text)
        assertEquals(2, merged.first { it.id == "c" }.orderIndex)
    }

    @Test
    fun `merge questions never duplicates existing ids`() {
        val day = 100L
        val local = listOf(
            Question("a", day, "一", 0, 1, 10),
            Question("b", day, "二", 1, 1, 10),
        )
        // 备份与本地完全相同（典型场景：导出后原样导回）
        val incoming = listOf(
            BackupQuestion("a", day, "一", 0, 1, 10),
            BackupQuestion("b", day, "二", 1, 1, 10),
        )
        val merged = BackupMerger.mergeQuestions(local, incoming, now = 99)
        assertEquals(2, merged.size)
    }

    @Test
    fun `merge questions matches by text when id missing`() {
        val day = 100L
        val local = listOf(Question("local-id", day, "今天最重要的目标是什么？", 0, 1, 10))
        val incoming = listOf(BackupQuestion("", day, "今天最重要的目标是什么？", 0, 1, 20))
        val merged = BackupMerger.mergeQuestions(local, incoming, now = 99)
        assertEquals(1, merged.size)
        assertEquals("local-id", merged.first().id)
    }

    @Test
    fun `merge questions skips blank text`() {
        val merged = BackupMerger.mergeQuestions(emptyList(), listOf(BackupQuestion("x", 1L, "  ", 0, 0, 0)), 1)
        assertTrue(merged.isEmpty())
    }

    @Test
    fun `questions from different days do not collide`() {
        val local = listOf(Question("a", day1, "明天要做什么？", 0, 1, 10))
        val incoming = listOf(BackupQuestion("a", day2, "明天要做什么？", 0, 1, 10))
        val merged = BackupMerger.mergeQuestions(local, incoming, now = 99)
        // 同 id 但不同日期：按 id 合并，仍是一条；保留原有日期
        assertEquals(1, merged.size)
        assertEquals(day1, merged.first().dateEpochDay)
    }

    @Test
    fun `questions with same text on different days stay separate`() {
        val local = listOf(Question("a", day1, "同一个问题", 0, 1, 10))
        val incoming = listOf(BackupQuestion("", day2, "同一个问题", 0, 1, 10))
        val merged = BackupMerger.mergeQuestions(local, incoming, now = 99)
        assertEquals(2, merged.size)
        assertEquals(setOf(day1, day2), merged.map { it.dateEpochDay }.toSet())
    }

    @Test
    fun `legacy backup without date falls into fallback day`() {
        val incoming = listOf(BackupQuestion("x", -1L, "旧备份问题", 0, 1, 5))
        val merged = BackupMerger.mergeQuestions(emptyList(), incoming, now = 99, fallbackDay = day2)
        assertEquals(1, merged.size)
        assertEquals(day2, merged.first().dateEpochDay)
    }

    private companion object {
        const val day1 = 20_800L
        const val day2 = 20_801L
    }
}

class MarkdownFormatterTest {

    @Test
    fun `formats questions and reviews in ascending date order`() {
        val questions = listOf(
            Question("a", LocalDate.of(2026, 12, 27).toEpochDay(), "今天最重要的目标是什么？", 0, 1, 1),
        )
        val reviews = listOf(
            DailyReview(LocalDate.of(2026, 12, 27).toEpochDay(), "今天的收获", 1, 2),
            DailyReview(LocalDate.of(2026, 12, 26).toEpochDay(), "昨天的收获", 1, 2),
        )
        val text = MarkdownFormatter.formatAll(questions, reviews, LocalDateTime.of(2026, 12, 27, 21, 30))
        assertTrue(text.contains("1. 今天最重要的目标是什么？"))
        assertTrue(text.contains("## 每日问题"))
        // 回顾区按日期升序：最后出现的是 12-27
        assertTrue(text.lastIndexOf("### 2026-12-26") < text.lastIndexOf("### 2026-12-27"))
        assertTrue(text.contains("2026-12-27 21:30"))
    }

    @Test
    fun `empty reviews shows placeholder`() {
        val text = MarkdownFormatter.formatAll(emptyList(), emptyList(), LocalDateTime.of(2026, 1, 1, 0, 0))
        assertTrue(text.contains("_暂无问题_"))
        assertTrue(text.contains("_暂无回顾_"))
    }
}
