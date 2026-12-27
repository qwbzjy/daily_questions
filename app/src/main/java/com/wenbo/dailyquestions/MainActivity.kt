package com.wenbo.dailyquestions

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.wenbo.dailyquestions.ui.AppRoot
import com.wenbo.dailyquestions.ui.theme.DailyQuestionsTheme

class MainActivity : ComponentActivity() {

    /** 每次收到“打开今日”的信号自增，Compose 侧据此切换页面。 */
    private var openTodaySignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent {
            DailyQuestionsTheme {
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
