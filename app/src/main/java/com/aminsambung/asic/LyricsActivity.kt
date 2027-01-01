package com.aminsambung.asic

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.aminsambung.asic.data.MusicRepository
import com.aminsambung.asic.service.PlaybackController

class LyricsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lyrics)

        findViewById<ImageView>(R.id.btnBackLyrics).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btnSettingsLyrics).setOnClickListener {
            Toast.makeText(this, "Pengaturan lirik dibuka", Toast.LENGTH_SHORT).show()
        }

        val btnPlay = findViewById<ImageView>(R.id.btnPlayLyrics)
        btnPlay.setImageResource(if (PlaybackController.isPlaying) R.drawable.ic_pause else R.drawable.ic_play)
        btnPlay.setOnClickListener {
            PlaybackController.togglePlayPause(this)
            btnPlay.setImageResource(if (PlaybackController.isPlaying) R.drawable.ic_pause else R.drawable.ic_play)
        }
        findViewById<ImageView>(R.id.btnNextLyrics).setOnClickListener { PlaybackController.next(this) }
        findViewById<ImageView>(R.id.btnPrevLyrics).setOnClickListener { PlaybackController.prev(this) }

        val container = findViewById<LinearLayout>(R.id.lyricsContainer)
        MusicRepository.sampleLyrics.forEachIndexed { idx, line ->
            val active = idx == 5 || idx == 6
            val tv = TextView(this).apply {
                text = line
                gravity = Gravity.CENTER
                textSize = if (active) 20f else 16f
                setTextColor(if (active) Color.WHITE else Color.parseColor("#88FFFFFF"))
                setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
                setPadding(0, 14, 0, 14)
            }
            container.addView(tv)
        }
    }
}
