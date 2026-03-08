package com.voicerecording.app.domain.repository

import com.voicerecording.app.domain.model.AudioChunk
import com.voicerecording.app.domain.model.Transcript
import kotlinx.coroutines.flow.Flow

interface TranscriptionRepository {
    suspend fun transcribeChunk(chunk: AudioChunk): Result<Transcript>
    suspend fun retryFailedTranscriptions(meetingId: String): Result<Unit>
    fun getTranscriptsForMeeting(meetingId: String): Flow<List<Transcript>>
}
