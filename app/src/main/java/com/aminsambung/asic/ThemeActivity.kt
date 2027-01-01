package com.aminsambung.asic

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aminsambung.asic.data.MusicRepository
import com.aminsambung.asic.ui.ThemeAdapter

class ThemeActivity : AppCompatActivity() {
    private var pendingRes = MusicRepository.selectedThemeRes

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_theme)

        val preview = findViewById<View>(R.id.themePreviewCard)
        findViewById<ImageView>(R.id.btnBackTheme).setOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rvThemes)
        rv.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rv.adapter = ThemeAdapter(MusicRepository.themes) { opt ->
            pendingRes = opt.bgRes
            preview.setBackgroundResource(opt.bgRes)
        }

        findViewById<Button>(R.id.btnApplyTheme).setOnClickListener {
            MusicRepository.selectedThemeRes = pendingRes
            Toast.makeText(this, "Tema diterapkan!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
