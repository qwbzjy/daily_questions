package com.wenbo.dailyquestions.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wenbo.dailyquestions.DailyQuestionsApp
import com.wenbo.dailyquestions.domain.SystemDateProvider
import com.wenbo.dailyquestions.reminder.ReminderScheduler
import com.wenbo.dailyquestions.ui.review.ReviewScreen
import com.wenbo.dailyquestions.ui.review.ReviewViewModel
import com.wenbo.dailyquestions.ui.settings.SettingsScreen
import com.wenbo.dailyquestions.ui.settings.SettingsViewModel
import com.wenbo.dailyquestions.ui.today.TodayScreen
import com.wenbo.dailyquestions.ui.today.TodayViewModel
import java.time.LocalDate

private const val ROUTE_TODAY = "today"
private const val ROUTE_REVIEW = "review"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_HISTORY_DAY = "history_day/{day}"

@Composable
fun AppRoot(openTodaySignal: Int) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as DailyQuestionsApp).container }
    val navController = rememberNavController()

    val todayVm: TodayViewModel = viewModel {
        TodayViewModel(container.questionRepository, SystemDateProvider)
    }
    val reviewVm: ReviewViewModel = viewModel {
        ReviewViewModel(container.reviewRepository, SystemDateProvider)
    }
    val settingsVm: SettingsViewModel = viewModel {
        SettingsViewModel(
            questionRepository = container.questionRepository,
            reviewRepository = container.reviewRepository,
            settingsRepository = container.settingsRepository,
            backupManager = container.backupManager,
            reminderScheduler = container.reminderScheduler,
            appContext = context.applicationContext,
            dateProvider = SystemDateProvider,
        )
    }

    val historyVm: com.wenbo.dailyquestions.ui.history.HistoryViewModel = viewModel {
        com.wenbo.dailyquestions.ui.history.HistoryViewModel(
            container.questionRepository,
            container.reviewRepository,
        )
    }

    val questions by todayVm.questions.collectAsStateWithLifecycle()
    val targetDay by todayVm.targetDay.collectAsStateWithLifecycle()
    val reviewState by reviewVm.state.collectAsStateWithLifecycle()
    val history by reviewVm.allReviews.collectAsStateWithLifecycle()
    val settings by settingsVm.settings.collectAsStateWithLifecycle()
    val settingsQuestions by settingsVm.questions.collectAsStateWithLifecycle()
    val backup by settingsVm.backup.collectAsStateWithLifecycle()
    val historyDays by historyVm.days.collectAsStateWithLifecycle()

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // 用户同意后才真正开启；拒绝则保持关闭，避免“看起来开了但收不到”
        if (granted) settingsVm.setReminder(true)
    }

    fun requestReminderPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // 从后台回到前台时检测跨天
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reviewVm.onAppForeground()
                todayVm.refreshTargetDay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
    }

    // 通知点击进入今日
    LaunchedEffect(openTodaySignal) {
        if (openTodaySignal > 0) {
            reviewVm.goToday()
            navController.navigate(ROUTE_TODAY) {
                popUpTo(ROUTE_TODAY) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                BottomItem(
                    selected = currentDestination?.hierarchy?.any { it.route == ROUTE_TODAY } == true,
                    label = "今日",
                    icon = { Icon(Icons.Outlined.Today, contentDescription = null) },
                    onClick = {
                        navController.navigate(ROUTE_TODAY) {
                            popUpTo(ROUTE_TODAY) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
                BottomItem(
                    selected = currentDestination?.hierarchy?.any { it.route == ROUTE_REVIEW } == true,
                    label = "回顾",
                    icon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null) },
                    onClick = {
                        navController.navigate(ROUTE_REVIEW) {
                            popUpTo(ROUTE_TODAY) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
                BottomItem(
                    selected = currentDestination?.hierarchy?.any { it.route == ROUTE_HISTORY } == true,
                    label = "历史",
                    icon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                    onClick = {
                        navController.navigate(ROUTE_HISTORY) {
                            popUpTo(ROUTE_TODAY) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
                BottomItem(
                    selected = currentDestination?.hierarchy?.any { it.route == ROUTE_SETTINGS } == true,
                    label = "设置",
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    onClick = {
                        navController.navigate(ROUTE_SETTINGS) {
                            popUpTo(ROUTE_TODAY) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_TODAY,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(ROUTE_TODAY) {
                    TodayScreen(
                        today = LocalDate.now(),
                        targetDate = LocalDate.ofEpochDay(targetDay),
                        questions = questions,
                        onOpenReview = {
                            navController.navigate(ROUTE_REVIEW) {
                                popUpTo(ROUTE_TODAY) { inclusive = true }
                            }
                        },
                        onOpenSettings = {
                            navController.navigate(ROUTE_SETTINGS) {
                                popUpTo(ROUTE_TODAY) { inclusive = true }
                            }
                        },
                        onAddQuestion = { text -> settingsVm.addQuestion(text) },
                        onRename = { q, text -> settingsVm.renameQuestion(q.id, text) },
                        onDelete = { q -> settingsVm.deleteQuestion(q.id) },
                        onMoveUp = { q -> todayVm.moveUp(q, questions) },
                        onMoveDown = { q -> todayVm.moveDown(q, questions) },
                    )
                }
                composable(ROUTE_REVIEW) {
                    ReviewScreen(
                        state = reviewState,
                        onTextChanged = reviewVm::onTextChanged,
                        onOpenHistory = {
                            navController.navigate(ROUTE_HISTORY) {
                                popUpTo(ROUTE_TODAY) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onSwitchToNewDay = reviewVm::switchToNewDay,
                        onDismissNewDay = reviewVm::dismissNewDay,
                        onRequestDelete = reviewVm::requestDelete,
                        onCancelDelete = reviewVm::cancelDelete,
                        onConfirmDelete = reviewVm::confirmDelete,
                    )
                }
                composable(ROUTE_HISTORY) {
                    com.wenbo.dailyquestions.ui.history.HistoryScreen(
                        days = historyDays,
                        onOpenDay = { day ->
                            navController.navigate("history_day/${day.dateEpochDay}")
                        },
                    )
                }
                composable(ROUTE_HISTORY_DAY) { entry ->
                    val day = entry.arguments?.getString("day")?.toLongOrNull()
                    val selected = historyDays.firstOrNull { it.dateEpochDay == day }
                    if (selected == null) {
                        LaunchedEffect(day) { navController.popBackStack() }
                    } else {
                        com.wenbo.dailyquestions.ui.history.HistoryDayScreen(
                            day = selected,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        questions = settingsQuestions,
                        settings = settings,
                        backup = backup,
                        targetDate = LocalDate.now().plusDays(1),
                        remindersPermitted = ReminderScheduler.canPostNotifications(context),
                        onBack = {
                            navController.navigate(ROUTE_TODAY) {
                                popUpTo(ROUTE_TODAY) { inclusive = true }
                            }
                        },
                        onAddQuestion = settingsVm::addQuestion,
                        onRenameQuestion = settingsVm::renameQuestion,
                        onDeleteQuestion = settingsVm::deleteQuestion,
                        onMove = settingsVm::move,
                        onResetDefaults = settingsVm::resetToDefaults,
                        onSetThemeMode = settingsVm::setThemeMode,
                        onSetReminder = { enabled ->
                            if (enabled && !ReminderScheduler.canPostNotifications(context)) {
                                requestReminderPermission()
                            } else {
                                settingsVm.setReminder(enabled)
                            }
                        },
                        onSetReminderTime = settingsVm::setReminderTime,
                        onRequestPermission = { requestReminderPermission() },
                        onExportJson = settingsVm::exportJson,
                        onExportMarkdown = settingsVm::exportMarkdown,
                        onLoadImport = settingsVm::loadImport,
                        onSetImportMode = settingsVm::setImportMode,
                        onSetRestoreSettings = settingsVm::setRestoreSettings,
                        onConfirmImport = {
                            settingsVm.confirmImport(mapOf(reviewState.dateEpochDay to reviewState.text))
                        },
                        onDismissImport = settingsVm::dismissPreview,
                        onDismissResult = settingsVm::dismissResult,
                        onConsumeMessage = settingsVm::consumeMessage,
                    )
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomItem(
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = { Text(label) },
    )
}
