package com.voicerecording.app.data.remote.model

data class OpenAIChatRequest(
    val model: String,
    val messages: List<OpenAIChatMessage>,
    val temperature: Double = 0.2,
    val response_format: Map<String, String>? = mapOf("type" to "json_object")
)

data class OpenAIChatMessage(
    val role: String,
    val content: String
)

data class OpenAIChatResponse(
    val choices: List<OpenAIChoice> = emptyList()
)

data class OpenAIChoice(
    val message: OpenAIChoiceMessage? = null
)

data class OpenAIChoiceMessage(
    val content: String? = null
)
