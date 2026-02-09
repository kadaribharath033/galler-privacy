package com.example.privacygallary

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.privacygallary.databinding.ItemGalleryImageBinding
import java.io.File

class GalleryAdapter(
    private val onImageClick: (String, android.view.View) -> Unit
) : RecyclerView.Adapter<GalleryAdapter.GalleryViewHolder>() {

    private var mediaFiles: List<File> = emptyList()

    fun submitList(files: List<File>) {
        mediaFiles = files
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GalleryViewHolder {
        val binding = ItemGalleryImageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GalleryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GalleryViewHolder, position: Int) {
        holder.bind(mediaFiles[position])
    }

    override fun getItemCount(): Int = mediaFiles.size

    inner class GalleryViewHolder(private val binding: ItemGalleryImageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(file: File) {
            binding.imageView.transitionName = file.absolutePath
            binding.imageView.load(file) {
                crossfade(true)
            }
            binding.root.setOnClickListener { onImageClick(file.absolutePath, binding.imageView) }
        }
    }
}
