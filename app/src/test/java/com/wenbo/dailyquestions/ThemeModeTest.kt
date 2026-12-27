package com.wenbo.dailyquestions

import com.wenbo.dailyquestions.data.AppSettings
import com.wenbo.dailyquestions.data.ThemeMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {

    @Test
    fun `system follows device setting`() {
        val s = AppSettings(themeMode = ThemeMode.SYSTEM)
        assertTrue(s.useDark(systemInDark = true))
        assertFalse(s.useDark(systemInDark = false))
    }

    @Test
    fun `light always light`() {
        val s = AppSettings(themeMode = ThemeMode.LIGHT)
        assertFalse(s.useDark(systemInDark = true))
        assertFalse(s.useDark(systemInDark = false))
    }

    @Test
    fun `dark always dark`() {
        val s = AppSettings(themeMode = ThemeMode.DARK)
        assertTrue(s.useDark(systemInDark = true))
        assertTrue(s.useDark(systemInDark = false))
    }

    @Test
    fun `default is system`() {
        assertTrue(AppSettings().themeMode == ThemeMode.SYSTEM)
    }
}
