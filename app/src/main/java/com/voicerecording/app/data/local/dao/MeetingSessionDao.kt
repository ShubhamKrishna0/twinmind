package com.voicerecording.app.data.local.dao

import androidx.room.*
import com.voicerecording.app.data.local.entity.MeetingSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MeetingSessionDao {
    
    @Query("SELECT * FROM meeting_sessions ORDER BY timestamp DESC")
    fun getAllMeetings(): Flow<List<MeetingSessionEntity>>
    
    @Query("SELECT * FROM meeting_sessions WHERE id = :id")
    fun getMeetingById(id: String): Flow<MeetingSessionEntity?>
    
    @Insert
    suspend fun insertMeeting(meeting: MeetingSessionEntity): Long
    
    @Update
    suspend fun updateMeeting(meeting: MeetingSessionEntity)
    
    @Query("UPDATE meeting_sessions SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("UPDATE meeting_sessions SET pauseReason = :pauseReason WHERE id = :id")
    suspend fun updatePauseReason(id: String, pauseReason: String?)
    
    @Query("UPDATE meeting_sessions SET duration = :duration, lastUpdated = :lastUpdated WHERE id = :id")
    suspend fun updateDuration(id: String, duration: Long, lastUpdated: Long)
    
    @Query("SELECT * FROM meeting_sessions WHERE status = 'RECORDING'")
    suspend fun getIncompleteSessions(): List<MeetingSessionEntity>
}
