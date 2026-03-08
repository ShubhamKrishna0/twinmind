package com.voicerecording.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voicerecording.app.domain.repository.MeetingRepository
import com.voicerecording.app.presentation.mapper.toUi
import com.voicerecording.app.presentation.model.DashboardUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val meetingRepository: MeetingRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()
    
    init {
        loadMeetings()
    }
    
    private fun loadMeetings() {
        viewModelScope.launch {
            meetingRepository.getAllMeetings()
                .map { meetings ->
                    DashboardUiState(
                        meetings = meetings.map { it.toUi() },
                        isLoading = false
                    )
                }
                .collect { state ->
                    _uiState.value = state
                }
        }
    }
    
    fun onMeetingClick(@Suppress("UNUSED_PARAMETER") meetingId: String) {
        // Navigation will be handled by the UI
    }
    
    fun onNewRecordingClick() {
        // Navigation will be handled by the UI
    }
}
