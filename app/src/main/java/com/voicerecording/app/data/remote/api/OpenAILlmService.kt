package com.voicerecording.app.data.remote.api

import com.voicerecording.app.data.remote.model.OpenAIChatRequest
import com.voicerecording.app.data.remote.model.OpenAIChatResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface OpenAILlmService {
    @POST("chat/completions")
    suspend fun generateSummary(@Body request: OpenAIChatRequest): OpenAIChatResponse
}
