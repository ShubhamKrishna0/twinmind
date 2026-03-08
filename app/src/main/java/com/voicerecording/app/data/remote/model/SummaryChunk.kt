package com.voicerecording.app.data.remote.model

data class SummaryChunk(
    val section: SummarySection,
    val content: String,
    val isComplete: Boolean
)

enum class SummarySection {
    TITLE,
    SUMMARY,
    ACTION_ITEMS,
    KEY_POINTS
}
