package com.beakai.app.receiver

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.beakai.app.MainActivity
import com.beakai.app.data.AppDatabase
import com.beakai.app.data.GeminiService
import com.beakai.app.data.Question
import com.beakai.app.data.SessionManager
import com.beakai.app.data.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class DailyQuestionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()

        val database = AppDatabase.getDatabase(context)
        val repository = TaskRepository(database.taskDao(), context)
        val sessionManager = SessionManager(context)
        val geminiService = GeminiService(
            apiKeyProvider = { sessionManager.getGeminiApiKey().orEmpty() },
            modelNameProvider = { sessionManager.getGeminiModelName().orEmpty() }
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val qText: String
                val aText: String
                if (sessionManager.useCustomDailyInterview() &&
                    sessionManager.getDailyInterviewQuestion().isNotBlank()
                ) {
                    qText = sessionManager.getDailyInterviewQuestion()
                    aText = geminiService.getInterviewAnswer(qText)
                    sessionManager.saveDailyInterview(qText, aText, true)
                } else {
                    val raw = geminiService.getDailyInterviewQuestion()
                    val parts = raw.split("Answer:", ignoreCase = true)
                    qText = parts.getOrNull(0)
                        ?.replace("Question:", "", true)?.trim()
                        ?: "Daily placement question"
                    aText = parts.getOrNull(1)?.trim() ?: raw
                }

                repository.insertQuestion(Question(question = qText, answer = aText))
                showNotification(context, qText, aText)

                // Schedule the next day's alarm
                scheduleDailyNotification(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(context: Context, question: String, answer: String) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(notificationManager)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_NOTIFICATIONS, true)
        }
        val pending = PendingIntent.getActivity(
            context, REQUEST_CODE, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "$question\n\nAnswer: $answer"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("6:00 AM interview question")
            .setContentText(question)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(REQUEST_CODE, notification)
    }

    companion object {
        private const val REQUEST_CODE = 1001
        const val CHANNEL_ID = "daily_question_channel"

        fun ensureChannel(manager: NotificationManager) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Daily interview questions",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Daily 6:00 AM placement interview question & answer"
                    enableVibration(true)
                    setShowBadge(true)
                }
            )
        }

        /**
         * Schedules (or re-schedules) the daily 6:00 AM notification.
         * Uses [AlarmScheduler.scheduleSafely] so it respects exact-alarm permission on API 31+.
         */
        fun scheduleDailyNotification(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            // Ensure notification channel exists before the alarm fires
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ensureChannel(context.getSystemService(NotificationManager::class.java))
            }

            val intent = Intent(context, DailyQuestionReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context, REQUEST_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 6)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                // If 6 AM has already passed today, schedule for tomorrow
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DATE, 1)
                }
            }

            AlarmScheduler.scheduleSafely(alarmManager, calendar.timeInMillis, pendingIntent)
        }
    }
}
