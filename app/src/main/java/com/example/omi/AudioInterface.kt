package com.example.omi

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread

private const val WAV_HEADER_LENGTH = 44
private const val WAV_AUDIO_ENCODING_BYTE_POSITION = 16
private const val WAV_SAMPLE_RATE_BYTE_POSITION = 24

// Construct to start recording. Provide sample rate and output file to store recorded audio.
// Once you stop recording the file will store the recorded audio in WAV format.
class AudioRecorder(val sampleRate: Int, val outputFile: File) {
    val channelConfig = AudioFormat.CHANNEL_IN_MONO
    val audioEncoding = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        channelConfig,
        audioEncoding
    )

    @SuppressLint("MissingPermission")
    private val audioRecord = AudioRecord(
        MediaRecorder.AudioSource.MIC,
        sampleRate,
        channelConfig,
        audioEncoding,
        bufferSize,
    )
    private val audioReader: Thread

    init {
        audioRecord.startRecording()
        audioReader = thread(priority = Process.THREAD_PRIORITY_AUDIO) {
            val data = ByteArray(bufferSize)
            val outputStream = FileOutputStream(outputFile)
            outputStream.write(ByteArray(WAV_HEADER_LENGTH))

            while (!Thread.currentThread().isInterrupted) {
                val dataSize = audioRecord.read(data, 0, bufferSize)
                outputStream.write(data, 0, dataSize)
            }
            outputStream.close()
            writeWavHeader(outputFile, sampleRate, audioEncoding)
        }
    }

    // Call to stop recording. Returns the output file which holds the audio.
    // This file is the same as the one passed to the constructor and is also accessible via .outputFile
    fun stopRecording(): File {
        audioReader.interrupt()
        audioReader.join()
        audioRecord.release()
        return outputFile
    }
}

// Returns an ExoPlayer instance which will play the sound in the audio file
fun audioPlayer(wavFile: File, context: Context): ExoPlayer {
    val exoPlayer = ExoPlayer.Builder(context).build()
    val uri = wavFile.toUri()
    val mediaItem = MediaItem.fromUri(uri)
    exoPlayer.setMediaItem(mediaItem)
    exoPlayer.prepare()
    return exoPlayer
}

// Resamples to reduce sample rate by factor. For example
// original sample rate: 32000, factor: 2, new sample rate: 32000/2 = 16000.
// If outputFile is null then stores resampled data in wavFile.
fun reduceSampleRate(wavFile: File, factor: Int, outputFile: File? = null) {
    val out = outputFile?:wavFile
    val inputAccessor = RandomAccessFile(wavFile, "r")
    inputAccessor.seek(WAV_AUDIO_ENCODING_BYTE_POSITION.toLong())
    val audioEncoding = inputAccessor.readInt() / 8
    inputAccessor.seek(WAV_SAMPLE_RATE_BYTE_POSITION.toLong())
    val sampleRate = inputAccessor.readInt()

    inputAccessor.seek(WAV_HEADER_LENGTH.toLong())
    val outputStream = FileOutputStream(out)
    outputStream.write(ByteArray(WAV_HEADER_LENGTH))
    val buffer = ByteArray(audioEncoding)
    for (pos in WAV_HEADER_LENGTH..(inputAccessor.length() - audioEncoding) step (factor * audioEncoding).toLong()) {
        inputAccessor.seek(pos)
        inputAccessor.read(buffer, 0, audioEncoding)
        outputStream.write(buffer)
    }

    inputAccessor.close()
    outputStream.close()
    writeWavHeader(out, sampleRate / factor, audioEncoding)
}

private fun writeWavHeader(outputFile: File, sampleRate: Int, audioEncoding: Int) {
    val totalAudioLength = outputFile.length() - WAV_HEADER_LENGTH
    val totalDataLength = totalAudioLength + 36
    val channels = 1
    val byteRate = sampleRate * channels * audioEncoding

    val header = ByteBuffer.allocate(44).apply {
        order(ByteOrder.LITTLE_ENDIAN)
        put("RIFF".toByteArray())
        putInt(totalDataLength.toInt())
        put("WAVE".toByteArray())
        put("fmt ".toByteArray())
        putInt(audioEncoding * 8)
        putShort(1.toShort())
        putShort(channels.toShort())
        putInt(sampleRate)
        putInt(byteRate)
        putShort((channels * audioEncoding).toShort())
        putShort((audioEncoding * 2).toShort())
        put("data".toByteArray())
        putInt(totalAudioLength.toInt())
    }.array()

    val outputAccessor = RandomAccessFile(outputFile, "rw")
    outputAccessor.seek(0)
    outputAccessor.write(header)
    outputAccessor.close()
}