package com.example.taskschedulerapp.data

import java.util.Calendar
import java.util.Locale

object TaskTimes {
    const val PRE_NOTIFY_MS = 5 * 60 * 1000L
    const val MEETING_WINDOW_MS = 60 * 60 * 1000L

    fun atTime(dateMillis: Long, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = if (dateMillis > 0) dateMillis else System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun startMillis(task: Task): Long = atTime(task.dueDate, task.hour, task.minute)

    fun endMillis(task: Task): Long {
        if (!task.hasEndTime || task.category == TaskCategory.MEETING) {
            return startMillis(task) + MEETING_WINDOW_MS
        }
        var end = atTime(task.dueDate, task.endHour, task.endMinute)
        val start = startMillis(task)
        if (end <= start) {
            end += 24 * 60 * 60 * 1000L
        }
        return end
    }

    fun nextOccurrence(task: Task, hour: Int, minute: Int, now: Long = System.currentTimeMillis()): Long? {
        val base = Calendar.getInstance().apply {
            timeInMillis = if (task.dueDate > 0) task.dueDate else now
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (task.frequency) {
            TaskFrequency.ONCE -> {
                return if (base.timeInMillis >= now - 60_000L) base.timeInMillis else null
            }
            TaskFrequency.DAILY -> {
                while (base.timeInMillis < now) base.add(Calendar.DATE, 1)
            }
            TaskFrequency.WEEKLY -> {
                while (base.timeInMillis < now) base.add(Calendar.WEEK_OF_YEAR, 1)
            }
            TaskFrequency.MONTHLY -> {
                while (base.timeInMillis < now) base.add(Calendar.MONTH, 1)
            }
        }
        return base.timeInMillis
    }

    fun formatAmPm(hour: Int, minute: Int): String {
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val ampm = if (hour < 12) "AM" else "PM"
        return String.format(Locale.getDefault(), "%02d:%02d %s", h12, minute, ampm)
    }

    fun formatCountdown(millis: Long): String {
        if (millis <= 0) return "00:00:00"
        val totalSeconds = millis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun resolveStatus(task: Task, now: Long): TaskStatus {
        if (task.completed) return TaskStatus.ACHIEVED
        return if (now >= endMillis(task)) TaskStatus.EXPIRED else TaskStatus.ACTIVE
    }
}
