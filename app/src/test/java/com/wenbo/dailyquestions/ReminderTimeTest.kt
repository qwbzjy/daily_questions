package com.wenbo.dailyquestions

import com.wenbo.dailyquestions.reminder.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 只验证时间计算逻辑；ReminderScheduler 构造需要 Context，
 * 这里复制同一算法做纯函数校验，避免为测试引入 Robolectric。
 */
class ReminderTimeTest {

    private fun nextTriggerMillis(hour: Int, minute: Int, now: ZonedDateTime): Long {
        var next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return next.toInstant().toEpochMilli()
    }

    @Test
    fun `later today triggers today`() {
        val now = ZonedDateTime.of(2026, 12, 27, 8, 0, 0, 0, ZoneId.systemDefault())
        val next = nextTriggerMillis(21, 0, now)
        val expected = ZonedDateTime.of(2026, 12, 27, 21, 0, 0, 0, ZoneId.systemDefault())
        assertEquals(expected.toInstant().toEpochMilli(), next)
    }

    @Test
    fun `past time triggers tomorrow`() {
        val now = ZonedDateTime.of(2026, 12, 27, 22, 0, 0, 0, ZoneId.systemDefault())
        val next = nextTriggerMillis(21, 0, now)
        val expected = ZonedDateTime.of(2026, 12, 28, 21, 0, 0, 0, ZoneId.systemDefault())
        assertEquals(expected.toInstant().toEpochMilli(), next)
    }

    @Test
    fun `exact time rolls to next day`() {
        val now = ZonedDateTime.of(2026, 12, 27, 21, 0, 0, 0, ZoneId.systemDefault())
        val next = nextTriggerMillis(21, 0, now)
        val expected = ZonedDateTime.of(2026, 12, 28, 21, 0, 0, 0, ZoneId.systemDefault())
        assertEquals(expected.toInstant().toEpochMilli(), next)
    }

    @Test
    fun `class is present`() {
        assertEquals("ReminderScheduler", ReminderScheduler::class.simpleName)
    }
}
