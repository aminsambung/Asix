package com.aminsambung.asic

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aminsambung.asic.data.MusicRepository
import com.aminsambung.asic.data.PlaylistItem
import com.aminsambung.asic.service.PlaybackController
import com.aminsambung.asic.ui.AlbumGridAdapter
import com.aminsambung.asic.ui.PlaylistAdapter

class MainActivity : AppCompatActivity() {

    private lateinit var rvMain: RecyclerView
    private lateinit var quickCards: View
    private lateinit var miniTitle: TextView
    private lateinit var miniArtist: TextView
    private lateinit var miniPlayPause: ImageView
    private lateinit var tvQueueCount: TextView
    private lateinit var tvFavCount: TextView
    private lateinit var tvRecentCount: TextView
    private lateinit var etSearch: EditText

    private var currentTab = 3 // 0=Lagu, 1=Album, 2=Artis, 3=Playlist, 4=Buku
    private var sortAsc = true

    private val stateListener: () -> Unit = { updateMiniPlayer() }

    companion object {
        private const val REQ_AUDIO_PERMISSION = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rvMain = findViewById(R.id.rvMain)
        quickCards = findViewById(R.id.quickCardsScroll)
        miniTitle = findViewById(R.id.miniTitle)
        miniArtist = findViewById(R.id.miniArtist)
        miniPlayPause = findViewById(R.id.miniPlayPause)
        tvQueueCount = findViewById(R.id.tvQueueCount)
        tvFavCount = findViewById(R.id.tvFavCount)
        tvRecentCount = findViewById(R.id.tvRecentCount)
        etSearch = findViewById(R.id.etSearch)

        setupTabs()
        setupSearchAndButtons()
        setupMiniPlayer()
        requestAudioPermission()
        refreshCountsAndView()

        PlaybackController.addListener(stateListener)
        updateMiniPlayer()
    }

    override fun onResume() {
        super.onResume()
        updateMiniPlayer()
        refreshCountsAndView()
    }

