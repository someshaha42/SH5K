package com.example.voxforge.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.voxforge.ui.AudioStudioTab
import com.example.voxforge.ui.AudioStudioViewModel
import com.example.voxforge.ui.theme.AudioStudioTheme
import com.example.voxforge.ui.theme.CyanContainer
import com.example.voxforge.ui.theme.CyanSignal
import com.example.voxforge.ui.theme.EmeraldSafe
import com.example.voxforge.ui.theme.RecordCoral
import com.example.voxforge.ui.theme.StudioBorder
import com.example.voxforge.ui.theme.StudioObsidian
import com.example.voxforge.ui.theme.StudioPanel
import com.example.voxforge.ui.theme.StudioRack
import com.example.voxforge.ui.theme.TextSecondary

@Composable
fun AudioStudioScreen(
    onBack: () -> Unit,
    viewModel: AudioStudioViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val hasMicPermission by viewModel.hasMicPermission.collectAsStateWithLifecycle()
    val hardwareState by viewModel.hardwareState.collectAsStateWithLifecycle()
    val recordingStatus by viewModel.recordingStatus.collectAsStateWithLifecycle()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val effectsConfig by viewModel.effectsConfig.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val showImportOverlay by viewModel.showImportOverlay.collectAsStateWithLifecycle()
    val lastExported by viewModel.lastExported.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        viewModel.setMicPermissionGranted(micGranted)
    }

    val audioFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAudioUri(uri)
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importVideoUri(uri)
        }
    }

    val requestPermissions = {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(perms)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.setMicPermissionGranted(granted)
        if (!granted) {
            requestPermissions()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.setMicPermissionGranted(granted)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = !showImportOverlay && selectedTab != AudioStudioTab.RECORDER) {
        viewModel.selectTab(AudioStudioTab.RECORDER)
    }

    val openAppSettings = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        context.startActivity(intent)
    }

    val shareExportedResult: (com.example.voxforge.data.ExportedAudioResult) -> Unit = { exported ->
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, exported.shareUri)
            putExtra(Intent.EXTRA_SUBJECT, exported.file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Audio (${exported.file.name})"))
    }

    AudioStudioTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = StudioObsidian,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Surface(
                        color = StudioRack,
                        tonalElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.statusBarsPadding()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("audio_studio_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to Tools",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = CyanSignal,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.audio_studio_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            HorizontalDivider(color = StudioBorder)
                        }
                    }
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .background(StudioRack)
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(color = StudioBorder)
                        NavigationBar(
                            containerColor = StudioRack,
                            tonalElevation = 0.dp
                        ) {
                            // Tab 1: Home / Recorder
                            val recSelected = selectedTab == AudioStudioTab.RECORDER
                            NavigationBarItem(
                                selected = recSelected,
                                onClick = { viewModel.selectTab(AudioStudioTab.RECORDER) },
                                icon = {
                                    Icon(
                                        imageVector = if (recSelected) Icons.Filled.Mic else Icons.Outlined.Mic,
                                        contentDescription = stringResource(R.string.audio_tab_recorder)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.audio_tab_recorder),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanSignal,
                                    selectedTextColor = CyanSignal,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                    indicatorColor = CyanContainer
                                ),
                                modifier = Modifier.testTag("audio_nav_tab_home")
                            )

                            // Tab 2 (bottom-right): Effects
                            val fxSelected = selectedTab == AudioStudioTab.EFFECTS
                            val activeFxCount = effectsConfig.activeEffectCount
                            NavigationBarItem(
                                selected = fxSelected,
                                onClick = { viewModel.selectTab(AudioStudioTab.EFFECTS) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (activeFxCount > 0) {
                                                Badge(containerColor = EmeraldSafe) {
                                                    Text("$activeFxCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (fxSelected) Icons.Filled.GraphicEq else Icons.Outlined.GraphicEq,
                                            contentDescription = stringResource(R.string.audio_tab_effects)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.audio_tab_effects),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanSignal,
                                    selectedTextColor = CyanSignal,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                    indicatorColor = CyanContainer
                                ),
                                modifier = Modifier.testTag("audio_nav_tab_effects")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    statusBanner?.let { bannerMsg ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = StudioPanel,
                            border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = bannerMsg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = viewModel::dismissBanner,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss message",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    when (selectedTab) {
                        AudioStudioTab.RECORDER -> AudioHomeScreen(
                            hasMicPermission = hasMicPermission,
                            hardwareState = hardwareState,
                            recordingStatus = recordingStatus,
                            recordingDurationMs = recordingDurationMs,
                            effectsConfig = effectsConfig,
                            playbackState = playbackState,
                            lastExported = lastExported,
                            onRequestMicPermission = requestPermissions,
                            onOpenAppSettings = openAppSettings,
                            onStartRecording = viewModel::startRecording,
                            onPauseRecording = viewModel::pauseRecording,
                            onResumeRecording = viewModel::resumeRecording,
                            onStopRecording = viewModel::stopRecording,
                            onOpenImportAudio = viewModel::openImportOverlay,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onStopPlayback = viewModel::stopPlayback,
                            onSeekPlayback = viewModel::seekPlayback,
                            onClearSource = viewModel::clearSource,
                            onSaveExport = viewModel::startBackgroundExport,
                            onShareExported = shareExportedResult
                        )

                        AudioStudioTab.EFFECTS -> AudioEffectsScreen(
                            config = effectsConfig,
                            onNoiseGateChanged = viewModel::updateNoiseGateConfig,
                            onLowPassChanged = viewModel::updateLowPassConfig,
                            onHighPassChanged = viewModel::updateHighPassConfig,
                            onEqualizerChanged = viewModel::updateEqualizerConfig,
                            onReverbChanged = viewModel::updateReverbConfig,
                            onEchoChanged = viewModel::updateEchoConfig,
                            onHallChanged = viewModel::updateHallConfig
                        )
                    }
                }
            }

            if (showImportOverlay) {
                ImportAudioOverlay(
                    onLaunchAudioPicker = {
                        audioFileLauncher.launch(arrayOf("audio/*", "application/ogg"))
                    },
                    onLaunchVideoPicker = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onDismiss = viewModel::closeImportOverlay
                )
            }
        }
    }
}
