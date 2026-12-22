package com.bgaudio.recorder

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import com.bgaudio.recorder.databinding.ActivityPlayerBinding
import kotlinx.coroutines.launch
import java.util.Locale

class PlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_AUDIO_URI = "extra_audio_uri"
        const val EXTRA_AUDIO_NAME = "extra_audio_name"
        const val EXTRA_QUEUE_URIS = "extra_queue_uris"
        const val EXTRA_QUEUE_NAMES = "extra_queue_names"
        const val EXTRA_QUEUE_INDEX = "extra_queue_index"
        const val EXTRA_RESUME_CURRENT = "extra_resume_current"
        const val EXTRA_USE_PENDING_QUEUE = "extra_use_pending_queue"
    }

    private lateinit var binding: ActivityPlayerBinding
    private val speeds = floatArrayOf(1.0f, 1.25f, 1.5f, 2.0f)
    private var speedIndex = 0
    private var isUserSeeking = false

    private val deleteLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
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

        setupControls()
        observePlayback()

        if (!intent.getBooleanExtra(EXTRA_RESUME_CURRENT, false)) {
            startQueueFromIntent()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun startQueueFromIntent() {
        if (intent.getBooleanExtra(EXTRA_USE_PENDING_QUEUE, false)) {
            AudioPlaybackService.playPendingQueue(this)
            return
        }

        val rawUris = intent.getStringArrayListExtra(EXTRA_QUEUE_URIS)
        val rawNames = intent.getStringArrayListExtra(EXTRA_QUEUE_NAMES)
        if (!rawUris.isNullOrEmpty()) {
            val names = if (rawNames != null && rawNames.size == rawUris.size) {
                rawNames
            } else {
                rawUris.map { resolveDisplayName(Uri.parse(it)) }
            }
            val index = intent.getIntExtra(EXTRA_QUEUE_INDEX, 0)
            AudioPlaybackService.playQueue(this, rawUris, names, index)
            return
        }

        val singleUri = intent.data ?: intent.getStringExtra(EXTRA_AUDIO_URI)?.let { Uri.parse(it) }
        if (singleUri != null) {
            val singleName = intent.getStringExtra(EXTRA_AUDIO_NAME) ?: resolveDisplayName(singleUri)
            AudioPlaybackService.playQueue(this, listOf(singleUri.toString()), listOf(singleName), 0)
        } else if (AudioPlaybackService.state.value.currentUri.isEmpty()) {
            Toast.makeText(this, R.string.err_audio_load, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun observePlayback() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AudioPlaybackService.state.collect { st ->
                    binding.tvPlayerFileName.text = st.currentTitle.ifEmpty { "RECDIO Player" }
                    if (st.queueSize > 1) {
                        binding.tvQueuePosition.visibility = View.VISIBLE
                        binding.tvQueuePosition.text = "${st.queueIndex + 1} / ${st.queueSize}"
                    } else {
                        binding.tvQueuePosition.visibility = View.GONE
                    }

                    binding.btnPlayPause.setText(
                        if (st.isPlaying) R.string.player_pause else R.string.player_play
                    )
                    if (!isUserSeeking) {
                        binding.seekBar.max = st.durationMs.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
                        binding.seekBar.progress = st.positionMs.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
                        binding.tvCurrentTime.text = formatTime(st.positionMs)
                    }
                    binding.tvTotalTime.text = formatTime(st.durationMs)

                    binding.btnShuffle.setText(
                        if (st.shuffleEnabled) R.string.shuffle_on else R.string.shuffle_off
                    )
                    binding.btnRepeat.setText(
                        when (st.repeatMode) {
                            Player.REPEAT_MODE_ALL -> R.string.repeat_all
                            Player.REPEAT_MODE_ONE -> R.string.repeat_one
                            else -> R.string.repeat_off
                        }
                    )
                    binding.btnSpeed.text = String.format(Locale.US, "%.2gx", st.speed)
                    binding.btnPlayerSleep.text = if (st.sleepMinutesLeft > 0) {
                        "⏲ ${st.sleepMinutesLeft}m"
                    } else {
                        "⏲ Sleep: Off"
                    }

                    updateFavoriteButton(st.currentUri)
                }
            }
        }
    }

    private fun setupControls() {
        binding.btnPlayPause.setOnClickListener { AudioPlaybackService.togglePlayPause() }
        binding.btnPrevTrack.setOnClickListener { AudioPlaybackService.previous() }
        binding.btnNextTrack.setOnClickListener { AudioPlaybackService.next() }
        binding.btnBack10.setOnClickListener { AudioPlaybackService.seekBy(-10_000L) }
        binding.btnFwd10.setOnClickListener { AudioPlaybackService.seekBy(10_000L) }
        binding.btnShuffle.setOnClickListener { AudioPlaybackService.toggleShuffle() }
        binding.btnRepeat.setOnClickListener { AudioPlaybackService.cycleRepeat() }

        binding.btnSpeed.setOnClickListener {
            speedIndex = (speedIndex + 1) % speeds.size
            AudioPlaybackService.setSpeed(speeds[speedIndex])
        }

        binding.btnPlayerFavorite.setOnClickListener {
            val uri = AudioPlaybackService.state.value.currentUri
            if (uri.isNotEmpty()) {
                AudioLibraryStore.toggleFavorite(this, uri)
                updateFavoriteButton(uri)
            }
        }

        binding.btnPlayerPlaylist.setOnClickListener {
            val uri = AudioPlaybackService.state.value.currentUri
            if (uri.isNotEmpty()) {
                promptAddToPlaylist(Uri.parse(uri))
            }
        }

        binding.btnShareAudio.setOnClickListener {
            val uriStr = AudioPlaybackService.state.value.currentUri
            if (uriStr.isNotEmpty()) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/*"
                    putExtra(Intent.EXTRA_STREAM, Uri.parse(uriStr))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)))
            }
        }

        binding.btnPlayerEq.setOnClickListener { showEqualizerDialog() }
        binding.btnPlayerSleep.setOnClickListener { showSleepTimerDialog() }
        binding.btnPlayerDelete.setOnClickListener { deleteCurrentTrack() }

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
                AudioPlaybackService.seekTo((seekBar?.progress ?: 0).toLong())
            }
        })
    }

    private fun deleteCurrentTrack() {
        val uriStr = AudioPlaybackService.state.value.currentUri
        if (uriStr.isEmpty()) return
        val uri = Uri.parse(uriStr)
        if (AudioPlaybackService.state.value.isPlaying) {
            AudioPlaybackService.togglePlayPause()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pending = MediaStore.createDeleteRequest(contentResolver, listOf(uri))
            deleteLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
        } else {
            AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_confirm, AudioPlaybackService.state.value.currentTitle))
                .setPositiveButton(R.string.delete) { _, _ ->
                    if (MediaStoreAudioHelper.deleteRecording(applicationContext, uri)) {
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    private fun showEqualizerDialog() {
        val presets = AudioPlaybackService.getPresetNames()
        val state = AudioPlaybackService.state.value
        var selectedPreset = state.eqPresetIndex
        var bassStrength = state.bassStrength

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        val tvBass = TextView(this).apply {
            text = "Bass Boost: ${bassStrength / 10}%"
            textSize = 14f
        }
        val seekBass = SeekBar(this).apply {
            max = 1000
            progress = bassStrength
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    bassStrength = p
                    tvBass.text = "Bass Boost: ${p / 10}%"
                    AudioPlaybackService.applyEqualizer(selectedPreset, bassStrength)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        container.addView(tvBass)
        container.addView(seekBass)

        val builder = AlertDialog.Builder(this)
            .setTitle(R.string.equalizer_title)
            .setView(container)
            .setPositiveButton("Done", null)

        val presetOptions = arrayOf("Off", *presets.toTypedArray())
        builder.setSingleChoiceItems(
            presetOptions,
            (selectedPreset + 1).coerceIn(0, presetOptions.lastIndex)
        ) { _, which ->
            selectedPreset = which - 1
            AudioPlaybackService.applyEqualizer(selectedPreset, bassStrength)
        }
        builder.show()
    }

    private fun showSleepTimerDialog() {
        val labels = arrayOf("Off", "10 minutes", "15 minutes", "30 minutes", "60 minutes")
        val mins = intArrayOf(0, 10, 15, 30, 60)
        AlertDialog.Builder(this)
            .setTitle(R.string.sleep_timer_title)
            .setItems(labels) { _, which ->
                AudioPlaybackService.setSleepTimer(mins[which])
                Toast.makeText(
                    this,
                    if (mins[which] == 0) "Sleep timer off" else "Sleep timer: ${mins[which]} min",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .show()
    }

    private fun updateFavoriteButton(uriStr: String) {
        if (uriStr.isEmpty()) return
        val isFav = AudioLibraryStore.isFavorite(this, uriStr)
        binding.btnPlayerFavorite.text = if (isFav) "♥ Favorited" else "♡ Favorite"
    }

    private fun promptAddToPlaylist(uri: Uri) {
        val playlists = AudioLibraryStore.getPlaylists(this).keys.toList()
        if (playlists.isEmpty()) {
            promptCreatePlaylistAndAdd(uri)
            return
        }
        val options = playlists.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.add_to_playlist)
            .setItems(options) { _, which ->
                val chosen = options[which]
                AudioLibraryStore.addToPlaylist(this, chosen, uri.toString())
                Toast.makeText(this, "Added to $chosen", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton(R.string.new_playlist) { _, _ ->
                promptCreatePlaylistAndAdd(uri)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun promptCreatePlaylistAndAdd(uri: Uri) {
        val input = EditText(this).apply {
            hint = getString(R.string.playlist_name_hint)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.new_playlist)
            .setView(input)
            .setPositiveButton(R.string.create) { _, _ ->
                val name = input.text.toString().trim()
                if (AudioLibraryStore.createPlaylist(this, name)) {
                    AudioLibraryStore.addToPlaylist(this, name, uri.toString())
                    Toast.makeText(this, "Added to $name", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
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
        return String.format(Locale.US, "%02d:%02d", totalSecs / 60, totalSecs % 60)
    }
}
