package com.voicerecording.app.data.local.dao

import androidx.room.*
import com.voicerecording.app.data.local.entity.AudioChunkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioChunkDao {
    
    @Query("SELECT * FROM audio_chunks WHERE meetingId = :meetingId ORDER BY sequenceNumber")
    fun getChunksForMeeting(meetingId: String): Flow<List<AudioChunkEntity>>

    @Query("SELECT * FROM audio_chunks WHERE meetingId = :meetingId ORDER BY sequenceNumber")
    suspend fun getAllChunksForMeeting(meetingId: String): List<AudioChunkEntity>
    
    @Insert
    suspend fun insertChunk(chunk: AudioChunkEntity): Long
    
    @Update
    suspend fun updateChunk(chunk: AudioChunkEntity)
    
    @Query("SELECT * FROM audio_chunks WHERE meetingId = :meetingId AND transcriptionStatus = 'PENDING'")
    suspend fun getPendingChunks(meetingId: String): List<AudioChunkEntity>
    
    @Query("SELECT * FROM audio_chunks WHERE meetingId = :meetingId AND transcriptionStatus = 'FAILED'")
    suspend fun getFailedChunks(meetingId: String): List<AudioChunkEntity>

    @Query("SELECT COUNT(*) FROM audio_chunks WHERE meetingId = :meetingId AND transcriptionStatus IN ('PENDING', 'IN_PROGRESS', 'FAILED')")
    suspend fun countUnfinishedChunks(meetingId: String): Int

    @Query("SELECT COUNT(*) FROM audio_chunks WHERE meetingId = :meetingId")
    suspend fun countChunksForMeeting(meetingId: String): Int
    
    @Query("UPDATE audio_chunks SET transcriptionStatus = :status WHERE id = :id")
    suspend fun updateTranscriptionStatus(id: String, status: String)
    
    @Query("SELECT * FROM audio_chunks WHERE id = :id")
    suspend fun getChunkById(id: String): AudioChunkEntity?
}
