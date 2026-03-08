package com.voicerecording.app.data.local.dao

import androidx.room.*
import com.voicerecording.app.data.local.entity.TranscriptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptDao {
    
    @Query("SELECT * FROM transcripts WHERE meetingId = :meetingId ORDER BY chunkSequence")
    fun getTranscriptsForMeeting(meetingId: String): Flow<List<TranscriptEntity>>
    
    @Insert
    suspend fun insertTranscript(transcript: TranscriptEntity): Long
    
    @Update
    suspend fun updateTranscript(transcript: TranscriptEntity)
    
    @Query("SELECT COUNT(*) FROM transcripts WHERE meetingId = :meetingId")
    suspend fun getTranscriptCount(meetingId: String): Int
    
    @Query("DELETE FROM transcripts WHERE meetingId = :meetingId")
    suspend fun deleteTranscriptsForMeeting(meetingId: String)
}
