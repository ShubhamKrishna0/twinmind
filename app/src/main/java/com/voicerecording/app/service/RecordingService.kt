package com.voicerecording.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.app.Service
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.voicerecording.app.R
import com.voicerecording.app.data.local.dao.AudioChunkDao
import com.voicerecording.app.data.local.dao.MeetingSessionDao
import com.voicerecording.app.data.local.entity.AudioChunkEntity
import com.voicerecording.app.data.mapper.toDomain
import com.voicerecording.app.domain.model.PauseReason
import com.voicerecording.app.domain.model.SessionStatus
import com.voicerecording.app.domain.model.TranscriptionStatus
import com.voicerecording.app.domain.repository.TranscriptionRepository
import com.voicerecording.app.worker.ProcessDeathRecoveryWorker
import com.voicerecording.app.worker.TranscriptionWorker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class RecordingService : Service() {
    
    @Inject lateinit var audioCaptureManager: AudioCaptureManager
    @Inject lateinit var audioFocusManager: AudioFocusManager
    @Inject lateinit var phoneStateMonitor: PhoneStateMonitor
    @Inject lateinit var storageMonitor: StorageMonitor
    @Inject lateinit var meetingSessionDao: MeetingSessionDao
    @Inject lateinit var audioChunkDao: AudioChunkDao
    @Inject lateinit var transcriptionRepository: TranscriptionRepository
    
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var currentMeetingId: String? = null
    private var startTime: Long = 0
    private var isPaused = false
    private var pauseReason: PauseReason? = null
    private var timerJob: Job? = null
    private var storageJob: Job? = null
    private var silenceDetectionJob: Job? = null
    private var silenceStartMillis: Long? = null
    
    private val CHANNEL_ID = "recording_channel"
    private val NOTIFICATION_ID = 1

    private val headsetReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_HEADSET_PLUG,
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                    updateNotification("Audio source changed - continuing recording")
                }
            }
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            if (addedDevices.isNotEmpty()) {
                updateNotification("Audio source changed - continuing recording")
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            if (removedDevices.isNotEmpty()) {
                updateNotification("Audio source changed - continuing recording")
            }
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        registerAudioSourceMonitors()
        setupMonitoring()
        observeCompletedChunks()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_RECORDING -> {
                val meetingId = intent.getStringExtra(EXTRA_MEETING_ID)
                if (meetingId != null) {
                    startRecording(meetingId)
                }
            }
            ACTION_STOP_RECORDING -> stopRecording()
            ACTION_PAUSE_RECORDING -> pauseRecording(PauseReason.AUDIO_FOCUS)
            ACTION_RESUME_RECORDING -> resumeRecording()
        }
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    private fun setupMonitoring() {
        // Monitor phone state
        phoneStateMonitor.startMonitoring()
        phoneStateMonitor.phoneState.onEach { state ->
            when (state) {
                PhoneState.RINGING, PhoneState.OFF_HOOK -> {
                    if (!isPaused) {
                        pauseRecording(PauseReason.PHONE_CALL)
                    }
                }
                PhoneState.IDLE -> {
                    if (isPaused && pauseReason == PauseReason.PHONE_CALL) {
                        resumeRecording()
                    }
                }
            }
        }.launchIn(serviceScope)
        
        // Monitor audio focus
        audioFocusManager.audioFocusState.onEach { state ->
            when (state) {
                AudioFocusState.LOST, AudioFocusState.LOST_TRANSIENT -> {
                    if (!isPaused) {
                        pauseRecording(PauseReason.AUDIO_FOCUS)
                    }
                }
                AudioFocusState.GAINED -> {
                    if (isPaused && pauseReason == PauseReason.AUDIO_FOCUS) {
                        resumeRecording()
                    }
                }
            }
        }.launchIn(serviceScope)

        storageJob?.cancel()
        storageJob = serviceScope.launch {
            while (true) {
                storageMonitor.updateStorageState()
                if (!storageMonitor.isStorageSufficient() && currentMeetingId != null) {
                    stopRecording()
                    updateNotification("Recording stopped - Low storage")
                }
                delay(5000) // Check every 5 seconds
            }
        }
    }

    private fun observeCompletedChunks() {
        audioCaptureManager.chunkCompleted
            .onEach { metadata ->
                persistChunkAndEnqueue(metadata)
            }
            .launchIn(serviceScope)
    }
    
    private fun startRecording(meetingId: String) {
        try {
            if (currentMeetingId != null && currentMeetingId == meetingId && !isPaused) {
                return
            }
            if (currentMeetingId != null && currentMeetingId != meetingId) {
                stopRecording()
            }
            currentMeetingId = meetingId
            startTime = System.currentTimeMillis()
            isPaused = false
            pauseReason = null
            silenceStartMillis = null
            
            // Check storage before starting
            if (!storageMonitor.isStorageSufficient()) {
                updateNotification("Cannot start - Low storage")
                stopSelf()
                return
            }
            
            // Request audio focus
            if (!audioFocusManager.requestAudioFocus()) {
                updateNotification("Cannot start - Audio focus denied")
                stopSelf()
                return
            }
            
            val notification = createNotification("Recording...", true)
            startForeground(NOTIFICATION_ID, notification)
            
            // Start audio capture
            audioCaptureManager.startCapture(meetingId)
            
            // Update meeting status
            serviceScope.launch {
                try {
                    meetingSessionDao.updateStatus(meetingId, SessionStatus.RECORDING.name)
                    meetingSessionDao.updatePauseReason(meetingId, null)
                } catch (e: Exception) {
                    android.util.Log.e("RecordingService", "Error updating meeting status", e)
                }
            }

            timerJob?.cancel()
            timerJob = serviceScope.launch {
                while (currentMeetingId == meetingId) {
                    if (!isPaused) {
                        val duration = System.currentTimeMillis() - startTime
                        meetingSessionDao.updateDuration(meetingId, duration, System.currentTimeMillis())
                        updateNotification("Recording... ${formatDuration(duration)}")
                    }
                    delay(1000)
                }
            }

            startSilenceDetection()
        } catch (e: Exception) {
            android.util.Log.e("RecordingService", "Error starting recording", e)
            updateNotification("Error starting recording")
            stopSelf()
        }
    }
    
    private fun stopRecording() {
        val meetingId = currentMeetingId
        currentMeetingId = null
        timerJob?.cancel()
        silenceDetectionJob?.cancel()
        
        val finalChunk = audioCaptureManager.stopCaptureAndGetMetadata()
        if (finalChunk != null) {
            runBlocking(Dispatchers.IO) {
                persistChunkAndEnqueue(finalChunk)
            }
        }
        
        if (meetingId != null) {
            serviceScope.launch {
                val duration = System.currentTimeMillis() - startTime
                meetingSessionDao.updateDuration(meetingId, duration, System.currentTimeMillis())
                meetingSessionDao.updatePauseReason(meetingId, null)
                meetingSessionDao.updateStatus(meetingId, SessionStatus.STOPPED.name)
            }
        }
        
        // Release audio focus
        audioFocusManager.abandonAudioFocus()
        
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    
    private fun pauseRecording(reason: PauseReason) {
        if (isPaused) return
        
        isPaused = true
        pauseReason = reason
        
        audioCaptureManager.pauseCapture()
        
        val statusText = when (reason) {
            PauseReason.PHONE_CALL -> "Paused - Phone call"
            PauseReason.AUDIO_FOCUS -> "Paused - Audio focus lost"
        }
        
        val notification = createNotification(statusText, false)
        startForeground(NOTIFICATION_ID, notification)
        
        currentMeetingId?.let { meetingId ->
            serviceScope.launch {
                meetingSessionDao.updatePauseReason(meetingId, reason.name)
                meetingSessionDao.updateStatus(meetingId, SessionStatus.PAUSED.name)
            }
        }
    }
    
    private fun resumeRecording() {
        if (!isPaused) return
        
        isPaused = false
        pauseReason = null
        
        audioCaptureManager.resumeCapture()
        
        val notification = createNotification("Recording...", true)
        startForeground(NOTIFICATION_ID, notification)
        
        currentMeetingId?.let { meetingId ->
            serviceScope.launch {
                meetingSessionDao.updatePauseReason(meetingId, null)
                meetingSessionDao.updateStatus(meetingId, SessionStatus.RECORDING.name)
            }
        }
    }
    
    private fun updateNotification(text: String) {
        val notification = createNotification(text, false)
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Recording",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Voice recording notifications"
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(contentText: String, showStop: Boolean): Notification {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Voice Recording")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setWhen(startTime)
            .setUsesChronometer(!isPaused && currentMeetingId != null)
            .setOngoing(true)
        
        if (showStop || isPaused) {
            val stopIntent = Intent(this, RecordingService::class.java).apply {
                action = ACTION_STOP_RECORDING
            }
            val stopPendingIntent = PendingIntent.getService(
                this,
                0,
                stopIntent,
                PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Stop", stopPendingIntent)
        }

        if (isPaused) {
            val resumeIntent = Intent(this, RecordingService::class.java).apply {
                action = ACTION_RESUME_RECORDING
            }
            val resumePendingIntent = PendingIntent.getService(
                this,
                1,
                resumeIntent,
                PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Resume", resumePendingIntent)
        }
        
        return builder.build()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        phoneStateMonitor.stopMonitoring()
        unregisterAudioSourceMonitors()
        audioFocusManager.abandonAudioFocus()
        timerJob?.cancel()
        storageJob?.cancel()
        silenceDetectionJob?.cancel()
        serviceScope.cancel()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val recoveryWork = OneTimeWorkRequestBuilder<ProcessDeathRecoveryWorker>().build()
        WorkManager.getInstance(this).enqueueUniqueWork(
            "process_death_recovery",
            ExistingWorkPolicy.REPLACE,
            recoveryWork
        )
    }

    private suspend fun persistChunkAndEnqueue(metadata: AudioChunkMetadata) {
        if (metadata.meetingId.isBlank()) return
        val chunk = AudioChunkEntity(
            id = UUID.randomUUID().toString(),
            meetingId = metadata.meetingId,
            sequenceNumber = metadata.sequenceNumber,
            timestamp = metadata.timestamp,
            duration = metadata.duration,
            filePath = metadata.filePath,
            transcriptionStatus = TranscriptionStatus.PENDING.name,
            retryCount = 0,
            errorMessage = null
        )
        audioChunkDao.insertChunk(chunk)

        // Try immediate transcription first for reliable auto-generation.
        val immediateResult = runCatching {
            transcriptionRepository.transcribeChunk(chunk.toDomain())
        }.getOrNull()
        if (immediateResult?.isSuccess == true) {
            return
        }

        // Fall back to WorkManager retry pipeline when immediate transcription fails.
        val transcriptionWork = OneTimeWorkRequestBuilder<TranscriptionWorker>()
            .setInputData(
                Data.Builder()
                    .putString(TranscriptionWorker.KEY_CHUNK_ID, chunk.id)
                    .putString(TranscriptionWorker.KEY_MEETING_ID, chunk.meetingId)
                    .build()
            )
            .build()

        WorkManager.getInstance(this).enqueueUniqueWork(
            "transcribe_${chunk.id}",
            ExistingWorkPolicy.REPLACE,
            transcriptionWork
        )
    }

    private fun startSilenceDetection() {
        silenceDetectionJob?.cancel()
        silenceDetectionJob = serviceScope.launch {
            while (currentMeetingId != null) {
                if (!isPaused) {
                    val level = audioCaptureManager.getCurrentAudioLevel()
                    if (level <= 0.01f) {
                        if (silenceStartMillis == null) {
                            silenceStartMillis = System.currentTimeMillis()
                        } else {
                            val silentFor = System.currentTimeMillis() - (silenceStartMillis ?: 0L)
                            if (silentFor >= 10_000L) {
                                updateNotification("No audio detected - Check microphone")
                            }
                        }
                    } else {
                        silenceStartMillis = null
                    }
                }
                delay(1000)
            }
        }
    }

    private fun formatDuration(durationMillis: Long): String {
        val seconds = durationMillis / 1000
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return String.format("%02d:%02d", minutes, remainingSeconds)
    }

    private fun registerAudioSourceMonitors() {
        registerReceiver(
            headsetReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_HEADSET_PLUG)
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            }
        )

        val audioManager = getSystemService(AudioManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)
        }
    }

    private fun unregisterAudioSourceMonitors() {
        kotlin.runCatching { unregisterReceiver(headsetReceiver) }
        val audioManager = getSystemService(AudioManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        }
    }
    
    companion object {
        const val ACTION_START_RECORDING = "ACTION_START_RECORDING"
        const val ACTION_STOP_RECORDING = "ACTION_STOP_RECORDING"
        const val ACTION_PAUSE_RECORDING = "ACTION_PAUSE_RECORDING"
        const val ACTION_RESUME_RECORDING = "ACTION_RESUME_RECORDING"
        const val EXTRA_MEETING_ID = "EXTRA_MEETING_ID"
    }
}
