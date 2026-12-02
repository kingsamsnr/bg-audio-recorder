package com.bgaudio.recorder

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bgaudio.recorder.databinding.ItemFolderBinding

class FoldersAdapter(
    private val onOpenFolder: (MediaFolder) -> Unit
) : RecyclerView.Adapter<FoldersAdapter.ViewHolder>() {

    private var items: List<MediaFolder> = emptyList()

    fun submitList(newItems: List<MediaFolder>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFolderBinding.inflate(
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
        private val binding: ItemFolderBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(folder: MediaFolder) {
            binding.tvFolderName.text = folder.name
            val audioCount = folder.items.count { !it.isVideo }
            val videoCount = folder.items.count { it.isVideo }
            binding.tvFolderCount.text = "$audioCount audio • $videoCount video"
            binding.root.setOnClickListener { onOpenFolder(folder) }
        }
    }
}
