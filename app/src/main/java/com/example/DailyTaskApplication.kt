package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.DailyTaskRepository
import com.example.service.AlarmScheduler
import com.example.service.AppNotificationService
import com.example.service.TaskScheduler
import com.example.service.VoiceAlertService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(app: Application) {
    val database: AppDatabase = AppDatabase.getInstance(app)
    val repository: DailyTaskRepository = DailyTaskRepository(database)
    val voiceService: VoiceAlertService = VoiceAlertService(app)
    val scheduler: TaskScheduler = TaskScheduler(app, repository, voiceService)
}

class DailyTaskApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AppNotificationService.ensureChannel(this)
        container = AppContainer(this)
        container.scheduler.start()
        appScope.launch {
            try {
                container.repository.getPendingTasksForScheduler().forEach { task ->
                    AlarmScheduler.scheduleForTask(this@DailyTaskApplication, task)
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        container.scheduler.stop()
        container.voiceService.shutdown()
    }
}