    override fun onDestroy() {
        PlaybackController.removeListener(stateListener)
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_AUDIO_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadAudioNow()
            } else {
                Toast.makeText(this, "Izin akses musik ditolak", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadAudioNow() {
        MusicRepository.loadDeviceAudio(this)
        if (sortAsc) {
            MusicRepository.songs.sortBy { it.title.lowercase() }
        } else {
            MusicRepository.songs.sortByDescending { it.title.lowercase() }
        }
        refreshCountsAndView()
        updateMiniPlayer()
    }

    private fun refreshCountsAndView() {
        tvFavCount.text = "(${MusicRepository.favorites.size})"
        tvRecentCount.text = "(${MusicRepository.songs.size})"
        refreshCurrentTab()
    }

    private fun setupMiniPlayer() {
        findViewById<View>(R.id.miniPlayer).setOnClickListener {
            if (MusicRepository.songs.isEmpty()) {
                Toast.makeText(this, "Belum ada lagu di penyimpanan", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            startActivity(Intent(this, PlayerActivity::class.java))
        }
        miniPlayPause.setOnClickListener {
            if (MusicRepository.songs.isEmpty()) {
                Toast.makeText(this, "Belum ada lagu untuk diputar", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            PlaybackController.togglePlayPause(this)
        }
        findViewById<View>(R.id.miniNext).setOnClickListener {
            if (MusicRepository.songs.isNotEmpty()) PlaybackController.next(this)
        }
        findViewById<View>(R.id.miniPrev).setOnClickListener {
            if (MusicRepository.songs.isNotEmpty()) PlaybackController.prev(this)
        }
        findViewById<View>(R.id.miniQueueBtn).setOnClickListener { showQueueDialog() }
    }

    private fun updateMiniPlayer() {
        val total = MusicRepository.songs.size
        if (total == 0) {
            miniTitle.text = "Belum ada lagu"
            miniArtist.text = "Izinkan akses audio atau tambahkan lagu"
            miniPlayPause.setImageResource(R.drawable.ic_play)
            tvQueueCount.text = "#0/0"
            return
        }

        val safeIndex = MusicRepository.currentSongIndex.coerceIn(0, total - 1)
        val song = MusicRepository.songs[safeIndex]
        miniTitle.text = song.title
        miniArtist.text = song.artist
        miniPlayPause.setImageResource(
            if (PlaybackController.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        )
        tvQueueCount.text = "#${safeIndex + 1}/$total"
    }

    private fun setupSearchAndButtons() {
        findViewById<View>(R.id.cardFavorit).setOnClickListener {
            val favSongs = MusicRepository.songs.filter { MusicRepository.favorites.contains(it.id) }
            if (favSongs.isEmpty()) {
                Toast.makeText(this, "Belum ada lagu favorit", Toast.LENGTH_SHORT).show()
            } else {
                showSongsList(
                    items = favSongs.map {
                        PlaylistItem(it.title, "${it.artist} • Favorit", R.drawable.bg_album_art_1)
                    },
                    backingSongs = favSongs
                )
            }
        }
        findViewById<View>(R.id.cardRecent).setOnClickListener {
            currentTab = 0
            highlightTabByIndex(0)
            showSongs()
        }
        findViewById<View>(R.id.cardThemeShortcut).setOnClickListener {
            startActivity(Intent(this, ThemeActivity::class.java))
        }
        findViewById<View>(R.id.btnActionOne).setOnClickListener {
            val input = EditText(this).apply { hint = "Nama playlist baru" }
            AlertDialog.Builder(this)
                .setTitle("Buat Playlist Baru")
                .setView(input)
                .setPositiveButton("Simpan") { _, _ ->
                    val name = input.text.toString().trim()
                    if (name.isNotEmpty()) {
                        MusicRepository.playlists.add(
                            0,
                            PlaylistItem(name, "0 lagu", R.drawable.bg_album_art_3)
                        )
                        if (currentTab == 3) showPlaylists(etSearch.text.toString())
                        Toast.makeText(this, "Playlist '$name' dibuat", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }
        findViewById<View>(R.id.btnSort).setOnClickListener {
            sortAsc = !sortAsc
            if (sortAsc) {
                MusicRepository.songs.sortBy { it.title.lowercase() }
            } else {
                MusicRepository.songs.sortByDescending { it.title.lowercase() }
            }
            Toast.makeText(
                this,
                if (sortAsc) "Urutkan: A - Z" else "Urutkan: Z - A",
                Toast.LENGTH_SHORT
            ).show()
            refreshCurrentTab()
        }
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {
                refreshCurrentTab(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun getTabViews(): List<TextView> = listOf(
        findViewById(R.id.tabLagu),
        findViewById(R.id.tabAlbum),
        findViewById(R.id.tabArtis),
        findViewById(R.id.tabPlaylist),
        findViewById(R.id.tabBuku)
    )

    private fun highlightTabByIndex(index: Int) {
        val all = getTabViews()
        all.forEachIndexed { idx, tv ->
            tv.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (idx == index) R.color.accent_orange else R.color.text_secondary
                )
            )
        }
    }

    private fun setupTabs() {
        val all = getTabViews()
        all.forEachIndexed { index, tv ->
            tv.setOnClickListener {
                currentTab = index
                highlightTabByIndex(index)
                refreshCurrentTab()
            }
        }
        highlightTabByIndex(currentTab)
    }

    private fun refreshCurrentTab(query: String = etSearch.text.toString()) {
        when (currentTab) {
            0 -> showSongs(query)
            1 -> showAlbums(query)
            2 -> showArtists(query)
            3 -> showPlaylists(query)
            4 -> showBooks(query)
        }
    }

    private fun playSongFromList(songId: Long, openPlayer: Boolean = true) {
        val realIndex = MusicRepository.songs.indexOfFirst { it.id == songId }
        if (realIndex == -1) {
            Toast.makeText(this, "Lagu tidak ditemukan", Toast.LENGTH_SHORT).show()
            return
        }
        PlaybackController.playAt(this, realIndex)
        if (openPlayer) {
            startActivity(Intent(this, PlayerActivity::class.java))
        }
    }

    private fun showPlaylists(q: String = "") {
        quickCards.visibility = View.VISIBLE
        val list = MusicRepository.playlists.filter { it.title.contains(q, true) }
        rvMain.layoutManager = LinearLayoutManager(this)
        rvMain.adapter = PlaylistAdapter(list, { _, _ ->
            if (MusicRepository.songs.isEmpty()) {
                Toast.makeText(this, "Belum ada lagu di penyimpanan", Toast.LENGTH_SHORT).show()
                return@PlaylistAdapter
            }
            PlaybackController.playAt(this, 0)
            startActivity(Intent(this, PlayerActivity::class.java))
        }, { anchor, _, item ->
            val pm = PopupMenu(this, anchor)
            pm.menu.add("Putar Sekarang")
            pm.menu.add("Tambah ke Antrean")
            pm.menu.add("Hapus Playlist")
            pm.setOnMenuItemClickListener { m ->
                when (m.title) {
                    "Putar Sekarang" -> {
                        if (MusicRepository.songs.isNotEmpty()) {
                            PlaybackController.playAt(this, 0)
                            startActivity(Intent(this, PlayerActivity::class.java))
                        }
                    }
                    "Tambah ke Antrean" -> Toast.makeText(
                        this,
                        "'${item.title}' ditambahkan ke antrean",
                        Toast.LENGTH_SHORT
                    ).show()
                    "Hapus Playlist" -> {
                        MusicRepository.playlists.remove(item)
                        refreshCurrentTab()
                    }
                }
                true
            }
            pm.show()
        })
    }

    private fun showAlbums(q: String = "") {
        quickCards.visibility = View.GONE
        val list = MusicRepository.albums.filter { it.title.contains(q, true) }
        rvMain.layoutManager = GridLayoutManager(this, 2)
        rvMain.adapter = AlbumGridAdapter(list, { idx, item ->
            if (MusicRepository.songs.isEmpty()) {
                Toast.makeText(this, "Belum ada lagu di penyimpanan", Toast.LENGTH_SHORT).show()
                return@AlbumGridAdapter
            }
            val matchedSong = MusicRepository.songs.firstOrNull {
                it.album.equals(item.title, ignoreCase = true)
            }
            if (matchedSong != null) {
                playSongFromList(matchedSong.id, openPlayer = true)
            } else {
                PlaybackController.playAt(this, idx % MusicRepository.songs.size)
                startActivity(Intent(this, PlayerActivity::class.java))
            }
        }, { anchor, _, _ ->
            val pm = PopupMenu(this, anchor)
            pm.menu.add("Putar Album")
            pm.menu.add("Ganti Tema")
            pm.setOnMenuItemClickListener { m ->
                if (m.title == "Putar Album") startActivity(Intent(this, PlayerActivity::class.java))
                else startActivity(Intent(this, ThemeActivity::class.java))
                true
            }
            pm.show()
        })
    }

    private fun showArtists(q: String = "") {
        quickCards.visibility = View.GONE
        val grouped = MusicRepository.songs
            .groupBy { it.artist }
            .filter { it.key.contains(q, true) }
        val items = grouped.map { PlaylistItem(it.key, "${it.value.size} lagu", R.drawable.bg_album_art_2) }
        val artistKeys = grouped.keys.toList()

        rvMain.layoutManager = LinearLayoutManager(this)
        rvMain.adapter = PlaylistAdapter(items, { idx, _ ->
            val artistName = artistKeys.getOrNull(idx) ?: return@PlaylistAdapter
            val artistSongs = grouped[artistName].orEmpty()
            if (artistSongs.isNotEmpty()) {
                showSongsList(
                    items = artistSongs.map {
                        PlaylistItem(it.title, "${it.artist} • ${it.album}", R.drawable.bg_album_art_2)
                    },
                    backingSongs = artistSongs
                )
            }
        }, { anchor, idx, _ ->
            val artistName = artistKeys.getOrNull(idx) ?: return@PlaylistAdapter
            val artistSongs = grouped[artistName].orEmpty()
            val pm = PopupMenu(this, anchor)
            pm.menu.add("Putar Lagu Artis")
            pm.setOnMenuItemClickListener {
                artistSongs.firstOrNull()?.let { first ->
                    playSongFromList(first.id, openPlayer = true)
                }
                true
            }
            pm.show()
        })
    }

    private fun showBooks(q: String = "") {
        quickCards.visibility = View.GONE
        val longAudio = MusicRepository.songs.filter { it.durationMs >= 10 * 60 * 1000L }
        val items = listOf(
            PlaylistItem(
                "Buku Audio & Podcast",
                "${longAudio.size} audio berdurasi panjang",
                R.drawable.bg_album_art_4
            )
        ).filter { it.title.contains(q, true) }

        rvMain.layoutManager = LinearLayoutManager(this)
        rvMain.adapter = PlaylistAdapter(items, { _, _ ->
            if (longAudio.isNotEmpty()) {
                showSongsList(
                    items = longAudio.map {
                        PlaylistItem(it.title, "${it.artist} • Durasi panjang", R.drawable.bg_album_art_4)
                    },
                    backingSongs = longAudio
                )
            } else {
                Toast.makeText(this, "Belum ada audio berdurasi panjang", Toast.LENGTH_SHORT).show()
            }
        }, { _, _, _ -> })
    }

    private fun showSongs(q: String = "") {
        quickCards.visibility = View.GONE
        val list = MusicRepository.songs.filter {
            it.title.contains(q, true) ||
                it.artist.contains(q, true) ||
                it.album.contains(q, true)
        }
        showSongsList(
            items = list.map {
                PlaylistItem(it.title, "${it.artist} • ${it.album}", R.drawable.bg_album_art_1)
            },
            backingSongs = list
        )
    }

    private fun showSongsList(
        items: List<PlaylistItem>,
        backingSongs: List<com.aminsambung.asic.data.SongItem>
    ) {
        rvMain.layoutManager = LinearLayoutManager(this)
        rvMain.adapter = PlaylistAdapter(items, { idx, _ ->
            val song = backingSongs.getOrNull(idx) ?: return@PlaylistAdapter
            playSongFromList(song.id, openPlayer = true)
        }, { anchor, idx, _ ->
            val song = backingSongs.getOrNull(idx) ?: return@PlaylistAdapter
            val pm = PopupMenu(this, anchor)
            pm.menu.add("Putar Sekarang")
            pm.menu.add("Jadikan Favorit")
            pm.menu.add("Buka Ekualiser")
            pm.menu.add("Lihat Lirik")
            pm.setOnMenuItemClickListener { m ->
                when (m.title) {
                    "Putar Sekarang" -> playSongFromList(song.id, openPlayer = true)
                    "Jadikan Favorit" -> {
                        val fav = MusicRepository.toggleFavorite(song.id)
                        tvFavCount.text = "(${MusicRepository.favorites.size})"
                        Toast.makeText(
                            this,
                            if (fav) "Ditambahkan ke Favorit" else "Dihapus dari Favorit",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    "Buka Ekualiser" -> startActivity(Intent(this, EqualizerActivity::class.java))
                    "Lihat Lirik" -> startActivity(Intent(this, LyricsActivity::class.java))
                }
                true
            }
            pm.show()
        })
    }

    private fun showQueueDialog() {
        if (MusicRepository.songs.isEmpty()) {
            Toast.makeText(this, "Antrean masih kosong", Toast.LENGTH_SHORT).show()
            return
        }
        val titles = MusicRepository.songs
            .mapIndexed { i, s -> "${i + 1}. ${s.title} - ${s.artist}" }
            .toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Antrean Putar (${titles.size})")
            .setItems(titles) { _, which ->
                PlaybackController.playAt(this, which)
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun requestAudioPermission() {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            loadAudioNow()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(perm), REQ_AUDIO_PERMISSION)
        }
    }
}
