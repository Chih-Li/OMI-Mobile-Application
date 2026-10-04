package com.example.omi.domain

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import com.example.omi.data.UserPreferenceRepository
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// test cases needed two parameters while app only needs one. JVMoverloads allows for 1 or 2 parameters
class VolumeControlViewModel @JvmOverloads constructor(
    application: Application,
    private val playback: TrackPlayback = TrackPlaybackController(application)
): AndroidViewModel(application){
    private val _tracks = mutableStateListOf<SoundTrack>()
    val tracks: List<SoundTrack> get() = _tracks

    //Load tracks once separated and classified into separate tracks to be displayed
    // Adjusted is for User preference checks if its on or off and auto applies
    fun loadTracks(newTrack: List<SoundTrack>) {
        val adjusted = newTrack.map{applyPreference((it))}
        //returns list of adjusted tracks. returns default if none found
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

    // Maybe add a delete function need to add button etc in ui if we go this route. only for record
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

    private val _mode = mutableStateOf(AppMode.RECORDED)
    val mode: AppMode get() = _mode.value // UI reads this to decide which controls to show

    // Switches between recorded and live. Pauses recorded playback so it doesn't keep playing on the live screen
    // The UI checks first that nothing is recording / running live before calling this
    fun setMode(newMode: AppMode) {
        if (newMode == _mode.value) return
        playback.pauseAll() // pauses play black so it's not running when switching modes
        _mode.value = newMode
    }

    // Applies user preference onto tracks only if it is on. Returns default otherwise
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
