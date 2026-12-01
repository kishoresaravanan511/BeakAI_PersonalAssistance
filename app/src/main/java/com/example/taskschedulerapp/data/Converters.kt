package com.example.taskschedulerapp.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromFrequency(value: TaskFrequency): String = value.name

    @TypeConverter
    fun toFrequency(value: String): TaskFrequency {
        return runCatching { TaskFrequency.valueOf(value) }.getOrDefault(TaskFrequency.ONCE)
    }

    @TypeConverter
    fun fromCategory(value: TaskCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): TaskCategory {
        return runCatching { TaskCategory.valueOf(value) }.getOrDefault(TaskCategory.TASK)
    }

    @TypeConverter
    fun fromStatus(value: TaskStatus): String = value.name

    @TypeConverter
    fun toStatus(value: String): TaskStatus {
        return runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.ACTIVE)
    }
}
