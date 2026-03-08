package com.voicerecording.app.data.local.dao

import androidx.room.*
import com.voicerecording.app.data.local.entity.SummaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SummaryDao {
    
    @Query("SELECT * FROM summaries WHERE meetingId = :meetingId")
    fun getSummaryForMeeting(meetingId: String): Flow<SummaryEntity?>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSummary(summary: SummaryEntity): Long
    
    @Query("UPDATE summaries SET title = :title WHERE meetingId = :meetingId")
    suspend fun updateTitle(meetingId: String, title: String)
    
    @Query("UPDATE summaries SET summaryText = :text WHERE meetingId = :meetingId")
    suspend fun updateSummaryText(meetingId: String, text: String)
    
    @Query("UPDATE summaries SET actionItems = :items WHERE meetingId = :meetingId")
    suspend fun updateActionItems(meetingId: String, items: String)
    
    @Query("UPDATE summaries SET keyPoints = :points WHERE meetingId = :meetingId")
    suspend fun updateKeyPoints(meetingId: String, points: String)
    
    @Query("UPDATE summaries SET status = :status WHERE meetingId = :meetingId")
    suspend fun updateStatus(meetingId: String, status: String)

    @Query("UPDATE summaries SET status = :status, errorMessage = :errorMessage WHERE meetingId = :meetingId")
    suspend fun updateStatusWithError(meetingId: String, status: String, errorMessage: String?)
}
