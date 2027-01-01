package com.aminsambung.asic

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aminsambung.asic.data.AlbumItem
import com.aminsambung.asic.data.PlaylistItem
import com.aminsambung.asic.ui.AlbumGridAdapter
import com.aminsambung.asic.ui.PlaylistAdapter

// Model internal untuk lagu dari MediaStore
data class MusicItem(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAddedSec: Long,
    val contentUri: android.net.Uri
)

class MainActivity : AppCompatActivity() {

    private var allSongs: List<MusicItem> = emptyList()
    private var queueSongs: List<MusicItem> = emptyList()
    private var currentIndex: Int = -1
    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying: Boolean = false
    private var currentTab: String = "PLAYLIST"

    private lateinit var rvPlaylists: RecyclerView
    private lateinit var tvRecentCount: TextView
    private lateinit var tvMiniTitle: TextView
    private lateinit var tvMiniArtist: TextView
    private lateinit var tvMiniQueuePos: TextView
    private lateinit var btnPlayPause: ImageButton
    private lateinit var etSearch: EditText

    private val requestAudioPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                loadAndRenderMusic()
            } else {
                Toast.makeText(this, "Izin akses audio ditolak", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rvPlaylists = findViewById(R.id.rvPlaylists)
        tvRecentCount = findViewById(R.id.tvRecentCount)
        tvMiniTitle = findViewById(R.id.tvMiniTitle)
        tvMiniArtist = findViewById(R.id.tvMiniArtist)
        tvMiniQueuePos = findViewById(R.id.tvMiniQueuePos)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        etSearch = findViewById(R.id.etSearch)

        rvPlaylists.layoutManager = LinearLayoutManager(this)

        setupTabs()
        setupPlayerControls()
        setupSearch()
        checkAndRequestAudioPermission()
    }

    private fun setupTabs() {
        val tabs = mapOf(
            "LAGU" to findViewById<TextView>(R.id.tabSongs),
            "ALBUM" to findViewById<TextView>(R.id.tabAlbums),
            "ARTIS" to findViewById<TextView>(R.id.tabArtists),
            "PLAYLIST" to findViewById<TextView>(R.id.tabPlaylists),
            "BUKU" to findViewById<TextView>(R.id.tabBooks)
        )

        tabs.forEach { (key, view) ->
            view.setOnClickListener {
                currentTab = key
                tabs.forEach { (k, tv) ->
                    tv.setTextColor(
                        ContextCompat.getColor(
                            this,
                            if (k == key) R.color.accent_orange else R.color.text_muted
                        )
                    )
                }
                // Ganti layout manager sesuai tab
                rvPlaylists.layoutManager = if (key == "ALBUM") {
                    GridLayoutManager(this, 2)
                } else {
                    LinearLayoutManager(this)
                }
                renderCurrentView(etSearch.text?.toString().orEmpty())
            }
        }
    }

    private fun setupPlayerControls() {
        btnPlayPause.setOnClickListener {
            val mp = mediaPlayer ?: return@setOnClickListener
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
                btnPlayPause.setImageResource(android.R.drawable.ic_media_play)
            } else {
                mp.start()
                isPlaying = true
                btnPlayPause.setImageResource(android.R.drawable.ic_media_pause)
            }
        }

        findViewById<ImageButton>(R.id.btnPrev).setOnClickListener {
            if (queueSongs.isEmpty()) return@setOnClickListener
            val prevIdx = if (currentIndex - 1 < 0) queueSongs.lastIndex else currentIndex - 1
            playAtIndex(prevIdx)
        }

        findViewById<ImageButton>(R.id.btnNext).setOnClickListener {
            if (queueSongs.isEmpty()) return@setOnClickListener
            val nextIdx = if (currentIndex + 1 >= queueSongs.size) 0 else currentIndex + 1
            playAtIndex(nextIdx)
        }
    }

    private fun setupSearch() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderCurrentView(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun checkAndRequestAudioPermission() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            loadAndRenderMusic()
        } else {
            requestAudioPermissionLauncher.launch(permission)
        }
    }

    private fun loadAndRenderMusic() {
        allSongs = loadMusicFromStorage()
        val recentSongs = allSongs.sortedByDescending { it.dateAddedSec }.take(5)
        tvRecentCount.text = "(${recentSongs.size})"
        queueSongs = if (allSongs.size >= 5) allSongs.take(5) else allSongs
        if (queueSongs.isNotEmpty() && currentIndex == -1) {
            currentIndex = 0
            updateMiniPlayerMetadata(queueSongs[0])
        }
        renderCurrentView(etSearch.text?.toString().orEmpty())
    }

    private fun loadMusicFromStorage(): List<MusicItem> {
        val musicList = mutableListOf<MusicItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Tanpa Judul"
                val artist = cursor.getString(artistCol) ?: "Artis Tidak Diketahui"
                val album = cursor.getString(albumCol) ?: "Album Tidak Diketahui"
                val duration = cursor.getLong(durationCol)
                val dateAdded = cursor.getLong(dateAddedCol)
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                musicList.add(MusicItem(id, title, artist, album, duration, dateAdded, contentUri))
            }
        }
        return musicList
    }

    private fun renderCurrentView(query: String) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            allSongs
        } else {
            allSongs.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }

        when (currentTab) {
            "ALBUM" -> {
                val albums = filtered.groupBy { it.album }.map { (name, songs) ->
                    AlbumItem(
                        title = name,
                        artist = "${songs.size} lagu",
                        coverRes = R.drawable.bg_album_art_1 // sesuaikan jika ada drawable lain
                    )
                }
                rvPlaylists.adapter = AlbumGridAdapter(
                    items = albums,
                    onClick = { _, album ->
                        val songs = filtered.filter { it.album == album.title }
                        queueSongs = songs
                        playAtIndex(0)
                    },
                    onMoreClick = { view, _, album -> showAlbumMenu(view, album) }
                )
            }
            else -> {
                val groups = buildPlaylistItems(filtered)
                rvPlaylists.adapter = PlaylistAdapter(
                    items = groups,
                    onClick = { _, item ->
                        val songs = filtered.filter {
                            matchesGroup(it, item.title)
                        }.ifEmpty { filtered }
                        if (songs.isNotEmpty()) {
                            queueSongs = songs
                            playAtIndex(0)
                        } else {
                            Toast.makeText(this, "Tidak ada lagu di ${item.title}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onMoreClick = { view, _, item -> showPlaylistMenu(view, item) }
                )
            }
        }
    }

    private fun buildPlaylistItems(songs: List<MusicItem>): List<PlaylistItem> {
        val recent = songs.sortedByDescending { it.dateAddedSec }.take(10)
        return listOf(
            PlaylistItem("Daftar teratas", "${songs.take(10).size} lagu", R.drawable.bg_album_art_1),
            PlaylistItem("Mengunduh musik", "${songs.size} lagu", R.drawable.bg_album_art_2),
            PlaylistItem("Musik pop", "${songs.count { it.title.contains("pop", true) }} lagu", R.drawable.bg_album_art_3),
            PlaylistItem("Musik balada", "${songs.count { it.title.contains("balada", true) || it.title.contains("ballad", true) }} lagu", R.drawable.bg_album_art_1),
            PlaylistItem("Musik nada dering", "${songs.count { it.durationMs in 1..45_000L }} lagu", R.drawable.bg_album_art_2),
            PlaylistItem("Lagu cinta", "${songs.count { it.title.contains("cinta", true) || it.title.contains("love", true) }} lagu", R.drawable.bg_album_art_3),
            PlaylistItem("Lagu lucu", "${songs.count { it.title.contains("lucu", true) || it.title.contains("funny", true) }} lagu", R.drawable.bg_album_art_1),
            PlaylistItem("Soundtrack", "${recent.size} lagu", R.drawable.bg_album_art_2)
        )
    }

    private fun matchesGroup(song: MusicItem, groupTitle: String): Boolean {
        return when (groupTitle) {
            "Daftar teratas" -> true
            "Mengunduh musik" -> song.album.contains("download", true) || song.title.contains("download", true)
            "Musik pop" -> song.title.contains("pop", true)
            "Musik balada" -> song.title.contains("balada", true) || song.title.contains("ballad", true)
            "Musik nada dering" -> song.durationMs in 1..45_000L
            "Lagu cinta" -> song.title.contains("cinta", true) || song.title.contains("love", true)
            "Lagu lucu" -> song.title.contains("lucu", true) || song.title.contains("funny", true)
            "Soundtrack" -> true
            else -> true
        }
    }

    private fun showPlaylistMenu(view: View, item: PlaylistItem) {
        val popup = PopupMenu(this, view)
        popup.menu.add("Putar")
        popup.menu.add("Tambahkan ke antrean")
        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.title.toString()) {
                "Putar" -> {
                    Toast.makeText(this, "Memutar ${item.title}", Toast.LENGTH_SHORT).show()
                }
                "Tambahkan ke antrean" -> {
                    Toast.makeText(this, "Ditambahkan ke antrean", Toast.LENGTH_SHORT).show()
                }
            }
            true
        }
        popup.show()
    }

    private fun showAlbumMenu(view: View, album: AlbumItem) {
        val popup = PopupMenu(this, view)
        popup.menu.add("Putar album")
        popup.menu.add("Tambahkan ke antrean")
        popup.setOnMenuItemClickListener { menuItem ->
            Toast.makeText(this, "${menuItem.title} - ${album.title}", Toast.LENGTH_SHORT).show()
            true
        }
        popup.show()
    }

    private fun playAtIndex(index: Int) {
        if (index !in queueSongs.indices) return
        currentIndex = index
        val song = queueSongs[index]

        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(this@MainActivity, song.contentUri)
            prepare()
            start()
            setOnCompletionListener {
                val next = if (currentIndex + 1 >= queueSongs.size) 0 else currentIndex + 1
                playAtIndex(next)
            }
        }

        isPlaying = true
        btnPlayPause.setImageResource(android.R.drawable.ic_media_pause)
        updateMiniPlayerMetadata(song)
    }

    private fun updateMiniPlayerMetadata(song: MusicItem) {
        tvMiniTitle.text = song.title
        tvMiniArtist.text = song.artist
        val total = queueSongs.size.coerceAtLeast(1)
        val pos = (currentIndex + 1).coerceAtLeast(1)
        tvMiniQueuePos.text = "#$pos/$total"
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
