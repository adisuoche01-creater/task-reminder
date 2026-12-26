package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(
    tableName = "tasks",
    indices = [Index(value = ["dueDate", "dueTime"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Work",
    val priority: String = "medium",
    val status: String = "pending",
    val dueDate: String,
    val dueTime: String,
    val reminderMinutes: Int = 0,
    val recurrence: String = "daily",
    val voiceEnabled: Boolean = true,
    val notifyDesktop: Boolean = true,
    val notifiedAt: String? = null,
    val snoozedUntil: String? = null,
    val completedAt: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String = "",
    val taskId: Long? = null,
    val pinned: Boolean = false,
    val createdAt: String,
    val updatedAt: String,
)

@Entity(
    tableName = "notifications_log",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["createdAt"]), Index(value = ["taskId"])]
)
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long? = null,
    val taskTitle: String,
    val channel: String,
    val status: String,
    val message: String,
    val errorDetail: String? = null,
    val createdAt: String,
)

data class AppSettings(
    val displayName: String = "",
    val language: String = "am",
    val theme: String = "light",
    val defaultReminderMinutes: Int = 0,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStart: String = "22:00",
    val quietHoursEnd: String = "07:00",
    val voiceEnabled: Boolean = true,
    val voiceGender: String = "female",
    val voiceRate: Float = 1.0f,
    val alarmSound: String = "chime",
    val vibrateEnabled: Boolean = true,
    val desktopNotificationsEnabled: Boolean = true,
    val useEthiopianClock: Boolean = true,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
)

data class ActiveAlarmPayload(
    val taskId: Long,
    val title: String,
    val dueTime: String,
    val message: String,
)

data class TaskInput(
    val title: String,
    val description: String = "",
    val category: String = "Work",
    val priority: String = "medium",
    val dueDate: String,
    val dueTime: String,
    val reminderMinutes: Int = 0,
    val recurrence: String = "daily",
    val voiceEnabled: Boolean = true,
    val notifyDesktop: Boolean = true,
)
