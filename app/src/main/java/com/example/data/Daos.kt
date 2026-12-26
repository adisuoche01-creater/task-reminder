package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppSettingDao {
    @Query("SELECT * FROM app_settings")
    fun observeAll(): Flow<List<AppSettingEntity>>

    @Query("SELECT * FROM app_settings")
    suspend fun getAll(): List<AppSettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AppSettingEntity>)

    @Query("DELETE FROM app_settings")
    suspend fun clearAll()
}

@Dao
interface TaskDao {
    @Query(
        """SELECT * FROM tasks
           ORDER BY CASE WHEN status = 'pending' THEN 0 ELSE 1 END ASC,
                    dueDate ASC, dueTime ASC, id DESC"""
    )
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY dueDate ASC, dueTime ASC, id DESC")
    suspend fun getAll(): List<TaskEntity>

    @Query(
        """SELECT * FROM tasks WHERE status = 'pending' AND notifiedAt IS NULL
           ORDER BY dueDate ASC, dueTime ASC"""
    )
    suspend fun getPendingForScheduler(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getById(taskId: Long): TaskEntity?

    @Query(
        """SELECT COUNT(*) FROM tasks
           WHERE status = 'pending' AND title = :title
             AND dueDate = :dueDate AND dueTime = :dueTime AND id != :excludeId"""
    )
    suspend fun countOccurrence(
        title: String,
        dueDate: String,
        dueTime: String,
        excludeId: Long
    ): Int

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun delete(taskId: Long): Int

    @Query("DELETE FROM tasks")
    suspend fun clearAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC, id DESC")
    suspend fun getAll(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getById(noteId: Long): NoteEntity?

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun delete(noteId: Long): Int

    @Query("DELETE FROM notes")
    suspend fun clearAll()
}

@Dao
interface NotificationLogDao {
    @Query("SELECT * FROM notifications_log ORDER BY createdAt DESC, id DESC LIMIT :limit")
    fun observeAll(limit: Int = 150): Flow<List<NotificationLogEntity>>

    @Insert
    suspend fun insert(log: NotificationLogEntity): Long

    @Query("DELETE FROM notifications_log")
    suspend fun clearAll()
}
