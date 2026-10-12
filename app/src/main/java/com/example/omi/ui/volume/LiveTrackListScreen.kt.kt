package com.example.omi.ui.volume

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable

@Composable
fun LiveTrackListScreen (viewModel: LiveVolumeControlViewModel) {
    LazyColumn{
        items(viewModel.tracks.mapIndexed { index, track -> index to track }) {
                (index, track) -> LiveTrackVolumeSlider(track = track,
            onVolumeChange = {newVolume -> viewModel.setVolume(index, newVolume)},
//            onValueChangeFinished = {viewModel.saveTrackPreference(track.id)},
            onValueChangeFinished = { Unit },
            onMuteToggle = {viewModel.toggleMute(index)}
        )
        }
    }
}