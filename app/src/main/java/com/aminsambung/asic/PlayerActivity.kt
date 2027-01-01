package com.aminsambung.asic

import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.aminsambung.asic.data.MusicRepository
import com.aminsambung.asic.service.PlaybackController

class PlayerActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var tvArtist: TextView
    private lateinit var tvCurrent: TextView
    private lateinit var tvTotal: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var btnPlayPause: ImageView
    private lateinit var btnShuffle: ImageView
    private lateinit var btnRepeat: ImageView
    private lateinit var btnFav: ImageView

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            val dur = PlaybackController.durationMs().coerceAtLeast(1)
            val pos = PlaybackController.currentPositionMs().coerceIn(0, dur)
            tvCurrent.text = MusicRepository.formatTime(pos)
            tvTotal.text = MusicRepository.formatTime(dur)
            seekBar.max = dur.toInt()
            seekBar.progress = pos.toInt()
            if (PlaybackController.isPlaying && PlaybackController.mediaPlayer == null) {
                PlaybackController.simulatedPosMs = (pos + 1000).coerceAtMost(dur)
            }
            handler.postDelayed(this, 1000)
        }
    }

    private val stateListener: () -> Unit = { bindSong() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        tvTitle = findViewById(R.id.tvTitle)
        tvArtist = findViewById(R.id.tvArtist)
        tvCurrent = findViewById(R.id.tvCurrentTime)
        tvTotal = findViewById(R.id.tvTotalTime)
        seekBar = findViewById(R.id.seekBar)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        btnShuffle = findViewById(R.id.btnShuffle)
        btnRepeat = findViewById(R.id.btnRepeat)
        btnFav = findViewById(R.id.btnFav)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tabPlaying).setOnClickListener { showQueueDialog() }
        findViewById<TextView>(R.id.tabLyrics).setOnClickListener { startActivity(Intent(this, LyricsActivity::class.java)) }

        findViewById<ImageView>(R.id.btnMorePlayer).setOnClickListener { v ->
            val pm = PopupMenu(this, v)
            pm.menu.add("Ganti Kertas Dinding / Tema")
            pm.menu.add("Ekualiser")
            pm.menu.add("Lihat Lirik")
            pm.menu.add("Info Lagu")
            pm.setOnMenuItemClickListener { m ->
                when (m.title) {
                    "Ganti Kertas Dinding / Tema" -> startActivity(Intent(this, ThemeActivity::class.java))
                    "Ekualiser" -> startActivity(Intent(this, EqualizerActivity::class.java))
                    "Lihat Lirik" -> startActivity(Intent(this, LyricsActivity::class.java))
                    "Info Lagu" -> {
                        val s = MusicRepository.currentSong()
                        AlertDialog.Builder(this)
                            .setTitle("Info Lagu")
                            .setMessage("Judul: ${s.title}\nArtis: ${s.artist}\nAlbum: ${s.album}\nDurasi: ${MusicRepository.formatTime(s.durationMs)}")
                            .setPositiveButton("OK", null).show()
                    }
                }
                true
            }
            pm.show()
        }

        // Pill toolbar actions
        findViewById<ImageView>(R.id.btnSpeed).setOnClickListener {
            val speeds = arrayOf("0.75x", "1.0x", "1.25x", "1.5x", "2.0x")
            val vals = floatArrayOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
            AlertDialog.Builder(this).setTitle("Kecepatan Putar").setItems(speeds) { _, w ->
                PlaybackController.setSpeed(vals[w])
                Toast.makeText(this, "Kecepatan: ${speeds[w]}", Toast.LENGTH_SHORT).show()
            }.show()
        }
        findViewById<ImageView>(R.id.btnEq).setOnClickListener { startActivity(Intent(this, EqualizerActivity::class.java)) }
        btnFav.setOnClickListener {
            val added = MusicRepository.toggleFavorite(MusicRepository.currentSong().id)
            btnFav.setImageResource(if (added) R.drawable.ic_heart_filled else R.drawable.ic_heart)
            Toast.makeText(this, if (added) "Ditambahkan ke Favorit" else "Dihapus dari Favorit", Toast.LENGTH_SHORT).show()
        }
        findViewById<ImageView>(R.id.btnAddQueue).setOnClickListener { showQueueDialog() }
        findViewById<ImageView>(R.id.btnTimer).setOnClickListener {
            val opts = arrayOf("Mati", "15 menit", "30 menit", "60 menit")
            AlertDialog.Builder(this).setTitle("Sleep Timer").setItems(opts) { _, w ->
                Toast.makeText(this, "Sleep timer: ${opts[w]}", Toast.LENGTH_SHORT).show()
            }.show()
        }
        findViewById<ImageView>(R.id.btnVol).setOnClickListener {
            val am = getSystemService(AUDIO_SERVICE) as AudioManager
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
        }

        // Playback controls
        btnShuffle.setOnClickListener {
            MusicRepository.isShuffle = !MusicRepository.isShuffle
            updateModeIcons()
            Toast.makeText(this, if (MusicRepository.isShuffle) "Acak: ON" else "Acak: OFF", Toast.LENGTH_SHORT).show()
        }
        btnRepeat.setOnClickListener {
            MusicRepository.repeatMode = (MusicRepository.repeatMode + 1) % 3
            updateModeIcons()
            val label = when (MusicRepository.repeatMode) { 1 -> "Ulangi Semua"; 2 -> "Ulangi Satu"; else -> "Ulangi: OFF" }
            Toast.makeText(this, label, Toast.LENGTH_SHORT).show()
        }
        btnPlayPause.setOnClickListener { PlaybackController.togglePlayPause(this) }
        findViewById<ImageView>(R.id.btnNext).setOnClickListener { PlaybackController.next(this) }
        findViewById<ImageView>(R.id.btnPrev).setOnClickListener { PlaybackController.prev(this) }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                if (fromUser) tvCurrent.text = MusicRepository.formatTime(p.toLong())
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {
                s?.let { PlaybackController.seekTo(it.progress) }
            }
        })

        PlaybackController.addListener(stateListener)
        bindSong()
        updateModeIcons()
    }

    private fun bindSong() {
        val song = MusicRepository.currentSong()
        tvTitle.text = song.title
        tvArtist.text = song.artist
        btnPlayPause.setImageResource(if (PlaybackController.isPlaying) R.drawable.ic_pause else R.drawable.ic_play)
        val isFav = MusicRepository.favorites.contains(song.id)
        btnFav.setImageResource(if (isFav) R.drawable.ic_heart_filled else R.drawable.ic_heart)
    }

    private fun updateModeIcons() {
        val orange = ContextCompat.getColor(this, R.color.accent_orange)
        val white = ContextCompat.getColor(this, R.color.text_primary)
        btnShuffle.setColorFilter(if (MusicRepository.isShuffle) orange else white)
        btnRepeat.setColorFilter(if (MusicRepository.repeatMode > 0) orange else white)
    }

    private fun showQueueDialog() {
        val titles = MusicRepository.songs.mapIndexed { i, s -> "${i + 1}. ${s.title}" }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Antrean").setItems(titles) { _, w -> PlaybackController.playAt(this, w) }.show()
    }

    override fun onResume() {
        super.onResume()
        findViewById<LinearLayout>(R.id.playerRoot).setBackgroundResource(MusicRepository.selectedThemeRes)
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    override fun onDestroy() {
        PlaybackController.removeListener(stateListener)
        super.onDestroy()
    }
}
