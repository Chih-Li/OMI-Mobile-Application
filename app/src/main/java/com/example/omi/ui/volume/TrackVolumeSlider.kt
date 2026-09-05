package com.example.omi.ui.volume

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.omi.domain.SoundTrack
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color

@Composable // Volume slider ui with Volume Slider, label, confidence score, volume and mute button
fun TrackVolumeSlider(
    track: SoundTrack,
    onVolumeChange: (Float) -> Unit,
    onMuteToggle: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (track.isMuted) Color(0xFFD9A3A3) // dull red
            else MaterialTheme.colorScheme.surfaceVariant)
        )
    {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "${track.categoryScore.label} (${(track.categoryScore.score * 100).toInt()}% Confidence)")
                Text(text = if (track.isMuted) "Muted" else "Volume: ${(track.volume * 100).toInt()}%")
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                Slider(value = track.volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f))
                IconButton(onClick = onMuteToggle) {
                    Icon(imageVector = if (track.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (track.isMuted) "Unmute ${track.categoryScore.label} " else "Mute ${track.categoryScore.label}")
                }
            }
        }
    }
}
