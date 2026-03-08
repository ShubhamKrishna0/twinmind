package com.voicerecording.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.voicerecording.app.data.local.dao.*
import com.voicerecording.app.data.local.entity.*

@Database(
    entities = [
        MeetingSessionEntity::class,
        AudioChunkEntity::class,
        TranscriptEntity::class,
        SummaryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    
    abstract fun meetingSessionDao(): MeetingSessionDao
    abstract fun audioChunkDao(): AudioChunkDao
    abstract fun transcriptDao(): TranscriptDao
    abstract fun summaryDao(): SummaryDao
    
    companion object {
        const val DATABASE_NAME = "voice_recording_db"
    }
}
