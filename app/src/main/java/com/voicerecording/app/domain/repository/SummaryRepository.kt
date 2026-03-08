package com.voicerecording.app.domain.repository

import com.voicerecording.app.domain.model.Summary
import kotlinx.coroutines.flow.Flow

interface SummaryRepository {
    suspend fun generateSummary(meetingId: String): Result<Unit>
    fun observeSummary(meetingId: String): Flow<Summary?>
    suspend fun retrySummaryGeneration(meetingId: String): Result<Unit>
}
