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
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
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
    val elapsedSeconds: Long = 0L,
    val errorMessage: String? = null,
    val completedVersion: Int = 0
)

class RecordingService : Service() {

    companion object {
        const val ACTION_START = "com.bgaudio.recorder.action.START"
        const val ACTION_STOP = "com.bgaudio.recorder.action.STOP"
        const val EXTRA_MODE = "extra_mode"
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
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var startTimeMs = 0L

    private val timerRunnable = object : Runnable {
        override fun run() {
            if (_uiState.value.isRecording) {
                val elapsed = (System.currentTimeMillis() - startTimeMs) / 1000L
                _uiState.value = _uiState.value.copy(elapsedSeconds = elapsed)
                mainHandler.postDelayed(this, 1000L)
            }
        }
    }

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopRecordingSession()
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            stopRecordingSession()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecordingSession(intent)
            ACTION_STOP -> stopRecordingSession()
        }
        return START_NOT_STICKY
    }

    private fun startRecordingSession(intent: Intent) {
        if (_uiState.value.isRecording) return

        val modeName = intent.getStringExtra(EXTRA_MODE) ?: RecordingMode.MIC_ONLY.name
        val mode = runCatching { RecordingMode.valueOf(modeName) }.getOrDefault(RecordingMode.MIC_ONLY)

        val needsProjection = mode == RecordingMode.INTERNAL_ONLY || mode == RecordingMode.BOTH
        val serviceType = computeForegroundServiceType(mode)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, buildNotification(), serviceType)
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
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

        requestAudioFocus()
        startTimeMs = System.currentTimeMillis()
        _uiState.value = _uiState.value.copy(
            isRecording = true,
            elapsedSeconds = 0L,
            errorMessage = null
        )
        mainHandler.post(timerRunnable)

        engine = AudioRecordingEngine(
            context = applicationContext,
            mode = mode,
            mediaProjection = mediaProjection,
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
            elapsedSeconds = 0L,
            errorMessage = message
        )
        cleanupAfterEngineStopped()
    }

    private fun cleanupAfterEngineStopped() {
        mainHandler.removeCallbacks(timerRunnable)
        engine = null
        abandonAudioFocus()

        runCatching {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        }
        mediaProjection = null

        val current = _uiState.value
        _uiState.value = current.copy(
            isRecording = false,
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

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener(audioFocusListener, mainHandler)
            .build()
        focusRequest = req
        manager.requestAudioFocus(req)
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        focusRequest?.let { manager.abandonAudioFocusRequest(it) }
        focusRequest = null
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

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, RecordingService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(R.drawable.ic_mic)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .addAction(R.drawable.ic_stop, getString(R.string.notification_stop), stopIntent)
            .build()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep recording in background; service only stops via Stop button or interruption.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        stopRecordingSession()
        super.onDestroy()
    }
}
