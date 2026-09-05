package com.example.omi.domain

interface TrackPlayback {
    fun loadTracks(tracks: List<SoundTrack>)
    fun updateVolume(trackId: String, volume: Float, isMuted: Boolean)
    fun playAll()
    fun restartAll()
    fun pauseAll()
    fun release()
}

//  added so that we can still test volume control model as exoplayer needs android file setup
//  so using interface means it is not always building a real exoplayer
