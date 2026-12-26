package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateTimeHelpers
import com.example.core.EthiopianCalendarAndTime
import com.example.core.Translations
import com.example.data.AppSettings
import com.example.data.TaskEntity
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.WeeklyActivityChart
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.DailyTaskColors
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

@Composable
fun DashboardScreen(
    lang: String,
    settings: AppSettings,
    tasks: List<TaskEntity>,
    isSpeaking: Boolean,
    onOpenNewTask: () -> Unit,
    onQuickAdd: (String, String, String, String, Boolean) -> Unit,
    onToggleComplete: (Long) -> Unit,
    onSpeakTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onNavigateTasks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var nowMillisTick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillisTick = System.currentTimeMillis()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "scheduler_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val useEt = settings.useEthiopianClock
    val nowCal = remember(nowMillisTick, useEt) {
        EthiopianCalendarAndTime.nowCalendar(useEthiopiaTz = useEt, millis = nowMillisTick)
    }

    val baseGreet = Translations.tr(lang, EthiopianCalendarAndTime.greetingKey(nowCal))
    val greeting = if (settings.displayName.isNotBlank()) {
        if (lang == "am") "$baseGreet፣ ${settings.displayName.trim()}" else "$baseGreet, ${settings.displayName.trim()}"
    } else baseGreet

    val todayStr = DateTimeHelpers.todayDateStr(nowCal)
    val nowMillis = nowMillisTick

    val todayTasks = remember(tasks, todayStr) {
        tasks.filter { it.dueDate == todayStr }.sortedBy { it.dueTime }
    }
    val todayDone = todayTasks.count { it.status == "completed" }
    val todayProgress = if (todayTasks.isNotEmpty()) todayDone.toFloat() / todayTasks.size else 0f
    val completedCount = tasks.count { it.status == "completed" }
    val overdueCount = remember(tasks, nowMillis) {
        tasks.count { t ->
            t.status == "pending" && (DateTimeHelpers.parseDueMillis(t.dueDate, t.dueTime) ?: Long.MAX_VALUE) < nowMillis
        }
    }
    val dueSoonCount = remember(tasks, nowMillis) {
        tasks.count { t ->
            if (t.status != "pending") false else {
                val m = DateTimeHelpers.parseDueMillis(t.dueDate, t.dueTime) ?: return@count false
                m >= nowMillis && m <= nowMillis + 24 * 3600_000L
            }
        }
    }
    val nextTaskPair = remember(tasks, nowMillis) {
        tasks.filter { it.status == "pending" }
            .mapNotNull { t ->
                val m = DateTimeHelpers.parseDueMillis(t.dueDate, t.dueTime) ?: return@mapNotNull null
                if (m >= nowMillis) t to m else null
            }
            .minByOrNull { it.second }
    }
    val streakDays = remember(tasks, todayStr) {
        val dates = tasks
            .filter { it.status == "completed" }
            .mapNotNull { t -> t.completedAt?.take(10) ?: t.dueDate }
            .toSet()
        DateTimeHelpers.calculateStreakDays(dates, nowCal)
    }

    val categoryStats = remember(tasks) {
        tasks.groupBy { it.category }
            .map { (cat, list) ->
                Triple(cat, list.count { it.status == "completed" }, list.size)
            }
            .sortedByDescending { it.third }
            .take(5)
    }

    val weekDates = remember(todayStr) { DateTimeHelpers.currentWeekDates(nowCal) }
    val weekTotals = remember(tasks, weekDates) {
        weekDates.map { d -> tasks.count { it.dueDate == d } }
    }
    val weekCompleted = remember(tasks, weekDates) {
        weekDates.map { d -> tasks.count { it.dueDate == d && it.status == "completed" } }
    }

    // Quick add state
    var qTitle by remember { mutableStateOf("") }
    var qDate by remember { mutableStateOf(DateTimeHelpers.addMinutesDateStr(15)) }
    var qTime by remember { mutableStateOf(DateTimeHelpers.addMinutesTimeStr(15)) }
    var qRecurrence by remember { mutableStateOf("daily") }
    var qVoice by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Modern Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge),
            ) {
                Image(
                    painter = painterResource(R.drawable.img_welcome_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0A4F4B).copy(alpha = 0.88f),
                                    Color(0xFF0F766E).copy(alpha = 0.82f),
                                    Color(0xFF073B3A).copy(alpha = 0.92f),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (useEt) EthiopianCalendarAndTime.formatLocalizedEthiopianDate(nowCal, lang)
                                    else Translations.formatLocalizedDate(nowCal, lang),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White.copy(alpha = 0.92f),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            ) {
                                Text(
                                    text = if (useEt) EthiopianCalendarAndTime.formatEthiopianClock(nowCal, lang, includeSeconds = true)
                                    else DateTimeHelpers.clockDisplay(nowCal, lang),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, Color(0xFF6EE7B7).copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF34D399).copy(alpha = pulseAlpha)),
                                    )
                                    Text(
                                        text = Translations.tr(lang, "scheduler_active"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.18f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudOff,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = Translations.tr(lang, "offline_badge"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.4f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "$streakDays ${Translations.tr(lang, "streak_label")}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Focus Quote Card
        item {
            val (quote, tag) = remember(todayStr, lang) {
                EthiopianCalendarAndTime.dailyQuote(nowCal, lang)
            }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = DailyTaskColors.extended.accentText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DailyTaskColors.extended.accentText,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = quote,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Progress & Next Reminder Countdown Card
        if (tasks.isNotEmpty()) {
            item {
                val countdownLabel = nextTaskPair?.let { (_, dueMs) ->
                    val diffMin = ((dueMs - nowMillis) / 60_000L).coerceAtLeast(0L)
                    when {
                        diffMin == 0L -> Translations.tr(lang, "countdown_due_now")
                        diffMin < 60L -> "${Translations.tr(lang, "countdown_in")} $diffMin ${Translations.tr(lang, "countdown_min")}"
                        else -> {
                            val h = diffMin / 60L
                            val m = diffMin % 60L
                            if (m == 0L) "${Translations.tr(lang, "countdown_in")} $h${Translations.tr(lang, "countdown_hr")}"
                            else "${Translations.tr(lang, "countdown_in")} $h${Translations.tr(lang, "countdown_hr")} $m${Translations.tr(lang, "countdown_min")}"
                        }
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CircularProgressRing(
                            progress = todayProgress,
                            size = 70.dp,
                            strokeWidth = 7.dp,
                            centerLabel = if (todayTasks.isEmpty()) "0%" else "${(todayProgress * 100).toInt()}%",
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Translations.tr(lang, "today_progress"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = when {
                                    todayTasks.isEmpty() -> Translations.tr(lang, "no_today")
                                    todayDone == todayTasks.size -> Translations.tr(lang, "all_done_title")
                                    else -> "$todayDone / ${todayTasks.size} ${Translations.tr(lang, "done_today")}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (todayTasks.isNotEmpty() && todayDone == todayTasks.size) {
                                    DailyTaskColors.extended.success
                                } else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            nextTaskPair?.first?.let { nextTask ->
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Timer,
                                            contentDescription = null,
                                            tint = DailyTaskColors.extended.accentText,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "${nextTask.title} · $countdownLabel",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = DailyTaskColors.extended.accentText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Add Task Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = qTitle,
                            onValueChange = { qTitle = it },
                            placeholder = { Text(Translations.tr(lang, "quick_placeholder")) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_task_title_input"),
                        )
                        Button(
                            onClick = {
                                if (qTitle.trim().isEmpty()) return@Button
                                onQuickAdd(qTitle, qDate, qTime, qRecurrence, qVoice)
                                qTitle = ""
                                qDate = DateTimeHelpers.addMinutesDateStr(15)
                                qTime = DateTimeHelpers.addMinutesTimeStr(15)
                            },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("quick_task_add_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, "add_task"), maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance()
                                DateTimeHelpers.parseDueMillis(qDate, "12:00")?.let { cal.timeInMillis = it }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d -> qDate = DateTimeHelpers.dateStringFor(y, m, d) },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(qDate, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                val parts = qTime.split(":")
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> qTime = String.format(Locale.US, "%02d:%02d", h, m) },
                                    parts.getOrNull(0)?.toIntOrNull() ?: 9,
                                    parts.getOrNull(1)?.toIntOrNull() ?: 0,
                                    true
                                ).show()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(qTime, style = MaterialTheme.typography.labelMedium)
                        }
                        FilterChip(
                            selected = qRecurrence == "daily",
                            onClick = { qRecurrence = if (qRecurrence == "daily") "none" else "daily" },
                            label = {
                                Text(
                                    Translations.recurrenceLabel(lang, qRecurrence),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                        )
                        FilterChip(
                            selected = qVoice,
                            onClick = { qVoice = !qVoice },
                            leadingIcon = { Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(Translations.channelLabel(lang, "voice"), style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
            }
        }

        // Illustrated Empty State when no tasks yet
        if (tasks.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_empty_tasks),
                            contentDescription = Translations.tr(lang, "empty_title"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(148.dp)
                                .clip(MaterialTheme.shapes.large),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = Translations.tr(lang, "empty_title"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = Translations.tr(lang, "empty_desc"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onOpenNewTask,
                            modifier = Modifier.testTag("empty_create_first_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(Translations.tr(lang, "create_first"))
                        }
                    }
                }
            }
        } else {
            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiTile(
                            label = Translations.tr(lang, "kpi_today"),
                            value = todayTasks.size.toString(),
                            icon = Icons.Outlined.CalendarToday,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateTasks,
                        )
                        KpiTile(
                            label = Translations.tr(lang, "kpi_completed"),
                            value = completedCount.toString(),
                            icon = Icons.Outlined.CheckCircle,
                            iconBg = DailyTaskColors.extended.successSoft,
                            iconTint = DailyTaskColors.extended.success,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateTasks,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiTile(
                            label = Translations.tr(lang, "kpi_due_soon"),
                            value = dueSoonCount.toString(),
                            icon = Icons.Outlined.Timer,
                            iconBg = DailyTaskColors.extended.infoSoft,
                            iconTint = DailyTaskColors.extended.info,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateTasks,
                        )
                        KpiTile(
                            label = Translations.tr(lang, "kpi_overdue"),
                            value = overdueCount.toString(),
                            icon = Icons.Outlined.WarningAmber,
                            iconBg = DailyTaskColors.extended.dangerSoft,
                            iconTint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateTasks,
                        )
                    }
                }
            }

            // Today's Schedule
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
                            Text(
                                text = Translations.tr(lang, "today_schedule"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "$todayDone/${todayTasks.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = DailyTaskColors.extended.accentText,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        if (todayTasks.isEmpty()) {
                            Text(
                                text = Translations.tr(lang, "no_today"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        } else {
                            todayTasks.forEach { task ->
                                val done = task.status == "completed"
                                val catTint = categoryColor(task.category)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { onEditTask(task) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onClick = { onToggleComplete(task.id) }) {
                                        Icon(
                                            imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = Translations.tr(lang, if (done) "reopen" else "complete"),
                                            tint = if (done) DailyTaskColors.extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(catTint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(task.category),
                                            contentDescription = null,
                                            tint = catTint,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${EthiopianCalendarAndTime.displayTaskTime(task.dueTime, lang, useEt)} · ${Translations.categoryLabel(lang, task.category)} · ${Translations.recurrenceLabel(lang, task.recurrence)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onSpeakTask(task) }) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.RecordVoiceOver,
                                            contentDescription = Translations.tr(lang, "speak"),
                                            tint = DailyTaskColors.extended.accentText,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    IconButton(onClick = { onEditTask(task) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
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

            // Category Breakdown Card
            if (categoryStats.isNotEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = Translations.tr(lang, "category_breakdown"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            categoryStats.forEach { (cat, done, total) ->
                                val tint = categoryColor(cat)
                                val frac = if (total > 0) done.toFloat() / total else 0f
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(tint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(cat),
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = Translations.categoryLabel(lang, cat),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            )
                                            Text(
                                                text = "$done/$total",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { frac },
                                            color = tint,
                                            trackColor = DailyTaskColors.extended.barBackground,
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(999.dp)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Weekly Activity Chart
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = Translations.tr(lang, "weekly_activity"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.height(10.dp))
                        WeeklyActivityChart(
                            dayLabels = Translations.weekdaysShort(lang),
                            totals = weekTotals,
                            completed = weekCompleted,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
