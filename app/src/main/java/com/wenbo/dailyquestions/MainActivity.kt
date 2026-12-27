package com.wenbo.dailyquestions

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wenbo.dailyquestions.ui.AppRoot
import com.wenbo.dailyquestions.ui.theme.DailyQuestionsTheme

class MainActivity : ComponentActivity() {

    /** 每次收到“打开今日”的信号自增，Compose 侧据此切换页面。 */
    private var openTodaySignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        val container = (application as DailyQuestionsApp).container
        setContent {
            val settings by container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = com.wenbo.dailyquestions.data.AppSettings())
            val systemInDark = isSystemInDarkTheme()
            val darkTheme = settings.useDark(systemInDark)

            // 状态栏 / 导航栏图标随主题反色
            DisposableEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }

            DailyQuestionsTheme(darkTheme = darkTheme) {
                AppRoot(openTodaySignal = openTodaySignal)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_TODAY, false) == true) {
            openTodaySignal++
            intent.removeExtra(EXTRA_OPEN_TODAY)
        }
    }

    companion object {
        const val EXTRA_OPEN_TODAY = "extra_open_today"
    }
}
