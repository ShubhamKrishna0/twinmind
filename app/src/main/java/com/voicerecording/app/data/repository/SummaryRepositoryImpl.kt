package com.voicerecording.app.data.repository

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.voicerecording.app.BuildConfig
import com.voicerecording.app.data.local.dao.SummaryDao
import com.voicerecording.app.data.local.dao.TranscriptDao
import com.voicerecording.app.data.mapper.toDomain
import com.voicerecording.app.data.mapper.toEntity
import com.voicerecording.app.data.remote.api.MockLLMService
import com.voicerecording.app.data.remote.api.OpenAILlmService
import com.voicerecording.app.data.remote.model.OpenAIChatMessage
import com.voicerecording.app.data.remote.model.OpenAIChatRequest
import com.voicerecording.app.domain.model.Summary
import com.voicerecording.app.domain.model.SummaryStatus
import com.voicerecording.app.domain.repository.SummaryRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.util.UUID
import javax.inject.Inject

class SummaryRepositoryImpl @Inject constructor(
    private val summaryDao: SummaryDao,
    private val transcriptDao: TranscriptDao,
    private val mockLLMService: MockLLMService,
    private val openAILlmService: OpenAILlmService
) : SummaryRepository {
    
    private val gson = Gson()
    
    override suspend fun generateSummary(meetingId: String): Result<Unit> {
        return try {
            // Get all transcripts
            val transcripts = transcriptDao.getTranscriptsForMeeting(meetingId).first()
            val fullTranscript = transcripts.joinToString(" ") { it.text }
            if (fullTranscript.isBlank()) {
                throw IllegalStateException("Cannot generate summary before transcript is available")
            }
            
            // Create initial summary entity
            val summary = Summary(
                id = UUID.randomUUID().toString(),
                meetingId = meetingId,
                title = null,
                summaryText = null,
                actionItems = emptyList(),
                keyPoints = emptyList(),
                status = SummaryStatus.GENERATING,
                errorMessage = null,
                timestamp = System.currentTimeMillis()
            )
            summaryDao.insertOrUpdateSummary(summary.toEntity())
            
            val response = generateStructuredSummary(fullTranscript)
            
            // Update summary incrementally to support streaming-like UI updates.
            response["title"]?.let {
                summaryDao.updateTitle(meetingId, it.toString())
                delay(200)
            }
            
            response["summary"]?.let {
                summaryDao.updateSummaryText(meetingId, it.toString())
                delay(200)
            }
            
            response["actionItems"]?.let {
                @Suppress("UNCHECKED_CAST")
                val items = it as? List<String> ?: emptyList()
                summaryDao.updateActionItems(meetingId, gson.toJson(items))
                delay(200)
            }
            
            response["keyPoints"]?.let {
                @Suppress("UNCHECKED_CAST")
                val points = it as? List<String> ?: emptyList()
                summaryDao.updateKeyPoints(meetingId, gson.toJson(points))
            }
            
            // Mark as completed
            summaryDao.updateStatusWithError(meetingId, SummaryStatus.COMPLETED.name, null)
            
            Result.success(Unit)
        } catch (e: Exception) {
            // Mark as failed
            summaryDao.updateStatusWithError(meetingId, SummaryStatus.FAILED.name, buildErrorMessage(e))
            Result.failure(e)
        }
    }
    
    override fun observeSummary(meetingId: String): Flow<Summary?> {
        return summaryDao.getSummaryForMeeting(meetingId).map { it?.toDomain() }
    }
    
    override suspend fun retrySummaryGeneration(meetingId: String): Result<Unit> {
        return generateSummary(meetingId)
    }

    private suspend fun generateStructuredSummary(transcript: String): Map<String, Any> {
        val key = BuildConfig.OPENAI_API_KEY
        val useRealApi = key.isNotBlank() && !key.contains("your_openai_key_here", ignoreCase = true)
        if (!useRealApi) {
            return mockLLMService.generateSummary(transcript)
        }

        val prompt = """
            Summarize this meeting transcript and return ONLY JSON with this exact schema:
            {
              "title": "string",
              "summary": "string",
              "actionItems": ["string"],
              "keyPoints": ["string"]
            }
            Rules:
            - title: max 12 words
            - summary: 3-6 clear sentences
            - actionItems: 3-7 concrete, imperative tasks
            - keyPoints: 4-8 concise bullets capturing decisions/facts
            - no markdown, no extra keys, valid JSON only
            Transcript:
            $transcript
        """.trimIndent()

        val response = openAILlmService.generateSummary(
            OpenAIChatRequest(
                model = "gpt-4o-mini",
                messages = listOf(
                    OpenAIChatMessage(role = "system", content = "You are a meeting summarizer."),
                    OpenAIChatMessage(role = "user", content = prompt)
                )
            )
        )

        val content = response.choices.firstOrNull()?.message?.content?.trim().orEmpty()
        if (content.isBlank()) {
            throw IllegalStateException("LLM returned an empty summary response")
        }

        val parsed = try {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson(content, Map::class.java) as Map<String, Any>
        } catch (_: Exception) {
            val json = JsonParser.parseString(content)
            @Suppress("UNCHECKED_CAST")
            gson.fromJson(json, Map::class.java) as Map<String, Any>
        }

        val title = parsed["title"]?.toString()?.trim().orEmpty().ifBlank { "Meeting Summary" }
        val summary = parsed["summary"]?.toString()?.trim().orEmpty().ifBlank {
            "Summary could not be parsed fully from model output."
        }
        val actionItems = (parsed["actionItems"] as? List<*>)?.map { it.toString().trim() }?.filter { it.isNotBlank() } ?: emptyList()
        val keyPoints = (parsed["keyPoints"] as? List<*>)?.map { it.toString().trim() }?.filter { it.isNotBlank() } ?: emptyList()

        return mapOf(
            "title" to title,
            "summary" to summary,
            "actionItems" to actionItems,
            "keyPoints" to keyPoints
        )
    }

    private fun buildErrorMessage(error: Throwable): String {
        return when (error) {
            is HttpException -> "Summary API failed (${error.code()}). Tap Retry."
            is IllegalStateException -> error.message ?: "Summary generation failed."
            else -> "Unable to generate summary. Check network and tap Retry."
        }
    }
}
