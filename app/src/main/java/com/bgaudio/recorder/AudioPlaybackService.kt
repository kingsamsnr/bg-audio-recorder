package com.bgaudio.recorder

import android.content.Context
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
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
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queueIndex: Int = 0,
    val queueSize: Int = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val speed: Float = 1.0f,
    val sleepMinutesLeft: Int = 0,
    val eqPresetIndex: Int = 0,
    val bassStrength: Int = 0
)

class AudioPlaybackService : MediaSessionService() {

    companion object {
        private const val ACTION_PLAY_QUEUE = "com.bgaudio.recorder.playback.PLAY_QUEUE"
        private const val EXTRA_URIS = "extra_uris"
        private const val EXTRA_NAMES = "extra_names"
        private const val EXTRA_INDEX = "extra_index"

        private val _state = MutableStateFlow(PlaybackUiState())
        val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

        private var instance: AudioPlaybackService? = null

        fun playQueue(context: Context, uris: List<String>, names: List<String>, startIndex: Int) {
            val inst = instance
            if (inst != null) {
                inst.loadAndPlay(uris, names, startIndex)
            } else {
                val intent = Intent(context, AudioPlaybackService::class.java).apply {
                    action = ACTION_PLAY_QUEUE
                    putStringArrayListExtra(EXTRA_URIS, ArrayList(uris))
                    putStringArrayListExtra(EXTRA_NAMES, ArrayList(names))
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
            val eq = instance?.equalizer ?: return emptyList()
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

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                publishState()
                if (isPlaying) {
                    mainHandler.removeCallbacks(progressRunnable)
                    mainHandler.post(progressRunnable)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                mediaItem?.mediaId?.let { uri ->
                    AudioLibraryStore.addRecent(applicationContext, uri)
                }
                publishState()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                publishState()
            }
        })

        exoPlayer = player
        mediaSession = MediaSession.Builder(this, player).build()
        initAudioEffects(player.audioSessionId)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_PLAY_QUEUE) {
            val uris = intent.getStringArrayListExtra(EXTRA_URIS) ?: emptyList()
            val names = intent.getStringArrayListExtra(EXTRA_NAMES) ?: emptyList()
            val index = intent.getIntExtra(EXTRA_INDEX, 0)
            loadAndPlay(uris, names, index)
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    private fun loadAndPlay(uris: List<String>, names: List<String>, startIndex: Int) {
        val player = exoPlayer ?: return
        if (uris.isEmpty()) return
        queueNames = names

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
        AudioLibraryStore.addRecent(applicationContext, uris[safeIdx])
        publishState()
    }

    private fun initAudioEffects(sessionId: Int) {
        runCatching {
            equalizer = Equalizer(0, sessionId).apply { enabled = true }
            bassBoost = BassBoost(0, sessionId).apply { enabled = true }
        }
    }

    private fun updateAudioEffects(presetIndex: Int, bassStrength: Int) {
        runCatching {
            equalizer?.let { eq ->
                if (presetIndex in 0 until eq.numberOfPresets) {
                    eq.usePreset(presetIndex.toShort())
                }
            }
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    bb.setStrength(bassStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
        _state.value = _state.value.copy(
            eqPresetIndex = presetIndex,
            bassStrength = bassStrength.coerceIn(0, 1000)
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
        if (currentUri.isNotEmpty() && posMs > 3000L) {
            PlaybackResumeStore.savePosition(applicationContext, currentUri, posMs)
        }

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

    override fun onDestroy() {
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
