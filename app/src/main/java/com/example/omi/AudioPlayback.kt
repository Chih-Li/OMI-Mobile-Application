package com.example.omi

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

// A wrapper for AudioTrack to utilise live audio playback
class LiveAudioPlayer (sampleRate: Int, channelConfig: Int, audioFormat: Int) {
    private val audioTrack = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setChannelMask(channelConfig)
                .setEncoding(audioFormat)
                .build()
        )
        .setTransferMode(AudioTrack.MODE_STREAM)
        .setBufferSizeInBytes(
            AudioTrack.getMinBufferSize(
                sampleRate,
                channelConfig,
                audioFormat,
            )
        )
        .build()

    // Write a chunk to the stream to be played back
    fun writeChunk(chunk: ByteArray) {
        audioTrack.write(chunk, 0, chunk.size)
    }

    fun play() {
        audioTrack.play()
    }

    fun release() {
        audioTrack.stop()
        audioTrack.release()
    }
}