package com.example.omi.ui.volume

import android.app.Application
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.example.omi.domain.CategoryScore
import com.example.omi.domain.SoundTrack
import com.example.omi.domain.VolumeControlViewModel
import com.example.omi.ui.theme.OMITheme
import java.io.File


@Composable
fun TrackListScreen (viewModel: VolumeControlViewModel) {
    LazyColumn{
        items(viewModel.tracks) {
            track -> TrackVolumeSlider(track = track,
                                    onVolumeChange = {newVolume -> viewModel.setVolume(track.id, newVolume)},
                                    onValueChangeFinished = {viewModel.saveTrackPreference(track.id)},
                                    onMuteToggle = {viewModel.toggleMute(track.id)}
            )
        }
    }
}


//test
// TODO: maybe have a small tick where orginal 1.0 volumeis on the slider so users know

@Preview(showBackground = true)
@Composable
fun TrackListScreenPreview() {
    val context = LocalContext.current
    val fakeViewModel = remember {
        VolumeControlViewModel(context.applicationContext as Application).apply {
            loadTracks(
                listOf(
                    SoundTrack(id = "1", categoryScore = CategoryScore("Speech", 0.87f), audio = File("fake/speech.wav")),
                    SoundTrack(id = "2", categoryScore = CategoryScore("Dog Barking", 0.56f), audio = File("fake/dog.wav")),
                    SoundTrack(id = "3", categoryScore = CategoryScore("Cat Meowing", 0.99f), audio = File("fake/cat.wav")),
                )
            )
        }
    }
    OMITheme{TrackListScreen(viewModel = fakeViewModel)}
}

