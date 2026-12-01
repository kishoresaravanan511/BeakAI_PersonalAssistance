package com.example.taskschedulerapp.receiver

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.taskschedulerapp.MainActivity
import com.example.taskschedulerapp.data.AppDatabase
import com.example.taskschedulerapp.data.TaskFrequency
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra(AlarmScheduler.EXTRA_TASK_ID, -1)
        if (taskId == -1) return
        val kind = runCatching {
            AlarmKind.valueOf(intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_KIND) ?: AlarmKind.START.name)
        }.getOrDefault(AlarmKind.START)
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TASK_TITLE) ?: "Scheduled item"

        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getDatabase(context)
            val task = db.taskDao().getTaskById(taskId)
            if (task == null || task.completed) return@launch

            val (headline, body, ring) = when (kind) {
                AlarmKind.PRE_START -> Triple("Starting in 5 minutes", title, false)
                AlarmKind.START -> Triple("Time to start", title, true)
                AlarmKind.PRE_END -> Triple("Ending in 5 minutes", title, false)
                AlarmKind.END -> Triple("Time is up", title, true)
            }

            launch(Dispatchers.Main) {
                showNotification(context, taskId, kind, headline, body, ring)
            }

            if (task.frequency != TaskFrequency.ONCE && (kind == AlarmKind.START || kind == AlarmKind.END)) {
                AlarmScheduler(context).scheduleTaskAlarms(task)
            }
        }
    }

    private fun showNotification(
        context: Context,
        taskId: Int,
        kind: AlarmKind,
        headline: String,
        body: String,
        ring: Boolean
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = if (ring) CHANNEL_ALARM else CHANNEL_PRE
        ensureChannels(notificationManager)

        if (ring) {
            try {
                context.startForegroundService(Intent(context, AlarmService::class.java))
            } catch (_: Exception) {
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmService.EXTRA_STOP_ALARM, true)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            taskId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getActivity(
            context,
            taskId + 50000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setContentTitle(headline)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (ring) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentPending)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)

        if (ring) {
            builder.setFullScreenIntent(contentPending, true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPending)
                .setOngoing(true)
        }

        notificationManager.notify(AlarmScheduler.requestCode(taskId, kind), builder.build())
    }

    companion object {
        const val CHANNEL_ALARM = "task_alarm_channel"
        const val CHANNEL_PRE = "task_prenotify_channel"

        fun ensureChannels(manager: NotificationManager) {
            if (manager.getNotificationChannel(CHANNEL_ALARM) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ALARM, "Task alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        enableVibration(true)
                    }
                )
            }
            if (manager.getNotificationChannel(CHANNEL_PRE) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_PRE, "Task reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                        enableVibration(true)
                    }
                )
            }
        }
    }
}
