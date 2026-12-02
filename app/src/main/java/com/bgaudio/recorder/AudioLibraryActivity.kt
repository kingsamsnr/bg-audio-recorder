package com.bgaudio.recorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
    private lateinit var foldersAdapter: FoldersAdapter

    private var allAudioTracks: List<RecordingItem> = emptyList()
    private var allVideoTracks: List<RecordingItem> = emptyList()
    private var allFolders: List<MediaFolder> = emptyList()

    // 0=All Audio, 1=Videos, 2=Folders, 3=Recent, 4=Favorites, 5=Playlists
    private var currentTab = 0
    private var openedPlaylistName: String? = null
    private var openedFolder: MediaFolder? = null
    private var searchQuery: String = ""

    private val mediaPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (hasAudioPermission()) {
            loadAllMedia()
        } else {
            Toast.makeText(this, R.string.err_audio_permission, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAudioLibraryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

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
            loadAllMedia()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupAdapters() {
        trackAdapter = LibraryTrackAdapter(
            isFavoriteCheck = { AudioLibraryStore.isFavorite(this, it.uri.toString()) },
            isInsidePlaylist = { currentTab == 5 && openedPlaylistName != null },
            onPlay = { queue, index -> openMediaItem(queue, index) },
            onToggleFavorite = { item ->
                AudioLibraryStore.toggleFavorite(this, item.uri.toString())
                if (currentTab == 4) renderCurrentView()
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

        foldersAdapter = FoldersAdapter { folder ->
            openedFolder = folder
            renderCurrentView()
        }

        binding.rvLibrary.layoutManager = LinearLayoutManager(this)
        binding.rvLibrary.adapter = trackAdapter
    }

    private fun setupTabsAndSearch() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_all_audio))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_videos))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_folders))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_recent))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_favorites))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_playlists))

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                currentTab = tab.position
                openedPlaylistName = null
                openedFolder = null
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
            openedFolder = null
            renderCurrentView()
        }
    }

    private fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun hasAudioPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkPermissionAndLoad() {
        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            loadAllMedia()
        } else {
            mediaPermLauncher.launch(missing.toTypedArray())
        }
    }

    private fun loadAllMedia() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                allAudioTracks = MediaStoreAudioHelper.queryAllDeviceAudio(applicationContext)
                allVideoTracks = MediaStoreAudioHelper.queryAllDeviceVideos(applicationContext)
                allFolders = MediaStoreAudioHelper.groupIntoFolders(allAudioTracks, allVideoTracks)
            }
            renderCurrentView()
        }
    }

    private fun renderCurrentView() {
        val isFoldersTab = currentTab == 2
        val isPlaylistTab = currentTab == 5

        if (isFoldersTab && openedFolder == null) {
            binding.playlistActionBar.visibility = View.GONE
            val filteredFolders = if (searchQuery.isEmpty()) {
                allFolders
            } else {
                allFolders.filter { it.name.contains(searchQuery, ignoreCase = true) }
            }
            binding.rvLibrary.adapter = foldersAdapter
            foldersAdapter.submitList(filteredFolders)
            binding.tvLibraryEmpty.visibility = if (filteredFolders.isEmpty()) View.VISIBLE else View.GONE
            return
        }

        if (isFoldersTab && openedFolder != null) {
            binding.playlistActionBar.visibility = View.VISIBLE
            binding.btnBackPlaylists.visibility = View.VISIBLE
            binding.btnBackPlaylists.setText(R.string.back_to_folders)
            binding.btnNewPlaylist.visibility = View.GONE
        } else if (isPlaylistTab) {
            binding.playlistActionBar.visibility = View.VISIBLE
            if (openedPlaylistName == null) {
                binding.btnBackPlaylists.visibility = View.GONE
                binding.btnNewPlaylist.visibility = View.VISIBLE
                val playlists = AudioLibraryStore.getPlaylists(this)
                val summaries = playlists.map { (name, uris) -> PlaylistSummary(name, uris.size) }
                binding.rvLibrary.adapter = playlistsAdapter
                playlistsAdapter.submitList(summaries)
                binding.tvLibraryEmpty.visibility = if (summaries.isEmpty()) View.VISIBLE else View.GONE
                return
            } else {
                binding.btnBackPlaylists.visibility = View.VISIBLE
                binding.btnBackPlaylists.setText(R.string.back_to_playlists)
                binding.btnNewPlaylist.visibility = View.GONE
            }
        } else {
            binding.playlistActionBar.visibility = View.GONE
        }

        val combined = allAudioTracks + allVideoTracks
        val byUri = combined.associateBy { it.uri.toString() }
        val baseList: List<RecordingItem> = when (currentTab) {
            0 -> allAudioTracks
            1 -> allVideoTracks
            2 -> openedFolder?.items ?: emptyList()
            3 -> AudioLibraryStore.getRecents(this).mapNotNull { byUri[it] }
            4 -> {
                val favs = AudioLibraryStore.getFavorites(this)
                combined.filter { favs.contains(it.uri.toString()) }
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

    private fun openMediaItem(queue: List<RecordingItem>, index: Int) {
        if (queue.isEmpty()) return
        val selected = queue[index]
        if (selected.isVideo) {
            AudioLibraryStore.addRecent(this, selected.uri.toString())
            val intent = Intent(this, VideoPlayerActivity::class.java).apply {
                putExtra(VideoPlayerActivity.EXTRA_VIDEO_URI, selected.uri.toString())
                putExtra(VideoPlayerActivity.EXTRA_VIDEO_NAME, selected.displayName)
            }
            startActivity(intent)
        } else {
            val audioQueue = queue.filter { !it.isVideo }
            val audioIndex = audioQueue.indexOfFirst { it.uri == selected.uri }.coerceAtLeast(0)
            val uris = ArrayList(audioQueue.map { it.uri.toString() })
            val names = ArrayList(audioQueue.map { it.displayName })
            val intent = Intent(this, PlayerActivity::class.java).apply {
                putStringArrayListExtra(PlayerActivity.EXTRA_QUEUE_URIS, uris)
                putStringArrayListExtra(PlayerActivity.EXTRA_QUEUE_NAMES, names)
                putExtra(PlayerActivity.EXTRA_QUEUE_INDEX, audioIndex)
            }
            startActivity(intent)
        }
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
            type = if (item.isVideo) "video/*" else "audio/*"
            putExtra(Intent.EXTRA_STREAM, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)))
    }
}
