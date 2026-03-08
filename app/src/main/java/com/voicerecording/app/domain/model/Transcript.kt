package com.voicerecording.app.domain.model

data class Transcript(
    val id: String,
    val meetingId: String,
    val chunkId: String,
    val chunkSequence: Int,
    val text: String,
    val language: String?,
    val confidence: Float?,
    val timestamp: Long
)
