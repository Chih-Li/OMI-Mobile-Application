package com.example.omi

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource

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