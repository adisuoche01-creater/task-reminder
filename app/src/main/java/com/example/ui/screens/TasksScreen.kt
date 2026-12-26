package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppConstants
import com.example.core.DateTimeHelpers
import com.example.core.EthiopianCalendarAndTime
import com.example.core.Translations
import com.example.data.TaskEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.DailyTaskColors

@Composable
fun TasksScreen(
    lang: String,
    tasks: List<TaskEntity>,
    filter: String,
    searchQuery: String,
    isSpeaking: Boolean,
    onFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleComplete: (Long) -> Unit,
    onSnooze: (Long, Int) -> Unit,
    onSpeakTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onRescheduleNow: (Long) -> Unit = {},
    useEthiopianClock: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var confirmDelete by remember { mutableStateOf<TaskEntity?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val todayStr = DateTimeHelpers.todayDateStr()

    val filtered = remember(tasks, filter, searchQuery, todayStr, nowMillis) {
        val q = searchQuery.trim().lowercase()
        tasks.filter { t ->
            val dueMillis = DateTimeHelpers.parseDueMillis(t.dueDate, t.dueTime) ?: Long.MAX_VALUE
            val isOverdue = t.status == "pending" && dueMillis < nowMillis
            val matchesFilter = when (filter) {
                "today" -> t.dueDate == todayStr
                "pending" -> t.status == "pending"
                "completed" -> t.status == "completed"
                "overdue" -> isOverdue
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                t.title.lowercase().contains(q) ||
                t.description.lowercase().contains(q) ||
                t.category.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("${Translations.tr(lang, "search")}...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = Translations.tr(lang, "close"))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tasks_search_input"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("all", "today", "pending", "completed", "overdue").forEach { key ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { onFilterChange(key) },
                        label = { Text(Translations.tr(lang, "filter_$key")) },
                        modifier = Modifier.testTag("tasks_filter_$key"),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = Translations.tr(lang, "no_tasks"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { task ->
                    val done = task.status == "completed"
                    val dueMillis = DateTimeHelpers.parseDueMillis(task.dueDate, task.dueTime) ?: Long.MAX_VALUE
                    val overdue = !done && dueMillis < nowMillis
                    TaskItemCard(
                        lang = lang,
                        task = task,
                        overdue = overdue,
                        isSpeaking = isSpeaking,
                        onToggleComplete = { onToggleComplete(task.id) },
                        onSnooze = { mins -> onSnooze(task.id, mins) },
                        onSpeak = { onSpeakTask(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { confirmDelete = task },
                        onRescheduleNow = { onRescheduleNow(task.id) },
                        useEthiopianClock = useEthiopianClock,
                    )
                }
                item { Spacer(Modifier.height(76.dp)) }
            }
        }
    }

    confirmDelete?.let { target ->
        ConfirmActionDialog(
            title = Translations.tr(lang, "delete"),
            message = "${Translations.tr(lang, "delete_task_confirm")}\n\"${target.title}\"",
            confirmLabel = Translations.tr(lang, "delete"),
            cancelLabel = Translations.tr(lang, "cancel"),
            onConfirm = {
                onDeleteTask(target.id)
                confirmDelete = null
            },
            onDismiss = { confirmDelete = null },
        )
    }
}

@Composable
private fun TaskItemCard(
    lang: String,
    task: TaskEntity,
    overdue: Boolean,
    isSpeaking: Boolean,
    onToggleComplete: () -> Unit,
    onSnooze: (Int) -> Unit,
    onSpeak: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRescheduleNow: () -> Unit,
    useEthiopianClock: Boolean,
) {
    val done = task.status == "completed"
    var snoozeExpanded by remember { mutableStateOf(false) }
    val statusBg = when {
        done -> DailyTaskColors.extended.successSoft
        overdue -> DailyTaskColors.extended.dangerSoft
        else -> DailyTaskColors.extended.infoSoft
    }
    val statusFg = when {
        done -> DailyTaskColors.extended.success
        overdue -> MaterialTheme.colorScheme.error
        else -> DailyTaskColors.extended.info
    }
    val priFg = when (task.priority) {
        "high" -> MaterialTheme.colorScheme.error
        "medium" -> DailyTaskColors.extended.warning
        else -> DailyTaskColors.extended.success
    }
    val priBg = when (task.priority) {
        "high" -> DailyTaskColors.extended.dangerSoft
        "medium" -> DailyTaskColors.extended.warningSoft
        else -> DailyTaskColors.extended.successSoft
    }
    val catColor = categoryColor(task.category)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (overdue) 1.2.dp else 1.dp,
            color = if (overdue) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_card_${task.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                IconButton(onClick = onToggleComplete) {
                    Icon(
                        imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = Translations.tr(lang, if (done) "reopen" else "complete"),
                        tint = if (done) DailyTaskColors.extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(catColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = categoryIcon(task.category),
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (task.description.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatusPill(
                            text = Translations.tr(lang, if (done) "status_completed" else if (overdue) "status_overdue" else "status_pending"),
                            bg = statusBg,
                            fg = statusFg,
                        )
                        StatusPill(
                            text = Translations.priorityLabel(lang, task.priority),
                            bg = priBg,
                            fg = priFg,
                        )
                        StatusPill(
                            text = Translations.categoryLabel(lang, task.category),
                            bg = MaterialTheme.colorScheme.surfaceVariant,
                            fg = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${task.dueDate} · ${EthiopianCalendarAndTime.displayTaskTime(task.dueTime, lang, useEthiopianClock)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (task.recurrence != "none") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Repeat, contentDescription = null, modifier = Modifier.size(13.dp), tint = DailyTaskColors.extended.accentText)
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = Translations.recurrenceLabel(lang, task.recurrence),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DailyTaskColors.extended.accentText,
                                )
                            }
                        }
                        if (task.voiceEnabled) {
                            Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(14.dp), tint = DailyTaskColors.extended.accentText)
                        }
                        if (task.notifyDesktop) {
                            Icon(Icons.Outlined.NotificationsNone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (overdue) {
                    TextButton(
                        onClick = onRescheduleNow,
                        modifier = Modifier.testTag("task_reschedule_${task.id}"),
                    ) {
                        Icon(
                            Icons.Outlined.Snooze,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = Translations.tr(lang, "reschedule_now"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.RecordVoiceOver,
                        contentDescription = Translations.tr(lang, "speak"),
                        tint = DailyTaskColors.extended.accentText,
                    )
                }
                if (!done) {
                    Box {
                        IconButton(onClick = { snoozeExpanded = true }) {
                            Icon(
                                Icons.Outlined.Snooze,
                                contentDescription = Translations.tr(lang, "snooze"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = snoozeExpanded,
                            onDismissRequest = { snoozeExpanded = false },
                        ) {
                            AppConstants.SNOOZE_OPTIONS_MIN.forEach { mins ->
                                DropdownMenuItem(
                                    text = { Text("${Translations.tr(lang, "snooze")} ${Translations.tr(lang, "snooze_$mins")}") },
                                    onClick = {
                                        snoozeExpanded = false
                                        onSnooze(mins)
                                    }
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = Translations.tr(lang, "edit"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = Translations.tr(lang, "delete"),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
