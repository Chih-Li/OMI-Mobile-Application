package com.example.omi.ui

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
//import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.omi.domain.VolumeControlViewModel
import com.example.omi.ui.volume.TrackListScreen
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily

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
import com.example.omi.reduceSampleRate
import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

import android.util.Log
import com.example.omi.data.AudioPipelineFactory
import com.example.omi.data.AudioWebSocketManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.example.omi.domain.AppMode
import androidx.compose.foundation.layout.Box
import com.example.omi.data.UserPreferenceRepository

//interpretation layer import

import com.example.omi.data.InterpretationLayer


import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
//import androidx.compose.ui.Alignment
import com.example.omi.LiveAudioPlayer
import com.example.omi.LiveAudioRecorder
import com.example.omi.domain.DeepFilterNetLiveSeparator
import com.example.omi.domain.LiveSoundTrack
import com.example.omi.ui.volume.LiveTrackListScreen
import com.example.omi.ui.volume.LiveVolumeControlViewModel
import kotlin.concurrent.thread

const val LIVE_SAMPLE_RATE = 16000

@Composable
fun HomeScreen(
    viewModel: VolumeControlViewModel,
    modifier: Modifier = Modifier
) {
    Log.i(null, "Running")
    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) } // Play/Pause feature
    val coroutineScope = rememberCoroutineScope()
