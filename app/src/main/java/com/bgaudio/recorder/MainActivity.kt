package com.bgaudio.recorder

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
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
        val prefs = getSharedPreferences("recdio_prefs", Context.MODE_PRIVATE)
        val isNight = prefs.getBoolean("night_mode", true)
        AppCompatDelegate.setDefaultNightMode(
            if (isNight) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()

        binding.btnNightMode.text = if (isNight) "☀ Day" else "🌙 Night"
        binding.btnNightMode.setOnClickListener {
            val next = !prefs.getBoolean("night_mode", true)
            prefs.edit().putBoolean("night_mode", next).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (next) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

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
        binding.cardBibleReading.setOnClickListener {
            startActivity(Intent(this, BibleReadingActivity::class.java))
        }
        binding.cardPdfReader.setOnClickListener {
            startActivity(Intent(this, PdfReaderActivity::class.java))
        }
        binding.cardEnglishYorubaVocabulary.setOnClickListener {
            startActivity(Intent(this, EnglishYorubaDictionaryActivity::class.java))
        }
        binding.cardWorldGeo.setOnClickListener {
            startActivity(Intent(this, WorldGeoActivity::class.java))
        }
        binding.cardEducation.setOnClickListener {
            startActivity(Intent(this, EducationActivity::class.java))
        }
        binding.cardDiscovery.setOnClickListener {
            startActivity(Intent(this, DiscoveryActivity::class.java))
        }
        binding.cardSpellRight.setOnClickListener {
            startActivity(Intent(this, SpellRightActivity::class.java))
        }
        binding.cardTaskPlanner.setOnClickListener {
            startActivity(Intent(this, TaskPlannerActivity::class.java))
        }
        binding.cardQuotes.setOnClickListener {
            startActivity(Intent(this, QuoteActivity::class.java))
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
