package com.example.omi

import android.content.Context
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

@UnstableApi
class AudioPlaybackStreamer(val audioInputStream: AwaitableByteBuffer) : DataSource {
    override fun open(dataSpec: DataSpec): Long {
        return 0
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0)
            return 0

        audioInputStream.readExact(length.toLong()).copyInto(buffer)
        return 0
    }

    override fun close() {

    }

    override fun getUri(): Uri? {
        return Uri.EMPTY
    }

    override fun addTransferListener(transferListener: TransferListener) {
        TODO("Not yet implemented")
    }
}

@UnstableApi
class AudioPlaybackStreamerFactory(private val audioInputStream: AwaitableByteBuffer) : DataSource.Factory {
    override fun createDataSource(): DataSource = AudioPlaybackStreamer(audioInputStream)
}

@OptIn(UnstableApi::class)
class StreamedAudioPlayer (context: Context) {
    val player = ExoPlayer.Builder(context).build()
    private val audioInputStream = AwaitableByteBuffer()

    init {
        val dataSourceFactory = AudioPlaybackStreamerFactory(audioInputStream)

        val mediaItem = MediaItem.Builder()
            .setUri(android.net.Uri.EMPTY)
            .setMimeType(MimeTypes.AUDIO_MPEG) // Change to AUDIO_WAV, AUDIO_AAC, etc. depending on your data
            .build()

        val mediaSource = ProgressiveMediaSource. Factory(dataSourceFactory)
            .createMediaSource(mediaItem)

        player.setMediaSource(mediaSource)
        player.prepare()
        player.playWhenReady = true
    }

    fun writeData(chunk: ByteArray) {
        if (chunk.isNotEmpty()) {
            audioInputStream.write(chunk)
        }
    }

    fun release() {
        audioInputStream.close()
        player.release()
    }
}