//    Scope was tied to screens lifetime so it kept crashing cause it was taking too long
//    launch a coroutine so it doesn't suspend the ui and let the code run in background

    val context = LocalContext.current
    var audioRecorder by remember { mutableStateOf<AudioRecorder?>(null) }
    var liveAudioProcessing by remember { mutableStateOf<Thread?>(null) }

    var isLiveRunning by remember { mutableStateOf(false) }
    var showSwitchWarning by remember { mutableStateOf(false) } // shows the "stop first" warning when trying to switch mid-record/live monitoring

    val repository = remember {
        UserPreferenceRepository(context)
    }

    val savedPreferences = remember { repository.getAllPreferences() }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF3F8F4))
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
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

            // Mode switch - Recorded / Live. Not allowed while recording or live is running
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (option in AppMode.entries) { // loop makes one button per mode
                    val selected = viewModel.mode == option
                    Button(
                        onClick = {
                            if (!selected) {
                                if (isRecording || isLiveRunning) {
                                    showSwitchWarning = true
                                } else {
                                    viewModel.setMode(option)
                                    isPlaying =
                                        false // playback was paused, so the button should say Play
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) Color(0xFF4F659A) else Color(0xFFD5DBE6),
                            contentColor = if (selected) Color.White else Color(0xFF334E7D)
                        )
                    ) {
                        Text(if (option == AppMode.RECORDED) "Record Mode" else "Live Mode")
                    }
                }
            }

            // Warning if they try to switch while record/live is running
            if (showSwitchWarning) {
                AlertDialog(
                    onDismissRequest = { showSwitchWarning = false },
                    title = { Text("Can't switch modes yet") },
                    text = {
                        Text(
                            if (isRecording) "Stop recording before switching to Live Mode."
                            else "Stop monitoring before switching to Record Mode."
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showSwitchWarning = false }) { Text("OK") }
                    }
                )
            }

            if (viewModel.mode == AppMode.RECORDED) {
                TrackListScreen(
                    viewModel = viewModel
                )

                // Audio player controls - Play/Pause, Restart
                // Play/Pause switches state based on isPlaying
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

                // Record button - records, runs YAMNet, then sends audio + top labels to the server for separation
                // Separated tracks are loaded later by AudioPipelineFactory when the server responds
                Button(
                    onClick = {
                        if (isRecording) {
                            // Stop recording
                            val outputaudio = audioRecorder!!.stopRecording()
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
                                    val sortedYamnetResult =
                                        yamnetResult.copy(categories = sortedCategories)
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

                                    socketManager.connect("ws://3.107.23.6:8765/audio_transfer")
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
                                audioRecorder =
                                    AudioRecorder(sampleRate = 32000, outputFile = toOutputFile)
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
            } else {
                // LIVE MODE
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    if (!isGranted) {
                        android.widget.Toast.makeText(context, "Microphone permission is required for live monitoring", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }

                val liveControlViewModel = remember {
                    LiveVolumeControlViewModel(
                        arrayOf(
                            LiveSoundTrack(
                                "Speech",
                                LiveAudioPlayer(LIVE_SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT),
                            ),
                            LiveSoundTrack(
                                "Background",
                                LiveAudioPlayer(LIVE_SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT),
                            ),
                        )
                    )
                }

                val speechPlayback = liveControlViewModel.tracks[0].audioPlayback
                val backgroundPlayback = liveControlViewModel.tracks[1].audioPlayback

                LiveTrackListScreen(liveControlViewModel)

                Button(
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            return@Button
                        }

                        isLiveRunning = !isLiveRunning
                        if (!isLiveRunning) {
                            liveAudioProcessing?.interrupt()
                        } else {
                            liveAudioProcessing = thread {
                                var audioRecorder: LiveAudioRecorder? = null
                                var audioSeparator: DeepFilterNetLiveSeparator? = null
                                try {
                                    audioRecorder = LiveAudioRecorder(LIVE_SAMPLE_RATE, 10)
                                    audioSeparator = DeepFilterNetLiveSeparator(context, sampleRate = LIVE_SAMPLE_RATE)
                                    audioSeparator.initialise()
                                    speechPlayback.play()
                                    backgroundPlayback.play()

                                    val directInputBuffer = java.nio.ByteBuffer.allocateDirect(320).order(java.nio.ByteOrder.LITTLE_ENDIAN)

                                    kotlinx.coroutines.runBlocking {
                                        while (!Thread.currentThread().isInterrupted) {
                                            val chunk = audioRecorder.getChunk()
                                            Log.i(null, "Is zero: ${chunk.all {it == 0.toByte()} }")
                                            if (chunk.isNotEmpty()) {
                                                directInputBuffer.clear()
                                                directInputBuffer.put(chunk)
                                                directInputBuffer.flip()

                                                audioSeparator.processFrame(directInputBuffer)

                                                val speechBuffer = audioSeparator.speechPcmBuffer!!
                                                val backgroundBuffer = audioSeparator.backgroundPcmBuffer!!

                                                if (speechBuffer.remaining() > 0 && backgroundBuffer.remaining() > 0) {
                                                    val speechBytes = ByteArray(speechBuffer.remaining())
                                                    speechBuffer.duplicate().get(speechBytes)
                                                    speechPlayback.writeChunk(speechBytes)

                                                    Log.i(null, "Speech is zero: ${speechBytes.all {it == 0.toByte()} }")

                                                    val backgroundBytes = ByteArray(backgroundBuffer.remaining())
                                                    backgroundBuffer.duplicate().get(backgroundBytes)
                                                    backgroundPlayback.writeChunk(backgroundBytes)

                                                    Log.i(null, "Background is zero: ${backgroundBytes.all {it == 0.toByte()} }")
                                                }
                                            }
                                        }
                                    }
                                } catch (e: InterruptedException) {
                                    Log.d("LiveMonitoring", "Live audio processing interrupted")
                                } catch (e: Throwable) {
                                    Log.e("LiveMonitoring", "Fatal error during live monitoring", e)
                                } finally {
                                    try {
                                        audioRecorder?.stopRecording()
                                    } catch (e: Throwable) {
                                        Log.e("LiveMonitoring", "Error stopping audio recorder", e)
                                    }
                                    try {
                                        speechPlayback.stop()
                                        backgroundPlayback.stop()
                                    } catch (e: Throwable) {
                                        Log.e("LiveMonitoring", "Error releasing audio playback", e)
                                    }
                                    try {
                                        audioSeparator?.close()
                                    } catch (e: Throwable) {
                                        Log.e("LiveMonitoring", "Error closing audio separator", e)
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 24.dp)
                        .width(220.dp),
                    shape = RoundedCornerShape(30.dp)
                ) {
                    Text(
                        if (isLiveRunning) "Stop Monitoring" else "Start Monitoring",
                        fontSize = 16.sp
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
        Button(
            onClick = { viewModel.setUsePreferences(!viewModel.usePreferences) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            colors = ButtonDefaults.buttonColors(
                // Changes colour based on if user preference is on or off
                containerColor = if (viewModel.usePreferences) Color(0xFF4F659A) else Color(
                    0xFFD5DBE6
                ),
                contentColor = if (viewModel.usePreferences) Color.White else Color(0xFF334E7D)
            )
        ) {
            Text(if (viewModel.usePreferences) "Preferences ON" else "Preferences OFF")
        }
    }

    var showCard by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {

        Button(onClick = {showCard = !showCard}, modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 120.dp,
            end = 16.dp))
        {
            Text(if (showCard) "Hide Preferences"
            else "Show Preferences")
        }

        if (showCard) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 6.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Saved Preferences",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )

                    savedPreferences.forEach { preference ->

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Text(
                            text = preference.label,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = "Volume: ${(preference.volume * 100).toInt()}%"
                        )
                    }

                }
            }
        }
    }
}