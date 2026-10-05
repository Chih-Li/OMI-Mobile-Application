package com.example.omi

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import okio.Buffer
import okio.withLock
import java.io.File
import java.util.concurrent.locks.ReentrantLock


private const val WAV_HEADER_LENGTH = 44
private const val WAV_AUDIO_ENCODING_BYTE_POSITION = 34
private const val WAV_SAMPLE_RATE_BYTE_POSITION = 24

// Construct to start recording. Provide sample rate and output file to store recorded audio.
// Once you stop recording the file will store the recorded audio in WAV format.
class AudioRecorder(val sampleRate: Int, val outputFile: File, val chunkTime: Int) {
    val channelConfig = AudioFormat.CHANNEL_IN_MONO
    val audioEncoding = AudioFormat.ENCODING_PCM_16BIT
    private val audioRecordBufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        channelConfig,
        audioEncoding
    )
    private val audioBuffer = AwaitableByteBuffer()
    private val chunkSize = sampleRate * chunkTime / 1000

    @SuppressLint("MissingPermission")
    private val audioRecord = AudioRecord(
        MediaRecorder.AudioSource.MIC,
        sampleRate,
        channelConfig,
        audioEncoding,
        audioRecordBufferSize,
    )

    init {
        audioRecord.startRecording()
        val data = ByteArray(audioRecordBufferSize)

        while (!Thread.currentThread().isInterrupted) {
            val dataSize = audioRecord.read(data, 0, audioRecordBufferSize)
            audioBuffer.write(data)
        }
    }

    suspend fun getChunk(): ByteArray {
        return audioBuffer.readExact(chunkSize.toLong())
    }
}

class AwaitableByteBuffer {
    private val buffer = Buffer()
    private val bufferLock = ReentrantLock()
    private val waiters = mutableListOf<Waiter>()

    private class Waiter(val requiredBytes: Long, val waiterLock: ReentrantLock, val finishedLock: ReentrantLock)

    fun write(data: ByteArray) = bufferLock.withLock {
        buffer.write(data)

        for (w in waiters) {
            if (buffer.size >= w.requiredBytes) {
                w.waiterLock.unlock()
                w.finishedLock.withLock {
                    waiters.remove(w)
                }
            }
        }
    }

    fun readExact(exactBytes: Long): ByteArray {
        var waiter: Waiter? = null
        bufferLock.withLock {
            if (buffer.size >= exactBytes)
                return buffer.readByteArray(exactBytes)
            else {
                waiter = Waiter(exactBytes, ReentrantLock(), ReentrantLock())
                waiter.waiterLock.lock()
                waiter.finishedLock.lock()
                waiters.add(waiter)
            }
        }
        waiter!!.waiterLock.withLock {
            val data = buffer.readByteArray(exactBytes)
            waiter.finishedLock.unlock()
            return data
        }
    }

    fun close() {
        bufferLock.withLock {
            buffer.clear()
            waiters.clear()
        }
    }
}
