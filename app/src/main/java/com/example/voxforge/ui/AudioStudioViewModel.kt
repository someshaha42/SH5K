package com.example.voxforge.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.example.voxforge.audio.AudioHardwareState
import com.example.voxforge.audio.AudioPlaybackState
import com.example.voxforge.audio.RecordingStatus
import com.example.voxforge.data.AudioStudioSession
import com.example.voxforge.data.ExportedAudioResult
import com.example.voxforge.dsp.EchoConfig
import com.example.voxforge.dsp.EffectsRackConfig
import com.example.voxforge.dsp.EqualizerConfig
import com.example.voxforge.dsp.HallConfig
import com.example.voxforge.dsp.HighPassConfig
import com.example.voxforge.dsp.LowPassConfig
import com.example.voxforge.dsp.NoiseGateConfig
import com.example.voxforge.dsp.ReverbConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AudioStudioTab {
    RECORDER,
    EFFECTS
}

class AudioStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val session = AudioStudioSession.get(application.applicationContext)

    private val _selectedTab = MutableStateFlow(AudioStudioTab.RECORDER)
    val selectedTab: StateFlow<AudioStudioTab> = _selectedTab.asStateFlow()

    private val _showImportOverlay = MutableStateFlow(false)
    val showImportOverlay: StateFlow<Boolean> = _showImportOverlay.asStateFlow()

    val hasMicPermission: StateFlow<Boolean> = session.hasMicPermission
    val hardwareState: StateFlow<AudioHardwareState> = session.hardwareState
    val recordingStatus: StateFlow<RecordingStatus> = session.recordingStatus
    val recordingDurationMs: StateFlow<Long> = session.recordingDurationMs
    val playbackState: StateFlow<AudioPlaybackState> = session.playbackState
    val effectsConfig: StateFlow<EffectsRackConfig> = session.effectsConfig
    val statusBanner: StateFlow<String?> = session.statusBanner
    val lastExported: StateFlow<ExportedAudioResult?> = session.lastExported

    fun setMicPermissionGranted(granted: Boolean) = session.setMicPermissionGranted(granted)
    fun selectTab(tab: AudioStudioTab) {
        _selectedTab.value = tab
    }

    fun openImportOverlay() {
        _showImportOverlay.value = true
    }

    fun closeImportOverlay() {
        _showImportOverlay.value = false
    }

    fun dismissBanner() = session.dismissBanner()

    fun startRecording() = session.startRecording()
    fun pauseRecording() = session.pauseRecording()
    fun resumeRecording() = session.resumeRecording()
    fun stopRecording() = session.stopRecording()

    fun importAudioUri(uri: Uri) {
        _showImportOverlay.value = false
        session.importUri(uri, fromVideo = false)
    }

    fun importVideoUri(uri: Uri) {
        _showImportOverlay.value = false
        session.importUri(uri, fromVideo = true)
    }

    fun togglePlayPause() = session.togglePlayPause()
    fun stopPlayback() = session.stopPlayback()
    fun seekPlayback(positionMs: Long) = session.seekPlayback(positionMs)
    fun clearSource() = session.clearSource()
    fun startBackgroundExport() = session.startBackgroundExport()

    fun updateNoiseGateConfig(config: NoiseGateConfig) = session.updateNoiseGateConfig(config)
    fun updateLowPassConfig(config: LowPassConfig) = session.updateLowPassConfig(config)
    fun updateHighPassConfig(config: HighPassConfig) = session.updateHighPassConfig(config)
    fun updateEqualizerConfig(config: EqualizerConfig) = session.updateEqualizerConfig(config)
    fun updateReverbConfig(config: ReverbConfig) = session.updateReverbConfig(config)
    fun updateEchoConfig(config: EchoConfig) = session.updateEchoConfig(config)
    fun updateHallConfig(config: HallConfig) = session.updateHallConfig(config)
}
