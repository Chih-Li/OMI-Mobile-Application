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
import java.util.concurrent.CompletableFuture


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
    private val stateLock = ReentrantLock()
    private val waiters = mutableListOf<Waiter>()
    private var isClosed = false

    private class Waiter(val requiredBytes: Long, val data: CompletableFuture<ByteArray>)

    // Writes data to the buffer and unblocks waiting readers
    fun write(data: ByteArray) = stateLock.withLock {
        if (isClosed)
            return

        buffer.write(data)

        val iterator = waiters.iterator()
        while (iterator.hasNext()) {
            val w = iterator.next()
            if (buffer.size >= w.requiredBytes) {
                w.data.complete(buffer.readByteArray(w.requiredBytes))
                iterator.remove()
            }
        }
    }

    // Reads the exact number of bytes provided and blocks until that amount is available
    fun readExact(exactBytes: Long): ByteArray {
        val dataFuture = CompletableFuture<ByteArray>()
        stateLock.withLock {
            if (isClosed)
                return ByteArray(0)

            if (buffer.size >= exactBytes) {
                return buffer.readByteArray(exactBytes)
            } else {
                waiters.add(Waiter(exactBytes, dataFuture))
            }
        }
        return dataFuture.get()
    }

    fun close() {
        stateLock.withLock {
            buffer.clear()
            for (w in waiters) {
                w.data.complete(ByteArray(0))
            }
            waiters.clear()
            isClosed = true
        }
    }
}
