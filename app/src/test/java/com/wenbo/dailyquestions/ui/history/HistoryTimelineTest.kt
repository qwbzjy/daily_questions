package com.wenbo.dailyquestions.ui.history

import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.data.db.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryTimelineTest {

    private val day1 = 20_814L
    private val day2 = 20_815L
    private val day3 = 20_816L

    @Test
    fun `includes days with questions or reviews and sorts descending`() {
        val questions = listOf(
            q("a", day1, "A", 0),
            q("b", day3, "C", 0),
        )
        val reviews = listOf(review(day2, "第二天的回顾"))

        val days = buildHistoryDays(questions, reviews)

        assertEquals(listOf(day3, day2, day1), days.map { it.dateEpochDay })
        assertTrue(days[1].hasReview)
        assertFalse(days[1].hasQuestions)
        assertEquals(listOf("A"), days[2].questions)
    }

    @Test
    fun `questions ordered by order index`() {
        val questions = listOf(
            q("c", day1, "第三", 2),
            q("a", day1, "第一", 0),
            q("b", day1, "第二", 1),
        )
        val days = buildHistoryDays(questions, emptyList())
        assertEquals(listOf("第一", "第二", "第三"), days.single().questions)
    }

    @Test
    fun `blank review does not create a day`() {
        val days = buildHistoryDays(emptyList(), listOf(review(day1, "   ")))
        assertTrue(days.isEmpty())
    }

    @Test
    fun `questions and review of same day merge into one entry`() {
        val days = buildHistoryDays(
            listOf(q("a", day1, "问题", 0)),
            listOf(review(day1, "回顾")),
        )
        assertEquals(1, days.size)
        assertTrue(days.single().hasQuestions)
        assertTrue(days.single().hasReview)
    }

    private fun q(id: String, day: Long, text: String, order: Int) =
        Question(id, day, text, order, 0, 0)

    private fun review(day: Long, content: String) =
        DailyReview(day, content, 0, 0)
}
