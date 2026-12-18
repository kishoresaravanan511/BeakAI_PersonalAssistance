package com.beakai.app.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.beakai.app.data.Task
import com.beakai.app.data.TaskTimes

enum class AlarmKind {
    PRE_START, START, PRE_END, END
}

class AlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleAlarm(task: Task): Long {
        scheduleTaskAlarms(task)
        return TaskTimes.nextOccurrence(task, task.hour, task.minute) ?: 0L
    }

    fun scheduleTaskAlarms(task: Task) {
        cancelTaskAlarms(task)
        if (task.completed) return

        val start = TaskTimes.nextOccurrence(task, task.hour, task.minute) ?: return
        scheduleAt(task, AlarmKind.START, start)

        val preStart = start - TaskTimes.PRE_NOTIFY_MS
        if (preStart > System.currentTimeMillis()) {
            scheduleAt(task, AlarmKind.PRE_START, preStart)
        }

        val needsEnd = task.hasEndTime && task.category != com.beakai.app.data.TaskCategory.MEETING
        if (needsEnd) {
            var end = TaskTimes.nextOccurrence(task, task.endHour, task.endMinute) ?: return
            if (end <= start) end += 24 * 60 * 60 * 1000L
            scheduleAt(task, AlarmKind.END, end)
            val preEnd = end - TaskTimes.PRE_NOTIFY_MS
            if (preEnd > System.currentTimeMillis() && preEnd > start) {
                scheduleAt(task, AlarmKind.PRE_END, preEnd)
            }
        }
    }

    fun cancelAlarm(task: Task) {
        cancelTaskAlarms(task)
    }

    fun cancelTaskAlarms(task: Task) {
        AlarmKind.entries.forEach { kind ->
            val pending = pendingIntent(task, kind) ?: return@forEach
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    private fun scheduleAt(task: Task, kind: AlarmKind, timeMillis: Long) {
        if (timeMillis <= System.currentTimeMillis()) return
        val pending = pendingIntent(task, kind) ?: return
        scheduleSafely(alarmManager, timeMillis, pending)
        Log.d("AlarmScheduler", "${kind.name} for ${task.title} at $timeMillis")
    }

    private fun pendingIntent(task: Task, kind: AlarmKind): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TASK_TITLE, task.title)
            putExtra(EXTRA_ALARM_KIND, kind.name)
            putExtra(EXTRA_HAS_END, task.hasEndTime)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(task.id, kind),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_TASK_ID = "TASK_ID"
        const val EXTRA_TASK_TITLE = "TASK_TITLE"
        const val EXTRA_ALARM_KIND = "ALARM_KIND"
        const val EXTRA_HAS_END = "HAS_END"

        fun requestCode(taskId: Int, kind: AlarmKind): Int = taskId * 10 + kind.ordinal + 1

        /**
         * Schedules an alarm using the best available method on the device.
         *
         * On API 31+, setAlarmClock / setExactAndAllowWhileIdle require
         * SCHEDULE_EXACT_ALARM to be granted by the user. We check that first
         * and fall through to the next best method if it isn't granted.
         */
        fun scheduleSafely(alarmManager: AlarmManager, timeMillis: Long, pending: PendingIntent) {
            // On API 31+, canScheduleExactAlarms() tells us if the permission is granted
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true // exact alarms always allowed below API 31
            }

            if (canExact) {
                // Try setAlarmClock first (highest priority, shows in clock app)
                try {
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(timeMillis, pending), pending)
                    return
                } catch (_: Exception) {}

                // Fall back to setExactAndAllowWhileIdle
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pending)
                    return
                } catch (_: Exception) {}
            }

            // No exact alarm permission or above attempts failed — use inexact but Doze-safe
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pending)
                return
            } catch (_: Exception) {}

            // Last resort: basic set (may be delayed by Doze on API 23+)
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, timeMillis, pending)
            } catch (_: Exception) {}
        }
    }
}
