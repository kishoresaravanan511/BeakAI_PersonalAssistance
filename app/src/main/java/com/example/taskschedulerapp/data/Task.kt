package com.example.taskschedulerapp.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.PropertyName

enum class TaskFrequency {
    ONCE, DAILY, WEEKLY, MONTHLY
}

enum class TaskCategory {
    TASK, STUDY, MEETING, DSA, SYSTEM_DESIGN
}

enum class TaskStatus {
    ACTIVE, ACHIEVED, EXPIRED
}

@IgnoreExtraProperties
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val firebaseId: String? = null,
    val userEmail: String = "",
    val title: String = "",
    val description: String = "",
    val frequency: TaskFrequency = TaskFrequency.ONCE,
    val category: TaskCategory = TaskCategory.TASK,
    val hour: Int = 0,
    val minute: Int = 0,
    val endHour: Int = 0,
    val endMinute: Int = 0,
    val hasEndTime: Boolean = true,
    val dueDate: Long = 0L,
    @ColumnInfo(name = "isCompleted")
    @get:PropertyName("completed")
    @field:PropertyName("completed")
    val completed: Boolean = false,
    val lastCompletedTimestamp: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val lastUpdated: Long = 0L,
    val scheduledTimestamp: Long = 0L,
    val status: TaskStatus = TaskStatus.ACTIVE,
    val aiAssistance: String = ""
) {
    fun toFirebaseMap(): Map<String, Any?> {
        val achieved = completed
        return mapOf(
            "id" to id,
            "firebaseId" to firebaseId,
            "userEmail" to userEmail,
            "title" to title,
            "description" to description,
            "frequency" to frequency.name,
            "category" to category.name,
            "hour" to hour,
            "minute" to minute,
            "endHour" to endHour,
            "endMinute" to endMinute,
            "hasEndTime" to hasEndTime,
            "dueDate" to dueDate,
            "completed" to achieved,
            "isCompleted" to achieved,
            "lastCompletedTimestamp" to lastCompletedTimestamp,
            "createdAt" to createdAt,
            "lastUpdated" to lastUpdated,
            "scheduledTimestamp" to scheduledTimestamp,
            "status" to if (achieved) TaskStatus.ACHIEVED.name else status.name,
            "aiAssistance" to aiAssistance
        )
    }

    fun logicalKey(): String {
        return listOf(
            title.trim().lowercase(),
            dueDate.toString(),
            hour.toString(),
            minute.toString(),
            endHour.toString(),
            endMinute.toString(),
            category.name,
            frequency.name
        ).joinToString("|")
    }
}

@IgnoreExtraProperties
@Entity(tableName = "dsa_patterns", primaryKeys = ["id", "userEmail"])
data class DsaPattern(
    val id: String = "",
    val userEmail: String = "",
    val category: String = "",
    val patternName: String = "",
    @ColumnInfo(name = "isCompleted")
    @get:PropertyName("completed")
    @field:PropertyName("completed")
    val completed: Boolean = false
) {
    fun toFirebaseMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "userEmail" to userEmail,
        "category" to category,
        "patternName" to patternName,
        "completed" to completed,
        "isCompleted" to completed
    )
}

fun DataSnapshot.readCompletedFlag(): Boolean {
    return child("completed").getValue(Boolean::class.java) == true ||
        child("isCompleted").getValue(Boolean::class.java) == true
}

fun DataSnapshot.parseRemoteTask(email: String): Task? {
    val key = key ?: return null
    val parsed = try {
        getValue(Task::class.java)
    } catch (_: Exception) {
        null
    } ?: Task()
    val completedFlag = readCompletedFlag() || parsed.completed
    val statusName = child("status").getValue(String::class.java)
    val status = if (completedFlag) {
        TaskStatus.ACHIEVED
    } else {
        runCatching { TaskStatus.valueOf(statusName ?: parsed.status.name) }.getOrDefault(parsed.status)
    }
    return parsed.copy(
        id = 0,
        firebaseId = key,
        userEmail = email,
        completed = completedFlag,
        status = status,
        lastCompletedTimestamp = child("lastCompletedTimestamp").getValue(Long::class.java)
            ?: parsed.lastCompletedTimestamp
    )
}
