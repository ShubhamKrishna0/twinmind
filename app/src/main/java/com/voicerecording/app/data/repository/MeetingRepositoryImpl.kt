package com.voicerecording.app.data.repository

import com.voicerecording.app.data.local.dao.*
import com.voicerecording.app.data.mapper.toDomain
import com.voicerecording.app.data.mapper.toEntity
import com.voicerecording.app.domain.model.*
import com.voicerecording.app.domain.repository.MeetingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import java.util.UUID
import javax.inject.Inject

class MeetingRepositoryImpl @Inject constructor(
    private val meetingSessionDao: MeetingSessionDao,
    private val audioChunkDao: AudioChunkDao,
    private val transcriptDao: TranscriptDao,
    private val summaryDao: SummaryDao
) : MeetingRepository {
    
    override fun getAllMeetings(): Flow<List<MeetingSession>> {
        return meetingSessionDao.getAllMeetings().map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    override fun getMeetingById(id: String): Flow<MeetingSession?> {
        return meetingSessionDao.getMeetingById(id).map { it?.toDomain() }
    }
    
    override suspend fun createMeeting(): MeetingSession {
        val meeting = MeetingSession(
            id = UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            duration = 0,
            status = SessionStatus.RECORDING,
            pauseReason = null,
            title = null,
            lastUpdated = System.currentTimeMillis()
        )
        meetingSessionDao.insertMeeting(meeting.toEntity())
        return meeting
    }
    
    override suspend fun updateMeetingStatus(id: String, status: SessionStatus) {
        meetingSessionDao.updateStatus(id, status.name)
    }
    
    override suspend fun updateMeetingDuration(id: String, duration: Long) {
        meetingSessionDao.updateDuration(id, duration, System.currentTimeMillis())
    }
    
    override fun observeMeetingState(id: String): Flow<MeetingState> {
        return combine(
            meetingSessionDao.getMeetingById(id),
            audioChunkDao.getChunksForMeeting(id),
            transcriptDao.getTranscriptsForMeeting(id),
            summaryDao.getSummaryForMeeting(id)
        ) { session, chunks, transcripts, summary ->
            session?.let {
                MeetingState(
                    session = it.toDomain(),
                    chunks = chunks.map { entity -> entity.toDomain() },
                    transcripts = transcripts.map { entity -> entity.toDomain() },
                    summary = summary?.toDomain()
                )
            }
        }.mapNotNull { it }
    }
}
