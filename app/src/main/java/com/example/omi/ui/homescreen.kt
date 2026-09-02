package com.example.omi.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background

@Composable
fun SoundVolumeControl(
    soundName: String,
    volume: Float,
    onVolumeChange: (Float) -> Unit
) {
    Text(
        text = "$soundName: ${(volume * 100).toInt()}%"
    )

    Slider(
        value = volume,
        onValueChange = onVolumeChange,
        valueRange = 0f..1f
    )
}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    var isRecording by remember { mutableStateOf(false) }
    var mute by remember {mutableStateOf(false)}

    val sounds = listOf(
        "Traffic",
        "Speech",
        "Music",
        "Animals"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF3F8F4))) {

        Text(
            text = "OMI",
            color = Color(0xFF475569),
            fontSize = 50.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 50.dp)
                .fillMaxWidth()
        )
        val soundVolumes = remember {
            mutableStateMapOf<String, Float>().apply {
                sounds.forEach { sound ->
                    this[sound] = 0.5f
                }
            }
        }

        sounds.forEach { sound ->
            SoundVolumeControl(
                soundName = sound,
                volume = if (mute) 0f else soundVolumes[sound] ?: 0.5f,
                onVolumeChange = { newVolume ->
                    if (!mute) {
                        soundVolumes[sound] = newVolume
                    }
                }
            )
        }

        Button(
            onClick = { isRecording = !isRecording },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 30.dp)
        ) {
            Text(
                text = if (isRecording) "Stop Recording" else "Start Recording",
                modifier = Modifier.padding(top = 30.dp, bottom = 30.dp)
            )
        }
        Button(
            onClick = {mute = !mute},
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        {
            Text(text = if (mute) "Unmute" else "Mute")
        }
}
}