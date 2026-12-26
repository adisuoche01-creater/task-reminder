package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.AppConstants
import com.example.core.DateTimeHelpers
import com.example.core.EthiopianCalendarAndTime
import com.example.core.Translations
import com.example.data.ActiveAlarmPayload
import com.example.data.AppSettings
import com.example.data.TaskEntity
import com.example.data.TaskInput
import com.example.ui.theme.DailyTaskColors
import java.util.Calendar
import java.util.Locale

fun categoryIcon(cat: String): ImageVector = when (cat) {
    "Work" -> Icons.Outlined.WorkOutline
    "Personal" -> Icons.Outlined.PersonOutline
    "Health" -> Icons.Outlined.FavoriteBorder
    "Finance" -> Icons.Outlined.AccountBalanceWallet
    "Study" -> Icons.Outlined.MenuBook
    "Meeting" -> Icons.Outlined.Groups
    "Prayer" -> Icons.Outlined.AutoStories
    else -> Icons.Outlined.Alarm
}

@Composable
fun categoryColor(cat: String): Color = when (cat) {
    "Work" -> MaterialTheme.colorScheme.primary
    "Personal" -> DailyTaskColors.extended.info
    "Health" -> DailyTaskColors.extended.success
    "Finance" -> DailyTaskColors.extended.warning
    "Study" -> Color(0xFF7C3AED)
    "Meeting" -> Color(0xFFEA580C)
    "Prayer" -> Color(0xFF0D9488)
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun CircularProgressRing(
    progress: Float,
    size: Dp = 68.dp,
    strokeWidth: Dp = 7.dp,
    centerLabel: String,
    modifier: Modifier = Modifier,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550),
        label = "progress_ring",
    )
    val trackColor = DailyTaskColors.extended.barBackground
    val fillColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            if (animated > 0f) {
                drawArc(
                    color = fillColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    style = stroke,
                )
            }
        }
        Text(
            text = centerLabel,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun LanguageSwitcherPill(
    lang: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("en" to "EN", "am" to "አማ").forEach { (code, label) ->
                val active = lang == code
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelect(code) }
                        .testTag("lang_$code"),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveAlarmBanner(
    alarm: ActiveAlarmPayload?,
    lang: String,
    onReplayVoice: () -> Unit,
    onSnooze: (Int) -> Unit,
    onComplete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var snoozeMenu by remember { mutableStateOf(false) }

    AnimatedVisibility(visible = alarm != null, modifier = modifier) {
        if (alarm != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("active_alarm_banner"),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                tonalElevation = 3.dp,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = Translations.tr(lang, "alarm_due"),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${Translations.tr(lang, "alarm_due")} · ${alarm.dueTime}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = DailyTaskColors.extended.accentText,
                            )
                            Text(
                                text = alarm.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("alarm_dismiss_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = Translations.tr(lang, "dismiss"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onReplayVoice,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("alarm_replay_button"),
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, "replay_voice"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { snoozeMenu = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("alarm_snooze_button"),
                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                            ) {
                                Icon(Icons.Outlined.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(Translations.tr(lang, "snooze"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(
                                expanded = snoozeMenu,
                                onDismissRequest = { snoozeMenu = false },
                            ) {
                                AppConstants.SNOOZE_OPTIONS_MIN.forEach { mins ->
                                    DropdownMenuItem(
                                        text = { Text(Translations.tr(lang, "snooze_$mins")) },
                                        onClick = {
                                            snoozeMenu = false
                                            onSnooze(mins)
                                        }
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = onComplete,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("alarm_complete_button"),
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, "complete"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DevelopedByDialog(
    lang: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(Translations.tr(lang, "close"))
            }
        },
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
        },
        title = {
            Text(
                text = Translations.tr(lang, "brand"),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = Translations.tr(lang, "developed_by_name"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = DailyTaskColors.extended.accentText,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = Translations.tr(lang, "about_offline"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        },
    )
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(cancelLabel) }
        },
    )
}

@Composable
fun WeeklyActivityChart(
    dayLabels: List<String>,
    totals: List<Int>,
    completed: List<Int>,
    modifier: Modifier = Modifier,
) {
    val barBgColor = DailyTaskColors.extended.barBackground
    val accentColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val maxCount = (totals.maxOrNull() ?: 0).coerceAtLeast(1)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
    ) {
        val count = dayLabels.size.coerceAtLeast(1)
        val slotW = size.width / count
        val barW = (slotW * 0.52f).coerceIn(18.dp.toPx(), 34.dp.toPx())
        val baseY = size.height - 28.dp.toPx()
        val maxH = (baseY - 26.dp.toPx()).coerceAtLeast(40.dp.toPx())

        val labelPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 11.5f * density
            color = mutedColor
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val valuePaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 11f * density
            color = textColor
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }

        for (i in 0 until count) {
            val total = totals.getOrElse(i) { 0 }
            val done = completed.getOrElse(i) { 0 }
            val cx = slotW * (i + 0.5f)
            val x0 = cx - barW / 2f
            val h = if (total > 0) (total.toFloat() / maxCount) * maxH else 6.dp.toPx()

            drawRoundRect(
                color = barBgColor,
                topLeft = Offset(x0, baseY - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            )
            if (total > 0 && done > 0) {
                val doneH = (done.toFloat() / total) * h
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(x0, baseY - doneH),
                    size = Size(barW, doneH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
            }
            if (total > 0) {
                drawContext.canvas.nativeCanvas.drawText(
                    total.toString(),
                    cx,
                    baseY - h - 7.dp.toPx(),
                    valuePaint
                )
            }
            drawContext.canvas.nativeCanvas.drawText(
                dayLabels[i],
                cx,
                size.height - 6.dp.toPx(),
                labelPaint
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorDialog(
    lang: String,
    existing: TaskEntity?,
    presetDate: String?,
    settings: AppSettings,
    onPreviewVoice: (String) -> Unit,
    onSave: (TaskInput) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Work") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "medium") }
    var dueDate by remember(existing, presetDate) {
        mutableStateOf(existing?.dueDate ?: presetDate ?: DateTimeHelpers.addMinutesDateStr(30))
    }
    var dueTime by remember(existing) {
        mutableStateOf(existing?.dueTime ?: DateTimeHelpers.addMinutesTimeStr(30))
    }
    var leadText by remember(existing) {
        mutableStateOf((existing?.reminderMinutes ?: settings.defaultReminderMinutes).toString())
    }
    var recurrence by remember(existing) { mutableStateOf(existing?.recurrence ?: "daily") }
    var notifyDesktop by remember(existing) { mutableStateOf(existing?.notifyDesktop ?: true) }
    var voiceEnabled by remember(existing) { mutableStateOf(existing?.voiceEnabled ?: true) }
    var titleError by remember { mutableStateOf(false) }

    var catExpanded by remember { mutableStateOf(false) }
    var priExpanded by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 24.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = Translations.tr(lang, if (existing != null) "modal_edit" else "modal_create"),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = Translations.tr(lang, "close"))
                    }
                }

                // 1-tap Quick Presets (when creating a new task)
                if (existing == null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = Translations.tr(lang, "quick_presets"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppConstants.TASK_PRESETS.forEach { preset ->
                            val label = if (lang == "am") preset.titleAm else preset.titleEn
                            SuggestionChip(
                                onClick = {
                                    title = label
                                    category = preset.category
                                    dueTime = preset.defaultTime
                                    titleError = false
                                },
                                icon = {
                                    Icon(
                                        categoryIcon(preset.category),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = categoryColor(preset.category),
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; titleError = false },
                    label = { Text(Translations.tr(lang, "field_title")) },
                    isError = titleError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_modal_title_input"),
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(Translations.tr(lang, "field_desc")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExposedDropdownMenuBox(
                        expanded = catExpanded,
                        onExpandedChange = { catExpanded = !catExpanded },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = Translations.categoryLabel(lang, category),
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = {
                                Icon(
                                    categoryIcon(category),
                                    contentDescription = null,
                                    tint = categoryColor(category),
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = { Text(Translations.tr(lang, "field_category")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = catExpanded,
                            onDismissRequest = { catExpanded = false },
                        ) {
                            AppConstants.CATEGORIES.forEach { cat ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            categoryIcon(cat),
                                            contentDescription = null,
                                            tint = categoryColor(cat),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    text = { Text(Translations.categoryLabel(lang, cat)) },
                                    onClick = { category = cat; catExpanded = false },
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = priExpanded,
                        onExpandedChange = { priExpanded = !priExpanded },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = Translations.priorityLabel(lang, priority),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(Translations.tr(lang, "field_priority")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = priExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = priExpanded,
                            onDismissRequest = { priExpanded = false },
                        ) {
                            AppConstants.PRIORITIES.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(Translations.priorityLabel(lang, p)) },
                                    onClick = { priority = p; priExpanded = false },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance()
                            DateTimeHelpers.parseDueMillis(dueDate, "12:00")?.let { cal.timeInMillis = it }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    dueDate = DateTimeHelpers.dateStringFor(y, m, d)
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier.weight(1.2f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(dueDate, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val parts = dueTime.split(":")
                            val initH = parts.getOrNull(0)?.toIntOrNull() ?: 9
                            val initM = parts.getOrNull(1)?.toIntOrNull() ?: 0
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    dueTime = String.format(Locale.US, "%02d:%02d", h, m)
                                },
                                initH, initM, true
                            ).show()
                        },
                        modifier = Modifier.weight(0.9f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        val timeText = if (settings.useEthiopianClock && lang == "am") {
                            "${dueTime} (${EthiopianCalendarAndTime.formatTimeStringEthiopian(dueTime, "am")})"
                        } else dueTime
                        Text(timeText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = leadText,
                    onValueChange = { leadText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(Translations.tr(lang, "field_lead")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = Translations.tr(lang, "field_repeat"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppConstants.RECURRENCES.forEach { rec ->
                        FilterChip(
                            selected = recurrence == rec,
                            onClick = { recurrence = rec },
                            label = { Text(Translations.recurrenceLabel(lang, rec)) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = Translations.tr(lang, "field_channels"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ChannelCheckRow(Translations.tr(lang, "ch_desktop"), notifyDesktop) { notifyDesktop = it }
                ChannelCheckRow(Translations.tr(lang, "ch_voice"), voiceEnabled) { voiceEnabled = it }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { onPreviewVoice(title) },
                        modifier = Modifier.testTag("task_modal_preview_voice"),
                    ) {
                        Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(Translations.tr(lang, "preview_voice"), maxLines = 1)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text(Translations.tr(lang, "cancel"))
                    }
                    Button(
                        onClick = {
                            if (title.trim().isEmpty()) {
                                titleError = true
                                return@Button
                            }
                            onSave(
                                TaskInput(
                                    title = title.trim(),
                                    description = description.trim(),
                                    category = category,
                                    priority = priority,
                                    dueDate = dueDate,
                                    dueTime = dueTime,
                                    reminderMinutes = (leadText.toIntOrNull() ?: 0).coerceIn(0, 1440),
                                    recurrence = recurrence,
                                    voiceEnabled = voiceEnabled,
                                    notifyDesktop = notifyDesktop,
                                )
                            )
                        },
                        modifier = Modifier.testTag("task_modal_save_button"),
                    ) {
                        Text(Translations.tr(lang, "save"))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelCheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable { onChange(!checked) }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
