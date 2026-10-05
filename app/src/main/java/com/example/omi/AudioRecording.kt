package com.example.omi

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import okio.Buffer
import okio.withLock
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.thread
import android.os.Process


private const val WAV_HEADER_LENGTH = 44
private const val WAV_AUDIO_ENCODING_BYTE_POSITION = 34
private const val WAV_SAMPLE_RATE_BYTE_POSITION = 24

// Construct to start recording. Provide sample rate and the length of each chunk in ms.
// Use the getChunk() function to get a chunk of audio.
class LiveAudioRecorder(val sampleRate: Int, chunkTime: Int) {
    val channelConfig = AudioFormat.CHANNEL_IN_MONO
    val audioEncoding = AudioFormat.ENCODING_PCM_16BIT
    private val audioRecordBufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        channelConfig,
        audioEncoding
    )
    private val audioBuffer = AwaitableByteBuffer()
    private val chunkSize = sampleRate * chunkTime / 1000
    private val audioReader: Thread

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

        audioReader = thread(priority = Process.THREAD_PRIORITY_AUDIO) {
            while (!Thread.currentThread().isInterrupted) {
                val dataSize = audioRecord.read(data, 0, audioRecordBufferSize)
                audioBuffer.write(data)
            }
            audioBuffer.close()
        }
    }

    // Call to get the next available recorded chunk.
    // Blocks until the chunk is available.
    suspend fun getChunk(): ByteArray {
        return audioBuffer.readExact(chunkSize.toLong())
    }

    fun stopRecording() {
        audioReader.interrupt()
        audioReader.join()
        audioRecord.release()
    }
}

// Creates a buffer you can read and write to
class AwaitableByteBuffer {
    private val buffer = Buffer()
    private val bufferLock = ReentrantLock()
    private val waiters = mutableListOf<Waiter>()

    private class Waiter(val requiredBytes: Long, val waiterLock: ReentrantLock, val finishedLock: ReentrantLock)

    // Writes data to the buffer and may block to wait for read requests to complete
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

    // Reads the exact number of bytes provided and blocks until that amount is available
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
