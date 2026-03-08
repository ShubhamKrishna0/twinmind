package com.voicerecording.app.presentation.model

data class SummaryUi(
    val title: String,
    val summary: String,
    val actionItems: List<String>,
    val keyPoints: List<String>
)
