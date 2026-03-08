package com.voicerecording.app.data.remote.api

import com.voicerecording.app.data.remote.model.TranscriptionResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

/**
 * OpenAI Whisper API service for real transcription
 * Base URL: https://api.openai.com/v1/
 */
interface OpenAITranscriptionService {
    
    @Multipart
    @POST("audio/transcriptions")
    suspend fun transcribeAudio(
        @Part file: MultipartBody.Part,
        @Part("model") model: RequestBody
    ): TranscriptionResponse
}
