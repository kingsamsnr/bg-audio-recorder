package com.bgaudio.recorder

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bgaudio.recorder.databinding.ActivityDownloadsBinding
import com.bgaudio.recorder.databinding.ItemDownloadBinding

data class DownloadEntry(
    val id: Long,
    val title: String,
    val status: Int,
    val progressPercent: Int,
    val localUri: String?,
    val mimeType: String?
)

class DownloadsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDownloadsBinding
    private lateinit var adapter: DownloadsAdapter
    private val handler = Handler(Looper.getMainLooper())

    private val refreshRunnable = object : Runnable {
        override fun run() {
            loadDownloads()
            handler.postDelayed(this, 1500L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDownloadsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePadding = (16 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.downloadsRoot) { view, insets ->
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
        supportActionBar?.title = getString(R.string.downloads_title)

        adapter = DownloadsAdapter { entry -> openEntry(entry) }
        binding.rvDownloads.layoutManager = LinearLayoutManager(this)
        binding.rvDownloads.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        handler.post(refreshRunnable)
    }

    override fun onPause() {
        handler.removeCallbacks(refreshRunnable)
        super.onPause()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun loadDownloads() {
        val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val list = mutableListOf<DownloadEntry>()
        dm.query(DownloadManager.Query())?.use { c ->
            val idCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
            val titleCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)
            val statusCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
            val soFarCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val uriCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI)
            val mimeCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_MEDIA_TYPE)

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val title = c.getString(titleCol) ?: "Download #$id"
                val status = c.getInt(statusCol)
                val soFar = c.getLong(soFarCol)
                val total = c.getLong(totalCol)
                val pct = if (total > 0) ((soFar * 100L) / total).toInt().coerceIn(0, 100) else 0
                val localUri = c.getString(uriCol)
                val mime = c.getString(mimeCol)
                list.add(DownloadEntry(id, title, status, pct, localUri, mime))
            }
        }
        adapter.submitList(list)
        binding.tvDownloadsEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openEntry(entry: DownloadEntry) {
        if (entry.status != DownloadManager.STATUS_SUCCESSFUL || entry.localUri == null) return
        val uri = Uri.parse(entry.localUri)
        val isAudio = entry.mimeType?.startsWith("audio/") == true ||
            entry.title.endsWith(".mp3", true) ||
            entry.title.endsWith(".m4a", true)
        val isVideo = entry.mimeType?.startsWith("video/") == true ||
            entry.title.endsWith(".mp4", true) ||
            entry.title.endsWith(".webm", true)

        when {
            isAudio -> startActivity(Intent(this, PlayerActivity::class.java).apply {
                putExtra(PlayerActivity.EXTRA_AUDIO_URI, uri.toString())
                putExtra(PlayerActivity.EXTRA_AUDIO_NAME, entry.title)
            })
            isVideo -> startActivity(Intent(this, VideoPlayerActivity::class.java).apply {
                putExtra(VideoPlayerActivity.EXTRA_VIDEO_URI, uri.toString())
                putExtra(VideoPlayerActivity.EXTRA_VIDEO_NAME, entry.title)
            })
            else -> runCatching {
                startActivity(Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, entry.mimeType ?: "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
            }
        }
    }

    private class DownloadsAdapter(
        private val onClick: (DownloadEntry) -> Unit
    ) : RecyclerView.Adapter<DownloadsAdapter.VH>() {

        private var items: List<DownloadEntry> = emptyList()

        fun submitList(newItems: List<DownloadEntry>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemDownloadBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
        override fun getItemCount(): Int = items.size

        inner class VH(private val b: ItemDownloadBinding) : RecyclerView.ViewHolder(b.root) {
            fun bind(item: DownloadEntry) {
                b.tvDownloadName.text = item.title
                b.pbDownload.progress = item.progressPercent
                b.pbDownload.visibility =
                    if (item.status == DownloadManager.STATUS_RUNNING || item.status == DownloadManager.STATUS_PENDING) {
                        View.VISIBLE
                    } else {
                        View.GONE
                    }
                b.tvDownloadStatus.text = when (item.status) {
                    DownloadManager.STATUS_SUCCESSFUL -> "Completed — Tap to play"
                    DownloadManager.STATUS_FAILED -> "Failed"
                    DownloadManager.STATUS_PAUSED -> "Paused (${item.progressPercent}%)"
                    else -> "Downloading… ${item.progressPercent}%"
                }
                b.root.setOnClickListener { onClick(item) }
            }
        }
    }
}
