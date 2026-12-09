package com.example.voxforge.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.voxforge.audio.AudioConfig
import com.example.voxforge.audio.AudioHardwareState
import com.example.voxforge.audio.AudioPlaybackState
import com.example.voxforge.audio.RecordingStatus
import com.example.voxforge.data.AudioSourceKind
import com.example.voxforge.data.ExportedAudioResult
import com.example.voxforge.dsp.EffectsRackConfig
import com.example.voxforge.ui.theme.AmberCaution
import com.example.voxforge.ui.theme.AmberContainer
import com.example.voxforge.ui.theme.CyanContainer
import com.example.voxforge.ui.theme.CyanSignal
import com.example.voxforge.ui.theme.EmeraldContainer
import com.example.voxforge.ui.theme.EmeraldSafe
import com.example.voxforge.ui.theme.RecordCoral
import com.example.voxforge.ui.theme.RecordCoralContainer
import com.example.voxforge.ui.theme.StudioBorder
import com.example.voxforge.ui.theme.StudioPanel
import com.example.voxforge.ui.theme.StudioPanelElevated
import com.example.voxforge.ui.theme.StudioRack
import com.example.voxforge.ui.theme.TextMuted
import com.example.voxforge.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun AudioHomeScreen(
    hasMicPermission: Boolean,
    hardwareState: AudioHardwareState,
    recordingStatus: RecordingStatus,
    recordingDurationMs: Long,
    effectsConfig: EffectsRackConfig,
    playbackState: AudioPlaybackState,
    lastExported: ExportedAudioResult?,
    onRequestMicPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onStartRecording: () -> Unit,
    onPauseRecording: () -> Unit,
    onResumeRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onOpenImportAudio: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopPlayback: () -> Unit,
    onSeekPlayback: (Long) -> Unit,
    onClearSource: () -> Unit,
    onSaveExport: () -> Unit,
    onShareExported: (ExportedAudioResult) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .testTag("audio_home_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasMicPermission) {
                item(key = "mic_permission_card") {
                    PermissionPromptCard(
                        onGrantClick = onRequestMicPermission,
                        onOpenSettings = onOpenAppSettings
                    )
                }
            }

            item(key = "transport_console_card") {
                TransportConsoleCard(
                    hasMicPermission = hasMicPermission,
                    hardwareState = hardwareState,
                    recordingStatus = recordingStatus,
                    durationMs = recordingDurationMs,
                    effectsConfig = effectsConfig,
                    onStartRecording = onStartRecording,
                    onPauseRecording = onPauseRecording,
                    onResumeRecording = onResumeRecording,
                    onStopRecording = onStopRecording,
                    onOpenImportAudio = onOpenImportAudio
                )
            }

            if (playbackState.source != null || playbackState.isImporting) {
                item(key = "active_audio_studio_card") {
                    ActiveAudioStudioCard(
                        playbackState = playbackState,
                        activeFxCount = effectsConfig.activeEffectCount,
                        lastExported = lastExported,
                        onTogglePlayPause = onTogglePlayPause,
                        onStopPlayback = onStopPlayback,
                        onSeek = onSeekPlayback,
                        onChangeSource = onOpenImportAudio,
                        onClearSource = onClearSource,
                        onSaveExport = onSaveExport,
                        onShareExported = onShareExported
                    )
                }
            } else {
                item(key = "empty_audio_hint") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = StudioPanel,
                        border = BorderStroke(1.dp, StudioBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = CyanSignal,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "Ready for Voice or Audio",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap Start Recording or Import Audio. Then switch to Effects to tune Noise Gate, Filters, EQ, Reverb, Echo, and Hall while listening, and tap Save Audio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PermissionPromptCard(
    onGrantClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = RecordCoralContainer,
        border = BorderStroke(1.dp, RecordCoral)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.audio_mic_permission_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.audio_mic_permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGrantClick,
                    colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("grant_mic_permission_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.audio_mic_permission_grant))
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.audio_mic_permission_settings))
                }
            }
        }
    }
}

