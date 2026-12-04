package com.bgaudio.recorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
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
    private var audioFolders: List<MediaFolder> = emptyList()

    // 0=All Audio, 1=Folders, 2=Recent, 3=Favorites, 4=Playlists
    private var currentTab = 0
    private var openedPlaylistName: String? = null
    private var openedFolder: MediaFolder? = null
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

    private val deleteLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            trackAdapter.clearSelection()
            Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
            loadAllAudio()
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
        setupSelectionBar()
        setupMiniPlayer()
        checkPermissionAndLoad()
    }

    private fun setupSelectionBar() {
        binding.btnSelAll.setOnClickListener { trackAdapter.selectAll() }
        binding.btnSelCancel.setOnClickListener { trackAdapter.clearSelection() }
        binding.btnSelFav.setOnClickListener {
            val selected = trackAdapter.getSelectedItems()
            selected.forEach { item ->
                if (!AudioLibraryStore.isFavorite(this, item.uri.toString())) {
                    AudioLibraryStore.toggleFavorite(this, item.uri.toString())
                }
            }
            Toast.makeText(this, "Added ${selected.size} to Favorites", Toast.LENGTH_SHORT).show()
            trackAdapter.clearSelection()
            renderCurrentView()
        }
        binding.btnSelPlaylist.setOnClickListener {
            val selected = trackAdapter.getSelectedItems()
            if (selected.isNotEmpty()) promptAddMultipleToPlaylist(selected)
        }
        binding.btnSelDelete.setOnClickListener {
            val selected = trackAdapter.getSelectedItems()
            if (selected.isNotEmpty()) requestDeleteItems(selected)
        }
    }

    private fun setupMiniPlayer() {
        binding.miniPlayerBar.setOnClickListener {
            startActivity(Intent(this, PlayerActivity::class.java).apply {
                putExtra(PlayerActivity.EXTRA_RESUME_CURRENT, true)
            })
        }
        binding.btnMiniPlayPause.setOnClickListener { AudioPlaybackService.togglePlayPause() }
        binding.btnMiniNext.setOnClickListener { AudioPlaybackService.next() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AudioPlaybackService.state.collect { st ->
                    if (st.currentTitle.isNotEmpty()) {
                        binding.miniPlayerBar.visibility = View.VISIBLE
                        binding.tvMiniTitle.text = st.currentTitle
                        binding.btnMiniPlayPause.text = if (st.isPlaying) "⏸" else "▶"
                    } else {
                        binding.miniPlayerBar.visibility = View.GONE
                    }
                }
            }
        }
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
            isInsidePlaylist = { currentTab == 4 && openedPlaylistName != null },
            onPlay = { queue, index -> openPlayer(queue, index) },
            onToggleFavorite = { item ->
                AudioLibraryStore.toggleFavorite(this, item.uri.toString())
                if (currentTab == 3) renderCurrentView()
            },
            onAddToPlaylist = { item -> promptAddToPlaylist(item) },
            onRemoveFromPlaylist = { item ->
                val pl = openedPlaylistName ?: return@LibraryTrackAdapter
                AudioLibraryStore.removeFromPlaylist(this, pl, item.uri.toString())
                renderCurrentView()
            },
            onShare = { item -> shareItem(item) },
            onDelete = { item -> requestDeleteItems(listOf(item)) },
            onSelectionChanged = { count ->
                binding.selectionActionBar.visibility = if (count > 0) View.VISIBLE else View.GONE
                binding.tvSelectionCount.text = "$count selected"
            }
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
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_folders))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_recent))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_favorites))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_playlists))

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                currentTab = tab.position
                openedPlaylistName = null
                openedFolder = null
                trackAdapter.clearSelection()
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

    private fun requiredPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            requiredPermission()
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkPermissionAndLoad() {
        if (hasAudioPermission()) {
            loadAllAudio()
        } else {
            audioPermLauncher.launch(requiredPermission())
        }
    }

    private fun loadAllAudio() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                allAudioTracks = MediaStoreAudioHelper.queryAllDeviceAudio(applicationContext)
                audioFolders = MediaStoreAudioHelper.groupIntoFolders(allAudioTracks, emptyList())
            }
            renderCurrentView()
        }
    }

    private fun renderCurrentView() {
        val isFoldersTab = currentTab == 1
        val isPlaylistTab = currentTab == 4

        if (isFoldersTab && openedFolder == null) {
            binding.playlistActionBar.visibility = View.GONE
            val filtered = if (searchQuery.isEmpty()) audioFolders else audioFolders.filter {
                it.name.contains(searchQuery, ignoreCase = true)
            }
            binding.rvLibrary.adapter = foldersAdapter
            foldersAdapter.submitList(filtered)
            binding.tvLibraryEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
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

        val byUri = allAudioTracks.associateBy { it.uri.toString() }
        val baseList: List<RecordingItem> = when (currentTab) {
            0 -> allAudioTracks
            1 -> openedFolder?.items ?: emptyList()
            2 -> AudioLibraryStore.getRecents(this).mapNotNull { byUri[it] }
            3 -> {
                val favs = AudioLibraryStore.getFavorites(this)
                allAudioTracks.filter { favs.contains(it.uri.toString()) }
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

    private fun openPlayer(queue: List<RecordingItem>, index: Int) {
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

    private fun promptAddMultipleToPlaylist(items: List<RecordingItem>) {
        val playlists = AudioLibraryStore.getPlaylists(this).keys.toList()
        if (playlists.isEmpty()) {
            promptCreatePlaylist { createdName ->
                items.forEach { AudioLibraryStore.addToPlaylist(this, createdName, it.uri.toString()) }
                Toast.makeText(this, "Added ${items.size} to $createdName", Toast.LENGTH_SHORT).show()
                trackAdapter.clearSelection()
            }
            return
        }
        val options = playlists.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.add_to_playlist)
            .setItems(options) { _, which ->
                val chosen = options[which]
                items.forEach { AudioLibraryStore.addToPlaylist(this, chosen, it.uri.toString()) }
                Toast.makeText(this, "Added ${items.size} to $chosen", Toast.LENGTH_SHORT).show()
                trackAdapter.clearSelection()
            }
            .setNeutralButton(R.string.new_playlist) { _, _ ->
                promptCreatePlaylist { createdName ->
                    items.forEach { AudioLibraryStore.addToPlaylist(this, createdName, it.uri.toString()) }
                    Toast.makeText(this, "Added ${items.size} to $createdName", Toast.LENGTH_SHORT).show()
                    trackAdapter.clearSelection()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun requestDeleteItems(items: List<RecordingItem>) {
        val uris = items.map { it.uri }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pendingIntent = MediaStore.createDeleteRequest(contentResolver, uris)
            deleteLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        } else {
            AlertDialog.Builder(this)
                .setTitle("Delete ${items.size} file(s)?")
                .setPositiveButton(R.string.delete) { _, _ ->
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            uris.forEach { MediaStoreAudioHelper.deleteRecording(applicationContext, it) }
                        }
                        trackAdapter.clearSelection()
                        loadAllAudio()
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }
}
