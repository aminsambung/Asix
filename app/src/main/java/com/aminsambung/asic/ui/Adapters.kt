package com.aminsambung.asic.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.aminsambung.asic.R
import com.aminsambung.asic.data.*

class PlaylistAdapter(
    private val items: List<PlaylistItem>,
    private val onClick: (Int, PlaylistItem) -> Unit,
    private val onMoreClick: (View, Int, PlaylistItem) -> Unit
) : RecyclerView.Adapter<PlaylistAdapter.VH>() {
    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val cover: ImageView = v.findViewById(R.id.itemCover)
        val title: TextView = v.findViewById(R.id.itemTitle)
        val subtitle: TextView = v.findViewById(R.id.itemSubtitle)
        val more: ImageView = v.findViewById(R.id.itemMore)
    }
    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_playlist, p, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(h: VH, i: Int) {
        val item = items[i]
        h.cover.setBackgroundResource(item.coverRes)
        h.title.text = item.title
        h.subtitle.text = item.subtitle
        h.itemView.setOnClickListener { onClick(i, item) }
        h.more.setOnClickListener { onMoreClick(it, i, item) }
    }
}

class AlbumGridAdapter(
    private val items: List<AlbumItem>,
    private val onClick: (Int, AlbumItem) -> Unit,
    private val onMoreClick: (View, Int, AlbumItem) -> Unit
) : RecyclerView.Adapter<AlbumGridAdapter.VH>() {
    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val cover: ImageView = v.findViewById(R.id.albumCover)
        val title: TextView = v.findViewById(R.id.albumTitle)
        val artist: TextView = v.findViewById(R.id.albumArtist)
        val more: ImageView = v.findViewById(R.id.albumMore)
    }
    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_album_grid, p, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(h: VH, i: Int) {
        val item = items[i]
        h.cover.setBackgroundResource(item.coverRes)
        h.title.text = item.title
        h.artist.text = item.artist
        h.itemView.setOnClickListener { onClick(i, item) }
        h.more.setOnClickListener { onMoreClick(it, i, item) }
    }
}

class ThemeAdapter(
    private val items: List<ThemeOption>,
    private val onClick: (ThemeOption) -> Unit
) : RecyclerView.Adapter<ThemeAdapter.VH>() {
    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val bg: View = v.findViewById(R.id.themeThumbBg)
        val label: TextView = v.findViewById(R.id.themeThumbLabel)
    }
    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_theme_thumb, p, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(h: VH, i: Int) {
        val item = items[i]
        h.bg.setBackgroundResource(item.bgRes)
        h.label.text = item.name
        h.itemView.setOnClickListener { onClick(item) }
    }
}
