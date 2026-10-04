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
import java.io.File


import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.platform.LocalContext
import com.example.omi.AudioRecorder
import com.example.omi.data.FileAudioClassifier
import com.example.omi.domain.SpeechSeparator
import com.example.omi.reduceSampleRate
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.example.omi.domain.is_significant
import com.example.omi.domain.is_secondary

import android.util.Log
import com.example.omi.data.AudioPipelineFactory
import com.example.omi.data.AudioWebSocketManager

//interpretation layer import

import com.example.omi.data.InterpretationLayer




@Composable
fun HomeScreen(
    viewModel: VolumeControlViewModel,
    modifier: Modifier = Modifier
) {
    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) } // for the play pause feature
    val coroutineScope = rememberCoroutineScope()
//    Scope was tied to screens lifetime so it kept crashing cause it was taking too long
//    launch a coroutine so it doesn't suspend the ui and let the code run in background

    val context = LocalContext.current
    var audioRecorder by remember { mutableStateOf<AudioRecorder?>(null) }


    // Checks if app has mic permission
    var hasRecordPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    //Builds the permission launcher and sets what happens when it finishes
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasRecordPermission = granted }


    // TEMPORARY Tian - Used for testing audio playback. Manually loading tracks to verify real playback
//    LaunchedEffect(Unit) { loadTestTracks(viewModel, context) }
    // ^TEMPORARY - Delete this line and the private function loadTestTracks once real recording is done
    // Record - yamnet -> Leo's part which then calls viewModel.loadTracks(...) assuming youll make a separate task to combine all this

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
                isPlaying = !isPlaying
            }) {
                Text(if (isPlaying) "Pause" else "Play")
            }
            Button(onClick = {
                viewModel.restart()
                isPlaying = true
            }) {
                Text("Restart")
            }
        }

        //  Record button - starts recording and when finished it runs  yamnet and meaningful categories and reutuns it as a list of SoundTracks
        Button(
            onClick = {
                if (isRecording) {
                    // Stop recording

                    // Actual code uncomment when actual use
                    val outputaudio = audioRecorder!!.stopRecording()

                    // Test code to test yamnet on a wav file
//                 audioRecorder!!.stopRecording()
//                 val outputaudio = getTestAudioFile(context) // TEMPORARY: use test file instead of mic input

                    audioRecorder = null
                    isRecording = false

                    coroutineScope.launch {
                        withContext(Dispatchers.Default) {
                            val reducedFile = File(context.cacheDir, "reduced_file.wav")
                            reduceSampleRate(outputaudio, 2, outputFile = reducedFile)

                    //Yamnet + interpretation layer
                            val classifier = FileAudioClassifier(
                                audioFile = reducedFile,
                                context = context
                            )
                            val yamnetResult = classifier.classify()

                            val sortedCategories = yamnetResult.categories
                                .sortedByDescending { it.score }
                                .take(5)
                            val sortedYamnetResult = yamnetResult.copy(categories = sortedCategories)
                            val interpreter = InterpretationLayer()
                            interpreter.processLabels(sortedYamnetResult)
                            val naturalLabels = interpreter.getNaturalLabel()
                            val categoryScoreList = interpreter.getLabel()






                    // Audio sep
                            val categoryscores = mutableMapOf<String, CategoryScore>()

                            for (category in categoryScoreList) {
                                categoryscores[category.label] = category
                            }

                            val socketManager = AudioWebSocketManager(
                                AudioPipelineFactory(
                                    categoryscores,
                                    viewModel,
                                    context
                                )::processSeparatedAudio,
                                { status -> Unit },
                           )

                            socketManager.connect("ws://32.236.240.82:8765/audio_transfer")

                            socketManager.sendAudioForSeparation(
                                wavBytes = outputaudio.readBytes(),
                                categories = naturalLabels
                            )
                        }
                    }
                } else {
                    if (!hasRecordPermission) {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) //launches permission requester
                    } else {
                        // Start recording
                        val toOutputFile = File(context.cacheDir, "recording.wav")
                        audioRecorder = AudioRecorder(sampleRate = 32000, outputFile = toOutputFile)
                        isRecording = true
                    }
                }
            },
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
        )
        {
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
//private fun loadTestTracks(viewModel: VolumeControlViewModel, context: android.content.Context) {
//    viewModel.loadTracks(
//        listOf(SoundTrack(id = "1", categoryScore = CategoryScore("Bird", 1.0f), audio = File(context.filesDir, "bird_in_park_sound.wav")),
//            SoundTrack(id = "2", categoryScore = CategoryScore("Restaurant", 1.0f), audio = File(context.filesDir, "busy_restaurant_sound.wav")),
//            SoundTrack(id = "3", categoryScore = CategoryScore("Spongebob Movie", 1.0f), audio = File(context.filesDir, "spongebob_movie.wav"))
//        )
//    )
//}

// TEMPORARY - copies a test WAV out of assets so we can test classify with real audio while the
// emulator mic isn't working. Delete this once mic input works or once testing on a real device.
// private fun getTestAudioFile(context: android.content.Context): File {
//     val testFile = File(context.cacheDir, "test_audio.wav")
//     context.assets.open("test_audio.wav").use { input ->
//         testFile.outputStream().use { output -> input.copyTo(output) }
//     }
//     return testFile
// }




// Android Studio preview only of slider ui
/*
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {

    val fakeViewModel = remember {
        VolumeControlViewModel().apply {
            loadTracks(
                listOf(
                    SoundTrack(id = "1", categoryScore  = CategoryScore(label = "Speech", score = 0.87f)),
                    SoundTrack(id = "2", categoryScore = CategoryScore("Dog Barking", score = 0.56f)),
                    SoundTrack(id = "3", categoryScore = CategoryScore("Cat Meowing", score = 0.99f))
                )
            )
        }
    }

    OMITheme {
        HomeScreen(
            viewModel = fakeViewModel
        )
    }
} */