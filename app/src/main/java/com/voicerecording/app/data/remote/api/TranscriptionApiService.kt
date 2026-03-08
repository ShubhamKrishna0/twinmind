package com.voicerecording.app.data.remote.api

import com.voicerecording.app.data.remote.model.TranscriptionResponse
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface TranscriptionApiService {
    
    @Multipart
    @POST("v1/audio/transcriptions")
    suspend fun transcribeAudio(
        @Part file: MultipartBody.Part,
        @Part("model") model: String = "whisper-1"
    ): TranscriptionResponse
}
