package com.wenbo.dailyquestions.ui.review

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.ui.components.DateHeader
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd EEE", Locale.CHINA)

@Composable
fun ReviewScreen(
    state: EditorState,
    history: List<DailyReview>,
    onTextChanged: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onSwitchToNewDay: () -> Unit,
    onDismissNewDay: () -> Unit,
    onRequestDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val date = LocalDate.ofEpochDay(state.dateEpochDay)
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DateHeader(
                    date = date,
                    title = "每日回顾",
                    subtitle = "随手写下今天的收获、想法，或需要调整的地方。",
                    trailing = {
                        IconButton(onClick = onOpenHistory) {
                            Icon(
                                Icons.Outlined.History,
                                contentDescription = "历史回顾",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
            }

            if (state.newDayEpochDay != null) {
                item {
                    NewDayNotice(
                        newDate = LocalDate.ofEpochDay(state.newDayEpochDay),
                        onSwitch = onSwitchToNewDay,
                        onDismiss = onDismissNewDay,
                    )
                }
            }

            item {
                ReviewEditor(
                    text = state.text,
                    status = state.status,
                    loaded = state.loaded,
                    onTextChanged = onTextChanged,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SaveStatusLabel(state.status, state.savedAt)
                    if (state.text.isNotBlank() || state.savedAt != null) {
                        IconButton(onClick = onRequestDelete) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "删除这篇回顾",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp),
        )
    }

    if (state.deleteConfirm) {
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text("删除这天的回顾？") },
            text = { Text("${LocalDate.ofEpochDay(state.dateEpochDay)} 的回顾会被永久删除，无法恢复。") },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = onCancelDelete) { Text("取消") } },
        )
    }
}

@Composable
private fun ReviewEditor(
    text: String,
    status: SaveStatus,
    loaded: Boolean,
    onTextChanged: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChanged,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp),
            enabled = loaded,
            placeholder = {
                Text("今天有哪些收获、想法，或需要调整的地方？")
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            minLines = 12,
        )
    }
}

@Composable
private fun SaveStatusLabel(status: SaveStatus, savedAt: Long?) {
    val (text, icon) = when (status) {
        SaveStatus.IDLE -> if (savedAt != null) "已保存" to Icons.Outlined.CheckCircle else "开始写点什么" to null
        SaveStatus.SAVING -> "保存中…" to Icons.Outlined.Schedule
        SaveStatus.SAVED -> "已保存" to Icons.Outlined.CheckCircle
        SaveStatus.ERROR -> "保存失败，请重试" to Icons.Outlined.CloudOff
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (status == SaveStatus.ERROR) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Spacer(Modifier.size(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (status == SaveStatus.ERROR) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun NewDayNotice(newDate: LocalDate, onSwitch: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "新的一天已经开始了",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "今天是 ${newDate.format(shortDateFormatter)}，你仍停留在上一篇回顾，内容已保存。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSwitch) { Text("写今天的回顾") }
                TextButton(onClick = onDismiss) { Text("稍后") }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    history: List<DailyReview>,
    onOpen: (DailyReview) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← 返回") }
                Spacer(Modifier.size(4.dp))
                Text(
                    text = "历史回顾",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        if (history.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "还没有回顾记录",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(history, key = { it.dateEpochDay }) { review ->
                HistoryItem(review, onClick = { onOpen(review) })
            }
        }
    }
}

@Composable
private fun HistoryItem(review: DailyReview, onClick: () -> Unit) {
    val date = LocalDate.ofEpochDay(review.dateEpochDay)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = date.format(shortDateFormatter),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = review.content.trim(),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
