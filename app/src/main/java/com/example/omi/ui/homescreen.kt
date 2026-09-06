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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import java.io.File


import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import java.io.File

import androidx.compose.ui.platform.LocalContext
import com.example.omi.AudioRecorder
import com.example.omi.data.FileAudioClassifier
import com.example.omi.reduceSampleRate




@Composable
fun HomeScreen(
    viewModel: VolumeControlViewModel,
    modifier: Modifier = Modifier
) {
    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) } // for the play pause feature

    val context = LocalContext.current
    var audioRecorder by remember { mutableStateOf<AudioRecorder?>(null) }

    // TEMPORARY Tian - Used for testing audio playback. Manually loading tracks to verify real playback
    LaunchedEffect(Unit) { loadTestTracks(viewModel, context) }
    // ^TEMPORARY - Delete this line and the private function loadTestTracks once real recording is done
    // Record - yamnet -> Leo's part which then calls viewModel.loadTracks(...) assuming youll make a separate task to combine all this

    // OMI logo and Detected Sounds icon and text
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

        // Audio player controls
        // combined play and pause button into one, and it switches state based on isPlaying
        // added a restart button as play was restarting to start before
        Row(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(onClick = {
                if (isPlaying) {
                    viewModel.pause()
                } else {
                    viewModel.play()
                }
                isPlaying = !isPlaying }) {
                Text(if (isPlaying) "Pause" else "Play")
            }
            Button(onClick = {
                viewModel.restart()
                isPlaying = true
            }) {
                Text("Restart")
            }
        }

    //  Record button
        Button(
            onClick = { if (isRecording){
                // Stop recording
                val outputaudio = audioRecorder!!.stopRecording()

                val reducedFile = File(
                    context.cacheDir,
                    "reduced_file.wav"
                )

                reduceSampleRate(outputaudio, 2, outputFile = reducedFile)

                //Yamnet
                val classifier = FileAudioClassifier(
                    audioFile = reducedFile,
                    context = context
                )
                val result = classifier.classify()

                //

                audioRecorder = null


            }
            else{
                // Start recording
                val toOutputFile = File(context.cacheDir, "recording.wav")
                audioRecorder = AudioRecorder(sampleRate = 32000, outputFile = toOutputFile)

                }


                isRecording = !isRecording },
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
                text = if (isRecording) "Stop monitoring" else "Start monitoring",
                fontSize = 16.sp,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }
    }
}

// TEMPORARY-Delete Mathew recording/classification/separation is actually wired
private fun loadTestTracks(viewModel: VolumeControlViewModel, context: android.content.Context) {
    viewModel.loadTracks(
        listOf(SoundTrack(id = "1", categoryScore = CategoryScore("Bird", 1.0f), audio = File(context.filesDir, "bird in park sound.wav")),
            SoundTrack(id = "2", categoryScore = CategoryScore("Restaurant", 1.0f), audio = File(context.filesDir, "busy_restaurant_sound.wav")),
            SoundTrack(id = "3", categoryScore = CategoryScore("Spongebob Movie", 1.0f), audio = File(context.filesDir, "spongebob_movie.wav"))
        )
    )
}

// Android Studio preview only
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