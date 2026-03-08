package com.voicerecording.app.presentation.mapper

import com.voicerecording.app.domain.model.*
import com.voicerecording.app.presentation.model.*
import java.text.SimpleDateFormat
import java.util.*

// Domain to UI mappers
fun MeetingSession.toUi(): MeetingSessionUi {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault())
    val durationMinutes = duration / 60000
    val durationSeconds = (duration % 60000) / 1000

    return MeetingSessionUi(
        id = id,
        title = title ?: "Untitled Meeting",
        date = dateFormat.format(Date(timestamp)),
        duration = String.format("%02d:%02d", durationMinutes, durationSeconds),
        status = status.name
    )
}

fun Summary.toUi(): SummaryUi {
    return SummaryUi(
        title = title ?: "",
        summary = summaryText ?: "",
        actionItems = actionItems,
        keyPoints = keyPoints
    )
}

fun SessionStatus.toRecordingStatus(): RecordingStatus {
    return when (this) {
        SessionStatus.RECORDING -> RecordingStatus.RECORDING
        SessionStatus.PAUSED -> RecordingStatus.PAUSED_AUDIO_FOCUS
        SessionStatus.STOPPED -> RecordingStatus.STOPPED
        SessionStatus.ERROR -> RecordingStatus.ERROR
    }
}

fun PauseReason.toRecordingStatus(): RecordingStatus {
    return when (this) {
        PauseReason.PHONE_CALL -> RecordingStatus.PAUSED_PHONE_CALL
        PauseReason.AUDIO_FOCUS -> RecordingStatus.PAUSED_AUDIO_FOCUS
    }
}

fun Long.toTimerString(): String {
    val minutes = this / 60000
    val seconds = (this % 60000) / 1000
    return String.format("%02d:%02d", minutes, seconds)
}

