package com.wenbo.dailyquestions.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.wenbo.dailyquestions.backup.BackupSettings
import com.wenbo.dailyquestions.backup.ImportMode
import com.wenbo.dailyquestions.backup.formatDateRange
import com.wenbo.dailyquestions.data.AppSettings
import com.wenbo.dailyquestions.data.db.Question
import com.wenbo.dailyquestions.ui.today.QuestionEditDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    questions: List<Question>,
    settings: AppSettings,
    backup: BackupUiState,
    targetDate: java.time.LocalDate,
    remindersPermitted: Boolean,
    onBack: () -> Unit,
    onAddQuestion: (String) -> Unit,
    onRenameQuestion: (String, String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onMove: (List<Question>, Int, Int) -> Unit,
    onResetDefaults: () -> Unit,
    onSetThemeMode: (com.wenbo.dailyquestions.data.ThemeMode) -> Unit,
    onSetReminder: (Boolean) -> Unit,
    onSetReminderTime: (Int, Int) -> Unit,
    onRequestPermission: (() -> Unit) -> Unit,
    onExportJson: (android.net.Uri) -> Unit,
    onExportMarkdown: (android.net.Uri) -> Unit,
    onLoadImport: (android.net.Uri) -> Unit,
    onSetImportMode: (ImportMode) -> Unit,
    onSetRestoreSettings: (Boolean) -> Unit,
    onConfirmImport: () -> Unit,
    onDismissImport: () -> Unit,
    onDismissResult: () -> Unit,
    onConsumeMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAdd by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Question?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val jsonExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(onExportJson) }

    val markdownExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri -> uri?.let(onExportMarkdown) }

    val importer = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onLoadImport) }

    LaunchedEffect(backup.message) {
        backup.message?.let {
            snackbar.showSnackbar(it)
            onConsumeMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                    Text("设置", style = MaterialTheme.typography.titleLarge)
                }
            }

            // ---------- 外观 ----------
            item {
                SectionCard(title = "外观", subtitle = "选择深色或浅色，或跟随系统") {
                    Column {
                        ThemeOption(
                            selected = settings.themeMode == com.wenbo.dailyquestions.data.ThemeMode.SYSTEM,
                            title = "跟随系统",
                            subtitle = "随手机深色模式自动切换",
                            onClick = { onSetThemeMode(com.wenbo.dailyquestions.data.ThemeMode.SYSTEM) },
                        )
                        ThemeOption(
                            selected = settings.themeMode == com.wenbo.dailyquestions.data.ThemeMode.LIGHT,
                            title = "浅色",
                            subtitle = "始终使用浅色",
                            onClick = { onSetThemeMode(com.wenbo.dailyquestions.data.ThemeMode.LIGHT) },
                        )
                        ThemeOption(
                            selected = settings.themeMode == com.wenbo.dailyquestions.data.ThemeMode.DARK,
                            title = "深色",
                            subtitle = "始终使用深色",
                            onClick = { onSetThemeMode(com.wenbo.dailyquestions.data.ThemeMode.DARK) },
                        )
                    }
                }
            }

            // ---------- 每日问题 ----------
            item {
                SectionCard(
                    title = "明天的问题",
                    subtitle = "为 ${targetDate.format(java.time.format.DateTimeFormatter.ofPattern("M月d日", java.util.Locale.CHINA))} 准备，默认 3 个，可自由增删和排序",
                ) {
                    questions.forEachIndexed { index, question ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editing = question }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${index + 1}.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = question.text,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onMove(questions, index, -1) },
                                enabled = index > 0,
                            ) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "上移", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMove(questions, index, 1) },
                                enabled = index < questions.lastIndex,
                            ) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "下移", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteQuestion(question.id) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "删除",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    if (questions.isEmpty()) {
                        Text(
                            text = "暂无问题，可以添加或恢复默认问题。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showAdd = true }) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("添加")
                        }
                        TextButton(onClick = { confirmReset = true }) {
                            Icon(Icons.Outlined.RestorePage, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("恢复默认三问")
                        }
                    }
                }
            }

            // ---------- 每日提醒 ----------
            item {
                SectionCard(title = "每日提醒", subtitle = "默认关闭；开启后每天大约 ${settings.reminderHour.toString().padStart(2, '0')}:${settings.reminderMinute.toString().padStart(2, '0')} 提醒") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("开启提醒", style = MaterialTheme.typography.bodyLarge)
                            if (settings.reminderEnabled && !remindersPermitted) {
                                Text(
                                    text = "通知权限未授予，提醒不会显示",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        Switch(
                            checked = settings.reminderEnabled,
                            onCheckedChange = { enabled -> onSetReminder(enabled) },
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTimePicker = true }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("提醒时间", modifier = Modifier.weight(1f))
                        Text(
                            text = "%02d:%02d".format(settings.reminderHour, settings.reminderMinute),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.outline)
                    }
                    Text(
                        text = "系统省电策略下提醒可能有几分钟延迟。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // ---------- 数据与备份 ----------
            item {
                SectionCard(title = "数据与备份", subtitle = "所有数据仅保存在本机，备份文件请妥善保管") {
                    SettingRow(
                        icon = Icons.Outlined.Download,
                        title = "导出 JSON 备份",
                        subtitle = "完整备份，可重新导入",
                        onClick = { jsonExporter.launch("daily-questions-backup.json") },
                    )
                    SettingRow(
                        icon = Icons.Outlined.Upload,
                        title = "导入 JSON 备份",
                        subtitle = "默认合并，可覆盖",
                        onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    )
                    SettingRow(
                        icon = Icons.Outlined.Download,
                        title = "导出 Markdown",
                        subtitle = "便于阅读和存档，不可导入",
                        onClick = { markdownExporter.launch("daily-questions.md") },
                    )
                    if (backup.busy) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.size(8.dp))
                            Text("处理中…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "每日提问 v1.0 · 纯本地 · 无网络权限",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        androidx.compose.material3.SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }

    if (showAdd) {
        QuestionEditDialog(
            title = "添加问题",
            initial = "",
            onDismiss = { showAdd = false },
            onConfirm = {
                onAddQuestion(it)
                showAdd = false
            },
        )
    }

    editing?.let { question ->
        QuestionEditDialog(
            title = "编辑问题",
            initial = question.text,
            onDismiss = { editing = null },
            onConfirm = { text ->
                onRenameQuestion(question.id, text)
                editing = null
            },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("恢复明天的默认三问？") },
            text = { Text("明天的问题会被默认的三个问题替换，其他日期的问题和历史回顾不受影响。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onResetDefaults()
                }) { Text("替换") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("取消") } },
        )
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = settings.reminderHour,
            initialMinute = settings.reminderMinute,
            is24Hour = true,
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("选择提醒时间", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    TimePicker(state = pickerState)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showTimePicker = false }) { Text("取消") }
                        TextButton(onClick = {
                            onSetReminderTime(pickerState.hour, pickerState.minute)
                            showTimePicker = false
                        }) { Text("确定") }
                    }
                }
            }
        }
    }

    backup.preview?.let { preview ->
        ImportPreviewDialog(
            preview = preview,
            mode = backup.importMode,
            restoreSettings = backup.restoreSettings,
            onSetMode = onSetImportMode,
            onSetRestoreSettings = onSetRestoreSettings,
            onConfirm = onConfirmImport,
            onDismiss = onDismissImport,
        )
    }

    backup.result?.let { result ->
        ImportResultDialog(
            stats = result,
            needsPermission = backup.needsNotificationPermission,
            onDismiss = onDismissResult,
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String?,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ThemeOption(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun ImportPreviewDialog(
    preview: com.wenbo.dailyquestions.backup.ImportPreview,
    mode: ImportMode,
    restoreSettings: Boolean,
    onSetMode: (ImportMode) -> Unit,
    onSetRestoreSettings: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导入预览") },
        text = {
            Column {
                Text("问题：${preview.questionCount} 个")
                Text("回顾：${preview.reviewCount} 篇")
                Text("日期范围：${formatDateRange(preview.reviewDateRange)}")
                Spacer(Modifier.height(12.dp))
                Text("导入方式", style = MaterialTheme.typography.labelLarge)
                Column {
                    ModeOption(
                        selected = mode == ImportMode.MERGE,
                        title = "合并（推荐）",
                        subtitle = "同日期保留更新时间较新的，本机独有内容保留",
                        onClick = { onSetMode(ImportMode.MERGE) },
                    )
                    ModeOption(
                        selected = mode == ImportMode.REPLACE,
                        title = "覆盖",
                        subtitle = "清空本机问题和回顾后完全替换，不可撤销",
                        onClick = { onSetMode(ImportMode.REPLACE) },
                    )
                }
                preview.settings?.let { s ->
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = restoreSettings, onCheckedChange = onSetRestoreSettings)
                        Column(Modifier.clickable { onSetRestoreSettings(!restoreSettings) }) {
                            Text("同时恢复提醒设置", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                reminderDescription(s),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(if (mode == ImportMode.REPLACE) "覆盖导入" else "合并导入")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

private fun reminderDescription(settings: BackupSettings): String =
    if (settings.reminderEnabled) {
        "备份中为开启，%02d:%02d".format(settings.reminderHour, settings.reminderMinute)
    } else {
        "备份中为关闭"
    }

@Composable
private fun ModeOption(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ImportResultDialog(
    stats: com.wenbo.dailyquestions.backup.ImportStats,
    needsPermission: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导入完成") },
        text = {
            Column {
                Text("问题：新增 ${stats.questionsAdded}，更新 ${stats.questionsUpdated}")
                Text("回顾：新增 ${stats.reviewsAdded}，更新 ${stats.reviewsUpdated}")
                if (stats.reviewsSkipped > 0) Text("跳过 ${stats.reviewsSkipped}（本机已有更新的版本）")
                if (stats.reviewsRemoved > 0) Text("清除 ${stats.reviewsRemoved} 篇本机回顾")
                if (needsPermission) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "备份中的提醒因缺少通知权限未自动开启，请到设置中手动开启。",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("好") } },
    )
}
