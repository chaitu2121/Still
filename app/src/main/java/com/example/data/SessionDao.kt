package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY completedAt DESC")
    fun getAllSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE completedAt >= :sinceTimestamp ORDER BY completedAt DESC")
    fun getSessionsSince(sinceTimestamp: Long): Flow<List<SessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity): Long

    @Query("SELECT COUNT(*) FROM sessions WHERE sessionType = 'FOCUS'")
    fun getTotalFocusSessionsCount(): Flow<Int>

    @Query("SELECT SUM(durationMinutes) FROM sessions WHERE sessionType = 'FOCUS'")
    fun getTotalFocusMinutes(): Flow<Int?>
}
