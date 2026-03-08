package com.voicerecording.app.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.sqrt

data class AudioChunkMetadata(
    val sequenceNumber: Int,
    val timestamp: Long,
    val meetingId: String,
    val duration: Long,
    val filePath: String
)

class AudioCaptureManager @Inject constructor(
    private val context: Context
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val stateLock = Any()

    private var currentSequence = 0
    private var currentMeetingId: String? = null
    private var previousOverlap: ByteArray = ByteArray(0)
    private var recordingThread: Thread? = null
    private var audioRecord: AudioRecord? = null
    private var pendingFinalChunk: AudioChunkMetadata? = null

    @Volatile
    private var isCapturing: Boolean = false

    @Volatile
    private var isPaused: Boolean = false

    @Volatile
    private var currentAudioLevel: Float = 0f

    private val _chunkCompleted = MutableSharedFlow<AudioChunkMetadata>()
    val chunkCompleted: SharedFlow<AudioChunkMetadata> = _chunkCompleted

    companion object {
        private const val SAMPLE_RATE = 16_000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val BYTES_PER_SAMPLE = 2
        private const val CHUNK_SECONDS = 30
        private const val OVERLAP_SECONDS = 2

        private const val CHUNK_BYTES = SAMPLE_RATE * BYTES_PER_SAMPLE * CHUNK_SECONDS
        private const val OVERLAP_BYTES = SAMPLE_RATE * BYTES_PER_SAMPLE * OVERLAP_SECONDS
    }

    fun startCapture(meetingId: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Log.e("AudioCaptureManager", "RECORD_AUDIO permission not granted")
            return
        }

        synchronized(stateLock) {
            if (isCapturing) return
            isCapturing = true
            isPaused = false
            currentMeetingId = meetingId
            currentSequence = 0
            previousOverlap = ByteArray(0)
            pendingFinalChunk = null
        }

        recordingThread = Thread {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            runCaptureLoop()
        }.apply { start() }
    }

    fun stopCaptureAndGetMetadata(): AudioChunkMetadata? {
        synchronized(stateLock) {
            isCapturing = false
            isPaused = false
        }
        recordingThread?.join(2_000)
        recordingThread = null

        synchronized(stateLock) {
            val metadata = pendingFinalChunk
            pendingFinalChunk = null
            currentMeetingId = null
            previousOverlap = ByteArray(0)
            return metadata
        }
    }

    fun stopCapture() {
        stopCaptureAndGetMetadata()
    }

    fun pauseCapture() {
        isPaused = true
    }

    fun resumeCapture() {
        isPaused = false
    }

    fun getCurrentAudioLevel(): Float = currentAudioLevel

    private fun runCaptureLoop() {
        val minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        if (minBufferSize <= 0) {
            Log.e("AudioCaptureManager", "Invalid min buffer size: $minBufferSize")
            synchronized(stateLock) { isCapturing = false }
            return
        }

        val bufferSize = max(minBufferSize, SAMPLE_RATE * BYTES_PER_SAMPLE)
        val readBuffer = ByteArray(bufferSize)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            Log.e("AudioCaptureManager", "AudioRecord initialization failed")
            recorder.release()
            synchronized(stateLock) { isCapturing = false }
            return
        }

        audioRecord = recorder
        recorder.startRecording()

        var chunkData = ByteArrayOutputStream(CHUNK_BYTES)
        if (previousOverlap.isNotEmpty()) {
            chunkData.write(previousOverlap)
        }

        while (isCapturing) {
            if (isPaused) {
                Thread.sleep(100)
                continue
            }

            val read = recorder.read(readBuffer, 0, readBuffer.size)
            if (read <= 0) {
                continue
            }

            updateAudioLevel(readBuffer, read)

            var offset = 0
            while (offset < read) {
                val remaining = CHUNK_BYTES - chunkData.size()
                if (remaining <= 0) {
                    val completed = finalizeChunk(chunkData.toByteArray(), emit = true)
                    if (completed != null) {
                        scope.launch { _chunkCompleted.emit(completed) }
                    }
                    chunkData = ByteArrayOutputStream(CHUNK_BYTES)
                    if (previousOverlap.isNotEmpty()) {
                        chunkData.write(previousOverlap)
                    }
                    continue
                }

                val toWrite = minOf(remaining, read - offset)
                chunkData.write(readBuffer, offset, toWrite)
                offset += toWrite

                if (chunkData.size() >= CHUNK_BYTES) {
                    val completed = finalizeChunk(chunkData.toByteArray(), emit = true)
                    if (completed != null) {
                        scope.launch { _chunkCompleted.emit(completed) }
                    }
                    chunkData = ByteArrayOutputStream(CHUNK_BYTES)
                    if (previousOverlap.isNotEmpty()) {
                        chunkData.write(previousOverlap)
                    }
                }
            }
        }

        kotlin.runCatching { recorder.stop() }
        recorder.release()
        audioRecord = null

        val finalBytes = chunkData.toByteArray()
        val hasNewAudio = finalBytes.size > previousOverlap.size
        if (hasNewAudio) {
            synchronized(stateLock) {
                pendingFinalChunk = finalizeChunk(finalBytes, emit = false)
            }
        }
    }

    private fun finalizeChunk(pcmBytes: ByteArray, emit: Boolean): AudioChunkMetadata? {
        val meetingId = currentMeetingId ?: return null
        if (pcmBytes.isEmpty()) return null

        val outputFile = createOutputFile(meetingId, currentSequence)
        writeWavFile(outputFile, pcmBytes)

        previousOverlap = if (pcmBytes.size <= OVERLAP_BYTES) {
            pcmBytes
        } else {
            pcmBytes.copyOfRange(pcmBytes.size - OVERLAP_BYTES, pcmBytes.size)
        }

        val durationMs = (pcmBytes.size.toDouble() / (SAMPLE_RATE * BYTES_PER_SAMPLE) * 1000).toLong()
        val metadata = AudioChunkMetadata(
            sequenceNumber = currentSequence,
            timestamp = System.currentTimeMillis(),
            meetingId = meetingId,
            duration = durationMs,
            filePath = outputFile.absolutePath
        )

        currentSequence += 1
        if (!emit) {
            Log.d("AudioCaptureManager", "Prepared final chunk ${metadata.sequenceNumber}")
        }
        return metadata
    }

    private fun createOutputFile(meetingId: String, sequence: Int): File {
        val dir = File(context.filesDir, "recordings/$meetingId")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, "chunk_$sequence.wav")
    }

    private fun writeWavFile(file: File, pcmData: ByteArray) {
        FileOutputStream(file).use { fos ->
            val totalDataLen = pcmData.size + 36
            val byteRate = SAMPLE_RATE * BYTES_PER_SAMPLE

            val header = ByteArray(44)
            header[0] = 'R'.code.toByte()
            header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte()
            header[3] = 'F'.code.toByte()
            writeIntLE(header, 4, totalDataLen)
            header[8] = 'W'.code.toByte()
            header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte()
            header[11] = 'E'.code.toByte()
            header[12] = 'f'.code.toByte()
            header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte()
            header[15] = ' '.code.toByte()
            writeIntLE(header, 16, 16)
            writeShortLE(header, 20, 1)
            writeShortLE(header, 22, 1)
            writeIntLE(header, 24, SAMPLE_RATE)
            writeIntLE(header, 28, byteRate)
            writeShortLE(header, 32, BYTES_PER_SAMPLE)
            writeShortLE(header, 34, 16)
            header[36] = 'd'.code.toByte()
            header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte()
            header[39] = 'a'.code.toByte()
            writeIntLE(header, 40, pcmData.size)

            fos.write(header)
            fos.write(pcmData)
        }
    }

    private fun writeIntLE(buffer: ByteArray, offset: Int, value: Int) {
        buffer[offset] = (value and 0xff).toByte()
        buffer[offset + 1] = ((value shr 8) and 0xff).toByte()
        buffer[offset + 2] = ((value shr 16) and 0xff).toByte()
        buffer[offset + 3] = ((value shr 24) and 0xff).toByte()
    }

    private fun writeShortLE(buffer: ByteArray, offset: Int, value: Int) {
        buffer[offset] = (value and 0xff).toByte()
        buffer[offset + 1] = ((value shr 8) and 0xff).toByte()
    }

    private fun updateAudioLevel(data: ByteArray, size: Int) {
        if (size < 2) {
            currentAudioLevel = 0f
            return
        }

        var sumSquares = 0.0
        var count = 0
        var i = 0
        while (i + 1 < size) {
            val sample = ((data[i + 1].toInt() shl 8) or (data[i].toInt() and 0xff)).toShort().toInt()
            sumSquares += sample.toDouble() * sample.toDouble()
            count += 1
            i += 2
        }

        if (count == 0) {
            currentAudioLevel = 0f
            return
        }

        val rms = sqrt(sumSquares / count)
        currentAudioLevel = (rms / Short.MAX_VALUE).toFloat()
    }
}

