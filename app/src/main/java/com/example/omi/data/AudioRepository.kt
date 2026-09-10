package com.example.omi.data
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.omi.domain.CategoryScore
import com.example.omi.domain.SoundTrack
import com.example.omi.domain.VolumeControlViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.io.encoding.Base64



class AudioRepository(
    private val socketManager: AudioWebSocketManager
) {
    // Connect to the server (AWS) with socket programming
    fun connectToServer(ipAddress: String) {

        val serverUrl =
            "ws://$ipAddress:8000/audio_transfer"

        //Client connects to server (establish connection_)
        socketManager.connect(serverUrl)
    }

    fun processRecording(
        wavFile: File,
        categories: List<String>
    ) {

        val wavBytes = wavFile.readBytes()

        socketManager.sendAudioForSeparation(
            wavBytes,
            categories
        )
    }

    fun disconnect() {
        socketManager.disconnect()
    }
}

class AudioPipelineFactory(val categoryScores: Map<String, CategoryScore>, val viewModel: VolumeControlViewModel, val context: Context) {
    fun processSeparatedAudio(audioTracks: Map<String, ByteArray>) {
        val soundTracks = mutableListOf<SoundTrack>()
        for (pair in audioTracks){
            val wavFile = File(context.cacheDir, "${pair.key}.wav")
            val writer = FileOutputStream(wavFile)
            writer.write(pair.value)
            writer.close()
            soundTracks.add(SoundTrack(pair.key, categoryScores[pair.key]!!, wavFile))
        }
        CoroutineScope(SupervisorJob()).launch(Dispatchers.Main) {
            viewModel.loadTracks(soundTracks)
        }
    }
}