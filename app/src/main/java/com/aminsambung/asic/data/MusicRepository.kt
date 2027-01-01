package com.aminsambung.asic.data

import android.content.Context
import android.provider.MediaStore
import com.aminsambung.asic.R

object MusicRepository {
    val playlists = mutableListOf(
        PlaylistItem("Daftar teratas", "10 lagu [00:42:33]", R.drawable.bg_album_art_2),
        PlaylistItem("Mengunduh musik", "75 lagu [05:17:54]", R.drawable.bg_album_art_1),
        PlaylistItem("Musik pop", "101 lagu [10:35:46]", R.drawable.bg_album_art_3),
        PlaylistItem("Musik balada", "10 lagu [00:42:33]", R.drawable.bg_album_art_4),
        PlaylistItem("Musik nada dering", "25 lagu [01:36:29]", R.drawable.bg_album_art_3),
        PlaylistItem("Lagu cinta", "67 lagu [04:21:06]", R.drawable.bg_album_art_1),
        PlaylistItem("Lagu lucu", "10 lagu [00:42:33]", R.drawable.bg_album_art_2),
        PlaylistItem("Soundtrack", "60 lagu [05:17:54]", R.drawable.bg_album_art_4)
    )

    val albums = mutableListOf(
        AlbumItem("Favorit", "<Tidak diketahui>", R.drawable.bg_album_art_1),
        AlbumItem("Nada dering", "<Tidak diketahui>", R.drawable.bg_album_art_2),
        AlbumItem("Relaksasi", "<Tidak diketahui>", R.drawable.bg_album_art_3),
        AlbumItem("Game", "<Tidak diketahui>", R.drawable.bg_album_art_4),
        AlbumItem("Soundtrack", "<Tidak diketahui>", R.drawable.bg_album_art_3),
        AlbumItem("Menari", "<Tidak diketahui>", R.drawable.bg_album_art_1)
    )

    val themes = listOf(
        ThemeOption("Sunset", R.drawable.bg_album_art_1),
        ThemeOption("Emerald", R.drawable.bg_album_art_2),
        ThemeOption("Neon Blue", R.drawable.bg_album_art_3),
        ThemeOption("Crimson", R.drawable.bg_album_art_4),
        ThemeOption("Default", R.drawable.bg_player_gradient)
    )

    val sampleLyrics = listOf(
        "That love last forever",
        "They say we're too young",
        "To get ourselves sprung",
        "Oh we didn't care",
        "We made it very clear",
        "And they also said",
        "That we couldn't last together",
        "See it's very divine, girl",
        "You're one of a kind",
        "But you mush up my mind",
        "You ought to get declined",
        "My baby is driving me crazy",
        "Your way too beautiful girl"
    )

    val favorites = mutableSetOf<Long>()
    val customQueue = mutableListOf<Song>()
    var selectedThemeRes: Int = R.drawable.bg_player_gradient
    var currentSongIndex: Int = 0
    var isShuffle: Boolean = false
    var repeatMode: Int = 0 // 0=Off, 1=All, 2=One
    var playbackSpeed: Float = 1.0f

    var songs: MutableList<Song> = mutableListOf(
        Song(1, "Liburan musim panas yang panas", "Tand G", "Favorit", 317000),
        Song(2, "Sebuah lagu cinta", "TandG", "Lagu cinta", 245000),
        Song(3, "Kembalilah ke rumah", "Tand G", "Musik balada", 295000),
        Song(4, "Comeback to me", "<Tidak Diketahui>", "Relaksasi", 218000),
        Song(5, "Say goodbye", "Tand G", "Soundtrack", 260000)
    )

    fun currentSong(): Song = songs.getOrElse(currentSongIndex) { songs.first() }

    fun toggleFavorite(songId: Long): Boolean {
        return if (favorites.contains(songId)) {
            favorites.remove(songId); false
        } else {
            favorites.add(songId); true
        }
    }

    fun formatTime(ms: Long): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format("%02d:%02d", min, sec)
    }

    fun loadDeviceAudio(context: Context) {
        try {
            val found = mutableListOf<Song>()
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATA
            )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                while (cursor.moveToNext()) {
                    found.add(
                        Song(
                            cursor.getLong(idCol),
                            cursor.getString(titleCol) ?: "Tanpa Judul",
                            cursor.getString(artistCol) ?: "<Tidak diketahui>",
                            cursor.getString(albumCol) ?: "<Tidak diketahui>",
                            cursor.getLong(durCol),
                            cursor.getString(dataCol) ?: ""
                        )
                    )
                }
            }
            if (found.isNotEmpty()) {
                songs = found
                if (currentSongIndex >= songs.size) currentSongIndex = 0
            }
        } catch (_: Exception) { }
    }
}
