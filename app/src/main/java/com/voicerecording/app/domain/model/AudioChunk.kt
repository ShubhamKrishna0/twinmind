package com.voicerecording.app.domain.model

data class AudioChunk(
    val id: String,
    val meetingId: String,
    val sequenceNumber: Int,
    val timestamp: Long,
    val duration: Long,
    val filePath: String,
    val transcriptionStatus: TranscriptionStatus,
    val retryCount: Int,
    val errorMessage: String?
)

enum class TranscriptionStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    FAILED
}
