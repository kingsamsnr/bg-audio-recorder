package com.bgaudio.recorder

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RecordingUiState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val isAutoPaused: Boolean = false,
    val isMicMuted: Boolean = false,
    val isSignalActive: Boolean = false,
    val activeMode: RecordingMode = RecordingMode.INTERNAL_ONLY,
    val elapsedSeconds: Long = 0L,
    val errorMessage: String? = null,
    val completedVersion: Int = 0
)

class RecordingService : Service() {

    companion object {
        const val ACTION_START = "com.bgaudio.recorder.action.START"
        const val ACTION_PAUSE = "com.bgaudio.recorder.action.PAUSE"
        const val ACTION_RESUME = "com.bgaudio.recorder.action.RESUME"
        const val ACTION_TOGGLE_MIC_MUTE = "com.bgaudio.recorder.action.TOGGLE_MIC_MUTE"
        const val ACTION_STOP = "com.bgaudio.recorder.action.STOP"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_AUTO_PAUSE = "extra_auto_pause"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_DATA_INTENT = "extra_data_intent"

        private const val CHANNEL_ID = "bg_audio_recording_channel"
        private const val NOTIFICATION_ID = 1001

        private val _uiState = MutableStateFlow(RecordingUiState())
        val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

        fun clearError() {
            _uiState.value = _uiState.value.copy(errorMessage = null)
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var engine: AudioRecordingEngine? = null
    private var mediaProjection: MediaProjection? = null
    private var segmentStartMs = 0L
    private var accumulatedMs = 0L

    private val timerRunnable = object : Runnable {
        override fun run() {
            val state = _uiState.value
            if (state.isRecording && !state.isPaused && !state.isAutoPaused) {
                val totalMs = accumulatedMs + (System.currentTimeMillis() - segmentStartMs)
                _uiState.value = state.copy(elapsedSeconds = totalMs / 1000L)
                mainHandler.postDelayed(this, 1000L)
            }
        }
    }

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopRecordingSession()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecordingSession(intent)
            ACTION_PAUSE -> pauseRecordingSession()
            ACTION_RESUME -> resumeRecordingSession()
            ACTION_TOGGLE_MIC_MUTE -> toggleMicMute()
            ACTION_STOP -> stopRecordingSession()
        }
        return START_NOT_STICKY
    }

