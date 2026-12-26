package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.AppConstants
import com.example.core.DateTimeHelpers
import com.example.core.Translations
import com.example.data.ActiveAlarmPayload
import com.example.data.AppDatabase
import com.example.data.AppSettings
import com.example.data.DailyTaskRepository
import com.example.data.TaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.util.Calendar

object AlarmScheduler {
    private const val ACTION_REMINDER = "com.example.ACTION_TASK_REMINDER"
    const val EXTRA_TASK_ID = "extra_task_id"

    fun scheduleForTask(context: Context, task: TaskEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = pendingIntentFor(context, task.id)
        if (task.status != "pending" || task.notifiedAt != null) {
            am.cancel(pi)
            return
        }
        val dueMillis = DateTimeHelpers.parseDueMillis(task.dueDate, task.dueTime) ?: return
        val triggerMillis = DateTimeHelpers.parseIsoMillis(task.snoozedUntil)
            ?: (dueMillis - task.reminderMinutes.coerceAtLeast(0) * 60_000L)
        if (triggerMillis <= System.currentTimeMillis() - AppConstants.STALE_ALERT_WINDOW_SECONDS * 1000L) {
            return
        }
        val safeTrigger = maxOf(triggerMillis, System.currentTimeMillis() + 1_000L)
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
        } catch (_: Exception) {
        }
    }

    fun cancelForTask(context: Context, taskId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        am.cancel(pendingIntentFor(context, taskId))
    }

    private fun pendingIntentFor(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context, taskId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class TaskScheduler(
    context: Context,
    private val repository: DailyTaskRepository,
    private val voiceService: VoiceAlertService,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _liveAlerts = MutableSharedFlow<ActiveAlarmPayload>(extraBufferCapacity = 8)
    val liveAlerts: SharedFlow<ActiveAlarmPayload> = _liveAlerts.asSharedFlow()

    @Volatile
    private var running = false

    fun start() {
        if (running) return
        running = true
        scope.launch {
            while (running) {
                try {
                    runTick()
                } catch (_: Exception) {
                }
                delay(AppConstants.SCHEDULER_INTERVAL_MS)
            }
        }
    }

    fun triggerCheckNow() {
        scope.launch {
            try { runTick() } catch (_: Exception) {}
        }
    }

    fun stop() { running = false }

    suspend fun runTick(nowMillis: Long = System.currentTimeMillis()): Int {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val settings = repository.getSettings()
        if (DateTimeHelpers.isWithinQuietHours(
                settings.quietHoursEnabled,
                settings.quietHoursStart,
                settings.quietHoursEnd,
                nowCal
            )
        ) {
            return 0
        }

        var firedCount = 0
        val pending = repository.getPendingTasksForScheduler()
        for (task in pending) {
            val dueMillis = DateTimeHelpers.parseDueMillis(task.dueDate, task.dueTime) ?: continue
            val triggerMillis = DateTimeHelpers.parseIsoMillis(task.snoozedUntil)
                ?: (dueMillis - task.reminderMinutes.coerceAtLeast(0) * 60_000L)
            val staleSeconds = (nowMillis - dueMillis) / 1000L

            if (nowMillis >= triggerMillis && staleSeconds <= AppConstants.STALE_ALERT_WINDOW_SECONDS) {
                repository.markTaskNotified(task, DateTimeHelpers.millisToIso(nowMillis))
                AlarmScheduler.cancelForTask(appContext, task.id)
                dispatchTaskAlerts(task, settings, manual = false)
                firedCount++
                val spawned = repository.spawnNextRecurrenceIfNeeded(task)
                if (spawned != null) AlarmScheduler.scheduleForTask(appContext, spawned)
            }
        }
        return firedCount
    }

    suspend fun dispatchTaskAlerts(
        task: TaskEntity,
        settings: AppSettings,
        manual: Boolean = false
    ) {
        val lang = settings.language
        val message = Translations.formatReminderText(task.title, lang)

        if (task.notifyDesktop && (settings.desktopNotificationsEnabled || manual)) {
            val res = AppNotificationService.notify(
                context = appContext,
                title = Translations.tr(lang, "brand_short"),
                message = message,
                lang = lang,
                notificationId = task.id.toInt(),
                taskId = task.id,
            )
            repository.addLog(
                task.id, task.title, "desktop",
                if (res.ok) "sent" else "failed", message,
                if (res.ok) null else res.message
            )
        }

        if (task.voiceEnabled && (settings.voiceEnabled || manual)) {
            voiceService.speakAsync(
                text = message,
                lang = lang,
                gender = settings.voiceGender,
                rate = settings.voiceRate,
                alarmSound = settings.alarmSound,
                vibrate = settings.vibrateEnabled,
                alarmFirst = !manual,
                onDone = { ok, detail ->
                    scope.launch {
                        repository.addLog(
                            task.id, task.title, "voice",
                            if (ok) "sent" else "failed", message, detail
                        )
                    }
                }
            )
        }

        _liveAlerts.tryEmit(
            ActiveAlarmPayload(
                taskId = task.id,
                title = task.title,
                dueTime = task.dueTime,
                message = message,
            )
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = DailyTaskRepository(AppDatabase.getInstance(appCtx))
                val task = repo.getTask(taskId) ?: return@launch
                if (task.status != "pending" || task.notifiedAt != null) return@launch
                val settings = repo.getSettings()
                if (DateTimeHelpers.isWithinQuietHours(
                        settings.quietHoursEnabled,
                        settings.quietHoursStart,
                        settings.quietHoursEnd
                    )
                ) return@launch
                val message = Translations.formatReminderText(task.title, settings.language)
                repo.markTaskNotified(task, DateTimeHelpers.nowIso())
                AppNotificationService.notify(
                    context = appCtx,
                    title = Translations.tr(settings.language, "brand_short"),
                    message = message,
                    lang = settings.language,
                    notificationId = task.id.toInt(),
                    taskId = task.id,
                )
                repo.addLog(task.id, task.title, "desktop", "sent", message, null)
                val spawned = repo.spawnNextRecurrenceIfNeeded(task)
                if (spawned != null) AlarmScheduler.scheduleForTask(appCtx, spawned)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(AppNotificationService.EXTRA_TASK_ID, -1L)
        val notifId = intent.getIntExtra(AppNotificationService.EXTRA_NOTIFICATION_ID, -1)
        if (taskId <= 0L) return
        if (notifId != -1) AppNotificationService.cancel(context, notifId)

        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = DailyTaskRepository(AppDatabase.getInstance(appCtx))
                when (intent.action) {
                    AppNotificationService.ACTION_COMPLETE_TASK -> {
                        val (updated, spawned) = repo.toggleCompleteTask(taskId)
                        if (updated != null) AlarmScheduler.scheduleForTask(appCtx, updated)
                        if (spawned != null) AlarmScheduler.scheduleForTask(appCtx, spawned)
                    }
                    AppNotificationService.ACTION_SNOOZE_TASK -> {
                        val snoozed = repo.snoozeTask(taskId, 10)
                        if (snoozed != null) AlarmScheduler.scheduleForTask(appCtx, snoozed)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) return

        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = DailyTaskRepository(AppDatabase.getInstance(appCtx))
                repo.getPendingTasksForScheduler().forEach { task ->
                    AlarmScheduler.scheduleForTask(appCtx, task)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
