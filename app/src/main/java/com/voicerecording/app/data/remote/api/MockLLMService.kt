package com.voicerecording.app.data.remote.api

import kotlinx.coroutines.delay
import javax.inject.Inject

/**
 * Mock implementation for testing without real API
 */
class MockLLMService @Inject constructor() {
    
    suspend fun generateSummary(transcript: String): Map<String, Any> {
        // Simulate API delay
        delay(2000)
        val transcriptPreview = transcript.take(120)
        
        return mapOf(
            "title" to "Meeting Summary (${transcript.length} chars)",
            "summary" to "Mock summary generated from transcript: $transcriptPreview",
            "actionItems" to listOf(
                "Follow up on project timeline",
                "Schedule next meeting",
                "Review documentation"
            ),
            "keyPoints" to listOf(
                "Project is on track",
                "Team collaboration is strong",
                "Next milestone in 2 weeks"
            )
        )
    }
}
