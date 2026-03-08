package com.voicerecording.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "audio_chunks",
    foreignKeys = [
        ForeignKey(
            entity = MeetingSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["meetingId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("meetingId"), Index("sequenceNumber")]
)
data class AudioChunkEntity(
    @PrimaryKey 
    val id: String = UUID.randomUUID().toString(),
    val meetingId: String,
    val sequenceNumber: Int,
    val timestamp: Long,
    val duration: Long,
    val filePath: String,
    val transcriptionStatus: String, // PENDING, IN_PROGRESS, COMPLETED, FAILED
    val retryCount: Int = 0,
    val errorMessage: String?
)
