package com.bgaudio.recorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bgaudio.recorder.databinding.ActivityAudioLibraryBinding
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AudioLibraryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAudioLibraryBinding
    private lateinit var trackAdapter: LibraryTrackAdapter
    private lateinit var playlistsAdapter: PlaylistsAdapter

    private var allTracks: List<RecordingItem> = emptyList()
    private var currentTab = 0 // 0=All, 1=Recent, 2=Favorites, 3=Playlists
    private var openedPlaylistName: String? = null
    private var searchQuery: String = ""

    private val audioPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            loadAllAudio()
        } else {
            Toast.makeText(this, R.string.err_audio_permission, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAudioLibraryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !isNight

        val basePadding = (16 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.libraryRoot) { view, insets ->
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
        supportActionBar?.title = getString(R.string.library_title)

        setupAdapters()
        setupTabsAndSearch()
        checkPermissionAndLoad()
    }

    override fun onResume() {
        super.onResume()
        if (hasAudioPermission()) {
            loadAllAudio()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupAdapters() {
        trackAdapter = LibraryTrackAdapter(
            isFavoriteCheck = { AudioLibraryStore.isFavorite(this, it.uri.toString()) },
            isInsidePlaylist = { currentTab == 3 && openedPlaylistName != null },
            onPlay = { queue, index -> openPlayerWithQueue(queue, index) },
            onToggleFavorite = { item ->
                AudioLibraryStore.toggleFavorite(this, item.uri.toString())
                if (currentTab == 2) renderCurrentView()
            },
            onAddToPlaylist = { item -> promptAddToPlaylist(item) },
            onRemoveFromPlaylist = { item ->
                val pl = openedPlaylistName ?: return@LibraryTrackAdapter
                AudioLibraryStore.removeFromPlaylist(this, pl, item.uri.toString())
                renderCurrentView()
            },
            onShare = { item -> shareItem(item) }
        )

        playlistsAdapter = PlaylistsAdapter(
            onOpenPlaylist = { name ->
                openedPlaylistName = name
                renderCurrentView()
            },
            onDeletePlaylist = { name ->
                AudioLibraryStore.deletePlaylist(this, name)
                renderCurrentView()
            }
        )

        binding.rvLibrary.layoutManager = LinearLayoutManager(this)
        binding.rvLibrary.adapter = trackAdapter
    }

    private fun setupTabsAndSearch() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_all_audio))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_recent))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_favorites))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_playlists))

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                currentTab = tab.position
                openedPlaylistName = null
                renderCurrentView()
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim() ?: ""
                renderCurrentView()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnNewPlaylist.setOnClickListener { promptCreatePlaylist() }
        binding.btnBackPlaylists.setOnClickListener {
            openedPlaylistName = null
            renderCurrentView()
        }
    }

    private fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            requiredAudioPermission()
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkPermissionAndLoad() {
        if (hasAudioPermission()) {
            loadAllAudio()
        } else {
            audioPermLauncher.launch(requiredAudioPermission())
        }
    }

    private fun loadAllAudio() {
        lifecycleScope.launch {
            allTracks = withContext(Dispatchers.IO) {
                MediaStoreAudioHelper.queryAllDeviceAudio(applicationContext)
            }
            renderCurrentView()
        }
    }

    private fun renderCurrentView() {
        val isPlaylistTab = currentTab == 3
        binding.playlistActionBar.visibility = if (isPlaylistTab) View.VISIBLE else View.GONE

        if (isPlaylistTab && openedPlaylistName == null) {
            binding.btnBackPlaylists.visibility = View.GONE
            binding.btnNewPlaylist.visibility = View.VISIBLE
            val playlists = AudioLibraryStore.getPlaylists(this)
            val summaries = playlists.map { (name, uris) -> PlaylistSummary(name, uris.size) }
            binding.rvLibrary.adapter = playlistsAdapter
            playlistsAdapter.submitList(summaries)
            binding.tvLibraryEmpty.visibility = if (summaries.isEmpty()) View.VISIBLE else View.GONE
            return
        }

        if (isPlaylistTab && openedPlaylistName != null) {
            binding.btnBackPlaylists.visibility = View.VISIBLE
            binding.btnNewPlaylist.visibility = View.GONE
        }

        val byUri = allTracks.associateBy { it.uri.toString() }
        val baseList: List<RecordingItem> = when (currentTab) {
            0 -> allTracks
            1 -> AudioLibraryStore.getRecents(this).mapNotNull { byUri[it] }
            2 -> {
                val favs = AudioLibraryStore.getFavorites(this)
                allTracks.filter { favs.contains(it.uri.toString()) }
            }
            else -> {
                val plUris = AudioLibraryStore.getPlaylists(this)[openedPlaylistName] ?: emptyList()
                plUris.mapNotNull { byUri[it] }
            }
        }

        val filtered = if (searchQuery.isEmpty()) {
            baseList
        } else {
            baseList.filter { it.displayName.contains(searchQuery, ignoreCase = true) }
        }

        binding.rvLibrary.adapter = trackAdapter
        trackAdapter.submitList(filtered)
        binding.tvLibraryEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openPlayerWithQueue(queue: List<RecordingItem>, index: Int) {
        if (queue.isEmpty()) return
        val uris = ArrayList(queue.map { it.uri.toString() })
        val names = ArrayList(queue.map { it.displayName })
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putStringArrayListExtra(PlayerActivity.EXTRA_QUEUE_URIS, uris)
            putStringArrayListExtra(PlayerActivity.EXTRA_QUEUE_NAMES, names)
            putExtra(PlayerActivity.EXTRA_QUEUE_INDEX, index)
        }
        startActivity(intent)
    }

    private fun promptCreatePlaylist(onCreated: ((String) -> Unit)? = null) {
        val input = EditText(this).apply {
            hint = getString(R.string.playlist_name_hint)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.new_playlist)
            .setView(input)
            .setPositiveButton(R.string.create) { _, _ ->
                val name = input.text.toString().trim()
                if (AudioLibraryStore.createPlaylist(this, name)) {
                    renderCurrentView()
                    onCreated?.invoke(name)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun promptAddToPlaylist(item: RecordingItem) {
        val playlists = AudioLibraryStore.getPlaylists(this).keys.toList()
        if (playlists.isEmpty()) {
            promptCreatePlaylist { createdName ->
                AudioLibraryStore.addToPlaylist(this, createdName, item.uri.toString())
                Toast.makeText(this, "Added to $createdName", Toast.LENGTH_SHORT).show()
            }
            return
        }
        val options = playlists.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.add_to_playlist)
            .setItems(options) { _, which ->
                val chosen = options[which]
                AudioLibraryStore.addToPlaylist(this, chosen, item.uri.toString())
                Toast.makeText(this, "Added to $chosen", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton(R.string.new_playlist) { _, _ ->
                promptCreatePlaylist { createdName ->
                    AudioLibraryStore.addToPlaylist(this, createdName, item.uri.toString())
                    Toast.makeText(this, "Added to $createdName", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun shareItem(item: RecordingItem) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)))
    }
}
