package com.example.omi.ui
import android.app.Application
import com.example.omi.domain.CategoryScore
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.omi.domain.SoundTrack
import com.example.omi.domain.VolumeControlViewModel
import com.example.omi.ui.volume.TrackListScreen
import com.example.omi.ui.theme.OMITheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily

import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement


import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import java.io.File


@Composable
fun HomeScreen(
    viewModel: VolumeControlViewModel,
    modifier: Modifier = Modifier
) {
    var isRecording by remember { mutableStateOf(false) }



    //Tian - Used for testing audio playback. Manually laoding tracks to verify real playback
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.loadTracks(
            listOf(
                SoundTrack(id = "1", categoryScore = CategoryScore("Bird", 1.0f), audio = File(context.filesDir, "bird in park sound.wav")),
                SoundTrack(id = "2", categoryScore = CategoryScore("Restaurant", 1.0f), audio = File(context.filesDir, "busy_restaurant_sound.wav")),
                SoundTrack(id = "3", categoryScore = CategoryScore("Spongebob Movie", 1.0f), audio = File(context.filesDir, "spongebob_movie.wav"))
            )
        )
    }

// single audio
//    val context = LocalContext.current
//    LaunchedEffect(Unit) {
//        val testFile = File(context.filesDir, "bird in park sound.wav")
//        viewModel.loadTracks(
//            listOf(SoundTrack(id = "1", categoryScore = CategoryScore("Test Sound", 1.0f), audio = testFile))
//        )
//    }


    // remove once recording/classification/separation is actually wired
    ///spongebob_movie.wav  busy_restaurant_sound.wav



    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF3F8F4))
    ) {

        Text(
            text = "OMI",
            color = Color(0xFF334E7D),
            fontSize = 75.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            fontFamily = FontFamily.Serif,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 40.dp, bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = "Detected sounds",
                tint = Color(0xFF7C8494)
            )

            Text(
                text = "Detected sounds",
                color = Color(0xFF7C8494),
                fontSize = 18.sp
            )
        }

        TrackListScreen(
            viewModel = viewModel
        )

        // temporary test audio player
        Row(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(onClick = { viewModel.play() }) {
                Text("Play")
            }
            Button(onClick = { viewModel.pause() }) {
                Text("Pause")
            }
        }
        // will replace with actual


        Button(
            onClick = { isRecording = !isRecording },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 24.dp)
                .width(220.dp),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRecording)
                    Color(0xFF8A5A5A)
                else
                    Color(0xFF4F659A)
            )
        ) {
            Icon(
                imageVector = if (isRecording)
                    Icons.Default.Stop
                else
                    Icons.Default.Mic,
                contentDescription = null
            )

            Text(
                text = if (isRecording) "Stop Recording" else "Start Recording",
                fontSize = 16.sp,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }


    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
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

    OMITheme {
        HomeScreen(
            viewModel = fakeViewModel
        )
    }
}