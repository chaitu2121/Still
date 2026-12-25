package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionType: String, // "FOCUS", "SHORT_BREAK", "LONG_BREAK"
    val durationMinutes: Int,
    val completedAt: Long = System.currentTimeMillis(),
    val taskId: Long? = null,
    val taskTitle: String? = null,
    val pickUpCount: Int = 0,
    val resistedInterruptionCount: Int = 0,
    val wasFlipToStillUsed: Boolean = false
)
