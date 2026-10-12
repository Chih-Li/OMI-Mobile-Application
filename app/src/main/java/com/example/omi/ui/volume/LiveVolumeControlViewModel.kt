package com.example.omi.ui.volume

import com.example.omi.domain.LiveSoundTrack

class LiveVolumeControlViewModel(val tracks: Array<LiveSoundTrack>) {
    fun setVolume(index: Int, volume: Float) {
        val track = tracks[index]
        track.volume = volume
        track.audioPlayback.setVolume(volume)
    }

    fun toggleMute(index: Int) {
        val track = tracks[index]
        if (track.isMuted) {
            track.isMuted = false
            track.audioPlayback.setVolume(track.volume)
        }
        else {
            track.isMuted = true
            track.audioPlayback.setVolume(0f)
        }
    }
}