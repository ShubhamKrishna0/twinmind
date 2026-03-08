package com.voicerecording.app.data.remote.api

import com.voicerecording.app.data.remote.model.TranscriptionResponse
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

/**
 * Google Gemini 2.5 Flash API service for transcription
 * Base URL: https://generativelanguage.googleapis.com/v1beta/
 */
interface GeminiTranscriptionService {
    
    @Multipart
    @POST("models/gemini-2.5-flash:generateContent")
    suspend fun transcribeAudio(
        @Part file: MultipartBody.Part
    ): Map<String, Any>
}
