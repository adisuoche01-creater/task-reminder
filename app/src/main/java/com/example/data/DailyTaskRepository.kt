package com.example.data

import com.example.core.DateTimeHelpers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class DailyTaskRepository(private val db: AppDatabase) {
    private val settingDao = db.appSettingDao()
    private val taskDao = db.taskDao()
    private val noteDao = db.noteDao()
    private val logDao = db.notificationLogDao()

    // ---------- SETTINGS ----------

    fun observeSettings(): Flow<AppSettings> =
        settingDao.observeAll().map { rows -> rows.toAppSettings() }

    suspend fun getSettings(): AppSettings = withContext(Dispatchers.IO) {
        settingDao.getAll().toAppSettings()
    }

    suspend fun saveSettings(next: AppSettings) = withContext(Dispatchers.IO) {
        val entries = listOf(
            AppSettingEntity("display_name", next.displayName.trim()),
            AppSettingEntity("language", if (next.language == "en") "en" else "am"),
            AppSettingEntity("theme", if (next.theme == "dark") "dark" else "light"),
            AppSettingEntity("default_reminder_minutes", next.defaultReminderMinutes.coerceIn(0, 1440).toString()),
            AppSettingEntity("quiet_hours_enabled", next.quietHoursEnabled.toString()),
            AppSettingEntity("quiet_hours_start", next.quietHoursStart.trim()),
            AppSettingEntity("quiet_hours_end", next.quietHoursEnd.trim()),
            AppSettingEntity("voice_enabled", next.voiceEnabled.toString()),
            AppSettingEntity("voice_gender", if (next.voiceGender == "male") "male" else "female"),
            AppSettingEntity("voice_rate", next.voiceRate.coerceIn(0.6f, 1.5f).toString()),
            AppSettingEntity("alarm_sound", next.alarmSound.ifBlank { "chime" }),
            AppSettingEntity("vibrate_enabled", next.vibrateEnabled.toString()),
            AppSettingEntity("desktop_notifications_enabled", next.desktopNotificationsEnabled.toString()),
            AppSettingEntity("use_ethiopian_clock", next.useEthiopianClock.toString()),
            AppSettingEntity("pin_enabled", next.pinEnabled.toString()),
            AppSettingEntity("pin_hash", next.pinHash),
        )
        settingDao.upsertAll(entries)
    }

    suspend fun updateSetting(key: String, value: String) = withContext(Dispatchers.IO) {
        settingDao.upsertAll(listOf(AppSettingEntity(key, value)))
    }

    // ---------- TASKS ----------

    fun observeTasks(): Flow<List<TaskEntity>> = taskDao.observeAll()

    suspend fun getPendingTasksForScheduler(): List<TaskEntity> = withContext(Dispatchers.IO) {
        taskDao.getPendingForScheduler()
    }

    suspend fun getTask(taskId: Long): TaskEntity? = withContext(Dispatchers.IO) {
        taskDao.getById(taskId)
    }

    suspend fun createTask(input: TaskInput): TaskEntity = withContext(Dispatchers.IO) {
        val nowIso = DateTimeHelpers.nowIso()
        val id = taskDao.insert(
            TaskEntity(
                title = input.title.trim(),
                description = input.description.trim(),
                category = input.category.ifBlank { "Work" },
                priority = input.priority.ifBlank { "medium" },
                status = "pending",
                dueDate = input.dueDate.trim(),
                dueTime = input.dueTime.trim(),
                reminderMinutes = input.reminderMinutes.coerceIn(0, 1440),
                recurrence = input.recurrence.ifBlank { "daily" },
                voiceEnabled = input.voiceEnabled,
                notifyDesktop = input.notifyDesktop,
                createdAt = nowIso,
                updatedAt = nowIso,
            )
        )
        taskDao.getById(id)!!
    }

    suspend fun updateTask(existing: TaskEntity, input: TaskInput): TaskEntity = withContext(Dispatchers.IO) {
        val nowIso = DateTimeHelpers.nowIso()
        val scheduleChanged = existing.dueDate != input.dueDate.trim() ||
            existing.dueTime != input.dueTime.trim() ||
            existing.reminderMinutes != input.reminderMinutes.coerceIn(0, 1440)
        val updated = existing.copy(
            title = input.title.trim(),
            description = input.description.trim(),
            category = input.category.ifBlank { "Work" },
            priority = input.priority.ifBlank { "medium" },
            dueDate = input.dueDate.trim(),
            dueTime = input.dueTime.trim(),
            reminderMinutes = input.reminderMinutes.coerceIn(0, 1440),
            recurrence = input.recurrence.ifBlank { "daily" },
            voiceEnabled = input.voiceEnabled,
            notifyDesktop = input.notifyDesktop,
            notifiedAt = if (scheduleChanged) null else existing.notifiedAt,
            snoozedUntil = if (scheduleChanged) null else existing.snoozedUntil,
            updatedAt = nowIso,
        )
        taskDao.update(updated)
        updated
    }

    suspend fun markTaskNotified(task: TaskEntity, notifiedAtIso: String) = withContext(Dispatchers.IO) {
        taskDao.update(
            task.copy(
                notifiedAt = notifiedAtIso,
                snoozedUntil = null,
                updatedAt = DateTimeHelpers.nowIso()
            )
        )
    }

    suspend fun spawnNextRecurrenceIfNeeded(task: TaskEntity): TaskEntity? = withContext(Dispatchers.IO) {
        if (task.recurrence == "none") return@withContext null
        val nxtDate = DateTimeHelpers.nextRecurrenceDate(task.dueDate, task.recurrence) ?: return@withContext null
        val exists = taskDao.countOccurrence(task.title, nxtDate, task.dueTime, task.id) > 0
        if (exists) return@withContext null
        createTask(
            TaskInput(
                title = task.title,
                description = task.description,
                category = task.category,
                priority = task.priority,
                dueDate = nxtDate,
                dueTime = task.dueTime,
                reminderMinutes = task.reminderMinutes,
                recurrence = task.recurrence,
                voiceEnabled = task.voiceEnabled,
                notifyDesktop = task.notifyDesktop,
            )
        )
    }

    suspend fun toggleCompleteTask(taskId: Long): Pair<TaskEntity?, TaskEntity?> =
        withContext(Dispatchers.IO) {
            val task = taskDao.getById(taskId) ?: return@withContext null to null
            val nextStatus = if (task.status == "completed") "pending" else "completed"
            val nowIso = DateTimeHelpers.nowIso()
            val updated = task.copy(
                status = nextStatus,
                completedAt = if (nextStatus == "completed") nowIso else null,
                updatedAt = nowIso,
            )
            taskDao.update(updated)
            val spawned = if (nextStatus == "completed") spawnNextRecurrenceIfNeeded(updated) else null
            updated to spawned
        }

    suspend fun snoozeTask(taskId: Long, minutes: Int): TaskEntity? =
        withContext(Dispatchers.IO) {
            val task = taskDao.getById(taskId) ?: return@withContext null
            val untilIso = DateTimeHelpers.millisToIso(System.currentTimeMillis() + minutes * 60_000L)
            val updated = task.copy(
                status = "pending",
                notifiedAt = null,
                snoozedUntil = untilIso,
                updatedAt = DateTimeHelpers.nowIso(),
            )
            taskDao.update(updated)
            updated
        }

    suspend fun deleteTask(taskId: Long): Boolean = withContext(Dispatchers.IO) {
        taskDao.delete(taskId) > 0
    }

    // ---------- NOTES ----------

    fun observeNotes(): Flow<List<NoteEntity>> = noteDao.observeAll()

    suspend fun createNote(
        title: String,
        content: String = "",
        taskId: Long? = null,
        pinned: Boolean = false
    ): NoteEntity = withContext(Dispatchers.IO) {
        val nowIso = DateTimeHelpers.nowIso()
        val id = noteDao.insert(
            NoteEntity(
                title = title.trim().ifEmpty { "Untitled Note" },
                content = content,
                taskId = taskId,
                pinned = pinned,
                createdAt = nowIso,
                updatedAt = nowIso,
            )
        )
        noteDao.getById(id)!!
    }

    suspend fun updateNote(
        note: NoteEntity,
        title: String,
        content: String,
        taskId: Long?,
        pinned: Boolean = note.pinned
    ): NoteEntity = withContext(Dispatchers.IO) {
        val updated = note.copy(
            title = title.trim().ifEmpty { "Untitled Note" },
            content = content,
            taskId = taskId,
            pinned = pinned,
            updatedAt = DateTimeHelpers.nowIso(),
        )
        noteDao.update(updated)
        updated
    }

    suspend fun deleteNote(noteId: Long): Boolean = withContext(Dispatchers.IO) {
        noteDao.delete(noteId) > 0
    }

    // ---------- NOTIFICATION LOGS ----------

    fun observeLogs(): Flow<List<NotificationLogEntity>> = logDao.observeAll(150)

    suspend fun addLog(
        taskId: Long?,
        taskTitle: String,
        channel: String,
        status: String,
        message: String,
        errorDetail: String? = null
    ) = withContext(Dispatchers.IO) {
        logDao.insert(
            NotificationLogEntity(
                taskId = taskId,
                taskTitle = taskTitle,
                channel = channel,
                status = status,
                message = message,
                errorDetail = errorDetail,
                createdAt = DateTimeHelpers.nowIso(),
            )
        )
    }

    suspend fun clearLogs() = withContext(Dispatchers.IO) {
        logDao.clearAll()
    }

    // ---------- OFFLINE JSON BACKUP & RESTORE ----------

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "DailyTaskOffline")
        root.put("version", 1)
        root.put("exportedAt", DateTimeHelpers.nowIso())

        val settingsObj = JSONObject()
        settingDao.getAll().forEach { settingsObj.put(it.key, it.value) }
        // Never include PIN hash in exported plaintext backup for safety
        settingsObj.remove("pin_hash")
        settingsObj.put("pin_enabled", "false")
        root.put("settings", settingsObj)

        val tasksArr = JSONArray()
        taskDao.getAll().forEach { t ->
            tasksArr.put(JSONObject().apply {
                put("title", t.title)
                put("description", t.description)
                put("category", t.category)
                put("priority", t.priority)
                put("status", t.status)
                put("dueDate", t.dueDate)
                put("dueTime", t.dueTime)
                put("reminderMinutes", t.reminderMinutes)
                put("recurrence", t.recurrence)
                put("voiceEnabled", t.voiceEnabled)
                put("notifyDesktop", t.notifyDesktop)
                put("completedAt", t.completedAt ?: JSONObject.NULL)
                put("createdAt", t.createdAt)
                put("updatedAt", t.updatedAt)
            })
        }
        root.put("tasks", tasksArr)

        val notesArr = JSONArray()
        noteDao.getAll().forEach { n ->
            notesArr.put(JSONObject().apply {
                put("title", n.title)
                put("content", n.content)
                put("pinned", n.pinned)
                put("createdAt", n.createdAt)
                put("updatedAt", n.updatedAt)
            })
        }
        root.put("notes", notesArr)

        root.toString(2)
    }

    suspend fun restoreBackupJson(jsonString: String): List<TaskEntity> = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonString)
        val nowIso = DateTimeHelpers.nowIso()

        val settingsObj = root.optJSONObject("settings")
        if (settingsObj != null) {
            val items = mutableListOf<AppSettingEntity>()
            val keys = settingsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k == "pin_hash" || k == "pin_enabled") continue
                items.add(AppSettingEntity(k, settingsObj.optString(k)))
            }
            if (items.isNotEmpty()) settingDao.upsertAll(items)
        }

        val restoredTasks = mutableListOf<TaskEntity>()
        val tasksArr = root.optJSONArray("tasks")
        if (tasksArr != null) {
            taskDao.clearAll()
            for (i in 0 until tasksArr.length()) {
                val obj = tasksArr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val dueDate = obj.optString("dueDate").trim()
                val dueTime = obj.optString("dueTime").trim()
                if (title.isEmpty() || !DateTimeHelpers.isValidDate(dueDate) || !DateTimeHelpers.isValidTime(dueTime)) {
                    continue
                }
                val id = taskDao.insert(
                    TaskEntity(
                        title = title,
                        description = obj.optString("description"),
                        category = obj.optString("category", "Work"),
                        priority = obj.optString("priority", "medium"),
                        status = if (obj.optString("status") == "completed") "completed" else "pending",
                        dueDate = dueDate,
                        dueTime = dueTime,
                        reminderMinutes = obj.optInt("reminderMinutes", 0).coerceIn(0, 1440),
                        recurrence = obj.optString("recurrence", "daily"),
                        voiceEnabled = obj.optBoolean("voiceEnabled", true),
                        notifyDesktop = obj.optBoolean("notifyDesktop", true),
                        completedAt = obj.optString("completedAt").takeIf { it.isNotBlank() && it != "null" },
                        createdAt = obj.optString("createdAt", nowIso),
                        updatedAt = obj.optString("updatedAt", nowIso),
                    )
                )
                taskDao.getById(id)?.let { restoredTasks.add(it) }
            }
        }

        val notesArr = root.optJSONArray("notes")
        if (notesArr != null) {
            noteDao.clearAll()
            for (i in 0 until notesArr.length()) {
                val obj = notesArr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim().ifEmpty { "Note" }
                noteDao.insert(
                    NoteEntity(
                        title = title,
                        content = obj.optString("content"),
                        pinned = obj.optBoolean("pinned", false),
                        createdAt = obj.optString("createdAt", nowIso),
                        updatedAt = obj.optString("updatedAt", nowIso),
                    )
                )
            }
        }

        restoredTasks
    }

    private fun List<AppSettingEntity>.toAppSettings(): AppSettings {
        val map = associate { it.key to it.value }
        return AppSettings(
            displayName = map["display_name"] ?: "",
            language = map["language"] ?: "am",
            theme = map["theme"] ?: "light",
            defaultReminderMinutes = map["default_reminder_minutes"]?.toIntOrNull() ?: 0,
            quietHoursEnabled = map["quiet_hours_enabled"]?.toBooleanStrictOrNull() ?: false,
            quietHoursStart = map["quiet_hours_start"] ?: "22:00",
            quietHoursEnd = map["quiet_hours_end"] ?: "07:00",
            voiceEnabled = map["voice_enabled"]?.toBooleanStrictOrNull() ?: true,
            voiceGender = map["voice_gender"] ?: "female",
            voiceRate = map["voice_rate"]?.toFloatOrNull() ?: 1.0f,
            alarmSound = map["alarm_sound"] ?: "chime",
            vibrateEnabled = map["vibrate_enabled"]?.toBooleanStrictOrNull() ?: true,
            desktopNotificationsEnabled = map["desktop_notifications_enabled"]?.toBooleanStrictOrNull() ?: true,
            useEthiopianClock = map["use_ethiopian_clock"]?.toBooleanStrictOrNull() ?: true,
            pinEnabled = map["pin_enabled"]?.toBooleanStrictOrNull() ?: false,
            pinHash = map["pin_hash"] ?: "",
        )
    }
}
