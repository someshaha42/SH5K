package com.example.voxforge.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.framescope.MainActivity
import com.example.voxforge.audio.RecordingStatus
import com.example.voxforge.data.AudioStudioSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service keeping Audio Studio recording (microphone), real-time Effects
 * playback (mediaPlayback), and WAV export (mediaProcessing) running smoothly in both
 * foreground and background until explicitly stopped or completed.
 */
class AudioStudioForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var exportJob: Job? = null

    @Volatile
    private var lastProgressNotifMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val session = AudioStudioSession.get(applicationContext)
        when (intent?.action) {
            ACTION_SYNC_STATE -> {
                refreshForegroundNotification(session)
            }

            ACTION_START_EXPORT -> {
                startBackgroundExportJob(session)
            }

            ACTION_PAUSE_REC -> {
                session.pauseRecording()
            }

            ACTION_RESUME_REC -> {
                session.resumeRecording()
            }

            ACTION_STOP_REC -> {
                session.stopRecording()
            }

            ACTION_PAUSE_PLAYBACK -> {
                session.pausePlayback()
            }

            ACTION_STOP_PLAYBACK -> {
                session.stopPlayback()
            }

            ACTION_STOP_SERVICE -> {
                stopSelfCleanly()
            }
        }
        return START_NOT_STICKY
    }

    private fun startBackgroundExportJob(session: AudioStudioSession) {
        if (exportJob?.isActive == true) return
        val source = session.playbackEngine.state.value.source
        if (source == null) {
            refreshForegroundNotification(session)
            return
        }
        val effectsSnapshot = session.effectsConfig.value
        session.playbackEngine.setExporting(true, 0f)
        refreshForegroundNotification(session)

        exportJob = serviceScope.launch {
            val result = runCatching {
                session.mediaImportRepo.renderAndExportWav(
                    source = source,
                    effectsConfig = effectsSnapshot,
                    onProgress = { pct ->
                        session.playbackEngine.setExporting(true, pct)
                        val now = System.currentTimeMillis()
                        if (now - lastProgressNotifMs >= 350L || pct >= 0.99f) {
                            lastProgressNotifMs = now
                            updateProgressNotification(session, (pct * 100).toInt().coerceIn(0, 100))
                        }
                    }
                )
            }
            result.onSuccess { exported ->
                session.onExportCompleted(exported)
                postExportCompleteNotification(exported.file.name, exported.savedToMusicLibrary)
            }.onFailure { err ->
                val msg = err.message ?: "Unknown export error"
                session.onExportFailed(msg)
                postExportFailedNotification(msg)
            }
            refreshForegroundNotification(session)
        }
    }

    private fun refreshForegroundNotification(session: AudioStudioSession) {
        val recStatus = session.recordingStatus.value
        val isRecording = recStatus != RecordingStatus.IDLE
        val isRecPaused = recStatus == RecordingStatus.PAUSED || recStatus == RecordingStatus.INTERRUPTED_PAUSED
        val pbState = session.playbackEngine.state.value
        val isPlaying = pbState.isPlaying
        val isExporting = pbState.isExporting || (exportJob?.isActive == true)

        val hasMicPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        var typeMask = 0
        if (isRecording && hasMicPerm) {
            typeMask = typeMask or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        }
        if (isPlaying) {
            typeMask = typeMask or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        }
        if (isExporting) {
            typeMask = typeMask or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
        }

        if (typeMask == 0) {
            stopSelfCleanly()
            return
        }

        acquireWakeLock()
        val notification = buildNotification(
            isRecording = isRecording,
            isRecPaused = isRecPaused,
            isPlaying = isPlaying,
            isExporting = isExporting,
            exportProgressPct = (pbState.exportProgress * 100).toInt().coerceIn(0, 100)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, typeMask)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateProgressNotification(session: AudioStudioSession, pct: Int) {
        val recStatus = session.recordingStatus.value
        val pbState = session.playbackEngine.state.value
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = buildNotification(
            isRecording = recStatus != RecordingStatus.IDLE,
            isRecPaused = recStatus == RecordingStatus.PAUSED || recStatus == RecordingStatus.INTERRUPTED_PAUSED,
            isPlaying = pbState.isPlaying,
            isExporting = true,
            exportProgressPct = pct
        )
        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }

    private fun postExportCompleteNotification(fileName: String, savedToMusic: Boolean) {
        val openPending = createOpenAppPendingIntent(COMPLETE_NOTIFICATION_ID)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val detail = if (savedToMusic) {
            "$fileName saved to Music/FrameScopeAudio"
        } else {
            "$fileName saved"
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("${getString(R.string.export_notification_complete_title)} • 100%")
            .setContentText(detail)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(COMPLETE_NOTIFICATION_ID, notification) }
    }

    private fun postExportFailedNotification(message: String) {
        val openPending = createOpenAppPendingIntent(COMPLETE_NOTIFICATION_ID)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("Audio Export Failed")
            .setContentText(message)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(COMPLETE_NOTIFICATION_ID, notification) }
    }

    private fun stopSelfCleanly() {
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        exportJob?.cancel()
        serviceScope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FrameScope::AudioStudioWakeLock").apply {
            setReferenceCounted(false)
            acquire(4 * 60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.audio_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.audio_notification_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun createOpenAppPendingIntent(requestCode: Int): PendingIntent {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            requestCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(
        isRecording: Boolean,
        isRecPaused: Boolean,
        isPlaying: Boolean,
        isExporting: Boolean,
        exportProgressPct: Int
    ): Notification {
        val openPending = createOpenAppPendingIntent(0)

        val title = when {
            isRecording && isRecPaused -> getString(R.string.audio_notification_paused)
            isRecording -> getString(R.string.audio_notification_recording)
            isExporting -> getString(R.string.audio_notification_exporting)
            isPlaying -> getString(R.string.audio_notification_playing)
            else -> getString(R.string.audio_studio_title)
        }
        val subtitle = when {
            isRecording && isRecPaused -> "WAV 48 kHz • Recording paused"
            isRecording -> "WAV 48 kHz • Recording in progress"
            isExporting -> "Rendering processed WAV • $exportProgressPct%"
            isPlaying -> "Applying Effects live in background"
            else -> "Audio Studio active"
        }

        val smallIcon = when {
            isRecording -> android.R.drawable.ic_btn_speak_now
            isExporting -> android.R.drawable.stat_sys_download
            else -> android.R.drawable.ic_media_play
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (isExporting) {
            builder.setProgress(100, exportProgressPct, false)
        }

        if (isRecording) {
            if (isRecPaused) {
                val resumePending = PendingIntent.getService(
                    this,
                    11,
                    Intent(this, AudioStudioForegroundService::class.java).setAction(ACTION_RESUME_REC),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, getString(R.string.notification_action_resume), resumePending)
            } else {
                val pausePending = PendingIntent.getService(
                    this,
                    12,
                    Intent(this, AudioStudioForegroundService::class.java).setAction(ACTION_PAUSE_REC),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, getString(R.string.notification_action_pause), pausePending)
            }
            val stopPending = PendingIntent.getService(
                this,
                13,
                Intent(this, AudioStudioForegroundService::class.java).setAction(ACTION_STOP_REC),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, getString(R.string.notification_action_stop), stopPending)
        } else if (isPlaying) {
            val pausePbPending = PendingIntent.getService(
                this,
                21,
                Intent(this, AudioStudioForegroundService::class.java).setAction(ACTION_PAUSE_PLAYBACK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stopPbPending = PendingIntent.getService(
                this,
                22,
                Intent(this, AudioStudioForegroundService::class.java).setAction(ACTION_STOP_PLAYBACK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, getString(R.string.notification_action_pause), pausePbPending)
            builder.addAction(0, getString(R.string.notification_action_stop), stopPbPending)
        }

        return builder.build()
    }

    companion object {
        const val CHANNEL_ID = "framescope_audio_studio"
        const val NOTIFICATION_ID = 4095
        const val COMPLETE_NOTIFICATION_ID = 4096

        const val ACTION_SYNC_STATE = "com.example.voxforge.SYNC_STATE"
        const val ACTION_START_EXPORT = "com.example.voxforge.START_EXPORT"
        const val ACTION_STOP_SERVICE = "com.example.voxforge.STOP"
        private const val ACTION_PAUSE_REC = "com.example.voxforge.PAUSE_REC"
        private const val ACTION_RESUME_REC = "com.example.voxforge.RESUME_REC"
        private const val ACTION_STOP_REC = "com.example.voxforge.STOP_REC"
        private const val ACTION_PAUSE_PLAYBACK = "com.example.voxforge.PAUSE_PB"
        private const val ACTION_STOP_PLAYBACK = "com.example.voxforge.STOP_PB"

        fun syncServiceState(
            context: Context,
            isRecording: Boolean,
            isRecordingPaused: Boolean,
            isPlaying: Boolean,
            isExporting: Boolean
        ) {
            val active = isRecording || isPlaying || isExporting
            if (!active) {
                val stopIntent = Intent(context, AudioStudioForegroundService::class.java).setAction(ACTION_STOP_SERVICE)
                runCatching { context.startService(stopIntent) }
            } else {
                val intent = Intent(context, AudioStudioForegroundService::class.java).apply {
                    action = ACTION_SYNC_STATE
                    putExtra("rec_paused", isRecordingPaused)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }
}
