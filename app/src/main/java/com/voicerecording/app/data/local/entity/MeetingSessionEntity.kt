package com.voicerecording.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "meeting_sessions")
data class MeetingSessionEntity(
    @PrimaryKey 
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long,
    val duration: Long,
    val status: String, // RECORDING, PAUSED, STOPPED, ERROR
    val pauseReason: String?, // PHONE_CALL, AUDIO_FOCUS, null
    val title: String?,
    val lastUpdated: Long
)