@Composable
private fun TransportConsoleCard(
    hasMicPermission: Boolean,
    hardwareState: AudioHardwareState,
    recordingStatus: RecordingStatus,
    durationMs: Long,
    effectsConfig: EffectsRackConfig,
    onStartRecording: () -> Unit,
    onPauseRecording: () -> Unit,
    onResumeRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onOpenImportAudio: () -> Unit
) {
    val statusLabel = when (recordingStatus) {
        RecordingStatus.IDLE -> "READY"
        RecordingStatus.RECORDING -> "RECORDING"
        RecordingStatus.PAUSED -> "PAUSED"
        RecordingStatus.INTERRUPTED_PAUSED -> "INTERRUPTED — PAUSED"
    }
    val statusColor = when (recordingStatus) {
        RecordingStatus.IDLE -> TextSecondary
        RecordingStatus.RECORDING -> RecordCoral
        RecordingStatus.PAUSED, RecordingStatus.INTERRUPTED_PAUSED -> AmberCaution
    }
    val statusBg = when (recordingStatus) {
        RecordingStatus.IDLE -> StudioRack
        RecordingStatus.RECORDING -> RecordCoralContainer
        RecordingStatus.PAUSED, RecordingStatus.INTERRUPTED_PAUSED -> AmberContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = StudioPanel,
        border = BorderStroke(
            1.dp,
            if (recordingStatus == RecordingStatus.RECORDING) RecordCoral else StudioBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("recording_status_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StudioRack,
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Text(
                        text = "${hardwareState.inputDeviceName} • 48 kHz",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = formatTimerMs(durationMs),
                style = MaterialTheme.typography.displaySmall,
                color = if (recordingStatus == RecordingStatus.RECORDING) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    TextSecondary
                },
                modifier = Modifier.testTag("recording_timer")
            )

            val activeFxCount = effectsConfig.activeEffectCount
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (activeFxCount > 0) StudioPanelElevated else StudioRack,
                border = BorderStroke(1.dp, if (activeFxCount > 0) EmeraldSafe.copy(alpha = 0.5f) else StudioBorder)
            ) {
                Text(
                    text = if (activeFxCount > 0) "Effects Tab: $activeFxCount Active" else "Effects Tab: None Active",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (activeFxCount > 0) EmeraldSafe else TextMuted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            if (recordingStatus == RecordingStatus.IDLE) {
                Button(
                    onClick = onStartRecording,
                    enabled = hasMicPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RecordCoral,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_recording_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FiberManualRecord,
                        contentDescription = "Start Recording",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start Recording", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (recordingStatus == RecordingStatus.RECORDING) {
                        FilledTonalButton(
                            onClick = onPauseRecording,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AmberContainer,
                                contentColor = AmberCaution
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("pause_recording_button")
                        ) {
                            Icon(imageVector = Icons.Filled.Pause, contentDescription = "Pause Recording")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pause", style = MaterialTheme.typography.titleSmall)
                        }
                    } else {
                        Button(
                            onClick = onResumeRecording,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSafe,
                                contentColor = StudioRack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("resume_recording_button")
                        ) {
                            Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = "Resume Recording")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Resume", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    Button(
                        onClick = onStopRecording,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RecordCoral,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("stop_recording_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Stop, contentDescription = "Stop Recording")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenImportAudio,
                enabled = recordingStatus == RecordingStatus.IDLE,
                border = BorderStroke(
                    1.dp,
                    if (recordingStatus == RecordingStatus.IDLE) CyanSignal.copy(alpha = 0.75f) else StudioBorder
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CyanContainer.copy(alpha = 0.45f),
                    contentColor = CyanSignal
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("import_audio_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AudioFile,
                    contentDescription = stringResource(R.string.audio_import_button),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.audio_import_button),
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

@Composable
private fun ActiveAudioStudioCard(
    playbackState: AudioPlaybackState,
    activeFxCount: Int,
    lastExported: ExportedAudioResult?,
    onTogglePlayPause: () -> Unit,
    onStopPlayback: () -> Unit,
    onSeek: (Long) -> Unit,
    onChangeSource: () -> Unit,
    onClearSource: () -> Unit,
    onSaveExport: () -> Unit,
    onShareExported: (ExportedAudioResult) -> Unit
) {
    val source = playbackState.source
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_audio_studio_card"),
        shape = MaterialTheme.shapes.large,
        color = StudioPanel,
        border = BorderStroke(1.dp, CyanSignal.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (playbackState.isImporting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = CyanSignal,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = "Decoding & preparing audio at 48 kHz...",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else if (source != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CyanContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (source.kind) {
                                    AudioSourceKind.RECORDED -> Icons.Filled.Mic
                                    AudioSourceKind.IMPORTED_VIDEO -> Icons.Filled.Movie
                                    AudioSourceKind.IMPORTED_AUDIO -> Icons.Filled.AudioFile
                                },
                                contentDescription = null,
                                tint = CyanSignal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = source.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${source.formatLabel} • Live Effects ($activeFxCount ON)",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSignal
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onChangeSource) {
                            Text("Replace", style = MaterialTheme.typography.labelSmall, color = CyanSignal)
                        }
                        IconButton(
                            onClick = onClearSource,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear active audio",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Play/Pause + Stop + Seek Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (playbackState.isPlaying) CyanSignal else StudioPanelElevated)
                            .testTag("audio_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause playback" else "Play with effects",
                            tint = if (playbackState.isPlaying) StudioRack else CyanSignal
                        )
                    }

                    IconButton(
                        onClick = onStopPlayback,
                        enabled = playbackState.isPlaying || playbackState.positionMs > 0L,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(StudioPanelElevated)
                            .testTag("audio_stop_playback_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "Stop playback",
                            tint = if (playbackState.isPlaying || playbackState.positionMs > 0L) {
                                RecordCoral
                            } else {
                                TextMuted
                            }
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Slider(
                            value = playbackState.positionMs.toFloat()
                                .coerceIn(0f, playbackState.durationMs.toFloat().coerceAtLeast(1f)),
                            onValueChange = { onSeek(it.toLong()) },
                            valueRange = 0f..playbackState.durationMs.toFloat().coerceAtLeast(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = CyanSignal,
                                activeTrackColor = CyanSignal,
                                inactiveTrackColor = StudioRack
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_seek_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatShortDuration(playbackState.positionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSignal
                            )
                            Text(
                                text = formatShortDuration(playbackState.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Text(
                    text = "Effects update live during foreground & background playback without resetting position.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (playbackState.isExporting) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { playbackState.exportProgress },
                            color = EmeraldSafe,
                            trackColor = StudioRack,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Exporting processed WAV (${(playbackState.exportProgress * 100).toInt()}%)...",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSafe
                        )
                    }
                }

                Button(
                    onClick = onSaveExport,
                    enabled = !playbackState.isExporting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldContainer,
                        contentColor = EmeraldSafe
                    ),
                    border = BorderStroke(1.dp, EmeraldSafe),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_audio_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Save,
                        contentDescription = stringResource(R.string.audio_save_button),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (playbackState.isExporting) "Saving Audio..." else stringResource(R.string.audio_save_button),
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                if (lastExported != null && !playbackState.isExporting) {
                    OutlinedButton(
                        onClick = { onShareExported(lastExported) },
                        border = BorderStroke(1.dp, CyanSignal.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanSignal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_exported_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.IosShare,
                            contentDescription = "Share saved WAV",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Saved WAV", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

private fun formatTimerMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun formatShortDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
