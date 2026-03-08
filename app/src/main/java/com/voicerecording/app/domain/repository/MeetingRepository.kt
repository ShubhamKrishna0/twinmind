package com.voicerecording.app.domain.repository

import com.voicerecording.app.domain.model.MeetingSession
import com.voicerecording.app.domain.model.MeetingState
import com.voicerecording.app.domain.model.SessionStatus
import kotlinx.coroutines.flow.Flow

interface MeetingRepository {
    fun getAllMeetings(): Flow<List<MeetingSession>>
    fun getMeetingById(id: String): Flow<MeetingSession?>
    suspend fun createMeeting(): MeetingSession
    suspend fun updateMeetingStatus(id: String, status: SessionStatus)
    suspend fun updateMeetingDuration(id: String, duration: Long)
    fun observeMeetingState(id: String): Flow<MeetingState>
}
