package com.aminsambung.asic.data

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val path: String = ""
)

data class PlaylistItem(
    val title: String,
    val subtitle: String,
    val coverRes: Int
)

data class AlbumItem(
    val title: String,
    val artist: String,
    val coverRes: Int
)

data class ThemeOption(
    val name: String,
    val bgRes: Int
)
