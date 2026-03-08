package com.voicerecording.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.voicerecording.app.data.local.dao.AudioChunkDao
import com.voicerecording.app.data.local.dao.MeetingSessionDao
import com.voicerecording.app.data.mapper.toDomain
import com.voicerecording.app.domain.model.SessionStatus
import com.voicerecording.app.domain.repository.TranscriptionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class TranscriptionWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val transcriptionRepository: TranscriptionRepository,
    private val audioChunkDao: AudioChunkDao,
    private val meetingSessionDao: MeetingSessionDao
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result {
        val chunkId = inputData.getString(KEY_CHUNK_ID) ?: return Result.failure()
        
        return try {
            val chunkEntity = audioChunkDao.getChunkById(chunkId)
            if (chunkEntity == null) {
                return Result.failure()
            }
            
            val chunk = chunkEntity.toDomain()
            val result = transcriptionRepository.transcribeChunk(chunk)
            
            if (result.isSuccess) {
                maybeEnqueueSummary(meetingId = chunk.meetingId)
                Result.success()
            } else {
                Result.failure()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private suspend fun maybeEnqueueSummary(meetingId: String) {
        val unfinished = audioChunkDao.countUnfinishedChunks(meetingId)
        if (unfinished > 0) return

        val session = meetingSessionDao.getMeetingById(meetingId).first()?.toDomain() ?: return
        if (session.status != SessionStatus.STOPPED) return

        val summaryWork = OneTimeWorkRequestBuilder<SummaryGenerationWorker>()
            .setInputData(
                Data.Builder()
                    .putString(SummaryGenerationWorker.KEY_MEETING_ID, meetingId)
                    .build()
            )
            .build()
        WorkManager.getInstance(applicationContext).enqueueUniqueWork(
            "summary_$meetingId",
            ExistingWorkPolicy.KEEP,
            summaryWork
        )
    }

    companion object {
        const val KEY_CHUNK_ID = "chunk_id"
        const val KEY_MEETING_ID = "meeting_id"
    }
}
