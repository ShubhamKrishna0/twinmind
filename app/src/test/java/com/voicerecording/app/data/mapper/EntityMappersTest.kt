package com.voicerecording.app.data.mapper

import com.voicerecording.app.data.local.entity.MeetingSessionEntity
import com.voicerecording.app.domain.model.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class EntityMappersTest {
    
    @Test
    fun `meetingSessionEntity toDomain maps correctly`() {
        val entity = MeetingSessionEntity(
            id = "test-id",
            timestamp = 1000L,
            duration = 5000L,
            status = "RECORDING",
            pauseReason = null,
            title = "Test Meeting",
            lastUpdated = 2000L
        )
        
        val domain = entity.toDomain()
        
        assertEquals("test-id", domain.id)
        assertEquals(1000L, domain.timestamp)
        assertEquals(5000L, domain.duration)
        assertEquals(SessionStatus.RECORDING, domain.status)
        assertEquals(null, domain.pauseReason)
        assertEquals("Test Meeting", domain.title)
        assertEquals(2000L, domain.lastUpdated)
    }
    
    @Test
    fun `meetingSession toEntity maps correctly`() {
        val domain = com.voicerecording.app.domain.model.MeetingSession(
            id = "test-id",
            timestamp = 1000L,
            duration = 5000L,
            status = SessionStatus.RECORDING,
            pauseReason = null,
            title = "Test Meeting",
            lastUpdated = 2000L
        )
        
        val entity = domain.toEntity()
        
        assertEquals("test-id", entity.id)
        assertEquals(1000L, entity.timestamp)
        assertEquals(5000L, entity.duration)
        assertEquals("RECORDING", entity.status)
        assertEquals(null, entity.pauseReason)
        assertEquals("Test Meeting", entity.title)
        assertEquals(2000L, entity.lastUpdated)
    }
}
