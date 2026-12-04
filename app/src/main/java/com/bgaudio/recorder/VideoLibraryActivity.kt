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
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bgaudio.recorder.databinding.ActivityVideoLibraryBinding
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VideoLibraryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVideoLibraryBinding
    private lateinit var trackAdapter: LibraryTrackAdapter
    private lateinit var foldersAdapter: FoldersAdapter

    private var allVideos: List<RecordingItem> = emptyList()
    private var videoFolders: List<MediaFolder> = emptyList()
    private var currentTab = 0 // 0=All, 1=Folders, 2=Recent, 3=Favorites
    private var openedFolder: MediaFolder? = null
    private var searchQuery: String = ""

    private val videoPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            loadVideos()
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
            loadVideos()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVideoLibraryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePadding = (16 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.videoLibraryRoot) { view, insets ->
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
        supportActionBar?.title = getString(R.string.video_library_title)

        setupAdapters()
        setupTabsAndSearch()
        setupSelectionBar()
        checkPermissionAndLoad()
    }

    private fun setupSelectionBar() {
        binding.btnVideoSelAll.setOnClickListener { trackAdapter.selectAll() }
        binding.btnVideoSelCancel.setOnClickListener { trackAdapter.clearSelection() }
        binding.btnVideoSelFav.setOnClickListener {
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
        binding.btnVideoSelDelete.setOnClickListener {
            val selected = trackAdapter.getSelectedItems()
            if (selected.isNotEmpty()) requestDeleteVideos(selected)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupAdapters() {
        trackAdapter = LibraryTrackAdapter(
            isFavoriteCheck = { AudioLibraryStore.isFavorite(this, it.uri.toString()) },
            isInsidePlaylist = { false },
            onPlay = { queue, index ->
                val item = queue[index]
                AudioLibraryStore.addRecent(this, item.uri.toString())
                startActivity(Intent(this, VideoPlayerActivity::class.java).apply {
                    putExtra(VideoPlayerActivity.EXTRA_VIDEO_URI, item.uri.toString())
                    putExtra(VideoPlayerActivity.EXTRA_VIDEO_NAME, item.displayName)
                })
            },
            onToggleFavorite = { item ->
                AudioLibraryStore.toggleFavorite(this, item.uri.toString())
                if (currentTab == 3) renderCurrentView()
            },
            onAddToPlaylist = {},
            onRemoveFromPlaylist = {},
            onShare = { item ->
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "video/*"
                    putExtra(Intent.EXTRA_STREAM, item.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }, getString(R.string.action_share)))
            },
            onExtractAudio = { item -> extractAudioFromVideo(item) },
            onDelete = { item -> requestDeleteVideos(listOf(item)) },
            onSelectionChanged = { count ->
                binding.videoSelectionBar.visibility = if (count > 0) View.VISIBLE else View.GONE
                binding.tvVideoSelCount.text = "$count selected"
            }
        )

        foldersAdapter = FoldersAdapter { folder ->
            openedFolder = folder
            renderCurrentView()
        }

        binding.rvVideoLibrary.layoutManager = LinearLayoutManager(this)
        binding.rvVideoLibrary.adapter = trackAdapter
    }

    private fun setupTabsAndSearch() {
        binding.videoTabLayout.addTab(binding.videoTabLayout.newTab().setText(R.string.tab_all_audio))
        binding.videoTabLayout.addTab(binding.videoTabLayout.newTab().setText(R.string.tab_folders))
        binding.videoTabLayout.addTab(binding.videoTabLayout.newTab().setText(R.string.tab_recent))
        binding.videoTabLayout.addTab(binding.videoTabLayout.newTab().setText(R.string.tab_favorites))

        binding.videoTabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                currentTab = tab.position
                openedFolder = null
                trackAdapter.clearSelection()
                renderCurrentView()
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })

        binding.etVideoSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim() ?: ""
                renderCurrentView()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnBackVideoFolders.setOnClickListener {
            openedFolder = null
            renderCurrentView()
        }
    }

    private fun requiredPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun checkPermissionAndLoad() {
        val perm = requiredPermission()
        if (ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            loadVideos()
        } else {
            videoPermLauncher.launch(perm)
        }
    }

    private fun loadVideos() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                allVideos = MediaStoreAudioHelper.queryAllDeviceVideos(applicationContext)
                videoFolders = MediaStoreAudioHelper.groupIntoFolders(emptyList(), allVideos)
            }
            renderCurrentView()
        }
    }

    private fun renderCurrentView() {
        if (currentTab == 1 && openedFolder == null) {
            binding.btnBackVideoFolders.visibility = View.GONE
            val filtered = if (searchQuery.isEmpty()) videoFolders else videoFolders.filter {
                it.name.contains(searchQuery, ignoreCase = true)
            }
            binding.rvVideoLibrary.adapter = foldersAdapter
            foldersAdapter.submitList(filtered)
            binding.tvVideoEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            return
        }

        binding.btnBackVideoFolders.visibility =
            if (currentTab == 1 && openedFolder != null) View.VISIBLE else View.GONE

        val byUri = allVideos.associateBy { it.uri.toString() }
        val baseList = when (currentTab) {
            0 -> allVideos
            1 -> openedFolder?.items ?: emptyList()
            2 -> AudioLibraryStore.getRecents(this).mapNotNull { byUri[it] }
            else -> {
                val favs = AudioLibraryStore.getFavorites(this)
                allVideos.filter { favs.contains(it.uri.toString()) }
            }
        }

        val filtered = if (searchQuery.isEmpty()) baseList else baseList.filter {
            it.displayName.contains(searchQuery, ignoreCase = true)
        }
        binding.rvVideoLibrary.adapter = trackAdapter
        trackAdapter.submitList(filtered)
        binding.tvVideoEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun extractAudioFromVideo(item: RecordingItem) {
        Toast.makeText(this, "Extracting audio…", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    VideoToAudioExtractor.extractToM4a(applicationContext, item.uri, item.displayName)
                }
            }
            result.onSuccess { outName ->
                Toast.makeText(this@VideoLibraryActivity, "Saved: $outName", Toast.LENGTH_LONG).show()
            }.onFailure { err ->
                Toast.makeText(
                    this@VideoLibraryActivity,
                    "Extract failed: ${err.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun requestDeleteVideos(items: List<RecordingItem>) {
        val uris = items.map { it.uri }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pendingIntent = MediaStore.createDeleteRequest(contentResolver, uris)
            deleteLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        } else {
            AlertDialog.Builder(this)
                .setTitle("Delete ${items.size} video(s)?")
                .setPositiveButton(R.string.delete) { _, _ ->
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            uris.forEach { MediaStoreAudioHelper.deleteRecording(applicationContext, it) }
                        }
                        trackAdapter.clearSelection()
                        loadVideos()
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }
}
