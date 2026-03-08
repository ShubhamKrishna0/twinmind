package com.voicerecording.app.presentation.model

data class PostMeetingUiState(
    val meetingId: String = "",
    val status: RecordingStatus = RecordingStatus.STOPPED,
    val timer: String = "00:00",
    val transcript: String = "",
    val summary: SummaryUi? = null,
    val errorMessage: String? = null,
    val isTranscribing: Boolean = false,
    val isSummarizing: Boolean = false
)

enum class RecordingStatus {
    RECORDING,
    PAUSED_PHONE_CALL,
    PAUSED_AUDIO_FOCUS,
    STOPPED,
    ERROR
}
