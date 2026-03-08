package com.voicerecording.app.domain.model

data class MeetingSession(
    val id: String,
    val timestamp: Long,
    val duration: Long,
    val status: SessionStatus,
    val pauseReason: PauseReason?,
    val title: String?,
    val lastUpdated: Long
)

enum class SessionStatus {
    RECORDING,
    PAUSED,
    STOPPED,
    ERROR
}

enum class PauseReason {
    PHONE_CALL,
    AUDIO_FOCUS
}
