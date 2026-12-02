package com.bgaudio.recorder

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import com.bgaudio.recorder.databinding.ItemRecordingBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecordingsAdapter(
    private val onPlay: (RecordingItem) -> Unit,
    private val onShare: (RecordingItem) -> Unit,
    private val onRename: (RecordingItem) -> Unit,
    private val onDelete: (RecordingItem) -> Unit
) : RecyclerView.Adapter<RecordingsAdapter.ViewHolder>() {

    private var items: List<RecordingItem> = emptyList()
    private val dateFormatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())

    fun submitList(newItems: List<RecordingItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRecordingBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(
        private val binding: ItemRecordingBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: RecordingItem) {
            binding.tvFileName.text = item.displayName
            val durationStr = formatDuration(item.durationMs)
            val sizeStr = formatSize(item.sizeBytes)
            val dateStr = dateFormatter.format(Date(item.dateAddedSec * 1000L))
            binding.tvFileMeta.text = "$durationStr • $sizeStr • $dateStr"

            binding.root.setOnClickListener { onPlay(item) }
            binding.btnMore.setOnClickListener { view ->
                PopupMenu(view.context, view).apply {
                    menu.add(0, 1, 0, R.string.action_play)
                    menu.add(0, 2, 1, R.string.action_share)
                    menu.add(0, 3, 2, R.string.action_rename)
                    menu.add(0, 4, 3, R.string.action_delete)
                    setOnMenuItemClickListener { menuItem ->
                        when (menuItem.itemId) {
                            1 -> onPlay(item)
                            2 -> onShare(item)
                            3 -> onRename(item)
                            4 -> onDelete(item)
                        }
                        true
                    }
                    show()
                }
            }
        }

        private fun formatDuration(ms: Long): String {
            val totalSecs = (ms / 1000L).coerceAtLeast(0L)
            val mins = totalSecs / 60
            val secs = totalSecs % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }

        private fun formatSize(bytes: Long): String {
            val kb = bytes / 1024.0
            return if (kb >= 1024.0) {
                String.format(Locale.US, "%.1f MB", kb / 1024.0)
            } else {
                String.format(Locale.US, "%.0f KB", kb)
            }
        }
    }
}
