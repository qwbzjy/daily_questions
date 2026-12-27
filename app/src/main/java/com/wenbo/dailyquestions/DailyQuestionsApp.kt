package com.wenbo.dailyquestions

import android.app.Application
import android.content.Context
import com.wenbo.dailyquestions.backup.BackupManager
import com.wenbo.dailyquestions.data.QuestionRepository
import com.wenbo.dailyquestions.data.ReviewRepository
import com.wenbo.dailyquestions.data.SettingsRepository
import com.wenbo.dailyquestions.data.db.AppDatabase
import com.wenbo.dailyquestions.reminder.ReminderNotifier
import com.wenbo.dailyquestions.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 手动依赖注入容器（单模块小应用，不引入 DI 框架）。 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = AppDatabase.build(appContext)
    val settingsRepository = SettingsRepository(appContext)
    val questionRepository = QuestionRepository(database.questionDao(), settingsRepository)
    val reviewRepository = ReviewRepository(database.reviewDao())
    val backupManager = BackupManager(appContext, database, settingsRepository)
    val reminderScheduler = ReminderScheduler(appContext)

    /** 启动时：创建通知渠道、首次为明天准备默认问题。 */
    fun bootstrap() {
        ReminderNotifier.createChannel(appContext)
        scope.launch {
            val tomorrow = java.time.LocalDate.now().plusDays(1).toEpochDay()
            questionRepository.ensureSeeded(tomorrow)
        }
    }
}

class DailyQuestionsApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.bootstrap()
    }
}
