package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DateTimeHelpers
import com.example.core.EthiopianCalendarAndTime
import com.example.core.Translations
import com.example.data.TaskEntity
import com.example.ui.theme.DailyTaskColors

@Composable
fun CalendarScreen(
    lang: String,
    year: Int,
    monthZeroBased: Int,
    selectedDate: String,
    tasks: List<TaskEntity>,
    onShiftMonth: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (String) -> Unit,
    onAddTaskOnDate: (String) -> Unit,
    onToggleComplete: (Long) -> Unit,
    onSpeakTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    useEthiopianClock: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val todayStr = DateTimeHelpers.todayDateStr()
    val weeks = remember(year, monthZeroBased) {
        DateTimeHelpers.monthCalendarGrid(year, monthZeroBased)
    }
    val countByDay = remember(tasks) {
        tasks.groupingBy { it.dueDate }.eachCount()
    }
    val dayTasks = remember(tasks, selectedDate) {
        tasks.filter { it.dueDate == selectedDate }.sortedBy { it.dueTime }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onShiftMonth(-1) },
                                modifier = Modifier.testTag("calendar_prev_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = Translations.tr(lang, "cal_prev"))
                            }
                            Text(
                                text = "${Translations.monthName(lang, monthZeroBased)} $year",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            IconButton(
                                onClick = { onShiftMonth(1) },
                                modifier = Modifier.testTag("calendar_next_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = Translations.tr(lang, "cal_next"))
                            }
                        }
                        OutlinedButton(onClick = onJumpToday) {
                            Text(Translations.tr(lang, "filter_today"), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Translations.weekdaysShort(lang).forEach { wd ->
                            Text(
                                text = wd,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    weeks.forEach { week ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            week.forEach { day ->
                                if (day == 0) {
                                    Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val dStr = DateTimeHelpers.dateStringFor(year, monthZeroBased, day)
                                    val cnt = countByDay[dStr] ?: 0
                                    val selected = dStr == selectedDate
                                    val isToday = dStr == todayStr
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            selected -> MaterialTheme.colorScheme.primary
                                            cnt > 0 -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        },
                                        border = if (isToday && !selected) {
                                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                        } else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.95f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSelectDate(dStr) },
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            Text(
                                                text = day.toString(),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = when {
                                                    selected -> Color.White
                                                    isToday -> DailyTaskColors.extended.accentText
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            if (cnt > 0) {
                                                Spacer(Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (selected) Color.White.copy(alpha = 0.25f)
                                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = cnt.toString(),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (selected) Color.White else DailyTaskColors.extended.accentText,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Tasks
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedDate,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            val etDate = EthiopianCalendarAndTime.toEthiopianDate(selectedDate)
                            if (etDate != null && useEthiopianClock) {
                                Text(
                                    text = etDate.format(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DailyTaskColors.extended.accentText,
                                )
                            }
                        }
                        Button(
                            onClick = { onAddTaskOnDate(selectedDate) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("calendar_add_day_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, "cal_add_day"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (dayTasks.isEmpty()) {
                        Text(
                            text = Translations.tr(lang, "cal_no_day"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        dayTasks.forEach { task ->
                            val done = task.status == "completed"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { onToggleComplete(task.id) }) {
                                    Icon(
                                        imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (done) DailyTaskColors.extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${EthiopianCalendarAndTime.displayTaskTime(task.dueTime, lang, useEthiopianClock)} · ${Translations.recurrenceLabel(lang, task.recurrence)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onSpeakTask(task) }) {
                                    Icon(
                                        Icons.Outlined.RecordVoiceOver,
                                        contentDescription = Translations.tr(lang, "speak"),
                                        tint = DailyTaskColors.extended.accentText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(onClick = { onEditTask(task) }) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = Translations.tr(lang, "edit"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}
