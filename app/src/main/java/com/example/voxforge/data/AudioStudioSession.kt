package com.example.voxforge.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.voxforge.audio.AudioHardwareState
import com.example.voxforge.audio.AudioPlaybackState
import com.example.voxforge.audio.ImportedAudioEngine
import com.example.voxforge.audio.RealTimeAudioEngine
import com.example.voxforge.audio.RecordingStatus
import com.example.voxforge.audio.UsbMicrophoneManager
import com.example.voxforge.dsp.EchoConfig
import com.example.voxforge.dsp.EffectsRackConfig
import com.example.voxforge.dsp.EqualizerConfig
import com.example.voxforge.dsp.HallConfig
import com.example.voxforge.dsp.HighPassConfig
import com.example.voxforge.dsp.LowPassConfig
import com.example.voxforge.dsp.NoiseGateConfig
import com.example.voxforge.service.AudioStudioForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

/**
 * Process-scoped Audio Studio session singleton so voice recording, real-time Effects
 * playback, and WAV export continue uninterrupted across background/foreground transitions
 * and screen navigation until explicitly stopped.
 */
class AudioStudioSession private constructor(private val appContext: Context) {

    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val usbMicManager = UsbMicrophoneManager(appContext)
    private val settingsRepo = AudioSettingsRepository(appContext)
    val mediaImportRepo = MediaImportRepository(appContext)

    private val _effectsConfig = MutableStateFlow(EffectsRackConfig())
    val effectsConfig: StateFlow<EffectsRackConfig> = _effectsConfig.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _lastExported = MutableStateFlow<ExportedAudioResult?>(null)
    val lastExported: StateFlow<ExportedAudioResult?> = _lastExported.asStateFlow()

    private val _hasMicPermission = MutableStateFlow(false)
    val hasMicPermission: StateFlow<Boolean> = _hasMicPermission.asStateFlow()

    val playbackEngine: ImportedAudioEngine = ImportedAudioEngine(
        context = appContext,
        onPlaybackActiveChanged = {
            syncForegroundService()
        }
    )

    val audioEngine: RealTimeAudioEngine = RealTimeAudioEngine(
        context = appContext,
        usbMicManager = usbMicManager,
        onRecordingFinalized = { wavFile ->
            loadRecordedWavIntoStudio(wavFile)
            syncForegroundService()
        },
        onEngineError = { message ->
            _statusBanner.value = message
            syncForegroundService()
        }
    )

    val hardwareState: StateFlow<AudioHardwareState> = usbMicManager.hardwareState
    val recordingStatus: StateFlow<RecordingStatus> = audioEngine.recordingStatus
    val recordingDurationMs: StateFlow<Long> = audioEngine.recordingDurationMs
    val playbackState: StateFlow<AudioPlaybackState> = playbackEngine.state

    init {
        usbMicManager.startMonitoring { hw ->
            audioEngine.onHardwareTopologyChanged(hw)
        }
        sessionScope.launch {
            val savedEffects = settingsRepo.effectsFlow.first()
            _effectsConfig.value = savedEffects
            playbackEngine.updateEffectsConfig(savedEffects)
        }
    }

