package com.example.omi.domain

import android.content.Context
import com.example.omi.audioPlayer

class TrackPlaybackController(private val context: Context) : TrackPlayback {
    private val players = mutableMapOf<String, androidx.media3.exoplayer.ExoPlayer>()

    override fun loadTracks(tracks: List<SoundTrack>) {
        release() // clear out any players from a previous recording first
        for (track in tracks) {
            val player = audioPlayer(track.audio, context)
            player.volume = if (track.isMuted) 0f else track.volume.coerceIn(0f, 1f)
            players[track.id] = player
        }
    }

    override fun updateVolume(trackId: String, volume: Float, isMuted: Boolean) {
        players[trackId]?.volume = if (isMuted) 0f else volume.coerceIn(0f, 1f)
    }

    //removed the it.seekto(0) so its purely just play button
    override fun playAll() {
        players.values.forEach {
            it.play()
        }
    }

    //Added as playAll restarted so add a specific restart button
    override fun restartAll() {
        players.values.forEach {
            it.seekTo(0)
            it.play()
        }
    }

    override fun pauseAll() {
        players.values.forEach { it.pause() }
    }

    override fun release() {
        players.values.forEach { it.release() }
        players.clear()
    }
}