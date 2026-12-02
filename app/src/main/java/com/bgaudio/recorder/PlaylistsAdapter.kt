package com.bgaudio.recorder

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bgaudio.recorder.databinding.ItemPlaylistBinding

data class PlaylistSummary(
    val name: String,
    val trackCount: Int
)

class PlaylistsAdapter(
    private val onOpenPlaylist: (String) -> Unit,
    private val onDeletePlaylist: (String) -> Unit
) : RecyclerView.Adapter<PlaylistsAdapter.ViewHolder>() {

    private var items: List<PlaylistSummary> = emptyList()

    fun submitList(newItems: List<PlaylistSummary>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPlaylistBinding.inflate(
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
        private val binding: ItemPlaylistBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: PlaylistSummary) {
            binding.tvPlaylistName.text = item.name
            binding.tvPlaylistCount.text = "${item.trackCount} tracks"
            binding.root.setOnClickListener { onOpenPlaylist(item.name) }
            binding.btnDeletePlaylist.setOnClickListener { onDeletePlaylist(item.name) }
        }
    }
}
