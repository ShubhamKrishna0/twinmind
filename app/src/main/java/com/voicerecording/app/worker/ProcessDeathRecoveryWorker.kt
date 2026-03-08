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
import com.voicerecording.app.domain.model.SessionStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ProcessDeathRecoveryWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val meetingSessionDao: MeetingSessionDao,
    private val audioChunkDao: AudioChunkDao
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result {
        return try {
            // Find incomplete sessions (status = RECORDING)
            val incompleteSessions = meetingSessionDao.getIncompleteSessions()
            
            incompleteSessions.forEach { sessionEntity ->
                // Update session status to STOPPED
                meetingSessionDao.updateStatus(sessionEntity.id, SessionStatus.STOPPED.name)
                meetingSessionDao.updatePauseReason(sessionEntity.id, null)
                
                // Get pending chunks for this session
                val pendingChunks = audioChunkDao.getAllChunksForMeeting(sessionEntity.id)
                    .filter { it.transcriptionStatus != "COMPLETED" }
                
                // Resume transcription for pending chunks
                pendingChunks.forEach { chunkEntity ->
                    val request = OneTimeWorkRequestBuilder<TranscriptionWorker>()
                        .setInputData(
                            Data.Builder()
                                .putString(TranscriptionWorker.KEY_CHUNK_ID, chunkEntity.id)
                                .build()
                        )
                        .build()
                    WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                        "transcribe_${chunkEntity.id}",
                        ExistingWorkPolicy.REPLACE,
                        request
                    )
                }
            }
            
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
