package com.wenbo.dailyquestions.reminder

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.wenbo.dailyquestions.MainActivity
import com.wenbo.dailyquestions.R

object ReminderNotifier {

    const val CHANNEL_ID = "daily_questions_reminder"
    private const val NOTIFICATION_ID = 4001

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "每日提问提醒",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "在设定时间提醒你查看今日问题、写下回顾"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun notify(context: Context) {
        if (!ReminderScheduler.canPostNotifications(context)) return
        createChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TODAY, true)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            4002,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("今天的目标是什么？")
            .setContentText("看一眼今日问题，顺手写下今日回顾")
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // 权限可能在检查后被撤销，忽略即可，下次提醒仍会重新调度
        }
    }
}
