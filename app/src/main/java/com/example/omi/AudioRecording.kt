package com.example.omi

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import okio.Buffer
import okio.withLock
import java.util.concurrent.CountDownLatch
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
    private val audioRecordBufferSize = maxOf(
        AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioEncoding),
        4096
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
        if (audioRecord.state == AudioRecord.STATE_INITIALIZED) {
            try {
                audioRecord.startRecording()
            } catch (e: Throwable) {
                // Ignore start recording failure
            }
        }
        val data = ByteArray(audioRecordBufferSize)

        audioReader = thread(priority = Process.THREAD_PRIORITY_AUDIO) {
            while (!Thread.currentThread().isInterrupted) {
                val dataSize = audioRecord.read(data, 0, audioRecordBufferSize)
                if (dataSize > 0) {
                    audioBuffer.write(data.copyOf(dataSize))
                }
            }
            audioBuffer.close()
        }
    }

    // Call to get the next available recorded chunk.
    // Blocks until the chunk is available.
    fun getChunk(): ByteArray {
        return audioBuffer.readExact(chunkSize.toLong())
    }

    fun stopRecording() {
        audioReader.interrupt()
        try {
            audioReader.join()
        } catch (e: Throwable) {
            // Ignore join error
        }
        if (audioRecord.state == AudioRecord.STATE_INITIALIZED) {
            try {
                audioRecord.stop()
            } catch (e: Throwable) {
                // Ignore stop error
            }
            audioRecord.release()
        }
    }
}

// Creates a buffer you can read and write to
class AwaitableByteBuffer {
    private val buffer = Buffer()
    private val bufferLock = ReentrantLock()
    private val waiters = mutableListOf<Waiter>()

    private class Waiter(val requiredBytes: Long, val latch: CountDownLatch)

    // Writes data to the buffer and unblocks waiting readers
    fun write(data: ByteArray) = bufferLock.withLock {
        buffer.write(data)

        val iterator = waiters.iterator()
        while (iterator.hasNext()) {
            val w = iterator.next()
            if (buffer.size >= w.requiredBytes) {
                w.latch.countDown()
                iterator.remove()
            }
        }
    }

    // Reads the exact number of bytes provided and blocks until that amount is available
    fun readExact(exactBytes: Long): ByteArray {
        var latch: CountDownLatch? = null
        bufferLock.withLock {
            if (buffer.size >= exactBytes) {
                return buffer.readByteArray(exactBytes)
            } else {
                latch = CountDownLatch(1)
                waiters.add(Waiter(exactBytes, latch!!))
            }
        }

        // Wait without holding bufferLock so writer thread can continue writing
        try {
            latch?.await()
        } catch (e: InterruptedException) {
            // Thread interrupted
        }

        bufferLock.withLock {
            return if (buffer.size >= exactBytes) {
                buffer.readByteArray(exactBytes)
            } else {
                buffer.readByteArray(buffer.size)
            }
        }
    }

    fun close() {
        bufferLock.withLock {
            buffer.clear()
            for (w in waiters) {
                w.latch.countDown()
            }
            waiters.clear()
        }
    }
}
