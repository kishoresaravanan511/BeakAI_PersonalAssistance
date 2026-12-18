package com.beakai.app.receiver

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.beakai.app.MainActivity
import com.beakai.app.data.AppDatabase
import com.beakai.app.data.TaskFrequency
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra(AlarmScheduler.EXTRA_TASK_ID, -1)
        if (taskId == -1) return

        val kind = runCatching {
            AlarmKind.valueOf(
                intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_KIND) ?: AlarmKind.START.name
            )
        }.getOrDefault(AlarmKind.START)
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TASK_TITLE) ?: "Scheduled item"

        // goAsync() tells the system this receiver is doing async work so it
        // should not kill the process when onReceive() returns.
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(context)
                val task = db.taskDao().getTaskById(taskId)

                if (task == null || task.completed) {
                    pendingResult.finish()
                    return@launch
                }

                val (headline, body, ring) = when (kind) {
                    AlarmKind.PRE_START -> Triple("Starting in 5 minutes", title, false)
                    AlarmKind.START     -> Triple("Time to start", title, true)
                    AlarmKind.PRE_END   -> Triple("Ending in 5 minutes", title, false)
                    AlarmKind.END       -> Triple("Time is up", title, true)
                }

                showNotification(context, taskId, kind, headline, body, ring)

                // Reschedule repeating tasks after the alarm fires
                if (task.frequency != TaskFrequency.ONCE &&
                    (kind == AlarmKind.START || kind == AlarmKind.END)
                ) {
                    AlarmScheduler(context).scheduleTaskAlarms(task)
                }
            } finally {
                pendingResult.finish()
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
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = if (ring) CHANNEL_ALARM else CHANNEL_PRE
        ensureChannels(notificationManager)

        if (ring) {
            try {
                context.startForegroundService(Intent(context, AlarmService::class.java))
            } catch (_: Exception) {
                // On some devices startForegroundService can throw; best-effort
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmService.EXTRA_STOP_ALARM, true)
        }
        val contentPending = PendingIntent.getActivity(
            context, taskId, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getActivity(
            context, taskId + 50_000, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setContentTitle(headline)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(
                if (ring) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_REMINDER
            )
            .setContentIntent(contentPending)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            .setSound(
                if (ring) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            )

        if (ring) {
            builder
                .setFullScreenIntent(contentPending, true)
                .addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Stop",
                    stopPending
                )
                .setOngoing(true)
        }

        notificationManager.notify(AlarmScheduler.requestCode(taskId, kind), builder.build())
    }

    companion object {
        const val CHANNEL_ALARM = "task_alarm_channel"
        const val CHANNEL_PRE   = "task_prenotify_channel"

        fun ensureChannels(manager: NotificationManager) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

            if (manager.getNotificationChannel(CHANNEL_ALARM) == null) {
                val alarmChannel = NotificationChannel(
                    CHANNEL_ALARM,
                    "Task alarms",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Full-screen alarm notifications for scheduled tasks"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 300, 200, 300)
                    setBypassDnd(true)
                    setShowBadge(true)
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                manager.createNotificationChannel(alarmChannel)
            }

            if (manager.getNotificationChannel(CHANNEL_PRE) == null) {
                val preChannel = NotificationChannel(
                    CHANNEL_PRE,
                    "Task reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "5-minute pre-start and pre-end reminders for scheduled tasks"
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(preChannel)
            }
        }
    }
}