    private fun startRecordingSession(intent: Intent) {
        if (_uiState.value.isRecording) return

        val modeName = intent.getStringExtra(EXTRA_MODE) ?: RecordingMode.INTERNAL_ONLY.name
        val mode = runCatching { RecordingMode.valueOf(modeName) }.getOrDefault(RecordingMode.INTERNAL_ONLY)
        val autoPause = intent.getBooleanExtra(EXTRA_AUTO_PAUSE, false)

        val needsProjection = mode == RecordingMode.INTERNAL_ONLY || mode == RecordingMode.BOTH
        val serviceType = computeForegroundServiceType(mode)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, buildNotification(isPaused = false), serviceType)
        } else {
            startForeground(NOTIFICATION_ID, buildNotification(isPaused = false))
        }

        if (needsProjection) {
            val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            val data = IntentCompat.getParcelableExtra(intent, EXTRA_DATA_INTENT, Intent::class.java)
            if (resultCode != Activity.RESULT_OK || data == null) {
                failAndStop(getString(R.string.err_projection_denied))
                return
            }
            val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = projectionManager.getMediaProjection(resultCode, data)?.apply {
                registerCallback(projectionCallback, mainHandler)
            }
            if (mediaProjection == null) {
                failAndStop(getString(R.string.err_projection_denied))
                return
            }
        }

        accumulatedMs = 0L
        segmentStartMs = System.currentTimeMillis()
        _uiState.value = _uiState.value.copy(
            isRecording = true,
            isPaused = false,
            isAutoPaused = false,
            isMicMuted = false,
            isSignalActive = false,
            activeMode = mode,
            elapsedSeconds = 0L,
            errorMessage = null
        )
        mainHandler.post(timerRunnable)

        engine = AudioRecordingEngine(
            context = applicationContext,
            mode = mode,
            mediaProjection = mediaProjection,
            autoPauseOnSilence = autoPause,
            onSignalChanged = { active ->
                mainHandler.post {
                    if (_uiState.value.isRecording) {
                        _uiState.value = _uiState.value.copy(isSignalActive = active)
                    }
                }
            },
            onAutoPauseChanged = { autoPaused ->
                mainHandler.post {
                    handleAutoPauseTransition(autoPaused)
                }
            },
            onError = { msg ->
                mainHandler.post {
                    _uiState.value = _uiState.value.copy(errorMessage = msg)
                }
            },
            onStopped = {
                mainHandler.post {
                    cleanupAfterEngineStopped()
                }
            }
        ).also { it.start() }
    }

    private fun handleAutoPauseTransition(autoPaused: Boolean) {
        val state = _uiState.value
        if (!state.isRecording || state.isPaused) return
        if (autoPaused && !state.isAutoPaused) {
            accumulatedMs += (System.currentTimeMillis() - segmentStartMs)
            mainHandler.removeCallbacks(timerRunnable)
            _uiState.value = state.copy(isAutoPaused = true, elapsedSeconds = accumulatedMs / 1000L)
        } else if (!autoPaused && state.isAutoPaused) {
            segmentStartMs = System.currentTimeMillis()
            _uiState.value = state.copy(isAutoPaused = false)
            mainHandler.post(timerRunnable)
        }
    }

    private fun pauseRecordingSession() {
        val state = _uiState.value
        if (!state.isRecording || state.isPaused) return
        if (!state.isAutoPaused) {
            accumulatedMs += (System.currentTimeMillis() - segmentStartMs)
        }
        mainHandler.removeCallbacks(timerRunnable)
        engine?.pause()
        _uiState.value = state.copy(
            isPaused = true,
            isAutoPaused = false,
            elapsedSeconds = accumulatedMs / 1000L
        )
        updateNotification(isPaused = true)
    }

    private fun resumeRecordingSession() {
        val state = _uiState.value
        if (!state.isRecording || !state.isPaused) return
        segmentStartMs = System.currentTimeMillis()
        engine?.resume()
        _uiState.value = state.copy(isPaused = false, isAutoPaused = false)
        mainHandler.post(timerRunnable)
        updateNotification(isPaused = false)
    }

    private fun toggleMicMute() {
        val state = _uiState.value
        if (!state.isRecording) return
        val nextMuted = !state.isMicMuted
        engine?.setMicMuted(nextMuted)
        _uiState.value = state.copy(isMicMuted = nextMuted)
    }

    private fun stopRecordingSession() {
        mainHandler.removeCallbacks(timerRunnable)
        val currentEngine = engine
        if (currentEngine != null) {
            currentEngine.stop()
        } else {
            cleanupAfterEngineStopped()
        }
    }

    private fun failAndStop(message: String) {
        _uiState.value = _uiState.value.copy(
            isRecording = false,
            isPaused = false,
            isAutoPaused = false,
            isMicMuted = false,
            isSignalActive = false,
            elapsedSeconds = 0L,
            errorMessage = message
        )
        cleanupAfterEngineStopped()
    }

    private fun cleanupAfterEngineStopped() {
        mainHandler.removeCallbacks(timerRunnable)
        engine = null
        accumulatedMs = 0L

        runCatching {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        }
        mediaProjection = null

        val current = _uiState.value
        _uiState.value = current.copy(
            isRecording = false,
            isPaused = false,
            isAutoPaused = false,
            isMicMuted = false,
            isSignalActive = false,
            elapsedSeconds = 0L,
            completedVersion = current.completedVersion + 1
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun computeForegroundServiceType(mode: RecordingMode): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return 0
        return when (mode) {
            RecordingMode.MIC_ONLY -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                }
            }
            RecordingMode.INTERNAL_ONLY -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            RecordingMode.BOTH -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                }
            }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification(isPaused: Boolean) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(isPaused))
    }

    private fun buildNotification(isPaused: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val pauseResumeIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, RecordingService::class.java).apply {
                action = if (isPaused) ACTION_RESUME else ACTION_PAUSE
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, RecordingService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (isPaused) {
            getString(R.string.notification_paused_title)
        } else {
            getString(R.string.notification_title)
        }
        val pauseLabel = if (isPaused) {
            getString(R.string.notification_resume)
        } else {
            getString(R.string.notification_pause)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(R.drawable.ic_mic)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .addAction(R.drawable.ic_mic, pauseLabel, pauseResumeIntent)
            .addAction(R.drawable.ic_stop, getString(R.string.notification_stop), stopIntent)
            .build()
    }

    override fun onDestroy() {
        stopRecordingSession()
        super.onDestroy()
    }
}
