package com.voicerecording.app.data.mapper

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.voicerecording.app.data.local.entity.*
import com.voicerecording.app.domain.model.*

// Entity to Domain mappers
fun MeetingSessionEntity.toDomain(): MeetingSession {
    return MeetingSession(
        id = id,
        timestamp = timestamp,
        duration = duration,
        status = SessionStatus.valueOf(status),
        pauseReason = pauseReason?.let { PauseReason.valueOf(it) },
        title = title,
        lastUpdated = lastUpdated
    )
}

fun AudioChunkEntity.toDomain(): AudioChunk {
    return AudioChunk(
        id = id,
        meetingId = meetingId,
        sequenceNumber = sequenceNumber,
        timestamp = timestamp,
        duration = duration,
        filePath = filePath,
        transcriptionStatus = TranscriptionStatus.valueOf(transcriptionStatus),
        retryCount = retryCount,
        errorMessage = errorMessage
    )
}

fun TranscriptEntity.toDomain(): Transcript {
    return Transcript(
        id = id,
        meetingId = meetingId,
        chunkId = chunkId,
        chunkSequence = chunkSequence,
        text = text,
        language = language,
        confidence = confidence,
        timestamp = timestamp
    )
}

fun SummaryEntity.toDomain(): Summary {
    val gson = Gson()
    val listType = object : TypeToken<List<String>>() {}.type
    
    return Summary(
        id = id,
        meetingId = meetingId,
        title = title,
        summaryText = summaryText,
        actionItems = actionItems?.let { gson.fromJson(it, listType) } ?: emptyList(),
        keyPoints = keyPoints?.let { gson.fromJson(it, listType) } ?: emptyList(),
        status = SummaryStatus.valueOf(status),
        errorMessage = errorMessage,
        timestamp = timestamp
    )
}

// Domain to Entity mappers
fun MeetingSession.toEntity(): MeetingSessionEntity {
    return MeetingSessionEntity(
        id = id,
        timestamp = timestamp,
        duration = duration,
        status = status.name,
        pauseReason = pauseReason?.name,
        title = title,
        lastUpdated = lastUpdated
    )
}

fun AudioChunk.toEntity(): AudioChunkEntity {
    return AudioChunkEntity(
        id = id,
        meetingId = meetingId,
        sequenceNumber = sequenceNumber,
        timestamp = timestamp,
        duration = duration,
        filePath = filePath,
        transcriptionStatus = transcriptionStatus.name,
        retryCount = retryCount,
        errorMessage = errorMessage
    )
}

fun Transcript.toEntity(): TranscriptEntity {
    return TranscriptEntity(
        id = id,
        meetingId = meetingId,
        chunkId = chunkId,
        chunkSequence = chunkSequence,
        text = text,
        language = language,
        confidence = confidence,
        timestamp = timestamp
    )
}

fun Summary.toEntity(): SummaryEntity {
    val gson = Gson()
    
    return SummaryEntity(
        id = id,
        meetingId = meetingId,
        title = title,
        summaryText = summaryText,
        actionItems = if (actionItems.isNotEmpty()) gson.toJson(actionItems) else null,
        keyPoints = if (keyPoints.isNotEmpty()) gson.toJson(keyPoints) else null,
        status = status.name,
        errorMessage = errorMessage,
        timestamp = timestamp
    )
}
