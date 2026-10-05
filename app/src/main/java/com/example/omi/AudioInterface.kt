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
import androidx.media3.exoplayer.util.EventLogger
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread


private const val WAV_HEADER_LENGTH = 44
private const val WAV_AUDIO_ENCODING_BYTE_POSITION = 34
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
    exoPlayer.addAnalyticsListener(EventLogger())
    val uri = wavFile.toUri()
    val mediaItem = MediaItem.fromUri(uri)
    exoPlayer.setMediaItem(mediaItem)
    exoPlayer.prepare()
    return exoPlayer
}

// Resamples to reduce sample rate by factor. For example
// original sample rate: 32000, factor: 2, new sample rate: 32000/2 = 16000.
fun reduceSampleRate(wavFile: File, factor: Int, outputFile: File) {
    val sampleRate = getSampleRate(wavFile)
    val audioEncoding = getAudioEncoding(wavFile)

    val outputStream = FileOutputStream(outputFile)
    outputStream.write(ByteArray(WAV_HEADER_LENGTH))
    val buffer = ByteArray(audioEncoding)
    val inputAccessor = RandomAccessFile(wavFile, "r")
    for (pos in WAV_HEADER_LENGTH..(inputAccessor.length() - audioEncoding) step (factor * audioEncoding).toLong()) {
        inputAccessor.seek(pos)
        inputAccessor.read(buffer, 0, audioEncoding)
        outputStream.write(buffer)
    }

    inputAccessor.close()
    outputStream.close()
    writeWavHeader(outputFile, sampleRate / factor, audioEncoding)
}

// Combines different audio tracks into one file.
// Each file should have same length, sample rate, audio encoding.
fun combineAudio(outputFile: File, vararg wavFiles: File): File {
    val inputStreams = wavFiles.map { FileInputStream(it) }
    inputStreams.forEach { it.skip(WAV_HEADER_LENGTH.toLong()) }
    val audioEncoding = getAudioEncoding(wavFiles[0])
    val audioLength = wavFiles[0].length() - WAV_HEADER_LENGTH
    val outputStream = FileOutputStream(outputFile)
    outputStream.write(ByteArray(WAV_HEADER_LENGTH))
    for (i in 1..audioLength / audioEncoding) {
        val amplitudes = inputStreams.map {
            BigInteger(it.readNBytes(audioEncoding).apply {
                reverse()
            })
        }
        val totalAmplitude = amplitudes.reduce { total, value -> total + value }
        val paddingValue = if (totalAmplitude.signum() == -1) 1 else 0
        val amplitudeLittleEndian = ByteArray(audioEncoding) { paddingValue.toByte() }
        val amplitudeBigEndian = totalAmplitude.toByteArray()
        amplitudeBigEndian.copyInto(
            amplitudeLittleEndian, audioEncoding - amplitudeBigEndian.size
        )
        amplitudeLittleEndian.reverse()
        outputStream.write(amplitudeLittleEndian)
    }
    inputStreams.forEach { it.close() }
    outputStream.close()

    writeWavHeader(outputFile, getSampleRate(wavFiles[0]), audioEncoding)
    return outputFile
}

// Scales audio track volume by factor
fun scaleAudio(wavFile: File, factor: Int, outputFile: File): File {
    val audioEncoding = getAudioEncoding(wavFile)
    val audioLength = wavFile.length() - WAV_HEADER_LENGTH
    val inputStream = FileInputStream(wavFile)
    inputStream.skip(WAV_HEADER_LENGTH.toLong())
    val outputStream = FileOutputStream(outputFile)
    outputStream.write(ByteArray(WAV_HEADER_LENGTH))
    for (i in 1..audioLength / audioEncoding) {
        val amplitude = BigInteger(inputStream.readNBytes(audioEncoding).apply { reversed() })
        val scaledAmplitude = factor.toBigInteger() * amplitude
        val paddingValue = if (scaledAmplitude.signum() == -1) 1 else 0
        val amplitudeLittleEndian = ByteArray(audioEncoding) { paddingValue.toByte() }
        val amplitudeBigEndian = scaledAmplitude.toByteArray()
        amplitudeBigEndian.copyInto(
            amplitudeLittleEndian, audioEncoding - amplitudeBigEndian.size
        )
        amplitudeLittleEndian.reverse()
        outputStream.write(amplitudeLittleEndian)
    }
    inputStream.close()
    outputStream.close()

    writeWavHeader(outputFile, getSampleRate(wavFile), audioEncoding)
    return outputFile
}

// Lucas' written code
//private fun getSampleRate(wavFile: File): Int {
//    val accessor = RandomAccessFile(wavFile, "r")
//    accessor.seek(WAV_SAMPLE_RATE_BYTE_POSITION.toLong())
//    return accessor.readInt()
//}

//private fun getAudioEncoding(wavFile: File): Int {
//    val accessor = RandomAccessFile(wavFile, "r")
//    accessor.seek(WAV_AUDIO_ENCODING_BYTE_POSITION.toLong())
//    return accessor.readInt() / 8
//}


// Tian: - I'm getting just a silent audio file and track when using the above code
// RandomAccessFile.readInt() reads big-endian, but WAV header fields
// are little-endian per the file format spec. So it was just reading it
// backwards so it corrupted the file and returned silence
// The fix is to read the raw bytes and then wrap them in a little endian bytebuffer

private fun getSampleRate(wavFile: File): Int {
    val accessor = RandomAccessFile(wavFile, "r")
    accessor.seek(WAV_SAMPLE_RATE_BYTE_POSITION.toLong())
    // split the .readInt() as it uses big endian
    val bytes = ByteArray(4)
    accessor.readFully(bytes) // reads 4 bytes from the cursor
    accessor.close()
    return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).int // treats it as little endian
}

private fun getAudioEncoding(wavFile: File): Int {
    val accessor = RandomAccessFile(wavFile, "r")
    accessor.seek(WAV_AUDIO_ENCODING_BYTE_POSITION.toLong())
    // split the .readInt() as it uses big endian
    val bytes = ByteArray(2)
    accessor.readFully(bytes) // reads 4 bytes from the cursor
    accessor.close()
    return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).short / 8 // treats it as little endian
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
        putInt(16)
        putShort(1.toShort())
        putShort(channels.toShort())
        putInt(sampleRate)
        putInt(byteRate)
        putShort((channels * audioEncoding).toShort())

//      Tian: When using Lucas' code the audio would recognize its speech, but it wouldn't play anything
//      Bits per sample should be audioEncoding * 8 as bytes to bits. 1 byte to 8 bits not * 2.
//      It wrote 4 instead of 16 for standard 16-bit audio

//      putShort((audioEncoding * 2).toShort()) //- Lucas' one
        putShort((audioEncoding * 8).toShort())   // tian changed

        put("data".toByteArray())
        putInt(totalAudioLength.toInt())
    }.array()

    val outputAccessor = RandomAccessFile(outputFile, "rw")
    outputAccessor.seek(0)
    outputAccessor.write(header)
    outputAccessor.close()
}