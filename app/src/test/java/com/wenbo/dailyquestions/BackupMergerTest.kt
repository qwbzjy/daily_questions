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
        val local = listOf(
            Question("a", "旧问题", 0, 1, 10),
            Question("b", "保留", 1, 1, 10),
        )
        val incoming = listOf(
            BackupQuestion("a", "更新问题", 0, 1, 20),
            BackupQuestion("c", "新增问题", 2, 5, 5),
            BackupQuestion("b", "更旧", 1, 1, 1),
        )
        val merged = BackupMerger.mergeQuestions(local, incoming, now = 99)
        assertEquals(3, merged.size)
        assertEquals("更新问题", merged.first { it.id == "a" }.text)
        assertEquals("保留", merged.first { it.id == "b" }.text)
        assertEquals(2, merged.first { it.id == "c" }.orderIndex)
    }

    @Test
    fun `merge questions never duplicates existing ids`() {
        val local = listOf(
            Question("a", "一", 0, 1, 10),
            Question("b", "二", 1, 1, 10),
        )
        // 备份与本地完全相同（典型场景：导出后原样导回）
        val incoming = listOf(
            BackupQuestion("a", "一", 0, 1, 10),
            BackupQuestion("b", "二", 1, 1, 10),
        )
        val merged = BackupMerger.mergeQuestions(local, incoming, now = 99)
        assertEquals(2, merged.size)
    }

    @Test
    fun `merge questions matches by text when id missing`() {
        val local = listOf(Question("local-id", "今天最重要的目标是什么？", 0, 1, 10))
        val incoming = listOf(BackupQuestion("", "今天最重要的目标是什么？", 0, 1, 20))
        val merged = BackupMerger.mergeQuestions(local, incoming, now = 99)
        assertEquals(1, merged.size)
        assertEquals("local-id", merged.first().id)
    }

    @Test
    fun `merge questions skips blank text`() {
        val merged = BackupMerger.mergeQuestions(emptyList(), listOf(BackupQuestion("x", "  ", 0, 0, 0)), 1)
        assertTrue(merged.isEmpty())
    }
}

class MarkdownFormatterTest {

    @Test
    fun `formats questions and reviews in ascending date order`() {
        val questions = listOf(Question("a", "今天最重要的目标是什么？", 0, 1, 1))
        val reviews = listOf(
            DailyReview(LocalDate.of(2026, 12, 27).toEpochDay(), "今天的收获", 1, 2),
            DailyReview(LocalDate.of(2026, 12, 26).toEpochDay(), "昨天的收获", 1, 2),
        )
        val text = MarkdownFormatter.formatAll(questions, reviews, LocalDateTime.of(2026, 12, 27, 21, 30))
        assertTrue(text.contains("1. 今天最重要的目标是什么？"))
        assertTrue(text.contains("### 2026-12-26"))
        assertTrue(text.indexOf("### 2026-12-26") < text.indexOf("### 2026-12-27"))
        assertTrue(text.contains("2026-12-27 21:30"))
    }

    @Test
    fun `empty reviews shows placeholder`() {
        val text = MarkdownFormatter.formatAll(emptyList(), emptyList(), LocalDateTime.of(2026, 1, 1, 0, 0))
        assertTrue(text.contains("_暂无问题_"))
        assertTrue(text.contains("_暂无回顾_"))
    }
}
