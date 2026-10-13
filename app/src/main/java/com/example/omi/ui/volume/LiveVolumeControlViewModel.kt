package com.example.omi.ui.volume

import androidx.compose.runtime.mutableStateListOf
import com.example.omi.domain.LiveSoundTrack

class LiveVolumeControlViewModel(initialTracks: Array<LiveSoundTrack>) {
    val tracks = mutableStateListOf(*initialTracks)
    fun setVolume(index: Int, volume: Float) {
        val track = tracks[index]
        tracks[index] = track.copy(volume=volume)
        if (!track.isMuted)
            track.audioPlayback.setVolume(volume)
    }

    fun toggleMute(index: Int) {
        val track = tracks[index]
        val updated = track.copy(isMuted=!track.isMuted)
        tracks[index] = updated
        track.audioPlayback.setVolume(if (updated.isMuted) 0f else updated.volume)
    }
}