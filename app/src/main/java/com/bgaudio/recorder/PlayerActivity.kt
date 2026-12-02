package com.bgaudio.recorder

import android.content.Intent
import android.content.res.Configuration
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityPlayerBinding
import java.util.Locale

class PlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_AUDIO_URI = "extra_audio_uri"
        const val EXTRA_AUDIO_NAME = "extra_audio_name"
    }

    private lateinit var binding: ActivityPlayerBinding
    private var mediaPlayer: MediaPlayer? = null
    private var audioUri: Uri? = null
    private val handler = Handler(Looper.getMainLooper())
    private val speeds = floatArrayOf(1.0f, 1.25f, 1.5f, 2.0f)
    private var speedIndex = 0
    private var isUserSeeking = false

    private val progressRunnable = object : Runnable {
        override fun run() {
            val player = mediaPlayer
            if (player != null && !isUserSeeking) {
                runCatching {
                    val pos = player.currentPosition
                    binding.seekBar.progress = pos
                    binding.tvCurrentTime.text = formatTime(pos.toLong())
                }
            }
            if (mediaPlayer?.isPlaying == true) {
                handler.postDelayed(this, 250L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !isNight

        val basePadding = (24 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.playerRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                basePadding + bars.left,
                basePadding + bars.top,
                basePadding + bars.right,
                basePadding + bars.bottom
            )
            insets
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.player_title)

        val uri = intent.data ?: intent.getStringExtra(EXTRA_AUDIO_URI)?.let { Uri.parse(it) }
        if (uri == null) {
            Toast.makeText(this, R.string.err_audio_load, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        audioUri = uri
        val name = intent.getStringExtra(EXTRA_AUDIO_NAME) ?: resolveDisplayName(uri)
        binding.tvPlayerFileName.text = name

        initPlayer(uri)
        setupControls()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun initPlayer(uri: Uri) {
        try {
            val player = MediaPlayer().apply {
                setDataSource(this@PlayerActivity, uri)
                prepare()
                setOnCompletionListener {
                    handler.removeCallbacks(progressRunnable)
                    binding.btnPlayPause.setText(R.string.player_play)
                    binding.seekBar.progress = 0
                    binding.tvCurrentTime.text = "00:00"
                }
            }
            mediaPlayer = player
            binding.seekBar.max = player.duration
            binding.tvTotalTime.text = formatTime(player.duration.toLong())
            player.start()
            binding.btnPlayPause.setText(R.string.player_pause)
            handler.post(progressRunnable)
        } catch (_: Throwable) {
            Toast.makeText(this, R.string.err_audio_load, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun setupControls() {
        binding.btnPlayPause.setOnClickListener {
            val player = mediaPlayer ?: return@setOnClickListener
            if (player.isPlaying) {
                player.pause()
                handler.removeCallbacks(progressRunnable)
                binding.btnPlayPause.setText(R.string.player_play)
            } else {
                player.start()
                binding.btnPlayPause.setText(R.string.player_pause)
                handler.post(progressRunnable)
            }
        }

        binding.btnBack10.setOnClickListener {
            seekBy(-10_000)
        }

        binding.btnFwd10.setOnClickListener {
            seekBy(10_000)
        }

        binding.btnSpeed.setOnClickListener {
            val player = mediaPlayer ?: return@setOnClickListener
            speedIndex = (speedIndex + 1) % speeds.size
            val speed = speeds[speedIndex]
            runCatching {
                val wasPlaying = player.isPlaying
                player.playbackParams = player.playbackParams.setSpeed(speed)
                if (!wasPlaying) player.pause()
            }
            binding.btnSpeed.text = String.format(Locale.US, "%.2gx", speed)
        }

        binding.btnShareAudio.setOnClickListener {
            val uri = audioUri ?: return@setOnClickListener
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)))
        }

        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    binding.tvCurrentTime.text = formatTime(progress.toLong())
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isUserSeeking = true
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isUserSeeking = false
                mediaPlayer?.seekTo(seekBar?.progress ?: 0)
            }
        })
    }

    private fun seekBy(deltaMs: Int) {
        val player = mediaPlayer ?: return
        val target = (player.currentPosition + deltaMs).coerceIn(0, player.duration)
        player.seekTo(target)
        binding.seekBar.progress = target
        binding.tvCurrentTime.text = formatTime(target.toLong())
    }

    private fun resolveDisplayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx) ?: "Audio"
            }
        }
        return uri.lastPathSegment ?: "Audio"
    }

    private fun formatTime(ms: Long): String {
        val totalSecs = (ms / 1000L).coerceAtLeast(0L)
        val mins = totalSecs / 60
        val secs = totalSecs % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressRunnable)
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        super.onDestroy()
    }
}
