package com.bgaudio.recorder

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.bgaudio.recorder.databinding.ActivityVideoPlayerBinding
import java.util.Locale

class VideoPlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_VIDEO_URI = "extra_video_uri"
        const val EXTRA_VIDEO_NAME = "extra_video_name"
    }

    private lateinit var binding: ActivityVideoPlayerBinding
    private var exoPlayer: ExoPlayer? = null
    private val speeds = floatArrayOf(1.0f, 1.25f, 1.5f, 2.0f)
    private var speedIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVideoPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()

        ViewCompat.setOnApplyWindowInsetsListener(binding.videoRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val uri = intent.data ?: intent.getStringExtra(EXTRA_VIDEO_URI)?.let { Uri.parse(it) }
        if (uri == null) {
            Toast.makeText(this, R.string.err_audio_load, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.tvVideoTitle.text = intent.getStringExtra(EXTRA_VIDEO_NAME) ?: uri.lastPathSegment ?: "Video"
        binding.btnVideoBack.setOnClickListener { finish() }
        binding.btnVideoSpeed.setOnClickListener {
            speedIndex = (speedIndex + 1) % speeds.size
            val speed = speeds[speedIndex]
            exoPlayer?.setPlaybackSpeed(speed)
            binding.btnVideoSpeed.text = String.format(Locale.US, "%.2gx", speed)
        }

        val player = ExoPlayer.Builder(this).build().also {
            binding.playerView.player = it
            it.setMediaItem(MediaItem.fromUri(uri))
            it.prepare()
            it.playWhenReady = true
        }
        exoPlayer = player
    }

    override fun onStop() {
        super.onStop()
        exoPlayer?.pause()
    }

    override fun onDestroy() {
        exoPlayer?.release()
        exoPlayer = null
        super.onDestroy()
    }
}
