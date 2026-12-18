package com.beakai.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.beakai.app.data.AppDatabase
import com.beakai.app.data.SessionManager
import com.beakai.app.data.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        DailyQuestionReceiver.scheduleDailyNotification(context)

        val sessionManager = SessionManager(context)
        val userEmail = sessionManager.getUserEmail() ?: return
        val database = AppDatabase.getDatabase(context)
        val repository = TaskRepository(database.taskDao(), context)
        repository.setUserEmail(userEmail)
        val scheduler = AlarmScheduler(context)

        CoroutineScope(Dispatchers.IO).launch {
            val tasks = repository.allTasks.first()
            tasks.forEach { task ->
                if (!task.completed) {
                    scheduler.scheduleTaskAlarms(task)
                }
            }
        }
    }
}
