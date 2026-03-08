package com.voicerecording.app.data.remote.api

import com.voicerecording.app.data.remote.model.SummaryChunk
import kotlinx.coroutines.flow.Flow
import retrofit2.http.Body
import retrofit2.http.POST

interface LLMApiService {
    
    @POST("v1/generate")
    suspend fun generateSummary(
        @Body prompt: Map<String, String>
    ): Map<String, Any>
}
