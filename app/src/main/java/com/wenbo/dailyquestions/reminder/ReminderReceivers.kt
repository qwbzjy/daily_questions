package com.wenbo.dailyquestions.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wenbo.dailyquestions.DailyQuestionsApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 闹钟触发：发通知并安排下一天。 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = appContext as? DailyQuestionsApp ?: return@launch
                val settings = app.container.settingsRepository.settings.first()
                if (!settings.reminderEnabled) return@launch
                app.container.reminderScheduler.schedule(settings.reminderHour, settings.reminderMinute)
                ReminderNotifier.notify(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}

/** 开机、系统时间或时区变化后重新安排。 */
class ReminderRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = appContext as? DailyQuestionsApp ?: return@launch
                val settings = app.container.settingsRepository.settings.first()
                if (!settings.reminderEnabled) return@launch
                app.container.reminderScheduler.schedule(settings.reminderHour, settings.reminderMinute)
            } finally {
                pending.finish()
            }
        }
    }
}
