package com.aminsambung.asic

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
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

        requestAudioPermission()
        setupTabs()
        setupSearchAndButtons()
        setupMiniPlayer()
        showPlaylists()

        PlaybackController.addListener(stateListener)
        updateMiniPlayer()
    }

    override fun onResume() {
        super.onResume()
        updateMiniPlayer()
        tvFavCount.text = "(${MusicRepository.favorites.size})"
        tvRecentCount.text = "(${MusicRepository.songs.size})"
    }

    override fun onDestroy() {
        PlaybackController.removeListener(stateListener)
        super.onDestroy()
    }

    private fun setupMiniPlayer() {
        findViewById<View>(R.id.miniPlayer).setOnClickListener {
            startActivity(Intent(this, PlayerActivity::class.java))
        }
        miniPlayPause.setOnClickListener { PlaybackController.togglePlayPause(this) }
        findViewById<View>(R.id.miniNext).setOnClickListener { PlaybackController.next(this) }
        findViewById<View>(R.id.miniPrev).setOnClickListener { PlaybackController.prev(this) }
        findViewById<View>(R.id.miniQueueBtn).setOnClickListener { showQueueDialog() }
    }

    private fun updateMiniPlayer() {
        val song = MusicRepository.currentSong()
        miniTitle.text = song.title
        miniArtist.text = song.artist
        miniPlayPause.setImageResource(if (PlaybackController.isPlaying) R.drawable.ic_pause else R.drawable.ic_play)
        tvQueueCount.text = "#${MusicRepository.currentSongIndex + 1}/${MusicRepository.songs.size}"
    }

    private fun setupSearchAndButtons() {
        findViewById<View>(R.id.cardFavorit).setOnClickListener {
            val favSongs = MusicRepository.songs.filter { MusicRepository.favorites.contains(it.id) }
            if (favSongs.isEmpty()) {
                Toast.makeText(this, "Belum ada lagu favorit", Toast.LENGTH_SHORT).show()
            } else {
                showSongsList(favSongs.map { PlaylistItem(it.title, "${it.artist} • Favorit", R.drawable.bg_album_art_1) })
            }
        }
        findViewById<View>(R.id.cardRecent).setOnClickListener {
            currentTab = 0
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
                        MusicRepository.playlists.add(0, PlaylistItem(name, "0 lagu", R.drawable.bg_album_art_3))
                        if (currentTab == 3) showPlaylists()
                        Toast.makeText(this, "Playlist '$name' dibuat", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }
        findViewById<View>(R.id.btnSort).setOnClickListener {
            sortAsc = !sortAsc
            if (sortAsc) MusicRepository.songs.sortBy { it.title.lowercase() }
            else MusicRepository.songs.sortByDescending { it.title.lowercase() }
            Toast.makeText(this, if (sortAsc) "Urutkan: A - Z" else "Urutkan: Z - A", Toast.LENGTH_SHORT).show()
            refreshCurrentTab()
        }
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) { refreshCurrentTab(s?.toString() ?: "") }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupTabs() {
        val tLagu = findViewById<TextView>(R.id.tabLagu)
        val tAlbum = findViewById<TextView>(R.id.tabAlbum)
        val tArtis = findViewById<TextView>(R.id.tabArtis)
        val tPlaylist = findViewById<TextView>(R.id.tabPlaylist)
        val tBuku = findViewById<TextView>(R.id.tabBuku)
        val all = listOf(tLagu, tAlbum, tArtis, tPlaylist, tBuku)

        fun highlight(active: TextView) {
            all.forEach { it.setTextColor(ContextCompat.getColor(this, R.color.text_secondary)) }
            active.setTextColor(ContextCompat.getColor(this, R.color.accent_orange))
        }

        tLagu.setOnClickListener { currentTab = 0; highlight(tLagu); refreshCurrentTab() }
        tAlbum.setOnClickListener { currentTab = 1; highlight(tAlbum); refreshCurrentTab() }
        tArtis.setOnClickListener { currentTab = 2; highlight(tArtis); refreshCurrentTab() }
        tPlaylist.setOnClickListener { currentTab = 3; highlight(tPlaylist); refreshCurrentTab() }
        tBuku.setOnClickListener { currentTab = 4; highlight(tBuku); refreshCurrentTab() }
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

    private fun showPlaylists(q: String = "") {
        quickCards.visibility = View.VISIBLE
        val list = MusicRepository.playlists.filter { it.title.contains(q, true) }
        rvMain.layoutManager = LinearLayoutManager(this)
        rvMain.adapter = PlaylistAdapter(list, { _, _ ->
            PlaybackController.playAt(this, 0)
            startActivity(Intent(this, PlayerActivity::class.java))
        }, { anchor, idx, item ->
            val pm = PopupMenu(this, anchor)
            pm.menu.add("Putar Sekarang")
            pm.menu.add("Tambah ke Antrean")
            pm.menu.add("Hapus Playlist")
            pm.setOnMenuItemClickListener { m ->
                when (m.title) {
                    "Putar Sekarang" -> { PlaybackController.playAt(this, 0); startActivity(Intent(this, PlayerActivity::class.java)) }
                    "Tambah ke Antrean" -> Toast.makeText(this, "'${item.title}' ditambahkan ke antrean", Toast.LENGTH_SHORT).show()
                    "Hapus Playlist" -> { MusicRepository.playlists.remove(item); refreshCurrentTab() }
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
        rvMain.adapter = AlbumGridAdapter(list, { idx, _ ->
            PlaybackController.playAt(this, idx % MusicRepository.songs.size.coerceAtLeast(1))
            startActivity(Intent(this, PlayerActivity::class.java))
        }, { anchor, _, item ->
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
        val grouped = MusicRepository.songs.groupBy { it.artist }.filter { it.key.contains(q, true) }
        val items = grouped.map { PlaylistItem(it.key, "${it.value.size} lagu", R.drawable.bg_album_art_2) }
        showSongsList(items)
    }

    private fun showBooks(q: String = "") {
        quickCards.visibility = View.GONE
        val items = listOf(
            PlaylistItem("Buku Audio & Podcast", "Folder audio berdurasi panjang", R.drawable.bg_album_art_4)
        ).filter { it.title.contains(q, true) }
        showSongsList(items)
    }

    private fun showSongs(q: String = "") {
        quickCards.visibility = View.GONE
        val list = MusicRepository.songs.filter {
            it.title.contains(q, true) || it.artist.contains(q, true)
        }
        showSongsList(list.map {
            PlaylistItem(it.title, "${it.artist} • ${it.album}", R.drawable.bg_album_art_1)
        })
    }

    private fun showSongsList(items: List<PlaylistItem>) {
        rvMain.layoutManager = LinearLayoutManager(this)
        rvMain.adapter = PlaylistAdapter(items, { idx, _ ->
            PlaybackController.playAt(this, idx % MusicRepository.songs.size.coerceAtLeast(1))
            startActivity(Intent(this, PlayerActivity::class.java))
        }, { anchor, idx, item ->
            val pm = PopupMenu(this, anchor)
            pm.menu.add("Putar Sekarang")
            pm.menu.add("Jadikan Favorit")
            pm.menu.add("Buka Ekualiser")
            pm.menu.add("Lihat Lirik")
            pm.setOnMenuItemClickListener { m ->
                val song = MusicRepository.songs.getOrNull(idx)
                when (m.title) {
                    "Putar Sekarang" -> { PlaybackController.playAt(this, idx); startActivity(Intent(this, PlayerActivity::class.java)) }
                    "Jadikan Favorit" -> {
                        if (song != null) {
                            val fav = MusicRepository.toggleFavorite(song.id)
                            tvFavCount.text = "(${MusicRepository.favorites.size})"
                            Toast.makeText(this, if (fav) "Ditambahkan ke Favorit" else "Dihapus dari Favorit", Toast.LENGTH_SHORT).show()
                        }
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
        val titles = MusicRepository.songs.mapIndexed { i, s -> "${i + 1}. ${s.title} - ${s.artist}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Antrean Putar (${titles.size})")
            .setItems(titles) { _, which ->
                PlaybackController.playAt(this, which)
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun requestAudioPermission() {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            MusicRepository.loadDeviceAudio(this)
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(perm), 100)
        }
    }
}
