package com.bgaudio.recorder

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bgaudio.recorder.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootContainer) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val openRecorder = { startActivity(Intent(this, RecorderActivity::class.java)) }
        val openAudio = { startActivity(Intent(this, AudioLibraryActivity::class.java)) }
        val openVideo = { startActivity(Intent(this, VideoLibraryActivity::class.java)) }
        val openWeb = { startActivity(Intent(this, WebHubActivity::class.java)) }

        binding.cardRecorder.setOnClickListener { openRecorder() }
        binding.cardAudioPlayer.setOnClickListener { openAudio() }
        binding.cardVideoPlayer.setOnClickListener { openVideo() }
        binding.cardWebHub.setOnClickListener { openWeb() }
        binding.btnStorageCleaner.setOnClickListener {
            startActivity(Intent(this, StorageCleanerActivity::class.java))
        }
        binding.btnFunZone.setOnClickListener {
            startActivity(Intent(this, FunActivity::class.java))
        }
        binding.cardBibleVerses.setOnClickListener {
            startActivity(Intent(this, BibleActivity::class.java))
        }

        binding.navAudio.setOnClickListener { openAudio() }
        binding.navVideo.setOnClickListener { openVideo() }
        binding.navWeb.setOnClickListener { openWeb() }
        binding.tvLiveStatusBanner.setOnClickListener { openRecorder() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                RecordingService.uiState.collect { state ->
                    if (state.isRecording) {
                        val mins = state.elapsedSeconds / 60
                        val secs = state.elapsedSeconds % 60
                        val time = String.format(Locale.US, "%02d:%02d", mins, secs)
                        binding.tvLiveStatusBanner.visibility = View.VISIBLE
                        binding.tvLiveStatusBanner.text =
                            "● Recording in progress ($time) — Tap to open"
                    } else {
                        binding.tvLiveStatusBanner.visibility = View.GONE
                    }
                }
            }
        }
    }
}
