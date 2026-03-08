package com.voicerecording.app.data.remote.model

import okhttp3.MultipartBody

data class TranscriptionRequest(
    val audioFile: MultipartBody.Part,
    val model: String = "whisper-1",
    val language: String? = null
)
