package com.bgaudio.recorder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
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
import androidx.recyclerview.widget.RecyclerView
import com.bgaudio.recorder.databinding.ActivityStorageCleanerBinding
import com.bgaudio.recorder.databinding.ItemCleanerFileBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class StorageCleanerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStorageCleanerBinding
    private lateinit var adapter: CleanerAdapter

    private var allItems: List<RecordingItem> = emptyList()
    private val selectedUris = linkedSetOf<String>()
    private var showLargeFiles = true

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        scanMediaFiles()
    }

    private val deleteLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            selectedUris.clear()
            Toast.makeText(this, "Selected files deleted", Toast.LENGTH_SHORT).show()
            scanMediaFiles()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStorageCleanerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePadding = (16 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.cleanerRoot) { view, insets ->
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
        supportActionBar?.title = getString(R.string.cleaner_title)

        adapter = CleanerAdapter(
            isSelected = { selectedUris.contains(it.uri.toString()) },
            onToggle = { item, checked ->
                if (checked) selectedUris.add(item.uri.toString())
                else selectedUris.remove(item.uri.toString())
                updateDeleteButton()
            }
        )
        binding.rvCleanerFiles.layoutManager = LinearLayoutManager(this)
        binding.rvCleanerFiles.adapter = adapter

        binding.btnClearAppCache.setOnClickListener { clearAppCache() }
        binding.btnTabLarge.setOnClickListener {
            showLargeFiles = true
            selectedUris.clear()
            renderList()
        }
        binding.btnTabTiny.setOnClickListener {
            showLargeFiles = false
            selectedUris.clear()
            renderList()
        }
        binding.btnSelectAllCleaner.setOnClickListener { toggleSelectAll() }
        binding.btnDeleteSelected.setOnClickListener { deleteSelectedFiles() }

        updateCacheSummary()
        requestPermsAndScan()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun requestPermsAndScan() {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) scanMediaFiles() else permLauncher.launch(missing.toTypedArray())
    }

    private fun scanMediaFiles() {
        lifecycleScope.launch {
            allItems = withContext(Dispatchers.IO) {
                val audio = MediaStoreAudioHelper.queryAllDeviceAudio(applicationContext)
                val video = MediaStoreAudioHelper.queryAllDeviceVideos(applicationContext)
                (audio + video).sortedByDescending { it.sizeBytes }
            }
            renderList()
        }
    }

    private fun filteredList(): List<RecordingItem> {
        return if (showLargeFiles) {
            allItems.filter { it.sizeBytes >= 10L * 1024L * 1024L }
        } else {
            allItems.filter { it.sizeBytes <= 10L * 1024L }
        }
    }

    private fun renderList() {
        val list = filteredList()
        adapter.submitList(list)
        binding.tvCleanerEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        updateDeleteButton()
    }

    private fun toggleSelectAll() {
        val list = filteredList()
        if (list.isEmpty()) return
        val allSelected = list.all { selectedUris.contains(it.uri.toString()) }
        if (allSelected) {
            list.forEach { selectedUris.remove(it.uri.toString()) }
        } else {
            list.forEach { selectedUris.add(it.uri.toString()) }
        }
        adapter.notifyDataSetChanged()
        updateDeleteButton()
    }

    private fun updateDeleteButton() {
        binding.btnDeleteSelected.text = "Delete Selected (${selectedUris.size})"
    }

    private fun deleteSelectedFiles() {
        if (selectedUris.isEmpty()) {
            Toast.makeText(this, "Select files first", Toast.LENGTH_SHORT).show()
            return
        }
        val uris = selectedUris.map { android.net.Uri.parse(it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pending = MediaStore.createDeleteRequest(contentResolver, uris)
            deleteLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
        } else {
            AlertDialog.Builder(this)
                .setTitle("Delete ${uris.size} files?")
                .setPositiveButton(R.string.delete) { _, _ ->
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            uris.forEach { MediaStoreAudioHelper.deleteRecording(applicationContext, it) }
                        }
                        selectedUris.clear()
                        scanMediaFiles()
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    private fun clearAppCache() {
        val before = dirSize(cacheDir) + dirSize(codeCacheDir)
        runCatching { WebView(this).clearCache(true) }
        deleteDirContents(cacheDir)
        deleteDirContents(codeCacheDir)
        val freedMb = before / (1024.0 * 1024.0)
        Toast.makeText(
            this,
            String.format(Locale.US, "Cleared %.2f MB cache", freedMb),
            Toast.LENGTH_SHORT
        ).show()
        updateCacheSummary()
    }

    private fun updateCacheSummary() {
        val bytes = dirSize(cacheDir) + dirSize(codeCacheDir)
        binding.tvCacheSummary.text = String.format(
            Locale.US,
            "App & Web Cache: %.2f MB",
            bytes / (1024.0 * 1024.0)
        )
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var total = 0L
        dir.listFiles()?.forEach { f ->
            total += if (f.isDirectory) dirSize(f) else f.length()
        }
        return total
    }

    private fun deleteDirContents(dir: File?) {
        dir?.listFiles()?.forEach { f ->
            if (f.isDirectory) deleteDirContents(f)
            runCatching { f.delete() }
        }
    }

    private class CleanerAdapter(
        private val isSelected: (RecordingItem) -> Boolean,
        private val onToggle: (RecordingItem, Boolean) -> Unit
    ) : RecyclerView.Adapter<CleanerAdapter.VH>() {

        private var items: List<RecordingItem> = emptyList()

        fun submitList(newItems: List<RecordingItem>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemCleanerFileBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
        override fun getItemCount(): Int = items.size

        inner class VH(private val b: ItemCleanerFileBinding) : RecyclerView.ViewHolder(b.root) {
            fun bind(item: RecordingItem) {
                b.tvCleanerName.text = item.displayName
                val mb = item.sizeBytes / (1024.0 * 1024.0)
                val sizeStr = if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
                else String.format(Locale.US, "%.0f KB", item.sizeBytes / 1024.0)
                val kind = if (item.isVideo) "Video" else "Audio"
                b.tvCleanerMeta.text = "$kind • $sizeStr • ${item.folderName}"

                b.cbCleanerSelect.setOnCheckedChangeListener(null)
                b.cbCleanerSelect.isChecked = isSelected(item)
                b.cbCleanerSelect.setOnCheckedChangeListener { _, checked -> onToggle(item, checked) }
                b.root.setOnClickListener { b.cbCleanerSelect.toggle() }
            }
        }
    }
}
