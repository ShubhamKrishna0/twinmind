package com.voicerecording.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "summaries",
    foreignKeys = [
        ForeignKey(
            entity = MeetingSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["meetingId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("meetingId")]
)
data class SummaryEntity(
    @PrimaryKey 
    val id: String = UUID.randomUUID().toString(),
    val meetingId: String,
    val title: String?,
    val summaryText: String?,
    val actionItems: String?, // JSON array
    val keyPoints: String?, // JSON array
    val status: String, // GENERATING, COMPLETED, FAILED
    val errorMessage: String?,
    val timestamp: Long
)
