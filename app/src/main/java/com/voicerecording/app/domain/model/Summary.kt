package com.voicerecording.app.domain.model

data class Summary(
    val id: String,
    val meetingId: String,
    val title: String?,
    val summaryText: String?,
    val actionItems: List<String>,
    val keyPoints: List<String>,
    val status: SummaryStatus,
    val errorMessage: String?,
    val timestamp: Long
)

enum class SummaryStatus {
    GENERATING,
    COMPLETED,
    FAILED
}
