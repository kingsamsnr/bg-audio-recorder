package com.bgaudio.recorder

import android.content.Intent
import android.content.res.Configuration
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.view.View
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityPlayerBinding
import java.util.Locale
import kotlin.random.Random

class PlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_AUDIO_URI = "extra_audio_uri"
        const val EXTRA_AUDIO_NAME = "extra_audio_name"
        const val EXTRA_QUEUE_URIS = "extra_queue_uris"
        const val EXTRA_QUEUE_NAMES = "extra_queue_names"
        const val EXTRA_QUEUE_INDEX = "extra_queue_index"
    }

    private enum class RepeatMode { OFF, ALL, ONE }

    private lateinit var binding: ActivityPlayerBinding
    private var mediaPlayer: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val speeds = floatArrayOf(1.0f, 1.25f, 1.5f, 2.0f)
    private var speedIndex = 0
    private var isUserSeeking = false
    private var shuffleEnabled = false
    private var repeatMode = RepeatMode.OFF

    private var queueUris: List<Uri> = emptyList()
    private var queueNames: List<String> = emptyList()
    private var currentIndex = 0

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

        if (!loadQueueFromIntent()) {
            Toast.makeText(this, R.string.err_audio_load, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupControls()
        playTrackAt(currentIndex)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun loadQueueFromIntent(): Boolean {
        val rawUris = intent.getStringArrayListExtra(EXTRA_QUEUE_URIS)
        val rawNames = intent.getStringArrayListExtra(EXTRA_QUEUE_NAMES)
        if (!rawUris.isNullOrEmpty()) {
            queueUris = rawUris.map { Uri.parse(it) }
            queueNames = if (rawNames != null && rawNames.size == rawUris.size) {
                rawNames
            } else {
                queueUris.map { resolveDisplayName(it) }
            }
            currentIndex = intent.getIntExtra(EXTRA_QUEUE_INDEX, 0).coerceIn(0, queueUris.lastIndex)
            return true
        }

        val singleUri = intent.data ?: intent.getStringExtra(EXTRA_AUDIO_URI)?.let { Uri.parse(it) }
            ?: return false
        val singleName = intent.getStringExtra(EXTRA_AUDIO_NAME) ?: resolveDisplayName(singleUri)
        queueUris = listOf(singleUri)
        queueNames = listOf(singleName)
        currentIndex = 0
        return true
    }

    private fun playTrackAt(index: Int) {
        if (queueUris.isEmpty()) return
        currentIndex = index.coerceIn(0, queueUris.lastIndex)
        val uri = queueUris[currentIndex]
        val name = queueNames[currentIndex]

        AudioLibraryStore.addRecent(this, uri.toString())

        binding.tvPlayerFileName.text = name
        if (queueUris.size > 1) {
            binding.tvQueuePosition.visibility = View.VISIBLE
            binding.tvQueuePosition.text = "${currentIndex + 1} / ${queueUris.size}"
        } else {
            binding.tvQueuePosition.visibility = View.GONE
        }
        updateFavoriteButton()

        handler.removeCallbacks(progressRunnable)
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null

        try {
            val player = MediaPlayer().apply {
                setDataSource(this@PlayerActivity, uri)
                prepare()
                if (speedIndex != 0) {
                    runCatching { playbackParams = playbackParams.setSpeed(speeds[speedIndex]) }
                }
                setOnCompletionListener { handleTrackCompleted() }
            }
            mediaPlayer = player
            binding.seekBar.max = player.duration
            binding.seekBar.progress = 0
            binding.tvCurrentTime.text = "00:00"
            binding.tvTotalTime.text = formatTime(player.duration.toLong())
            player.start()
            binding.btnPlayPause.setText(R.string.player_pause)
            handler.post(progressRunnable)
        } catch (_: Throwable) {
            Toast.makeText(this, R.string.err_audio_load, Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleTrackCompleted() {
        handler.removeCallbacks(progressRunnable)
        when (repeatMode) {
            RepeatMode.ONE -> playTrackAt(currentIndex)
            RepeatMode.ALL -> advanceNext(wrapAround = true)
            RepeatMode.OFF -> {
                if (shuffleEnabled || currentIndex < queueUris.lastIndex) {
                    advanceNext(wrapAround = false)
                } else {
                    binding.btnPlayPause.setText(R.string.player_play)
                    binding.seekBar.progress = 0
                    binding.tvCurrentTime.text = "00:00"
                }
            }
        }
    }

    private fun advanceNext(wrapAround: Boolean) {
        if (queueUris.size <= 1) {
            if (wrapAround) playTrackAt(0)
            return
        }
        val nextIndex = if (shuffleEnabled) {
            var pick = Random.nextInt(queueUris.size)
            if (pick == currentIndex) pick = (currentIndex + 1) % queueUris.size
            pick
        } else if (currentIndex + 1 < queueUris.size) {
            currentIndex + 1
        } else if (wrapAround) {
            0
        } else {
            return
        }
        playTrackAt(nextIndex)
    }

    private fun advancePrevious() {
        val player = mediaPlayer
        if (player != null && player.currentPosition > 3000) {
            player.seekTo(0)
            binding.seekBar.progress = 0
            binding.tvCurrentTime.text = "00:00"
            return
        }
        if (queueUris.size <= 1) {
            playTrackAt(0)
            return
        }
        val prev = if (currentIndex - 1 >= 0) currentIndex - 1 else queueUris.lastIndex
        playTrackAt(prev)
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

        binding.btnPrevTrack.setOnClickListener { advancePrevious() }
        binding.btnNextTrack.setOnClickListener { advanceNext(wrapAround = true) }
        binding.btnBack10.setOnClickListener { seekBy(-10_000) }
        binding.btnFwd10.setOnClickListener { seekBy(10_000) }

        binding.btnShuffle.setOnClickListener {
            shuffleEnabled = !shuffleEnabled
            binding.btnShuffle.setText(
                if (shuffleEnabled) R.string.shuffle_on else R.string.shuffle_off
            )
        }

        binding.btnRepeat.setOnClickListener {
            repeatMode = when (repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            binding.btnRepeat.setText(
                when (repeatMode) {
                    RepeatMode.OFF -> R.string.repeat_off
                    RepeatMode.ALL -> R.string.repeat_all
                    RepeatMode.ONE -> R.string.repeat_one
                }
            )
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

        binding.btnPlayerFavorite.setOnClickListener {
            val uri = queueUris.getOrNull(currentIndex) ?: return@setOnClickListener
            AudioLibraryStore.toggleFavorite(this, uri.toString())
            updateFavoriteButton()
        }

        binding.btnPlayerPlaylist.setOnClickListener {
            val uri = queueUris.getOrNull(currentIndex) ?: return@setOnClickListener
            promptAddToPlaylist(uri)
        }

        binding.btnShareAudio.setOnClickListener {
            val uri = queueUris.getOrNull(currentIndex) ?: return@setOnClickListener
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

    private fun updateFavoriteButton() {
        val uri = queueUris.getOrNull(currentIndex) ?: return
        val isFav = AudioLibraryStore.isFavorite(this, uri.toString())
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
        return String.format(Locale.US, "%02d:%02d", totalSecs / 60, totalSecs % 60)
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
