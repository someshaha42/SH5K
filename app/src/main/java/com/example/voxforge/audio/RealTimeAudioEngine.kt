package com.example.voxforge.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import androidx.core.content.ContextCompat
import com.example.voxforge.dsp.PacketLossConcealment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import kotlin.math.max

/**
 * Background-resilient 48 kHz mono 16-bit WAV capture engine.
 * Captures clean unprocessed microphone audio so all Effects tab filters can be
 * auditioned in real time and adjusted freely before final WAV export.
 */
class RealTimeAudioEngine(
    private val context: Context,
    private val usbMicManager: UsbMicrophoneManager,
    private val onRecordingFinalized: (File) -> Unit,
    private val onEngineError: (String) -> Unit
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val packetLossConcealment = PacketLossConcealment(AudioConfig.OUTPUT_SAMPLE_RATE_HZ)

    private val _recordingStatus = MutableStateFlow(RecordingStatus.IDLE)
    val recordingStatus: StateFlow<RecordingStatus> = _recordingStatus.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private val _activeRecordingFile = MutableStateFlow<File?>(null)
    val activeRecordingFile: StateFlow<File?> = _activeRecordingFile.asStateFlow()

    private val engineLock = Any()

    @Volatile
    private var workerThread: Thread? = null

    @Volatile
    private var shouldRunEngine = false

    @Volatile
    private var restartCaptureRequested = false

    @Volatile
    private var wavWriter: WavPcmWriter? = null

    @Volatile
    private var isRecordingPaused = false

    private var focusRequest: AudioFocusRequest? = null
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
            AudioManager.AUDIOFOCUS_LOSS -> handleAudioInterruption()
            AudioManager.AUDIOFOCUS_GAIN -> Unit
        }
    }

    fun onHardwareTopologyChanged(@Suppress("UNUSED_PARAMETER") hardwareState: AudioHardwareState) {
        if (!shouldRunEngine) return
        restartCaptureRequested = true
    }

    fun startRecording(targetFile: File): Boolean {
        if (!hasRecordPermission()) {
            onEngineError("Microphone permission is required to start recording.")
            return false
        }
        synchronized(engineLock) {
            val status = _recordingStatus.value
            if (status == RecordingStatus.RECORDING ||
                status == RecordingStatus.PAUSED ||
                status == RecordingStatus.INTERRUPTED_PAUSED
            ) {
                return true
            }
            if (!requestAudioFocus()) {
                onEngineError("Could not obtain audio focus for recording.")
                return false
            }
            return try {
                val writer = WavPcmWriter(targetFile)
                writer.open()
                wavWriter = writer
                _activeRecordingFile.value = targetFile
                _recordingDurationMs.value = 0L
                isRecordingPaused = false
                _recordingStatus.value = RecordingStatus.RECORDING
                syncEngineLifecycle()
                true
            } catch (t: Throwable) {
                wavWriter = null
                _activeRecordingFile.value = null
                _recordingDurationMs.value = 0L
                _recordingStatus.value = RecordingStatus.IDLE
                abandonAudioFocus()
                onEngineError("Failed to create WAV file: ${t.message}")
                false
            }
        }
    }

    fun pauseRecording() {
        synchronized(engineLock) {
            if (_recordingStatus.value == RecordingStatus.RECORDING) {
                isRecordingPaused = true
                runCatching { wavWriter?.flush() }
                _recordingStatus.value = RecordingStatus.PAUSED
            }
        }
    }

    fun resumeRecording() {
        synchronized(engineLock) {
            val status = _recordingStatus.value
            if (status == RecordingStatus.PAUSED || status == RecordingStatus.INTERRUPTED_PAUSED) {
                if (!requestAudioFocus()) {
                    onEngineError("Audio focus unavailable to resume recording.")
                    return
                }
                isRecordingPaused = false
                _recordingStatus.value = RecordingStatus.RECORDING
                syncEngineLifecycle()
            }
        }
    }

    fun stopRecording(): File? {
        val finishedFile: File?
        synchronized(engineLock) {
            val writer = wavWriter
            finishedFile = _activeRecordingFile.value
            wavWriter = null
            isRecordingPaused = false
            _recordingStatus.value = RecordingStatus.IDLE
            _activeRecordingFile.value = null
            _recordingDurationMs.value = 0L
            if (writer != null) {
                runCatching { writer.close() }
            }
            abandonAudioFocus()
            syncEngineLifecycle()
        }
        if (finishedFile != null && finishedFile.exists() && finishedFile.length() > WavPcmWriter.WAV_HEADER_SIZE) {
            onRecordingFinalized(finishedFile)
            return finishedFile
        }
        return null
    }

    fun stopAll() {
        synchronized(engineLock) {
            if (_recordingStatus.value != RecordingStatus.IDLE) {
                stopRecording()
            } else {
                syncEngineLifecycle()
            }
        }
    }

    private fun handleAudioInterruption() {
        synchronized(engineLock) {
            if (_recordingStatus.value == RecordingStatus.RECORDING) {
                isRecordingPaused = true
                runCatching { wavWriter?.flush() }
                _recordingStatus.value = RecordingStatus.INTERRUPTED_PAUSED
            }
        }
    }

    private fun syncEngineLifecycle() {
        val needsEngine = _recordingStatus.value != RecordingStatus.IDLE
        if (needsEngine && !hasRecordPermission()) {
            onEngineError("Microphone permission is required.")
            return
        }
        if (needsEngine) {
            if (workerThread == null || !shouldRunEngine) {
                shouldRunEngine = true
                val thread = Thread(::runAudioLoop, "AudioStudioCapture").apply {
                    priority = Thread.MAX_PRIORITY
                }
                workerThread = thread
                thread.start()
            }
        } else {
            shouldRunEngine = false
            val t = workerThread
            workerThread = null
            if (t != null && t !== Thread.currentThread()) {
                runCatching { t.join(500) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun runAudioLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        var audioRecord: AudioRecord? = null
        var resampler: LinearResampler? = null
        var inputRateHz = AudioConfig.OUTPUT_SAMPLE_RATE_HZ
        var captureFrames = AudioConfig.DSP_HOP_SIZE

        var readShortBuffer = ShortArray(1024)
        var rawFloatBuffer = FloatArray(1024)
        var resampled48kBuffer = FloatArray(2048)

        packetLossConcealment.reset()
        var lastUiUpdateNs = 0L

        try {
            while (shouldRunEngine) {
                val hw = usbMicManager.hardwareState.value

                if (audioRecord == null || restartCaptureRequested) {
                    restartCaptureRequested = false
                    runCatching { audioRecord?.stop() }
                    runCatching { audioRecord?.release() }
                    audioRecord = null

                    inputRateHz = hw.activeInputSampleRateHz
                    val minRecBytes = AudioRecord.getMinBufferSize(
                        inputRateHz,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(1024)
                    val burstCaptureBytes = ((inputRateHz * AudioConfig.DSP_HOP_SIZE) / AudioConfig.OUTPUT_SAMPLE_RATE_HZ) * 2 * 4
                    val targetRecBytes = max(minRecBytes, burstCaptureBytes * 2)

                    captureFrames = ((inputRateHz * AudioConfig.DSP_HOP_SIZE) / AudioConfig.OUTPUT_SAMPLE_RATE_HZ)
                        .coerceIn(64, 512)
                    if (readShortBuffer.size < captureFrames) {
                        readShortBuffer = ShortArray(captureFrames * 2)
                        rawFloatBuffer = FloatArray(captureFrames * 2)
                    }
                    resampler = LinearResampler(inputRateHz, AudioConfig.OUTPUT_SAMPLE_RATE_HZ)

                    audioRecord = createBestAudioRecord(
                        sampleRateHz = inputRateHz,
                        bufferBytes = targetRecBytes,
                        preferredDevice = usbMicManager.preferredInputDeviceInfo
                    )
                    if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                        runCatching { audioRecord?.release() }
                        audioRecord = null
                        onEngineError("Unable to initialize microphone capture at $inputRateHz Hz.")
                        break
                    }
                    audioRecord.startRecording()
                }

                val rec = audioRecord ?: break
                val framesRead = rec.read(readShortBuffer, 0, captureFrames, AudioRecord.READ_BLOCKING)
                val count48k: Int
                if (framesRead <= 0) {
                    if (framesRead == AudioRecord.ERROR_INVALID_OPERATION ||
                        framesRead == AudioRecord.ERROR_DEAD_OBJECT
                    ) {
                        usbMicManager.refreshDevices()
                        restartCaptureRequested = true
                    }
                    count48k = AudioConfig.DSP_HOP_SIZE
                    if (resampled48kBuffer.size < count48k) {
                        resampled48kBuffer = FloatArray(count48k * 2)
                    }
                    packetLossConcealment.concealPacket(resampled48kBuffer, count48k)
                } else {
                    for (i in 0 until framesRead) {
                        rawFloatBuffer[i] = readShortBuffer[i] / 32768.0f
                    }
                    count48k = resampler?.process(rawFloatBuffer, framesRead, resampled48kBuffer)
                        ?: framesRead
                    if (count48k <= 0) continue
                    packetLossConcealment.recordValidFrame(resampled48kBuffer, count48k)
                }

                val isRecordingActive = _recordingStatus.value == RecordingStatus.RECORDING && !isRecordingPaused
                val writer = wavWriter
                if (writer != null && writer.isOpen && isRecordingActive) {
                    writer.writeSamples(resampled48kBuffer, count48k)
                }

                val nowNs = System.nanoTime()
                if (nowNs - lastUiUpdateNs >= 50_000_000L) {
                    lastUiUpdateNs = nowNs
                    _recordingDurationMs.value = wavWriter?.getRecordedDurationMs() ?: _recordingDurationMs.value
                }
            }
        } catch (t: Throwable) {
            onEngineError("Audio recording interrupted: ${t.message ?: "Unknown error"}")
        } finally {
            runCatching { audioRecord?.stop() }
            runCatching { audioRecord?.release() }
        }
    }

    @SuppressLint("MissingPermission")
    private fun createBestAudioRecord(
        sampleRateHz: Int,
        bufferBytes: Int,
        preferredDevice: AudioDeviceInfo?
    ): AudioRecord? {
        val supportsUnprocessed =
            audioManager.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true"
        val sourceOrder = buildList {
            if (supportsUnprocessed) add(MediaRecorder.AudioSource.UNPROCESSED)
            add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            add(MediaRecorder.AudioSource.MIC)
        }
        for (source in sourceOrder) {
            try {
                val record = AudioRecord.Builder()
                    .setAudioSource(source)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRateHz)
                            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
                if (record.state == AudioRecord.STATE_INITIALIZED) {
                    if (preferredDevice != null) {
                        record.setPreferredDevice(preferredDevice)
                    }
                    return record
                }
                record.release()
            } catch (_: Throwable) {
                // Try next source
            }
        }
        return null
    }

    private fun hasRecordPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestAudioFocus(): Boolean {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener(audioFocusListener)
            .build()
        focusRequest = req
        return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { req ->
            runCatching { audioManager.abandonAudioFocusRequest(req) }
        }
        focusRequest = null
    }
}
