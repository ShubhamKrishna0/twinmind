package com.voicerecording.app.data.repository

import com.voicerecording.app.data.local.dao.AudioChunkDao
import com.voicerecording.app.data.local.dao.TranscriptDao
import com.voicerecording.app.data.mapper.toDomain
import com.voicerecording.app.data.mapper.toEntity
import com.voicerecording.app.data.remote.api.MockTranscriptionService
import com.voicerecording.app.data.remote.api.OpenAITranscriptionService
import com.voicerecording.app.domain.model.AudioChunk
import com.voicerecording.app.domain.model.Transcript
import com.voicerecording.app.domain.model.TranscriptionStatus
import com.voicerecording.app.domain.repository.TranscriptionRepository
import com.voicerecording.app.BuildConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID
import javax.inject.Inject

class TranscriptionRepositoryImpl @Inject constructor(
    private val audioChunkDao: AudioChunkDao,
    private val transcriptDao: TranscriptDao,
    private val mockTranscriptionService: MockTranscriptionService,
    private val openAITranscriptionService: OpenAITranscriptionService
) : TranscriptionRepository {
    
    override suspend fun transcribeChunk(chunk: AudioChunk): Result<Transcript> {
        return try {
            // Update status to IN_PROGRESS
            audioChunkDao.updateTranscriptionStatus(chunk.id, TranscriptionStatus.IN_PROGRESS.name)
            
            // Create multipart file
            val file = File(chunk.filePath)
            if (!file.exists()) {
                throw IllegalStateException("Audio chunk not found: ${chunk.filePath}")
            }
            val mediaType = when (file.extension.lowercase()) {
                "wav" -> "audio/wav"
                "mp3" -> "audio/mpeg"
                else -> "audio/m4a"
            }
            val requestFile = file.asRequestBody(mediaType.toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("file", file.name, requestFile)
            
            val key = BuildConfig.OPENAI_API_KEY
            val useRealApi = key.isNotBlank() && !key.contains("your_openai_key_here", ignoreCase = true)
            val response = if (useRealApi) {
                val model = "whisper-1".toRequestBody("text/plain".toMediaType())
                openAITranscriptionService.transcribeAudio(body, model)
            } else {
                mockTranscriptionService.transcribeAudio(body)
            }
            
            // Create transcript
            val transcript = Transcript(
                id = UUID.randomUUID().toString(),
                meetingId = chunk.meetingId,
                chunkId = chunk.id,
                chunkSequence = chunk.sequenceNumber,
                text = response.text,
                language = response.language,
                confidence = response.confidence,
                timestamp = System.currentTimeMillis()
            )
            
            // Save transcript
            transcriptDao.insertTranscript(transcript.toEntity())
            
            // Update chunk status to COMPLETED
            audioChunkDao.updateTranscriptionStatus(chunk.id, TranscriptionStatus.COMPLETED.name)
            
            Result.success(transcript)
        } catch (e: Exception) {
            // Retry logic with exponential backoff
            var retryCount = chunk.retryCount
            if (retryCount < 3) {
                retryCount++
                val delayMs = (1000L * (1 shl (retryCount - 1))) // 1s, 2s, 4s
                delay(delayMs)
                
                val updatedChunk = chunk.copy(retryCount = retryCount)
                audioChunkDao.updateChunk(updatedChunk.toEntity())
                
                return transcribeChunk(updatedChunk)
            } else {
                // Mark as FAILED after 3 retries
                audioChunkDao.updateChunk(
                    chunk.copy(
                        transcriptionStatus = TranscriptionStatus.FAILED,
                        retryCount = retryCount,
                        errorMessage = e.message
                    ).toEntity()
                )
                Result.failure(e)
            }
        }
    }
    
    override suspend fun retryFailedTranscriptions(meetingId: String): Result<Unit> {
        return try {
            // Requirement: retry transcribing ALL audio if any failure occurs.
            transcriptDao.deleteTranscriptsForMeeting(meetingId)
            val allChunks = audioChunkDao.getAllChunksForMeeting(meetingId)
            allChunks.forEach { entity ->
                audioChunkDao.updateChunk(
                    entity.copy(
                        transcriptionStatus = TranscriptionStatus.PENDING.name,
                        retryCount = 0,
                        errorMessage = null
                    )
                )
            }

            allChunks.forEach { entity ->
                val chunk = entity.toDomain().copy(
                    transcriptionStatus = TranscriptionStatus.PENDING,
                    retryCount = 0,
                    errorMessage = null
                )
                transcribeChunk(chunk).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override fun getTranscriptsForMeeting(meetingId: String): Flow<List<Transcript>> {
        return transcriptDao.getTranscriptsForMeeting(meetingId).map { entities ->
            entities.map { it.toDomain() }
        }
    }
}
