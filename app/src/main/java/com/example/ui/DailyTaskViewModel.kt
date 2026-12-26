package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DailyTaskApplication
import com.example.core.PinHasher
import com.example.core.Translations
import com.example.data.ActiveAlarmPayload
import com.example.data.AppSettings
import com.example.data.NoteEntity
import com.example.data.NotificationLogEntity
import com.example.data.TaskEntity
import com.example.data.TaskInput
import com.example.service.AlarmScheduler
import com.example.service.AppNotificationService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class MainUiState(
    val initialized: Boolean = false,
    val isLocked: Boolean = false,
    val pinError: String? = null,
    val settings: AppSettings = AppSettings(),
    val tasks: List<TaskEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val logs: List<NotificationLogEntity> = emptyList(),
    val activeAlarm: ActiveAlarmPayload? = null,
    val isSpeaking: Boolean = false,
    val taskFilter: String = "all",
    val taskSearch: String = "",
    val calYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val calMonthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val calSelectedDate: String = com.example.core.DateTimeHelpers.todayDateStr(),
    val selectedNoteId: Long? = null,
    val taskDialogVisible: Boolean = false,
    val editingTask: TaskEntity? = null,
    val presetTaskDate: String? = null,
    val developedByVisible: Boolean = false,
    val voiceDiagnostics: String = "",
)

class DailyTaskViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DailyTaskApplication
    private val repo = app.container.repository
    private val voice = app.container.voiceService
    private val scheduler = app.container.scheduler

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private var lockChecked = false
    private var dataJobs: List<Job> = emptyList()

    init {
        viewModelScope.launch {
            voice.isSpeaking.collect { speaking ->
                _uiState.update { it.copy(isSpeaking = speaking) }
            }
        }
        viewModelScope.launch {
            scheduler.liveAlerts.collect { payload ->
                _uiState.update { it.copy(activeAlarm = payload) }
            }
        }
        startDataObservation()
    }

    private fun startDataObservation() {
        dataJobs.forEach { it.cancel() }
        dataJobs = listOf(
            viewModelScope.launch {
                repo.observeSettings().collect { s ->
                    val shouldLock = if (!lockChecked) {
                        lockChecked = true
                        s.pinEnabled && s.pinHash.isNotBlank()
                    } else {
                        _uiState.value.isLocked && s.pinEnabled && s.pinHash.isNotBlank()
                    }
                    _uiState.update {
                        it.copy(
                            initialized = true,
                            isLocked = shouldLock,
                            settings = s,
                            voiceDiagnostics = voice.diagnose(s.language),
                        )
                    }
                }
            },
            viewModelScope.launch {
                repo.observeTasks().collect { list ->
                    _uiState.update { it.copy(tasks = list) }
                }
            },
            viewModelScope.launch {
                repo.observeNotes().collect { list ->
                    _uiState.update { current ->
                        val nextSel = when {
                            current.selectedNoteId != null && list.any { it.id == current.selectedNoteId } -> current.selectedNoteId
                            list.isNotEmpty() -> list.first().id
                            else -> null
                        }
                        current.copy(notes = list, selectedNoteId = nextSel)
                    }
                }
            },
            viewModelScope.launch {
                repo.observeLogs().collect { list ->
                    _uiState.update { it.copy(logs = list) }
                }
            },
        )
    }

    private fun emitMessage(msg: String) {
        _snackbar.tryEmit(msg)
    }

    // ---------- PIN LOCK ----------

    fun unlockWithPin(pin: String) {
        val state = _uiState.value
        val ok = PinHasher.verifyPin(pin, state.settings.pinHash)
        if (ok) {
            _uiState.update { it.copy(isLocked = false, pinError = null) }
        } else {
            _uiState.update { it.copy(pinError = Translations.tr(state.settings.language, "pin_wrong")) }
        }
    }

    fun clearPinError() {
        _uiState.update { it.copy(pinError = null) }
    }

    fun enablePin(password: String): Boolean {
        val lang = _uiState.value.settings.language
        if (password.isBlank()) {
            emitMessage(Translations.tr(lang, "pin_err"))
            return false
        }
        viewModelScope.launch {
            val hash = withContext(Dispatchers.Default) { PinHasher.hashPin(password) }
            val next = _uiState.value.settings.copy(pinEnabled = true, pinHash = hash)
            repo.saveSettings(next)
            emitMessage(Translations.tr(lang, "pin_saved"))
        }
        return true
    }

    fun lockAppNow() {
        val s = _uiState.value.settings
        if (s.pinEnabled && s.pinHash.isNotBlank()) {
            _uiState.update { it.copy(isLocked = true, pinError = null) }
        }
    }

    fun disablePin() {
        val lang = _uiState.value.settings.language
        viewModelScope.launch {
            val next = _uiState.value.settings.copy(pinEnabled = false, pinHash = "")
            repo.saveSettings(next)
            emitMessage(Translations.tr(lang, "pin_disabled"))
        }
    }

    // ---------- LANGUAGE & THEME ----------

    fun setLanguage(lang: String) {
        val clean = if (lang == "en") "en" else "am"
        val current = _uiState.value.settings
        if (current.language == clean) return
        val next = current.copy(language = clean)
        _uiState.update { it.copy(settings = next, voiceDiagnostics = voice.diagnose(clean)) }
        viewModelScope.launch { repo.updateSetting("language", clean) }
    }

    fun toggleTheme() {
        val current = _uiState.value.settings
        val nextTheme = if (current.theme == "dark") "light" else "dark"
        val next = current.copy(theme = nextTheme)
        _uiState.update { it.copy(settings = next) }
        viewModelScope.launch { repo.updateSetting("theme", nextTheme) }
    }

    // ---------- TASK DIALOG & CRUD ----------

    fun openNewTaskDialog(presetDate: String? = null) {
        _uiState.update {
            it.copy(taskDialogVisible = true, editingTask = null, presetTaskDate = presetDate)
        }
    }

    fun openEditTaskDialog(task: TaskEntity) {
        _uiState.update {
            it.copy(taskDialogVisible = true, editingTask = task, presetTaskDate = null)
        }
    }

    fun closeTaskDialog() {
        _uiState.update { it.copy(taskDialogVisible = false, editingTask = null, presetTaskDate = null) }
    }

    fun setTaskFilter(filter: String) {
        _uiState.update { it.copy(taskFilter = filter) }
    }

    fun setTaskSearch(query: String) {
        _uiState.update { it.copy(taskSearch = query) }
    }

    fun saveTask(input: TaskInput, existing: TaskEntity?) {
        val lang = _uiState.value.settings.language
        viewModelScope.launch {
            val saved = if (existing == null) {
                repo.createTask(input)
            } else {
                repo.updateTask(existing, input)
            }
            AlarmScheduler.scheduleForTask(app, saved)
            closeTaskDialog()
            emitMessage(Translations.tr(lang, "save") + ": ${saved.title}")
        }
    }

    fun quickAddTask(
        title: String,
        dueDate: String,
        dueTime: String,
        recurrence: String,
        voiceEnabled: Boolean,
    ) {
        val s = _uiState.value.settings
        val lang = s.language
        if (title.trim().isEmpty()) {
            emitMessage(Translations.tr(lang, "err_title_req"))
            return
        }
        viewModelScope.launch {
            val created = repo.createTask(
                TaskInput(
                    title = title.trim(),
                    category = "Work",
                    priority = "medium",
                    dueDate = dueDate,
                    dueTime = dueTime,
                    reminderMinutes = s.defaultReminderMinutes,
                    recurrence = recurrence,
                    voiceEnabled = voiceEnabled,
                    notifyDesktop = true,
                )
            )
            AlarmScheduler.scheduleForTask(app, created)
            emitMessage("${Translations.tr(lang, "new_task")}: ${created.title}")
        }
    }

    fun toggleCompleteTask(taskId: Long) {
        val lang = _uiState.value.settings.language
        viewModelScope.launch {
            val (updated, spawned) = repo.toggleCompleteTask(taskId)
            if (updated != null) AlarmScheduler.scheduleForTask(app, updated)
            if (spawned != null) {
                AlarmScheduler.scheduleForTask(app, spawned)
                emitMessage("${Translations.tr(lang, "task_completed_spawned")} ${spawned.dueDate} ${spawned.dueTime}")
            }
            if (_uiState.value.activeAlarm?.taskId == taskId) {
                voice.stop()
                _uiState.update { it.copy(activeAlarm = null) }
            }
        }
    }

    fun snoozeTask(taskId: Long, minutes: Int) {
        val lang = _uiState.value.settings.language
        viewModelScope.launch {
            val updated = repo.snoozeTask(taskId, minutes)
            if (updated != null) {
                AlarmScheduler.scheduleForTask(app, updated)
                emitMessage("${Translations.tr(lang, "task_snoozed_prefix")} $minutes ${Translations.tr(lang, "minutes_short")}")
            }
            if (_uiState.value.activeAlarm?.taskId == taskId) {
                voice.stop()
                _uiState.update { it.copy(activeAlarm = null) }
            }
        }
    }

    fun rescheduleTaskNow(taskId: Long, minutes: Int = 15) {
        val lang = _uiState.value.settings.language
        viewModelScope.launch {
            val updated = repo.snoozeTask(taskId, minutes)
            if (updated != null) {
                AlarmScheduler.scheduleForTask(app, updated)
                emitMessage(Translations.tr(lang, "rescheduled_msg"))
            }
        }
    }

    fun stopSpeaking() {
        voice.stop()
    }

    fun syncAlarmsOnResume() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repo.getPendingTasksForScheduler().forEach { task ->
                    AlarmScheduler.scheduleForTask(app, task)
                }
                scheduler.triggerCheckNow()
            } catch (_: Exception) {
            }
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            AlarmScheduler.cancelForTask(app, taskId)
            repo.deleteTask(taskId)
            if (_uiState.value.activeAlarm?.taskId == taskId) {
                voice.stop()
                _uiState.update { it.copy(activeAlarm = null) }
            }
        }
    }

    // ---------- VOICE & SOUND ----------

    fun speakTask(task: TaskEntity) {
        val s = _uiState.value.settings
        if (_uiState.value.isSpeaking) {
            voice.stop()
            return
        }
        val msg = Translations.formatReminderText(task.title, s.language)
        voice.speakAsync(
            text = msg,
            lang = s.language,
            gender = s.voiceGender,
            rate = s.voiceRate,
            alarmSound = s.alarmSound,
            vibrate = s.vibrateEnabled,
            alarmFirst = false,
            onDone = { ok, detail ->
                viewModelScope.launch {
                    repo.addLog(task.id, task.title, "voice", if (ok) "sent" else "failed", msg, detail)
                }
                emitMessage(detail)
            }
        )
    }

    fun previewVoice(title: String) {
        val s = _uiState.value.settings
        val sample = Translations.formatReminderText(
            title.ifBlank { if (s.language == "am") "ዛሬ ኳስ እጫወታለሁ" else "Play football" },
            s.language
        )
        voice.speakAsync(
            text = sample,
            lang = s.language,
            gender = s.voiceGender,
            rate = s.voiceRate,
            alarmSound = s.alarmSound,
            vibrate = s.vibrateEnabled,
            alarmFirst = false,
            onDone = { _, detail -> emitMessage(detail) }
        )
    }

    fun playAlarmSoundPreview(sound: String) {
        val s = _uiState.value.settings
        voice.playAlarmSoundAsync(
            sound = sound,
            vibrate = s.vibrateEnabled,
            lang = s.language,
            onDone = { _, detail -> emitMessage(detail) }
        )
    }

    fun testAlarmChime() {
        val s = _uiState.value.settings
        voice.playAlarmSoundAsync(
            sound = s.alarmSound,
            vibrate = s.vibrateEnabled,
            lang = s.language,
            onDone = { ok, detail ->
                viewModelScope.launch {
                    repo.addLog(
                        null,
                        Translations.tr(s.language, "test_alarm"),
                        "voice",
                        if (ok) "sent" else "failed",
                        Translations.soundLabel(s.language, s.alarmSound),
                        detail
                    )
                }
                emitMessage(detail)
            }
        )
    }

    fun replayActiveAlarm() {
        val alarm = _uiState.value.activeAlarm ?: return
        val s = _uiState.value.settings
        voice.speakAsync(
            text = alarm.message,
            lang = s.language,
            gender = s.voiceGender,
            rate = s.voiceRate,
            alarmSound = s.alarmSound,
            vibrate = s.vibrateEnabled,
            alarmFirst = true,
        )
    }

    fun dismissActiveAlarm() {
        voice.stop()
        _uiState.update { it.copy(activeAlarm = null) }
    }

    // ---------- CALENDAR ----------

    fun shiftCalendarMonth(delta: Int) {
        val st = _uiState.value
        var m = st.calMonthZeroBased + delta
        var y = st.calYear
        while (m < 0) { m += 12; y-- }
        while (m > 11) { m -= 12; y++ }
        _uiState.update { it.copy(calYear = y, calMonthZeroBased = m) }
    }

    fun jumpCalendarToday() {
        val cal = Calendar.getInstance()
        _uiState.update {
            it.copy(
                calYear = cal.get(Calendar.YEAR),
                calMonthZeroBased = cal.get(Calendar.MONTH),
                calSelectedDate = com.example.core.DateTimeHelpers.todayDateStr(cal),
            )
        }
    }

    fun selectCalendarDate(dateStr: String) {
        _uiState.update { it.copy(calSelectedDate = dateStr) }
    }

    // ---------- NOTEPAD ----------

    fun selectNote(noteId: Long) {
        _uiState.update { it.copy(selectedNoteId = noteId) }
    }

    fun createNote() {
        val lang = _uiState.value.settings.language
        viewModelScope.launch {
            val created = repo.createNote(title = Translations.tr(lang, "note_untitled"))
            _uiState.update { it.copy(selectedNoteId = created.id) }
        }
    }

    fun saveNote(note: NoteEntity, title: String, content: String, taskId: Long?, pinned: Boolean) {
        val lang = _uiState.value.settings.language
        viewModelScope.launch {
            repo.updateNote(note, title, content, taskId, pinned)
            emitMessage(Translations.tr(lang, "note_saved"))
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch { repo.deleteNote(noteId) }
    }

    fun readNoteAloud(title: String, content: String) {
        val s = _uiState.value.settings
        if (_uiState.value.isSpeaking) {
            voice.stop()
            return
        }
        val text = listOf(title.trim(), content.trim()).filter { it.isNotEmpty() }.joinToString(". ")
        if (text.isEmpty()) {
            emitMessage(Translations.tr(s.language, "note_nothing_read"))
            return
        }
        voice.speakAsync(
            text = text,
            lang = s.language,
            gender = s.voiceGender,
            rate = s.voiceRate,
            alarmSound = s.alarmSound,
            vibrate = false,
            alarmFirst = false,
            onDone = { _, detail -> emitMessage(detail) }
        )
    }

    fun exportNoteToUri(uri: Uri, title: String, content: String, metaLine: String) {
        val lang = _uiState.value.settings.language
        viewModelScope.launch(Dispatchers.IO) {
            try {
                app.contentResolver.openOutputStream(uri)?.use { os ->
                    val payload = "$title\n$metaLine\n${"=".repeat(40)}\n\n$content\n"
                    os.write(payload.toByteArray(Charsets.UTF_8))
                }
                emitMessage(Translations.tr(lang, "note_exported"))
            } catch (e: Exception) {
                emitMessage("${Translations.tr(lang, "note_export_fail")}: ${e.message}")
            }
        }
    }

    // ---------- ALERTS ----------

    fun testVoiceAlert() {
        val s = _uiState.value.settings
        val sample = Translations.formatReminderText(
            if (s.language == "am") "ዛሬ ኳስ እጫወታለሁ" else "Play football today",
            s.language
        )
        voice.speakAsync(
            text = sample,
            lang = s.language,
            gender = s.voiceGender,
            rate = s.voiceRate,
            alarmSound = s.alarmSound,
            vibrate = s.vibrateEnabled,
            alarmFirst = true,
            onDone = { ok, detail ->
                viewModelScope.launch {
                    repo.addLog(
                        null,
                        Translations.tr(s.language, "test_voice"),
                        "voice",
                        if (ok) "sent" else "failed",
                        sample,
                        detail
                    )
                }
                emitMessage(detail)
            }
        )
    }

    fun testSystemNotification() {
        val s = _uiState.value.settings
        val msg = Translations.formatReminderText(
            if (s.language == "am") "ዛሬ ኳስ እጫወታለሁ" else "Daily offline reminder check",
            s.language
        )
        val res = AppNotificationService.notify(
            context = app,
            title = Translations.tr(s.language, "brand_short"),
            message = msg,
            lang = s.language,
        )
        viewModelScope.launch {
            repo.addLog(
                null,
                Translations.tr(s.language, "test_desktop"),
                "desktop",
                if (res.ok) "sent" else "failed",
                msg,
                if (res.ok) null else res.message
            )
        }
        emitMessage(res.message)
    }

    fun checkRemindersNow() {
        scheduler.triggerCheckNow()
        emitMessage(if (_uiState.value.settings.language == "am") "ማሳሰቢያዎች ተረጋግጠዋል።" else "Checked due reminders.")
    }

    fun clearLogs() {
        viewModelScope.launch { repo.clearLogs() }
    }

    // ---------- SETTINGS & BACKUP ----------

    fun saveSettings(next: AppSettings) {
        viewModelScope.launch {
            val current = _uiState.value.settings
            val merged = next.copy(
                pinEnabled = current.pinEnabled,
                pinHash = current.pinHash,
            )
            repo.saveSettings(merged)
            _uiState.update {
                it.copy(settings = merged, voiceDiagnostics = voice.diagnose(merged.language))
            }
            emitMessage(Translations.tr(merged.language, "settings_saved"))
        }
    }

    fun exportBackupToUri(uri: Uri) {
        val lang = _uiState.value.settings.language
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = repo.exportBackupJson()
                app.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(json.toByteArray(Charsets.UTF_8))
                }
                emitMessage(Translations.tr(lang, "backup_ok"))
            } catch (e: Exception) {
                emitMessage("${Translations.tr(lang, "backup_fail")}: ${e.message}")
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        val lang = _uiState.value.settings.language
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = app.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""
                if (json.isBlank()) {
                    emitMessage(Translations.tr(lang, "restore_fail"))
                    return@launch
                }
                val restoredTasks = repo.restoreBackupJson(json)
                restoredTasks.forEach { task ->
                    if (task.status == "pending") AlarmScheduler.scheduleForTask(app, task)
                }
                emitMessage(Translations.tr(lang, "restore_ok"))
            } catch (_: Exception) {
                emitMessage(Translations.tr(lang, "restore_fail"))
            }
        }
    }

    // ---------- MISC ----------

    fun showDevelopedBy(show: Boolean) {
        _uiState.update { it.copy(developedByVisible = show) }
    }
}
