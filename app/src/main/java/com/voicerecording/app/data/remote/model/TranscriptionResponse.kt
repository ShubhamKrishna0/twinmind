package com.voicerecording.app.data.remote.model

data class TranscriptionResponse(
    val text: String,
    val language: String?,
    val confidence: Float?
)
