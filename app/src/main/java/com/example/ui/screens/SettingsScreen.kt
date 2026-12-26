package com.example.ui.screens

import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.AppConstants
import com.example.core.DateTimeHelpers
import com.example.core.EthiopianCalendarAndTime
import com.example.core.Translations
import com.example.data.AppSettings
import com.example.ui.theme.DailyTaskColors
import java.util.Locale

@Composable
fun SettingsScreen(
    lang: String,
    settings: AppSettings,
    voiceDiagnostics: String,
    onSave: (AppSettings) -> Unit,
    onSetLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onPreviewSound: (String) -> Unit,
    onTestVoice: () -> Unit,
    onTestAlarm: () -> Unit,
    onEnablePin: (String) -> Boolean,
    onDisablePin: () -> Unit,
    onLockNow: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onOpenDevelopedBy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var displayName by remember(settings.displayName) { mutableStateOf(settings.displayName) }
    var defaultLead by remember(settings.defaultReminderMinutes) { mutableStateOf(settings.defaultReminderMinutes.toString()) }
    var quietEnabled by remember(settings.quietHoursEnabled) { mutableStateOf(settings.quietHoursEnabled) }
    var quietStart by remember(settings.quietHoursStart) { mutableStateOf(settings.quietHoursStart) }
    var quietEnd by remember(settings.quietHoursEnd) { mutableStateOf(settings.quietHoursEnd) }
    var voiceEnabled by remember(settings.voiceEnabled) { mutableStateOf(settings.voiceEnabled) }
    var vibrateEnabled by remember(settings.vibrateEnabled) { mutableStateOf(settings.vibrateEnabled) }
    var alarmSound by remember(settings.alarmSound) { mutableStateOf(settings.alarmSound) }
    var voiceGender by remember(settings.voiceGender) { mutableStateOf(settings.voiceGender) }
    var voiceRate by remember(settings.voiceRate) { mutableFloatStateOf(settings.voiceRate) }
    var desktopEnabled by remember(settings.desktopNotificationsEnabled) { mutableStateOf(settings.desktopNotificationsEnabled) }
    var useEthiopianClock by remember(settings.useEthiopianClock) { mutableStateOf(settings.useEthiopianClock) }

    var pinDraft by remember { mutableStateOf("") }
    var showPinEditor by remember { mutableStateOf(false) }
    var pinVisible by remember { mutableStateOf(false) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onRestoreBackup(uri) }

    fun saveAll() {
        onSave(
            settings.copy(
                displayName = displayName.trim(),
                defaultReminderMinutes = (defaultLead.toIntOrNull() ?: 0).coerceIn(0, 1440),
                quietHoursEnabled = quietEnabled,
                quietHoursStart = quietStart,
                quietHoursEnd = quietEnd,
                voiceEnabled = voiceEnabled,
                vibrateEnabled = vibrateEnabled,
                alarmSound = alarmSound,
                voiceGender = voiceGender,
                voiceRate = voiceRate,
                desktopNotificationsEnabled = desktopEnabled,
                useEthiopianClock = useEthiopianClock,
            )
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Section 1: Profile & Language
        item {
            SettingsCard(title = Translations.tr(lang, "sec_profile")) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(Translations.tr(lang, "field_display_name")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_display_name_input"),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = Translations.tr(lang, "field_language"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = lang == "en",
                        onClick = { onSetLanguage("en") },
                        label = { Text("English") },
                    )
                    FilterChip(
                        selected = lang == "am",
                        onClick = { onSetLanguage("am") },
                        label = { Text("አማርኛ") },
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onToggleTheme() }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(Translations.tr(lang, "field_theme") + ": " + Translations.tr(lang, if (settings.theme == "dark") "theme_dark" else "theme_light"))
                    }
                    Switch(checked = settings.theme == "dark", onCheckedChange = { onToggleTheme() })
                }
                Spacer(Modifier.height(4.dp))
                SwitchSettingRow(
                    label = Translations.tr(lang, "use_ethiopian_clock"),
                    checked = useEthiopianClock,
                    onChange = { useEthiopianClock = it },
                )
                val previewCal = remember(useEthiopianClock) {
                    EthiopianCalendarAndTime.nowCalendar(useEthiopianClock)
                }
                Text(
                    text = if (useEthiopianClock) {
                        "${EthiopianCalendarAndTime.formatEthiopianClock(previewCal, lang, false)} · ${EthiopianCalendarAndTime.toEthiopianDate(previewCal).format(lang)}"
                    } else {
                        Translations.tr(lang, "ethiopian_clock_desc")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DailyTaskColors.extended.accentText,
                )
            }
        }

        // Section 2: Alarm & Voice
        item {
            SettingsCard(title = Translations.tr(lang, "sec_alarms")) {
                OutlinedTextField(
                    value = defaultLead,
                    onValueChange = { defaultLead = it.filter { c -> c.isDigit() } },
                    label = { Text(Translations.tr(lang, "field_default_lead")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                SwitchSettingRow(Translations.tr(lang, "enable_quiet"), quietEnabled) { quietEnabled = it }
                if (quietEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val p = quietStart.split(":")
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> quietStart = String.format(Locale.US, "%02d:%02d", h, m) },
                                    p.getOrNull(0)?.toIntOrNull() ?: 22,
                                    p.getOrNull(1)?.toIntOrNull() ?: 0,
                                    true
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${Translations.tr(lang, "quiet_start")}: $quietStart")
                        }
                        OutlinedButton(
                            onClick = {
                                val p = quietEnd.split(":")
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> quietEnd = String.format(Locale.US, "%02d:%02d", h, m) },
                                    p.getOrNull(0)?.toIntOrNull() ?: 7,
                                    p.getOrNull(1)?.toIntOrNull() ?: 0,
                                    true
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${Translations.tr(lang, "quiet_end")}: $quietEnd")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                SwitchSettingRow(Translations.tr(lang, "enable_voice"), voiceEnabled) { voiceEnabled = it }
                SwitchSettingRow(Translations.tr(lang, "enable_vibration"), vibrateEnabled) { vibrateEnabled = it }
                SwitchSettingRow(Translations.tr(lang, "enable_desktop"), desktopEnabled) { desktopEnabled = it }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = Translations.tr(lang, "alarm_sound"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppConstants.ALARM_SOUNDS.forEach { sound ->
                        FilterChip(
                            selected = alarmSound == sound,
                            onClick = {
                                alarmSound = sound
                                onPreviewSound(sound)
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(Translations.soundLabel(lang, sound)) },
                            modifier = Modifier.testTag("settings_sound_$sound"),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = Translations.tr(lang, "voice_gender"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = voiceGender == "female",
                        onClick = { voiceGender = "female" },
                        label = { Text(Translations.tr(lang, "voice_female")) },
                    )
                    FilterChip(
                        selected = voiceGender == "male",
                        onClick = { voiceGender = "male" },
                        label = { Text(Translations.tr(lang, "voice_male")) },
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(Translations.tr(lang, "voice_speed"), style = MaterialTheme.typography.labelMedium)
                    Text(
                        String.format(Locale.US, "%.2fx", voiceRate),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = DailyTaskColors.extended.accentText,
                    )
                }
                Slider(
                    value = voiceRate,
                    onValueChange = { voiceRate = it },
                    valueRange = 0.6f..1.5f,
                    steps = 8,
                )

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = DailyTaskColors.extended.infoSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = voiceDiagnostics,
                        style = MaterialTheme.typography.labelSmall,
                        color = DailyTaskColors.extended.info,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onTestVoice, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(Translations.tr(lang, "test_voice"))
                    }
                    OutlinedButton(onClick = onTestAlarm, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(Translations.tr(lang, "test_alarm"))
                    }
                }
            }
        }

        // Section 3: App Lock (Flexible any-length password)
        item {
            SettingsCard(title = Translations.tr(lang, "sec_privacy")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(Translations.tr(lang, "enable_pin"), style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = settings.pinEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) {
                                showPinEditor = true
                                pinDraft = ""
                                pinVisible = false
                            } else {
                                showPinEditor = false
                                onDisablePin()
                            }
                        },
                        modifier = Modifier.testTag("settings_pin_switch"),
                    )
                }

                if (settings.pinEnabled && !showPinEditor) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                showPinEditor = true
                                pinDraft = ""
                                pinVisible = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_pin_change_button"),
                        ) {
                            Text(Translations.tr(lang, "pin_change"), maxLines = 1)
                        }
                        Button(
                            onClick = onLockNow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lock_now_button"),
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(Translations.tr(lang, "pin_lock_now"), maxLines = 1)
                        }
                    }
                }

                if (showPinEditor) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { pinDraft = it },
                        label = { Text(Translations.tr(lang, "field_pin")) },
                        supportingText = { Text(Translations.tr(lang, "pin_helper")) },
                        visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { pinVisible = !pinVisible }) {
                                Icon(
                                    imageVector = if (pinVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = Translations.tr(
                                        lang,
                                        if (pinVisible) "hide_password" else "show_password"
                                    ),
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_pin_input"),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                pinDraft = ""
                                showPinEditor = false
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(Translations.tr(lang, "cancel"))
                        }
                        Button(
                            onClick = {
                                if (onEnablePin(pinDraft)) {
                                    pinDraft = ""
                                    showPinEditor = false
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_pin_save_button"),
                        ) {
                            Text(Translations.tr(lang, "save"))
                        }
                    }
                }
            }
        }

        // Section 4: Offline Backup & Restore
        item {
            SettingsCard(title = Translations.tr(lang, "sec_backup")) {
                Text(
                    text = Translations.tr(lang, "backup_desc"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            backupLauncher.launch("dailytask_backup_${DateTimeHelpers.todayDateStr()}.json")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_backup_button"),
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(Translations.tr(lang, "export_backup"), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_restore_button"),
                    ) {
                        Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(Translations.tr(lang, "import_backup"), maxLines = 1)
                    }
                }
            }
        }

        // Primary Save Button
        item {
            Button(
                onClick = { saveAll() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("settings_save_button"),
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(Translations.tr(lang, "save_settings"))
            }
        }

        // Section 5: About
        item {
            SettingsCard(title = Translations.tr(lang, "sec_about")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = DailyTaskColors.extended.accentText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Translations.tr(lang, "about_offline"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenDevelopedBy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${Translations.tr(lang, "nav_developed_by")} — ${Translations.tr(lang, "developed_by_name")}")
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = DailyTaskColors.extended.accentText,
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SwitchSettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
