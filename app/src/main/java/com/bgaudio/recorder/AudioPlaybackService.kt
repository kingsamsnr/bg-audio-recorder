package com.bgaudio.recorder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackUiState(
    val isPlaying: Boolean = false,
    val currentTitle: String = "",
    val currentUri: String = "",
    val errorMessage: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queueIndex: Int = 0,
    val queueSize: Int = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val speed: Float = 1.0f,
    val sleepMinutesLeft: Int = 0,
    val eqPresetIndex: Int = -1,
    val bassStrength: Int = 0
)

class AudioPlaybackService : MediaSessionService() {

    companion object {
        private const val ACTION_PLAY_QUEUE = "com.bgaudio.recorder.playback.PLAY_QUEUE"
        private const val EXTRA_URIS = "extra_uris"
        private const val EXTRA_NAMES = "extra_names"
        private const val EXTRA_INDEX = "extra_index"
        private const val PLAYBACK_NOTIF_ID = 1001
        private const val PLAYBACK_CHANNEL_ID = "default_channel_id"

        private val _state = MutableStateFlow(PlaybackUiState())
        val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

        private var instance: AudioPlaybackService? = null

        // In-memory queue holder avoids Binder TransactionTooLargeException on 900+ track libraries
        @Volatile
        private var pendingUris: List<String> = emptyList()
        @Volatile
        private var pendingNames: List<String> = emptyList()
        @Volatile
        private var pendingIndex: Int = 0

        fun setPendingQueue(uris: List<String>, names: List<String>, startIndex: Int) {
            pendingUris = uris.toList()
            pendingNames = names.toList()
            pendingIndex = startIndex
        }

        fun playPendingQueue(context: Context) {
            val uris = pendingUris
            val names = pendingNames
            val idx = pendingIndex
            if (uris.isEmpty()) return
            playQueue(context, uris, names, idx)
        }

        fun playQueue(context: Context, uris: List<String>, names: List<String>, startIndex: Int) {
            if (uris.isEmpty()) return
            pendingUris = uris.toList()
            pendingNames = names.toList()
            pendingIndex = startIndex
            val inst = instance
            if (inst != null) {
                inst.loadAndPlay(pendingUris, pendingNames, pendingIndex)
            } else {
                val intent = Intent(context, AudioPlaybackService::class.java).apply {
                    action = ACTION_PLAY_QUEUE
                    putExtra(EXTRA_INDEX, startIndex)
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun togglePlayPause() {
            val p = instance?.exoPlayer ?: return
            if (p.isPlaying) p.pause() else p.play()
        }

        fun seekTo(positionMs: Long) {
            val p = instance?.exoPlayer ?: return
            p.seekTo(positionMs.coerceIn(0L, p.duration.coerceAtLeast(0L)))
            instance?.publishState()
        }

        fun seekBy(deltaMs: Long) {
            val p = instance?.exoPlayer ?: return
            seekTo(p.currentPosition + deltaMs)
        }

        fun next() {
            instance?.exoPlayer?.seekToNextMediaItem()
        }

        fun previous() {
            val p = instance?.exoPlayer ?: return
            if (p.currentPosition > 3000L) {
                p.seekTo(0L)
            } else {
                p.seekToPreviousMediaItem()
            }
        }

        fun toggleShuffle() {
            val p = instance?.exoPlayer ?: return
            p.shuffleModeEnabled = !p.shuffleModeEnabled
            instance?.publishState()
        }

        fun cycleRepeat() {
            val p = instance?.exoPlayer ?: return
            p.repeatMode = when (p.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            instance?.publishState()
        }

        fun setSpeed(speed: Float) {
            val p = instance?.exoPlayer ?: return
            p.setPlaybackSpeed(speed)
            instance?.publishState()
        }

        fun setSleepTimer(minutes: Int) {
            instance?.configureSleepTimer(minutes)
        }

        fun getPresetNames(): List<String> {
            val service = instance ?: return emptyList()
            service.initAudioEffects()
            val eq = service.equalizer ?: return emptyList()
            return List(eq.numberOfPresets.toInt()) { i -> eq.getPresetName(i.toShort()) }
        }

        fun applyEqualizer(presetIndex: Int, bassStrength: Int) {
            instance?.updateAudioEffects(presetIndex, bassStrength)
        }
    }

    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    private var queueNames: List<String> = emptyList()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var sleepEndTimeMs = 0L
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastSavedUri: String = ""
    private var lastSavedPosMs: Long = 0L

    private val progressRunnable = object : Runnable {
        override fun run() {
            publishState()
            if (exoPlayer?.isPlaying == true || sleepEndTimeMs > 0L) {
                mainHandler.postDelayed(this, 500L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(30_000, 60_000, 2_500, 5_000)
            .build()

        val player = ExoPlayer.Builder(this)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateWakeLock(isPlaying)
                if (!isPlaying) {
                    saveCurrentResumePosition(force = true)
                }
                publishState()
                if (isPlaying) {
                    mainHandler.removeCallbacks(progressRunnable)
                    mainHandler.post(progressRunnable)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                saveCurrentResumePosition(force = true)
                mediaItem?.mediaId?.let { uri ->
                    if (isLocalAudioUri(uri)) {
                        AudioLibraryStore.addRecent(applicationContext, uri)
                    }
                }
                publishState()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                publishState()
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.value = _state.value.copy(
                    errorMessage = error.message ?: "Audio playback failed."
                )
                val retryPosition = player.currentPosition.coerceAtLeast(0L)
                val retryMediaItemIndex = player.currentMediaItemIndex
                mainHandler.postDelayed({
                    val current = exoPlayer ?: return@postDelayed
                    if (current.currentMediaItemIndex != retryMediaItemIndex ||
                        current.playbackState == Player.STATE_IDLE
                    ) {
                        current.seekTo(retryMediaItemIndex, retryPosition)
                    }
                    current.prepare()
                    current.play()
                }, 800L)
                publishState()
            }
        })

        exoPlayer = player
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureForegroundNotification()
        if (intent?.action == ACTION_PLAY_QUEUE) {
            val uris = intent.getStringArrayListExtra(EXTRA_URIS)?.takeIf { it.isNotEmpty() } ?: pendingUris
            val names = intent.getStringArrayListExtra(EXTRA_NAMES)?.takeIf { it.isNotEmpty() } ?: pendingNames
            val index = if (intent.hasExtra(EXTRA_INDEX)) intent.getIntExtra(EXTRA_INDEX, 0) else pendingIndex
            loadAndPlay(uris, names, index)
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (exoPlayer?.isPlaying != true) {
            stopSelf()
        }
    }

    private fun ensureForegroundNotification() {
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(PLAYBACK_CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        PLAYBACK_CHANNEL_ID,
                        getString(R.string.app_name),
                        NotificationManager.IMPORTANCE_LOW
                    )
                )
            }
            val title = _state.value.currentTitle.ifEmpty { getString(R.string.app_name) }
            val notif = NotificationCompat.Builder(this, PLAYBACK_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(title)
                .setContentText(getString(R.string.player_title))
                .setOngoing(true)
                .setSilent(true)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    PLAYBACK_NOTIF_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(PLAYBACK_NOTIF_ID, notif)
            }
        }
    }

    private fun updateWakeLock(hold: Boolean) {
        runCatching {
            if (hold) {
                if (wakeLock == null) {
                    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                    wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Recdio::AudioPlayback")
                        .apply { setReferenceCounted(false) }
                }
                if (wakeLock?.isHeld == false) {
                    wakeLock?.acquire(4 * 60 * 60 * 1000L)
                }
            } else {
                if (wakeLock?.isHeld == true) {
                    wakeLock?.release()
                }
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    private fun loadAndPlay(uris: List<String>, names: List<String>, startIndex: Int) {
        val player = exoPlayer ?: return
        if (uris.isEmpty()) return
        queueNames = names
        _state.value = _state.value.copy(errorMessage = null)

        val items = uris.mapIndexed { idx, uriStr ->
            val title = names.getOrElse(idx) { "Audio" }
            MediaItem.Builder()
                .setMediaId(uriStr)
                .setUri(Uri.parse(uriStr))
                .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
                .build()
        }
        val safeIdx = startIndex.coerceIn(0, items.lastIndex)
        val resumePos = PlaybackResumeStore.getPosition(applicationContext, uris[safeIdx])
        player.setMediaItems(items, safeIdx, resumePos)
        player.prepare()
        player.play()
        if (isLocalAudioUri(uris[safeIdx])) {
            AudioLibraryStore.addRecent(applicationContext, uris[safeIdx])
        }
        publishState()
    }

    private fun isLocalAudioUri(uri: String): Boolean {
        return Uri.parse(uri).scheme in setOf("content", "file")
    }

    private fun initAudioEffects() {
        val sessionId = exoPlayer?.audioSessionId ?: return
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
        if (equalizer != null || bassBoost != null) return
        runCatching {
            equalizer = Equalizer(0, sessionId).apply { enabled = false }
            bassBoost = BassBoost(0, sessionId).apply { enabled = false }
        }
    }

    private fun updateAudioEffects(presetIndex: Int, bassStrength: Int) {
        initAudioEffects()
        val clampedBass = bassStrength.coerceIn(0, 1000)
        val activePreset = if (presetIndex >= 0 &&
            presetIndex < (equalizer?.numberOfPresets?.toInt() ?: 0)
        ) {
            presetIndex
        } else {
            -1
        }
        runCatching {
            equalizer?.let { eq ->
                if (activePreset >= 0) {
                    eq.enabled = true
                    eq.usePreset(activePreset.toShort())
                } else {
                    eq.enabled = false
                }
            }
            bassBoost?.let { bb ->
                if (bb.strengthSupported && clampedBass > 0) {
                    bb.enabled = true
                    bb.setStrength(clampedBass.toShort())
                } else {
                    bb.enabled = false
                }
            }
        }
        _state.value = _state.value.copy(
            eqPresetIndex = activePreset,
            bassStrength = clampedBass
        )
    }

    private fun configureSleepTimer(minutes: Int) {
        sleepEndTimeMs = if (minutes > 0) {
            System.currentTimeMillis() + minutes * 60_000L
        } else {
            0L
        }
        mainHandler.removeCallbacks(progressRunnable)
        mainHandler.post(progressRunnable)
        publishState()
    }

    private fun publishState() {
        val p = exoPlayer ?: return
        val idx = p.currentMediaItemIndex
        val currentItem = p.currentMediaItem
        val title = currentItem?.mediaMetadata?.title?.toString()
            ?: queueNames.getOrNull(idx)
            ?: _state.value.currentTitle

        var sleepMinsLeft = 0
        if (sleepEndTimeMs > 0L) {
            val remainingMs = sleepEndTimeMs - System.currentTimeMillis()
            if (remainingMs <= 0L) {
                sleepEndTimeMs = 0L
                p.pause()
            } else {
                sleepMinsLeft = ((remainingMs + 59_999L) / 60_000L).toInt()
            }
        }

        val currentUri = currentItem?.mediaId ?: _state.value.currentUri
        val posMs = p.currentPosition.coerceAtLeast(0L)
        saveCurrentResumePosition(force = false, uriOverride = currentUri, posOverride = posMs)

        _state.value = _state.value.copy(
            isPlaying = p.isPlaying,
            currentTitle = title,
            currentUri = currentUri,
            positionMs = posMs,
            durationMs = p.duration.coerceAtLeast(0L),
            queueIndex = idx,
            queueSize = p.mediaItemCount,
            shuffleEnabled = p.shuffleModeEnabled,
            repeatMode = p.repeatMode,
            speed = p.playbackParameters.speed,
            sleepMinutesLeft = sleepMinsLeft
        )
    }

    private fun saveCurrentResumePosition(
        force: Boolean,
        uriOverride: String? = null,
        posOverride: Long? = null
    ) {
        val p = exoPlayer ?: return
        val uri = uriOverride ?: p.currentMediaItem?.mediaId ?: _state.value.currentUri
        val posMs = (posOverride ?: p.currentPosition).coerceAtLeast(0L)
        if (uri.isEmpty() || !isLocalAudioUri(uri) || posMs <= 3000L) return
        if (force || uri != lastSavedUri || kotlin.math.abs(posMs - lastSavedPosMs) >= 5000L) {
            lastSavedUri = uri
            lastSavedPosMs = posMs
            PlaybackResumeStore.savePosition(applicationContext, uri, posMs)
        }
    }

    override fun onDestroy() {
        saveCurrentResumePosition(force = true)
        updateWakeLock(false)
        mainHandler.removeCallbacks(progressRunnable)
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        instance = null
        super.onDestroy()
    }
}
