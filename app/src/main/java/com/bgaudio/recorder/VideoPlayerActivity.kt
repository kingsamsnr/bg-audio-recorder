package com.bgaudio.recorder

import android.annotation.SuppressLint
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Rational
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.bgaudio.recorder.databinding.ActivityVideoPlayerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

class VideoPlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_VIDEO_URI = "extra_video_uri"
        const val EXTRA_VIDEO_NAME = "extra_video_name"
    }

    private lateinit var binding: ActivityVideoPlayerBinding
    private var exoPlayer: ExoPlayer? = null
    private val speeds = floatArrayOf(1.0f, 1.25f, 1.5f, 2.0f)
    private var speedIndex = 0
    private var currentUri: Uri? = null
    private var currentTitle: String = "Video"
    private var isFullscreen = false

    private lateinit var audioManager: AudioManager
    private var maxVolume = 15
    private val hudHandler = Handler(Looper.getMainLooper())
    private val hideHudRunnable = Runnable { binding.tvGestureHud.visibility = View.GONE }

    private val deleteLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "Video deleted", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding = ActivityVideoPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

        ViewCompat.setOnApplyWindowInsetsListener(binding.videoTopBar) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val pad = (12 * resources.displayMetrics.density).toInt()
            view.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad)
            insets
        }

        val uri = intent.data ?: intent.getStringExtra(EXTRA_VIDEO_URI)?.let { Uri.parse(it) }
        if (uri == null) {
            Toast.makeText(this, R.string.err_audio_load, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        currentUri = uri
        currentTitle = intent.getStringExtra(EXTRA_VIDEO_NAME) ?: uri.lastPathSegment ?: "Video"

        binding.tvVideoTitle.text = currentTitle
        binding.btnVideoBack.setOnClickListener { finish() }
        binding.btnVideoSpeed.setOnClickListener {
            speedIndex = (speedIndex + 1) % speeds.size
            val speed = speeds[speedIndex]
            exoPlayer?.setPlaybackSpeed(speed)
            binding.btnVideoSpeed.text = String.format(Locale.US, "%.2gx", speed)
        }
        binding.btnVideoFullscreen.setOnClickListener { toggleFullscreen() }
        binding.btnVideoPip.setOnClickListener { enterPipMode() }
        binding.btnVideoToAudio.setOnClickListener { convertToAudio() }
        binding.btnVideoDelete.setOnClickListener { deleteVideo() }

        val resumePos = PlaybackResumeStore.getPosition(this, uri.toString())
        val player = ExoPlayer.Builder(this).build().also {
            binding.playerView.player = it
            it.setMediaItem(MediaItem.fromUri(uri))
            it.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    binding.playerView.keepScreenOn = isPlaying
                    if (isPlaying) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    Toast.makeText(
                        this@VideoPlayerActivity,
                        "Cannot play video: ${error.errorCodeName}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
            it.prepare()
            if (resumePos > 3000L) it.seekTo(resumePos)
            it.playWhenReady = true
        }
        exoPlayer = player

        setupSwipeGestures()
    }

    private fun toggleFullscreen() {
        isFullscreen = !isFullscreen
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (isFullscreen) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupSwipeGestures() {
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var startX = 0f
        var startY = 0f
        var draggingVertical = false
        var startVolume = 0
        var startBrightness = 0.5f

        binding.playerView.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.x
                    startY = event.y
                    draggingVertical = false
                    startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    val lp = window.attributes
                    startBrightness = if (lp.screenBrightness >= 0f) lp.screenBrightness else 0.5f
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - startX
                    val dy = startY - event.y // positive = swipe UP
                    if (!draggingVertical && abs(dy) > touchSlop && abs(dy) > abs(dx)) {
                        draggingVertical = true
                    }
                    if (draggingVertical && v.height > 0) {
                        val deltaRatio = dy / (v.height * 0.6f)
                        if (startX < v.width / 2f) {
                            // Left side -> Screen Brightness
                            val newBright = (startBrightness + deltaRatio).coerceIn(0.05f, 1.0f)
                            val lp = window.attributes
                            lp.screenBrightness = newBright
                            window.attributes = lp
                            showHud("☀ Brightness: ${(newBright * 100).toInt()}%")
                        } else {
                            // Right side -> Media Volume
                            val newVol = (startVolume + (deltaRatio * maxVolume)).toInt()
                                .coerceIn(0, maxVolume)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                            val pct = (newVol * 100) / maxVolume
                            showHud("🔊 Volume: $pct%")
                        }
                        true
                    } else {
                        false
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (draggingVertical) {
                        draggingVertical = false
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    private fun showHud(text: String) {
        binding.tvGestureHud.text = text
        binding.tvGestureHud.visibility = View.VISIBLE
        hudHandler.removeCallbacks(hideHudRunnable)
        hudHandler.postDelayed(hideHudRunnable, 900L)
    }

    private fun convertToAudio() {
        val uri = currentUri ?: return
        Toast.makeText(this, "Converting video to audio…", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    VideoToAudioExtractor.extractToM4a(applicationContext, uri, currentTitle)
                }
            }
            res.onSuccess { outName ->
                Toast.makeText(this@VideoPlayerActivity, "Saved Audio: $outName", Toast.LENGTH_LONG).show()
            }.onFailure { err ->
                Toast.makeText(this@VideoPlayerActivity, "Failed: ${err.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun deleteVideo() {
        val uri = currentUri ?: return
        exoPlayer?.pause()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pending = MediaStore.createDeleteRequest(contentResolver, listOf(uri))
            deleteLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
        } else {
            AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_confirm, currentTitle))
                .setPositiveButton(R.string.delete) { _, _ ->
                    if (MediaStoreAudioHelper.deleteRecording(applicationContext, uri)) {
                        Toast.makeText(this, "Video deleted", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    private fun enterPipMode() {
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        runCatching { enterPictureInPictureMode(params) }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (exoPlayer?.isPlaying == true) {
            enterPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        binding.videoTopBar.visibility = if (isInPictureInPictureMode) View.GONE else View.VISIBLE
        binding.playerView.useController = !isInPictureInPictureMode
    }

    override fun onPause() {
        super.onPause()
        val uriStr = currentUri?.toString() ?: return
        val pos = exoPlayer?.currentPosition ?: 0L
        PlaybackResumeStore.savePosition(this, uriStr, pos)
    }

    override fun onStop() {
        super.onStop()
        if (!isInPictureInPictureMode) {
            exoPlayer?.pause()
        }
    }

    override fun onDestroy() {
        val uriStr = currentUri?.toString()
        val pos = exoPlayer?.currentPosition ?: 0L
        if (uriStr != null) PlaybackResumeStore.savePosition(this, uriStr, pos)
        hudHandler.removeCallbacks(hideHudRunnable)
        exoPlayer?.release()
        exoPlayer = null
        super.onDestroy()
    }
}
