package com.voicerecording.app.data.remote.api

import com.voicerecording.app.data.remote.model.TranscriptionResponse
import kotlinx.coroutines.delay
import okhttp3.MultipartBody
import javax.inject.Inject

/**
 * Mock implementation for testing without real API
 */
class MockTranscriptionService @Inject constructor() {
    
    suspend fun transcribeAudio(file: MultipartBody.Part): TranscriptionResponse {
        // Simulate API delay
        delay(1000)
        val sourceName = file.headers?.get("Content-Disposition") ?: "audio chunk"
        
        return TranscriptionResponse(
            text = "This is a mock transcription of $sourceName. " +
                   "In a real implementation, this would be the actual transcribed text from the audio file.",
            language = "en",
            confidence = 0.95f
        )
    }
}
