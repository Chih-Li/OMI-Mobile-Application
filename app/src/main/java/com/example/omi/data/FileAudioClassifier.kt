package com.example.omi.data

import android.content.Context
import com.example.omi.domain.AudioClassifierProvider
import com.example.omi.domain.AudioClassificationResult
import com.example.omi.domain.CategoryScore
import org.tensorflow.lite.task.audio.classifier.AudioClassifier as TFLiteAudioClassifier
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class FileAudioClassifier(
    private val audioFile: File,
    private val context: Context
) : AudioClassifierProvider {

    override fun classify(): AudioClassificationResult {
        val rawResult = processFileWithYamnet(audioFile)
        return rawResult.sorted()
    }

    private fun processFileWithYamnet(file: File): AudioClassificationResult {
        // Initialising the classifier
        val classifier = TFLiteAudioClassifier.createFromFile(context, "yamnet.tflite")

        // Create audio buffer that matches YAMNet's expected format (16kHz PCM)
        val tensorAudio = classifier.createInputTensorAudio()

        // Load audio file into short array
        val pcmData: ShortArray = readWavFileToShortArray(file)
        tensorAudio.load(pcmData)

        // Running inference
        val outputList = classifier.classify(tensorAudio)

        // Extract category scores from all classified audio frames
        val categoryScores = outputList.flatMap { classificationResult ->
            classificationResult.categories.map { category ->
                CategoryScore(
                    label = category.label,   // Label string (e.g., "Speech", "Dog Bark")
                    score = category.score    // Confidence score float (0.0 to 1.0)
                )
            }
        }

        // Return the constructed AudioClassificationResult instance
        return AudioClassificationResult(
            categories = categoryScores,
            durationMs = file.length() / 32 // Approximate duration for 16kHz 16-bit PCM Mono
        )
    }

    fun readWavFileToShortArray(file: File): ShortArray {
        val bytes = file.readBytes()
        // Skip 44-byte standard WAV header to reach raw PCM data
        val headerSize = 44
        if (bytes.size <= headerSize) return ShortArray(0)

        val pcmBytes = bytes.copyOfRange(headerSize, bytes.size)
        val shorts = ShortArray(pcmBytes.size / 2)

        ByteBuffer.wrap(pcmBytes)
            .order(ByteOrder.LITTLE_ENDIAN)
            .asShortBuffer()
            .get(shorts)

        return shorts
    }
}
