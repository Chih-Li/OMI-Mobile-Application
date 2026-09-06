package com.example.omi.domain

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel

class VolumeControlViewModel @JvmOverloads constructor(
// @jvmOverloads needed by viewModels() so it can find a 1-arg constructor via reflection (real playback is the default)
    application: Application,
    private val playback: TrackPlayback = TrackPlaybackController(application)
): AndroidViewModel(application){
    private val _tracks = mutableStateListOf<SoundTrack>()
    val tracks: List<SoundTrack> get() = _tracks

//     Loads tracks from a new recording, replacing old track needs to be called once Leo's side
//     separates the audio and returns a final list of separated/classified tracks for the recording
    fun loadTracks(newTrack: List<SoundTrack>) {
        _tracks.clear()
        _tracks.addAll(newTrack)
        playback.loadTracks(newTrack)
    }

    fun setVolume(trackId: String, newVolume: Float) {
        val index = _tracks.indexOfFirst { it.id == trackId }
        if (index != -1) {
            _tracks[index] = _tracks[index].copy(volume = newVolume)
            playback.updateVolume(trackId, newVolume, _tracks[index].isMuted)
        }
    }

    fun toggleMute(trackId: String) {
        val index = _tracks.indexOfFirst {it.id == trackId}
        if (index != -1) {
            val track = _tracks[index]
            val updated = track.copy(isMuted = !track.isMuted)
            _tracks[index] = updated
            playback.updateVolume(trackId, updated.volume, updated.isMuted)
        }
    }

    // Maybe add a delete function need to add button etc in ui if we go this route
    fun deleteTrack(trackId: String){
        val index = _tracks.indexOfFirst {it.id == trackId}
        if (index != -1) {
            _tracks.removeAt(index)
        }
    }

    fun play() = playback.playAll()
    fun pause() = playback.pauseAll()
    fun restart() = playback.restartAll()

    override fun onCleared() {
        super.onCleared()
        playback.release()
    }

//    fun savePreferences(){} for after MVP write current volume/mute setting to JSON in app storage
//    fun loadPreferences(){} for after MVP write current volume/mute setting to JSON in app storage

}
