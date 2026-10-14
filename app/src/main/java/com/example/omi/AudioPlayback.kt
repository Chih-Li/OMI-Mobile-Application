package com.example.omi

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log

// A wrapper for AudioTrack to utilise live audio playback
class LiveAudioPlayer (sampleRate: Int, channelConfig: Int, audioFormat: Int) {
    private val minBuffer = maxOf(
        AudioTrack.getMinBufferSize(sampleRate, channelConfig, audioFormat),
        4096
    )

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
        .setBufferSizeInBytes(minBuffer)
        .build()

    // Write a chunk to the stream to be played back
    fun writeChunk(chunk: ByteArray) {
        if (audioTrack.state == AudioTrack.STATE_INITIALIZED) {
//            Log.i(null, "Chunk written of size ${chunk.size}")
            audioTrack.write(chunk, 0, chunk.size)
        }
    }

    fun play() {
        if (audioTrack.state == AudioTrack.STATE_INITIALIZED) {
            audioTrack.play()
            Log.i(null, "Playing")
        }
    }

    fun setVolume(volume: Float) {
        if (audioTrack.state == AudioTrack.STATE_INITIALIZED) {
            audioTrack.setVolume(volume)
            Log.i(null, "New volume: $volume")
        }
    }

    fun stop() {
        if (audioTrack.state == AudioTrack.STATE_INITIALIZED) {
            try {
                audioTrack.pause()
                audioTrack.flush()
                Log.i(null, "Not Playing")
            } catch (e: Throwable) {
                // Ignore
            }
        }
    }

    fun release() {
        if (audioTrack.state == AudioTrack.STATE_INITIALIZED) {
            try {
                if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    audioTrack.stop()
                }
            } catch (e: Throwable) {
                // Ignore stop error
            }
            audioTrack.release()
        }
    }
}
