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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.omi.domain.LiveSoundTrack

@Composable // Live volume slider ui with volume Slider, label, volume and mute button
fun LiveTrackVolumeSlider(
    track: LiveSoundTrack,
    onVolumeChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit, //for when user lets go. used by userPreference
    onMuteToggle: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (track.isMuted) Color(0xFFD9A3A3) // dull red
            else MaterialTheme.colorScheme.surfaceVariant)
    )
    {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {

                Text(
                    text = track.label,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (track.isMuted) "Muted" else "Volume: ${(track.volume * 100).toInt()}%",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                Slider(value = track.volume,
                    onValueChange = onVolumeChange,
                    onValueChangeFinished = onValueChangeFinished, // added so preference gets saved on user let go
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f))
                IconButton(onClick = onMuteToggle) {
                    Icon(imageVector = if (track.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (track.isMuted) "Unmute ${track.label} " else "Mute ${track.label}")
                }
            }
        }
    }
}
