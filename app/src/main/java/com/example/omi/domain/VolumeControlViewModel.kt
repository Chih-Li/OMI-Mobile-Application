package com.example.omi.domain

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import com.example.omi.data.UserPreferenceRepository
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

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
        val adjusted = newTrack.map{applyPreference((it))}
        //returns a list of adjusted tracks. returns default if none found

        _tracks.clear()
        _tracks.addAll(adjusted)
        playback.loadTracks(adjusted)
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
            saveTrackPreference(trackId)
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
    private val preferenceRepository = UserPreferenceRepository(application)
    private val _usePreferences = mutableStateOf(preferenceRepository.usePreferences)
    val usePreferences: Boolean get() = _usePreferences.value // UI reads this and redraws when it changes

    fun setUsePreferences(enabled: Boolean){ //use user preference button call this. Either true/false
        _usePreferences.value = enabled
        preferenceRepository.setUsePreferences(enabled)
    }

    private fun applyPreference(track: SoundTrack): SoundTrack {
        if(!usePreferences) return track //default behaviour
        val pref = preferenceRepository.getPreference(track.categoryScore.label)?: return track
        return track.copy(volume = pref.volume, isMuted = pref.isMuted)
    }

    // Saves this track's current volume/mute. Only saves if the toggle is on. Called when slider is released or mute is tapped
    fun saveTrackPreference(trackId: String) {
        if (!usePreferences) return
        val track = _tracks.firstOrNull() { it.id == trackId}?: return
        preferenceRepository.savePreference(track.categoryScore.label, track.volume, track.isMuted)
    }
}
