package com.bgaudio.recorder

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import com.bgaudio.recorder.databinding.ItemLibraryTrackBinding
import java.util.Locale

class LibraryTrackAdapter(
    private val isFavoriteCheck: (RecordingItem) -> Boolean,
    private val isInsidePlaylist: () -> Boolean,
    private val onPlay: (List<RecordingItem>, Int) -> Unit,
    private val onToggleFavorite: (RecordingItem) -> Unit,
    private val onAddToPlaylist: (RecordingItem) -> Unit,
    private val onRemoveFromPlaylist: (RecordingItem) -> Unit,
    private val onShare: (RecordingItem) -> Unit,
    private val onExtractAudio: ((RecordingItem) -> Unit)? = null,
    private val onDelete: ((RecordingItem) -> Unit)? = null,
    private val onSelectionChanged: ((Int) -> Unit)? = null
) : RecyclerView.Adapter<LibraryTrackAdapter.ViewHolder>() {

    private var items: List<RecordingItem> = emptyList()
    private val selectedUris = linkedSetOf<String>()
    var isSelectionMode: Boolean = false
        private set

    fun submitList(newItems: List<RecordingItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun getSelectedItems(): List<RecordingItem> {
        return items.filter { selectedUris.contains(it.uri.toString()) }
    }

    fun selectAll() {
        isSelectionMode = true
        items.forEach { selectedUris.add(it.uri.toString()) }
        notifyDataSetChanged()
        onSelectionChanged?.invoke(selectedUris.size)
    }

    fun clearSelection() {
        isSelectionMode = false
        selectedUris.clear()
        notifyDataSetChanged()
        onSelectionChanged?.invoke(0)
    }

    private fun toggleSelection(item: RecordingItem) {
        val key = item.uri.toString()
        if (selectedUris.contains(key)) {
            selectedUris.remove(key)
        } else {
            selectedUris.add(key)
        }
        if (selectedUris.isEmpty()) {
            isSelectionMode = false
        }
        notifyDataSetChanged()
        onSelectionChanged?.invoke(selectedUris.size)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLibraryTrackBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(
        private val binding: ItemLibraryTrackBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: RecordingItem, position: Int) {
            binding.tvTrackName.text = item.displayName
            binding.tvTrackMeta.text = "${formatDuration(item.durationMs)} • ${formatSize(item.sizeBytes)}"

            val isSelected = selectedUris.contains(item.uri.toString())
            binding.root.setBackgroundColor(
                if (isSelected) Color.parseColor("#44FF4081") else Color.TRANSPARENT
            )

            binding.tvTrackBadge.text = if (isSelected) "✓" else if (item.isVideo) "🎬" else "🎵"
            binding.tvTrackBadge.setBackgroundColor(
                Color.parseColor(
                    if (isSelected) "#FF4081" else if (item.isVideo) "#B71C1C" else "#311B92"
                )
            )

            val fav = isFavoriteCheck(item)
            binding.btnTrackFavorite.text = if (fav) "♥" else "♡"
            binding.btnTrackFavorite.setTextColor(
                if (fav) Color.parseColor("#FF4081") else Color.parseColor("#9999BB")
            )

            binding.root.setOnClickListener {
                if (isSelectionMode) {
                    toggleSelection(item)
                } else {
                    onPlay(items, position)
                }
            }

            binding.root.setOnLongClickListener {
                if (!isSelectionMode) {
                    isSelectionMode = true
                }
                toggleSelection(item)
                true
            }

            binding.btnTrackFavorite.setOnClickListener {
                onToggleFavorite(item)
                notifyItemChanged(bindingAdapterPosition)
            }
            binding.btnTrackMore.setOnClickListener { view ->
                PopupMenu(view.context, view).apply {
                    menu.add(0, 1, 0, R.string.action_play)
                    menu.add(0, 2, 1, R.string.add_to_playlist)
                    if (isInsidePlaylist()) {
                        menu.add(0, 3, 2, R.string.remove_from_playlist)
                    }
                    if (item.isVideo && onExtractAudio != null) {
                        menu.add(0, 5, 2, R.string.extract_audio)
                    }
                    menu.add(0, 4, 3, R.string.action_share)
                    if (onDelete != null) {
                        menu.add(0, 6, 4, R.string.action_delete)
                    }
                    setOnMenuItemClickListener { menuItem ->
                        when (menuItem.itemId) {
                            1 -> onPlay(items, position)
                            2 -> onAddToPlaylist(item)
                            3 -> onRemoveFromPlaylist(item)
                            4 -> onShare(item)
                            5 -> onExtractAudio?.invoke(item)
                            6 -> onDelete?.invoke(item)
                        }
                        true
                    }
                    show()
                }
            }
        }

        private fun formatDuration(ms: Long): String {
            val totalSecs = (ms / 1000L).coerceAtLeast(0L)
            return String.format(Locale.US, "%02d:%02d", totalSecs / 60, totalSecs % 60)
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
