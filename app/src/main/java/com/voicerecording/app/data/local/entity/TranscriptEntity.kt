package com.voicerecording.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "transcripts",
    foreignKeys = [
        ForeignKey(
            entity = MeetingSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["meetingId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AudioChunkEntity::class,
            parentColumns = ["id"],
            childColumns = ["chunkId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("meetingId"), Index("chunkId"), Index("chunkSequence")]
)
data class TranscriptEntity(
    @PrimaryKey 
    val id: String = UUID.randomUUID().toString(),
    val meetingId: String,
    val chunkId: String,
    val chunkSequence: Int,
    val text: String,
    val language: String?,
    val confidence: Float?,
    val timestamp: Long
)