    fun setMicPermissionGranted(granted: Boolean) {
        val changed = _hasMicPermission.value != granted
        _hasMicPermission.value = granted
        if (granted && changed) {
            usbMicManager.refreshDevices()
        }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun setBanner(message: String?) {
        _statusBanner.value = message
    }

    // --- Recording ---

    fun startRecording() {
        playbackEngine.stop()
        _lastExported.value = null
        val file = mediaImportRepo.createScratchRecordingFile()
        if (audioEngine.startRecording(file)) {
            _statusBanner.value = null
            syncForegroundService()
        }
    }

    fun pauseRecording() {
        audioEngine.pauseRecording()
        syncForegroundService()
    }

    fun resumeRecording() {
        playbackEngine.stop()
        audioEngine.resumeRecording()
        syncForegroundService()
    }

    fun stopRecording() {
        audioEngine.stopRecording()
        syncForegroundService()
    }

    private fun loadRecordedWavIntoStudio(wavFile: File) {
        sessionScope.launch {
            runCatching {
                mediaImportRepo.loadRecordedWavAsStudioSource(wavFile)
            }.onSuccess { source ->
                playbackEngine.updateEffectsConfig(_effectsConfig.value)
                playbackEngine.loadSource(source)
                _statusBanner.value = "Recording ready — apply Effects & Save."
            }.onFailure { err ->
                _statusBanner.value = "Failed to load recorded audio: ${err.message}"
            }
        }
    }

    // --- Import ---

    fun importUri(uri: Uri, fromVideo: Boolean) {
        playbackEngine.stop()
        playbackEngine.setImporting(true)
        _lastExported.value = null
        sessionScope.launch {
            runCatching {
                mediaImportRepo.importAndDecodeTo48kPcm(uri = uri, fromVideo = fromVideo)
            }.onSuccess { source ->
                playbackEngine.updateEffectsConfig(_effectsConfig.value)
                playbackEngine.loadSource(source)
                playbackEngine.setImporting(false)
                _statusBanner.value = null
            }.onFailure { err ->
                playbackEngine.setImporting(false)
                _statusBanner.value = err.message ?: "Failed to decode selected file."
            }
        }
    }

    // --- Playback with live Effects ---

    fun togglePlayPause() {
        if (recordingStatus.value != RecordingStatus.IDLE) {
            _statusBanner.value = "Stop recording before playing audio."
            return
        }
        playbackEngine.togglePlayPause()
        syncForegroundService()
    }

    fun pausePlayback() {
        playbackEngine.pause()
        syncForegroundService()
    }

    fun stopPlayback() {
        playbackEngine.stop()
        syncForegroundService()
    }

    fun seekPlayback(positionMs: Long) {
        playbackEngine.seekTo(positionMs)
    }

    fun clearSource() {
        playbackEngine.clearSource()
        _lastExported.value = null
        syncForegroundService()
        sessionScope.launch {
            mediaImportRepo.clearCachedPcmFiles()
        }
    }

    // --- Export in Foreground Service (background + foreground resilient) ---

    fun startBackgroundExport() {
        val state = playbackEngine.state.value
        val source = state.source ?: return
        if (state.isExporting) return
        _lastExported.value = null
        playbackEngine.setExporting(true, 0f)
        val intent = Intent(appContext, AudioStudioForegroundService::class.java).apply {
            action = AudioStudioForegroundService.ACTION_START_EXPORT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.startForegroundService(intent)
        } else {
            appContext.startService(intent)
        }
    }

    internal fun onExportCompleted(result: ExportedAudioResult) {
        playbackEngine.setExporting(false, 0f)
        _lastExported.value = result
        _statusBanner.value = if (result.savedToMusicLibrary) {
            "Saved ${result.file.name} to Music/FrameScopeAudio"
        } else {
            "Saved ${result.file.name} (${result.file.length() / 1024} KB)"
        }
        syncForegroundService()
    }

    internal fun onExportFailed(message: String) {
        playbackEngine.setExporting(false, 0f)
        _statusBanner.value = "Export failed: $message"
        syncForegroundService()
    }

    // --- 7 Effects Controls ---

    fun updateNoiseGateConfig(config: NoiseGateConfig) {
        applyEffectsRack(_effectsConfig.value.copy(noiseGate = config))
    }

    fun updateLowPassConfig(config: LowPassConfig) {
        applyEffectsRack(_effectsConfig.value.copy(lowPass = config))
    }

    fun updateHighPassConfig(config: HighPassConfig) {
        applyEffectsRack(_effectsConfig.value.copy(highPass = config))
    }

    fun updateEqualizerConfig(config: EqualizerConfig) {
        applyEffectsRack(_effectsConfig.value.copy(equalizer = config))
    }

    fun updateReverbConfig(config: com.example.voxforge.dsp.ReverbConfig) {
        applyEffectsRack(_effectsConfig.value.copy(reverb = config))
    }

    fun updateEchoConfig(config: EchoConfig) {
        applyEffectsRack(_effectsConfig.value.copy(echo = config))
    }

    fun updateHallConfig(config: HallConfig) {
        applyEffectsRack(_effectsConfig.value.copy(hall = config))
    }

    private fun applyEffectsRack(config: EffectsRackConfig) {
        _effectsConfig.value = config
        playbackEngine.updateEffectsConfig(config)
        sessionScope.launch {
            settingsRepo.saveEffectsRack(config)
        }
    }

    fun syncForegroundService() {
        val recStatus = recordingStatus.value
        val isRec = recStatus != RecordingStatus.IDLE
        val isRecPaused = recStatus == RecordingStatus.PAUSED || recStatus == RecordingStatus.INTERRUPTED_PAUSED
        val pbState = playbackEngine.state.value
        AudioStudioForegroundService.syncServiceState(
            context = appContext,
            isRecording = isRec,
            isRecordingPaused = isRecPaused,
            isPlaying = pbState.isPlaying,
            isExporting = pbState.isExporting
        )
    }

    companion object {
        @Volatile
        private var instance: AudioStudioSession? = null

        fun get(context: Context): AudioStudioSession {
            return instance ?: synchronized(this) {
                instance ?: AudioStudioSession(context.applicationContext).also { instance = it }
            }
        }
    }
}
