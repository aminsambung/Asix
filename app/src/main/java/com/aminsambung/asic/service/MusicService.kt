package com.aminsambung.asic.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.aminsambung.asic.PlayerActivity
import com.aminsambung.asic.R
import com.aminsambung.asic.data.MusicRepository
import kotlin.random.Random

object PlaybackController {
    var mediaPlayer: MediaPlayer? = null
    var isPlaying: Boolean = false
    var simulatedPosMs: Long = 0L
    private var listeners = mutableListOf<() -> Unit>()

    fun addListener(l: () -> Unit) { if (!listeners.contains(l)) listeners.add(l) }
    fun removeListener(l: () -> Unit) { listeners.remove(l) }
    fun notifyState() { listeners.forEach { it.invoke() } }

    fun playAt(context: Context, index: Int) {
        if (MusicRepository.songs.isEmpty()) return
        MusicRepository.currentSongIndex = index.coerceIn(0, MusicRepository.songs.lastIndex)
        val song = MusicRepository.currentSong()
        simulatedPosMs = 0L
        try {
            mediaPlayer?.release()
            mediaPlayer = null
            if (song.path.isNotEmpty()) {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(song.path)
                    prepare()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        playbackParams = PlaybackParams().setSpeed(MusicRepository.playbackSpeed)
                    }
                    setOnCompletionListener { onSongFinished(context) }
                    start()
                }
            }
        } catch (_: Exception) { }
        isPlaying = true
        notifyState()
        context.startService(Intent(context, MusicService::class.java))
    }

    fun togglePlayPause(context: Context) {
        if (isPlaying) {
            try { mediaPlayer?.pause() } catch (_: Exception) {}
            isPlaying = false
        } else {
            if (mediaPlayer != null) {
                try { mediaPlayer?.start() } catch (_: Exception) {}
            } else {
                playAt(context, MusicRepository.currentSongIndex)
                return
            }
            isPlaying = true
        }
        notifyState()
    }

    fun next(context: Context) {
        val size = MusicRepository.songs.size
        if (size == 0) return
        val nextIdx = if (MusicRepository.isShuffle && size > 1) {
            Random.nextInt(size)
        } else {
            (MusicRepository.currentSongIndex + 1) % size
        }
        playAt(context, nextIdx)
    }

    fun prev(context: Context) {
        val size = MusicRepository.songs.size
        if (size == 0) return
        val prevIdx = if (MusicRepository.currentSongIndex - 1 < 0) size - 1 else MusicRepository.currentSongIndex - 1
        playAt(context, prevIdx)
    }

    fun seekTo(ms: Int) {
        simulatedPosMs = ms.toLong()
        try { mediaPlayer?.seekTo(ms) } catch (_: Exception) {}
        notifyState()
    }

    fun setSpeed(speed: Float) {
        MusicRepository.playbackSpeed = speed
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mediaPlayer?.playbackParams = PlaybackParams().setSpeed(speed)
            }
        } catch (_: Exception) {}
    }

    fun currentPositionMs(): Long {
        return try {
            mediaPlayer?.currentPosition?.toLong() ?: simulatedPosMs
        } catch (_: Exception) { simulatedPosMs }
    }

    fun durationMs(): Long {
        return try {
            val d = mediaPlayer?.duration?.toLong() ?: 0L
            if (d > 0) d else MusicRepository.currentSong().durationMs
        } catch (_: Exception) { MusicRepository.currentSong().durationMs }
    }

    private fun onSongFinished(context: Context) {
        when (MusicRepository.repeatMode) {
            2 -> playAt(context, MusicRepository.currentSongIndex) // Repeat One
            1 -> next(context) // Repeat All
            else -> {
                if (MusicRepository.currentSongIndex < MusicRepository.songs.lastIndex) next(context)
                else { isPlaying = false; notifyState() }
            }
        }
    }
}

class MusicService : Service() {
    companion object {
        const val CHANNEL_ID = "asic_playback_channel"
        const val NOTIF_ID = 201
    }

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Asic Musik", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val song = MusicRepository.currentSong()
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, PlayerActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_music_note)
            .setContentTitle(song.title)
            .setContentText(song.artist)
            .setContentIntent(pi)
            .setOngoing(PlaybackController.isPlaying)
            .setStyle(androidx.media.app.NotificationCompat.MediaStyle())
            .build()
        startForeground(NOTIF_ID, notif)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
