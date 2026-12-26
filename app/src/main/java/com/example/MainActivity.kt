package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.Translations
import com.example.ui.DailyTaskViewModel
import com.example.ui.components.ActiveAlarmBanner
import com.example.ui.components.DevelopedByDialog
import com.example.ui.components.LanguageSwitcherPill
import com.example.ui.components.TaskEditorDialog
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NotepadScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.DailyTaskTheme

private enum class AppDestination(val routeKey: String, val labelKey: String, val icon: ImageVector) {
    Dashboard("dashboard", "nav_dashboard", Icons.Outlined.Home),
    Tasks("tasks", "nav_tasks", Icons.Outlined.CheckCircle),
    Calendar("calendar", "nav_calendar", Icons.Outlined.CalendarMonth),
    Notepad("notepad", "nav_notepad", Icons.Outlined.EditNote),
    Alerts("alerts", "nav_alerts", Icons.Outlined.Notifications),
    Settings("settings", "nav_settings", Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: DailyTaskViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val dark = state.settings.theme == "dark"

            DailyTaskTheme(darkTheme = dark, lang = state.settings.language) {
                if (!state.initialized) {
                    Box(modifier = Modifier.fillMaxSize())
                } else if (state.isLocked) {
                    PinLockScreen(
                        lang = state.settings.language,
                        errorMessage = state.pinError,
                        onSetLanguage = vm::setLanguage,
                        onSubmitPin = vm::unlockWithPin,
                        onClearError = vm::clearPinError,
                    )
                } else {
                    DailyTaskAppShell(vm = vm)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyTaskAppShell(vm: DailyTaskViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val lang = state.settings.language
    val context = LocalContext.current

    var currentRoute by rememberSaveable { mutableStateOf(AppDestination.Dashboard.routeKey) }
    val destination = AppDestination.entries.firstOrNull { it.routeKey == currentRoute } ?: AppDestination.Dashboard

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.snackbar.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.syncAlarmsOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Request POST_NOTIFICATIONS on Android 13+ once inside the app
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    BackHandler(enabled = destination != AppDestination.Dashboard) {
        currentRoute = AppDestination.Dashboard.routeKey
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 700.dp

        val showFab = destination in setOf(
            AppDestination.Dashboard,
            AppDestination.Tasks,
            AppDestination.Calendar,
        )

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (destination == AppDestination.Dashboard) Translations.tr(lang, "brand_short")
                            else Translations.tr(lang, destination.labelKey),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        LanguageSwitcherPill(
                            lang = lang,
                            onSelect = vm::setLanguage,
                            modifier = Modifier.padding(end = 2.dp),
                        )
                        if (state.settings.pinEnabled && state.settings.pinHash.isNotBlank()) {
                            IconButton(
                                onClick = vm::lockAppNow,
                                modifier = Modifier.testTag("topbar_lock_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = Translations.tr(lang, "pin_lock_now"),
                                )
                            }
                        }
                        IconButton(
                            onClick = vm::toggleTheme,
                            modifier = Modifier.testTag("topbar_theme_toggle"),
                        ) {
                            Icon(
                                imageVector = if (state.settings.theme == "dark") Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = Translations.tr(lang, "field_theme"),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar {
                        AppDestination.entries.forEach { dest ->
                            val shortKey = when (dest) {
                                AppDestination.Calendar -> "nav_calendar_short"
                                AppDestination.Settings -> "nav_settings_short"
                                else -> dest.labelKey
                            }
                            NavigationBarItem(
                                selected = destination == dest,
                                onClick = { currentRoute = dest.routeKey },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = Translations.tr(lang, dest.labelKey),
                                        modifier = Modifier.size(21.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = Translations.tr(lang, shortKey),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.routeKey}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (showFab) {
                    FloatingActionButton(
                        onClick = { vm.openNewTaskDialog(if (destination == AppDestination.Calendar) state.calSelectedDate else null) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_new_task"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = Translations.tr(lang, "new_task"))
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpanded) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(Modifier.weight(0.1f))
                        AppDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = destination == dest,
                                onClick = { currentRoute = dest.routeKey },
                                icon = {
                                    Icon(dest.icon, contentDescription = Translations.tr(lang, dest.labelKey))
                                },
                                label = { Text(Translations.tr(lang, dest.labelKey)) },
                                modifier = Modifier.testTag("rail_${dest.routeKey}"),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(visible = state.isSpeaking) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 820.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("active_speaking_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = Translations.tr(lang, "speaking_now"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                TextButton(onClick = vm::stopSpeaking) {
                                    Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(Translations.tr(lang, "stop"))
                                }
                            }
                        }
                    }

                    ActiveAlarmBanner(
                        alarm = state.activeAlarm,
                        lang = lang,
                        onReplayVoice = vm::replayActiveAlarm,
                        onSnooze = { mins ->
                            state.activeAlarm?.let { vm.snoozeTask(it.taskId, mins) }
                        },
                        onComplete = {
                            state.activeAlarm?.let { vm.toggleCompleteTask(it.taskId) }
                        },
                        onDismiss = vm::dismissActiveAlarm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 820.dp),
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = if (isExpanded) 860.dp else 640.dp),
                    ) {
                        Crossfade(targetState = destination, label = "screen_fade") { target ->
                            when (target) {
                                AppDestination.Dashboard -> DashboardScreen(
                                    lang = lang,
                                    settings = state.settings,
                                    tasks = state.tasks,
                                    isSpeaking = state.isSpeaking,
                                    onOpenNewTask = { vm.openNewTaskDialog() },
                                    onQuickAdd = vm::quickAddTask,
                                    onToggleComplete = vm::toggleCompleteTask,
                                    onSpeakTask = vm::speakTask,
                                    onEditTask = vm::openEditTaskDialog,
                                    onNavigateTasks = { currentRoute = AppDestination.Tasks.routeKey },
                                )
                                AppDestination.Tasks -> TasksScreen(
                                    lang = lang,
                                    tasks = state.tasks,
                                    filter = state.taskFilter,
                                    searchQuery = state.taskSearch,
                                    isSpeaking = state.isSpeaking,
                                    onFilterChange = vm::setTaskFilter,
                                    onSearchChange = vm::setTaskSearch,
                                    onToggleComplete = vm::toggleCompleteTask,
                                    onSnooze = vm::snoozeTask,
                                    onSpeakTask = vm::speakTask,
                                    onEditTask = vm::openEditTaskDialog,
                                    onDeleteTask = vm::deleteTask,
                                    onRescheduleNow = { id -> vm.rescheduleTaskNow(id, 15) },
                                    useEthiopianClock = state.settings.useEthiopianClock,
                                )
                                AppDestination.Calendar -> CalendarScreen(
                                    lang = lang,
                                    year = state.calYear,
                                    monthZeroBased = state.calMonthZeroBased,
                                    selectedDate = state.calSelectedDate,
                                    tasks = state.tasks,
                                    onShiftMonth = vm::shiftCalendarMonth,
                                    onJumpToday = vm::jumpCalendarToday,
                                    onSelectDate = vm::selectCalendarDate,
                                    onAddTaskOnDate = { d -> vm.openNewTaskDialog(d) },
                                    onToggleComplete = vm::toggleCompleteTask,
                                    onSpeakTask = vm::speakTask,
                                    onEditTask = vm::openEditTaskDialog,
                                    useEthiopianClock = state.settings.useEthiopianClock,
                                )
                                AppDestination.Notepad -> NotepadScreen(
                                    lang = lang,
                                    notes = state.notes,
                                    tasks = state.tasks,
                                    selectedNoteId = state.selectedNoteId,
                                    isSpeaking = state.isSpeaking,
                                    onSelectNote = vm::selectNote,
                                    onCreateNote = vm::createNote,
                                    onSaveNote = vm::saveNote,
                                    onDeleteNote = vm::deleteNote,
                                    onReadAloud = vm::readNoteAloud,
                                    onExportNote = vm::exportNoteToUri,
                                )
                                AppDestination.Alerts -> AlertsScreen(
                                    lang = lang,
                                    logs = state.logs,
                                    onTestVoice = vm::testVoiceAlert,
                                    onTestAlarm = vm::testAlarmChime,
                                    onTestNotification = vm::testSystemNotification,
                                    onCheckNow = vm::checkRemindersNow,
                                    onClearLogs = vm::clearLogs,
                                )
                                AppDestination.Settings -> SettingsScreen(
                                    lang = lang,
                                    settings = state.settings,
                                    voiceDiagnostics = state.voiceDiagnostics,
                                    onSave = vm::saveSettings,
                                    onSetLanguage = vm::setLanguage,
                                    onToggleTheme = vm::toggleTheme,
                                    onPreviewSound = vm::playAlarmSoundPreview,
                                    onTestVoice = vm::testVoiceAlert,
                                    onTestAlarm = vm::testAlarmChime,
                                    onEnablePin = vm::enablePin,
                                    onDisablePin = vm::disablePin,
                                    onLockNow = vm::lockAppNow,
                                    onExportBackup = vm::exportBackupToUri,
                                    onRestoreBackup = vm::restoreBackupFromUri,
                                    onOpenDevelopedBy = { vm.showDevelopedBy(true) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.taskDialogVisible) {
        TaskEditorDialog(
            lang = lang,
            existing = state.editingTask,
            presetDate = state.presetTaskDate,
            settings = state.settings,
            onPreviewVoice = vm::previewVoice,
            onSave = { input -> vm.saveTask(input, state.editingTask) },
            onDismiss = vm::closeTaskDialog,
        )
    }

    if (state.developedByVisible) {
        DevelopedByDialog(
            lang = lang,
            onDismiss = { vm.showDevelopedBy(false) },
        )
    }
}
