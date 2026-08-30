package com.example.omi.domain

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel

class VolumeControlViewModel: ViewModel(){
    private val _tracks = mutableStateListOf<SoundTrack>()
    val tracks: List<SoundTrack> get() = _tracks


//     Loads tracks from a new recording, replacing old track needs to be called once Leo's side
//     separates the audio and returns a final list of separated/classified tracks for the recording
    fun loadTracks(newTrack: List<SoundTrack>) {
        _tracks.clear()
        _tracks.addAll(newTrack)
    }

    fun setVolume(trackId: String, volume: Float) {}

    fun toggleMute(trackId: String) {}

    fun savePreferences(){}

    fun loadPreferences(){}

}
