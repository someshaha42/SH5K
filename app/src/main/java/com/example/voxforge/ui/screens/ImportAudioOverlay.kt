package com.example.voxforge.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.voxforge.ui.theme.CyanContainer
import com.example.voxforge.ui.theme.CyanSignal
import com.example.voxforge.ui.theme.StudioBorder
import com.example.voxforge.ui.theme.StudioObsidian
import com.example.voxforge.ui.theme.StudioPanel
import com.example.voxforge.ui.theme.StudioRack
import com.example.voxforge.ui.theme.TextSecondary

/**
 * Zero-permission Import Audio overlay supporting:
 * 1) Device Audio Files via Android Storage Access Framework (OpenDocument)
 * 2) Video Audio Track Extraction via Android Photo Picker (PickVisualMedia.VideoOnly)
 */
@Composable
fun ImportAudioOverlay(
    onLaunchAudioPicker: () -> Unit,
    onLaunchVideoPicker: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("import_audio_overlay"),
        color = StudioObsidian
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioRack)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = CyanSignal
                        )
                        Text(
                            text = stringResource(R.string.audio_import_button),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("import_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close import screen",
                            tint = TextSecondary
                        )
                    }
                }

                HorizontalDivider(color = StudioBorder)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Option 1: Audio File Picker (zero-permission SAF)
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = StudioPanel,
                        border = BorderStroke(1.dp, CyanSignal.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(CyanContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AudioFile,
                                    contentDescription = null,
                                    tint = CyanSignal,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = "Import Audio File",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Choose WAV, MP3, M4A, AAC, FLAC, or OGG from your device storage. Decoded cleanly to 48 kHz for live Effects playback & export.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Button(
                                onClick = onLaunchAudioPicker,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanSignal,
                                    contentColor = StudioRack
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("import_choose_audio_button")
                            ) {
                                Icon(imageVector = Icons.Filled.AudioFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Choose Audio File", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }

                    // Option 2: Extract Audio from Video (zero-permission Photo Picker)
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = StudioPanel,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(StudioRack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Movie,
                                    contentDescription = null,
                                    tint = CyanSignal,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = "Extract Audio from Video",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pick any video clip to extract its audio track into Audio Studio without altering the original video.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Button(
                                onClick = onLaunchVideoPicker,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioRack,
                                    contentColor = CyanSignal
                                ),
                                border = BorderStroke(1.dp, CyanSignal.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("import_choose_video_button")
                            ) {
                                Icon(imageVector = Icons.Filled.VideoFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Choose Video File", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
