package com.voicerecording.app.domain.model

data class MeetingState(
    val session: MeetingSession,
    val chunks: List<AudioChunk>,
    val transcripts: List<Transcript>,
    val summary: Summary?
)
