package com.voicerecording.app.data.remote.model

data class SummaryPrompt(
    val transcript: String,
    val instructions: String = """
        Analyze the following meeting transcript and provide:
        1. A concise title (max 10 words)
        2. A summary paragraph (3-5 sentences)
        3. Action items (bullet points)
        4. Key points (bullet points)
        
        Format your response as JSON with keys: title, summary, actionItems, keyPoints
    """.trimIndent()
)
