package com.example.taskschedulerapp.receiver

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.taskschedulerapp.MainActivity
import com.example.taskschedulerapp.data.AppDatabase
import com.example.taskschedulerapp.data.GeminiService
import com.example.taskschedulerapp.data.Question
import com.example.taskschedulerapp.data.SessionManager
import com.example.taskschedulerapp.data.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class DailyQuestionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val database = AppDatabase.getDatabase(context)
        val repository = TaskRepository(database.taskDao(), context)
        val sessionManager = SessionManager(context)
        val geminiService = GeminiService(
            apiKeyProvider = { sessionManager.getGeminiApiKey().orEmpty() },
            modelNameProvider = { sessionManager.getGeminiModelName().orEmpty() }
        )

        CoroutineScope(Dispatchers.IO).launch {
            val qText: String
            val aText: String
            if (sessionManager.useCustomDailyInterview() && sessionManager.getDailyInterviewQuestion().isNotBlank()) {
                qText = sessionManager.getDailyInterviewQuestion()
                aText = geminiService.getInterviewAnswer(qText)
                sessionManager.saveDailyInterview(qText, aText, true)
            } else {
                val questionAndAnswer = geminiService.getDailyInterviewQuestion()
                val parts = questionAndAnswer.split("Answer:", ignoreCase = true)
                qText = parts.getOrNull(0)?.replace("Question:", "", true)?.trim() ?: "Daily placement question"
                aText = parts.getOrNull(1)?.trim() ?: questionAndAnswer
            }
            repository.insertQuestion(Question(question = qText, answer = aText))
            showNotification(context, qText, aText)
            scheduleDailyNotification(context)
        }
    }

    private fun showNotification(context: Context, question: String, answer: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "daily_question_channel"
        if (notificationManager.getNotificationChannel(channelId) == null) {
            notificationManager.createNotificationChannel(
                NotificationChannel(channelId, "Daily interview questions", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, REQUEST_CODE, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = "$question\n\nAnswer: $answer"
        val notification = NotificationCompat.Builder(context, channelId)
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

        fun scheduleDailyNotification(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, DailyQuestionReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 6)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DATE, 1)
                }
            }
            AlarmScheduler.scheduleSafely(alarmManager, calendar.timeInMillis, pendingIntent)
        }
    }
}
