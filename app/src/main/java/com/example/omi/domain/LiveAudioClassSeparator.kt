package com.example.omi.domain

import java.io.Closeable
import java.nio.ByteBuffer

// Interface for real-time live audio separation.

interface LiveAudioClassSeparator : Closeable {

    // Initialises native resources and models.
    fun initialise()

    // Processes a single audio frame in-place using direct native memory.
    // pcmDirectBuffer: Direct ByteBuffer allocated via ByteBuffer.allocateDirect()
    fun processFrame(pcmDirectBuffer: ByteBuffer)

    // Sets the maximum noise reduction limit in dB (e.g. 20f to 30f dB).
    fun setAttenuationLimit(maxDb: Float)

    // Resets internal states.
    fun resetState()

    //Target sample rate required by DeepFilterNet (48kHz)
    val sampleRate: Int get() = 48000

    // Required frame size (e.g. 480 samples = 10ms frame at 48kHz)
    val frameLengthSamples: Int get() = 480

    override fun close()
}