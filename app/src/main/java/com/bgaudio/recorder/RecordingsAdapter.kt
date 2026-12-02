package com.bgaudio.recorder

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bgaudio.recorder.databinding.ItemRecordingBinding

class RecordingsAdapter(
    private val onItemClick: (RecordingItem) -> Unit
) : RecyclerView.Adapter<RecordingsAdapter.ViewHolder>() {

    private var items: List<RecordingItem> = emptyList()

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
            binding.root.setOnClickListener { onItemClick(item) }
        }
    }
}
