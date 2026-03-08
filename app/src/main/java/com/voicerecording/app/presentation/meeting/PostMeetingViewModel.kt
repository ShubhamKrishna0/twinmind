package com.voicerecording.app.presentation.meeting

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.voicerecording.app.domain.model.SessionStatus
import com.voicerecording.app.domain.repository.MeetingRepository
import com.voicerecording.app.domain.repository.SummaryRepository
import com.voicerecording.app.domain.repository.TranscriptionRepository
import com.voicerecording.app.presentation.mapper.toRecordingStatus
import com.voicerecording.app.presentation.mapper.toTimerString
import com.voicerecording.app.presentation.mapper.toUi
import com.voicerecording.app.presentation.model.PostMeetingUiState
import com.voicerecording.app.service.RecordingService
import com.voicerecording.app.worker.SummaryGenerationWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PostMeetingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val meetingRepository: MeetingRepository,
    private val transcriptionRepository: TranscriptionRepository,
    private val summaryRepository: SummaryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val currentMeetingId = MutableStateFlow(
        (savedStateHandle.get<String>("meetingId") ?: "").takeIf { it != "new" } ?: ""
    )
    
    private val _uiState = MutableStateFlow(PostMeetingUiState())
    val uiState: StateFlow<PostMeetingUiState> = _uiState.asStateFlow()
    
    init {
        observeMeetingState()
    }
    
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeMeetingState() {
        viewModelScope.launch {
            currentMeetingId
                .filter { it.isNotEmpty() }
                .flatMapLatest { meetingId -> meetingRepository.observeMeetingState(meetingId) }
                .collect { state ->
                val recordingStatus = state.session.pauseReason?.toRecordingStatus()
                    ?: state.session.status.toRecordingStatus()
                
                _uiState.value = PostMeetingUiState(
                    meetingId = state.session.id,
                    status = recordingStatus,
                    timer = state.session.duration.toTimerString(),
                    transcript = state.transcripts.joinToString(" ") { it.text },
                    summary = state.summary?.toUi(),
                    errorMessage = state.summary?.errorMessage
                        ?: state.chunks.firstOrNull { it.transcriptionStatus.name == "FAILED" }?.errorMessage,
                    isTranscribing = state.chunks.any { it.transcriptionStatus.name == "IN_PROGRESS" },
                    isSummarizing = state.summary?.status?.name == "GENERATING"
                )
            }
        }
    }
    
    fun onRecordClick() {
        viewModelScope.launch {
            val activeMeetingId = currentMeetingId.value.ifEmpty {
                meetingRepository.createMeeting().id.also { createdId ->
                    currentMeetingId.value = createdId
                }
            }

            val intent = Intent(context, RecordingService::class.java).apply {
                action = RecordingService.ACTION_START_RECORDING
                putExtra(RecordingService.EXTRA_MEETING_ID, activeMeetingId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
    
    fun onStopClick() {
        viewModelScope.launch {
            val meetingId = currentMeetingId.value
            if (meetingId.isEmpty()) return@launch
            val intent = Intent(context, RecordingService::class.java).apply {
                action = RecordingService.ACTION_STOP_RECORDING
            }
            context.startService(intent)
            meetingRepository.updateMeetingStatus(meetingId, SessionStatus.STOPPED)
        }
    }
    
    fun onResumeClick() {
        viewModelScope.launch {
            val meetingId = currentMeetingId.value
            if (meetingId.isEmpty()) return@launch
            val intent = Intent(context, RecordingService::class.java).apply {
                action = RecordingService.ACTION_RESUME_RECORDING
            }
            context.startService(intent)
            meetingRepository.updateMeetingStatus(meetingId, SessionStatus.RECORDING)
        }
    }
    
    fun onRetryTranscriptionClick() {
        viewModelScope.launch {
            val meetingId = currentMeetingId.value
            if (meetingId.isEmpty()) return@launch
            transcriptionRepository.retryFailedTranscriptions(meetingId)
        }
    }
    
    fun onRetrySummaryClick() {
        viewModelScope.launch {
            val meetingId = currentMeetingId.value
            if (meetingId.isEmpty()) return@launch
            summaryRepository.retrySummaryGeneration(meetingId)
        }
    }

    fun onGenerateSummaryClick() {
        val meetingId = currentMeetingId.value
        if (meetingId.isEmpty()) return

        // Trigger immediately for responsive UX.
        viewModelScope.launch {
            summaryRepository.retrySummaryGeneration(meetingId)
        }

        // Keep background worker as resilience path if app is killed mid-generation.
        val summaryWork = OneTimeWorkRequestBuilder<SummaryGenerationWorker>()
            .setInputData(
                Data.Builder()
                    .putString(SummaryGenerationWorker.KEY_MEETING_ID, meetingId)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "summary_$meetingId",
            ExistingWorkPolicy.REPLACE,
            summaryWork
        )
    }
}
