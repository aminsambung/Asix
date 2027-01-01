package com.aminsambung.musicplayer

import android.net.Uri

data class MusicItem(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAddedSec: Long,
    val contentUri: Uri
)

data class PlaylistGroup(
    val name: String,
    val accentColorHex: String,
    val songs: List<MusicItem>
) {
    val songCount: Int get() = songs.size
    val totalDurationFormatted: String
        get() {
            val totalSec = songs.sumOf { it.durationMs } / 1000L
            val h = totalSec / 3600L
            val m = (totalSec % 3600L) / 60L
            val s = totalSec % 60L
            return String.format("%02d:%02d:%02d", h, m, s)
        }
}
