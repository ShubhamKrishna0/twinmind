package com.voicerecording.app.presentation.model

data class DashboardUiState(
    val meetings: List<MeetingSessionUi> = emptyList(),
    val isLoading: Boolean = false
)

data class MeetingSessionUi(
    val id: String,
    val title: String,
    val date: String,
    val duration: String,
    val status: String
)
