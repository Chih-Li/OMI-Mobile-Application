package com.example.omi.domain

import java.io.Closeable
import java.nio.ByteBuffer

// Interface for real-time live audio separation.

interface LiveAudioClassSeparator : Closeable {

    // Initialises native resources and models.
    fun initialise()

    // Processes a single input raw audio frame and populates speechPcmBuffer and backgroundPcmBuffer.
    // inputRawPcmBuffer: Direct ByteBuffer owned by recorder holding unaltered raw audio.
    fun processFrame(inputRawPcmBuffer: ByteBuffer)

    // Class-owned direct buffer holding the separated speech PCM audio frame.
    val speechPcmBuffer: ByteBuffer?

    // Class-owned direct buffer holding the isolated background noise PCM audio frame (raw - speech).
    val backgroundPcmBuffer: ByteBuffer?

    // Computes and returns a mixed PCM audio frame based on live speech and background noise volume gain multipliers.
    // speechGain: Multiplier for clean speech (e.g. 1.0f = 100%, 0.5f = 50%, 0.0f = mute)
    // noiseGain: Multiplier for background noise (e.g. 1.0f = 100%, 0.5f = 50%, 0.0f = mute)
    fun getMixedFrame(speechGain: Float, noiseGain: Float): ByteBuffer?

    // Sets the maximum noise reduction limit in dB (e.g. 20f to 30f dB).
    fun setAttenuationLimit(maxDb: Float)

    // Resets internal states.
    fun resetState()

    // Target sample rate required by DeepFilterNet (e.g. 16000 Hz or 48000 Hz)
    val sampleRate: Int get() = 16000

    // Required frame size (e.g. 160 samples = 10ms frame at 16kHz)
    val frameLengthSamples: Int get() = 160

    override fun close()
}
