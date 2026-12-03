package com.bgaudio.recorder

import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.bgaudio.recorder.databinding.ActivityVideoPlayerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    private var currentUri: Uri? = null
    private var currentTitle: String = "Video"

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
        binding.btnVideoToAudio.setOnClickListener { convertToAudio() }
        binding.btnVideoDelete.setOnClickListener { deleteVideo() }

        val player = ExoPlayer.Builder(this).build().also {
            binding.playerView.player = it
            it.setMediaItem(MediaItem.fromUri(uri))
            it.prepare()
            it.playWhenReady = true
        }
        exoPlayer = player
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
