package com.example.omi.domain

import android.content.Context
import com.k2fsa.sherpa.onnx.OnlineSpeechDenoiser
import com.k2fsa.sherpa.onnx.OnlineSpeechDenoiserConfig
import com.k2fsa.sherpa.onnx.OnlineSpeechDenoiserModelConfig
import java.nio.ByteBuffer
import java.nio.ByteOrder


// Live speech separator and background noise reducer powered by DeepFilterNet
// via the sherpa-onnx C++ native audio engine.
// DeepFilterNet operates on 48kHz mono 16-bit PCM streaming audio in 10ms frame chunks.

// context: Android Application context used to read ONNX models from 'assets/'.
// modelAssetPath: Asset path to the ONNX model file (default: "deepfilternet3.onnx").

class DeepFilterNetLiveSeparator(
    private val context: Context,
    private val modelAssetPath: String = "deepfilternet3.onnx"
) : LiveAudioClassSeparator {


    //Native C++ JNI bridge instance responsible for executing DeepFilterNet model inference.
    private var denoiser: OnlineSpeechDenoiser? = null

    // Direct [ByteBuffer] allocated outside the JVM heap in native C memory.
    private var directPcmBuffer: ByteBuffer? = null


    // Initialises the native JNI C++ speech denoiser and allocates direct memory buffers.
    // Should be called on a background thread prior to starting audio recording callbacks.
    override fun initialise() {
        // Configure sherpa-onnx model options
        val config = OnlineSpeechDenoiserConfig(
            model = OnlineSpeechDenoiserModelConfig(
                deepfilter = modelAssetPath,
                numThreads = 1,
                debug = false
            )
        )

        // Instantiate native JNI engine reading ONNX model from Android assets
        denoiser = OnlineSpeechDenoiser(
            assetManager = context.assets,
            config = config
        )

        // Allocate direct native memory for 10ms frame (480 samples @ 48kHz = 960 bytes)
        val frameSize = frameLengthSamples
        directPcmBuffer = ByteBuffer.allocateDirect(frameSize * 2).apply {
            order(ByteOrder.LITTLE_ENDIAN)
        }
    }


    // Processes a single 48kHz PCM 16-bit audio frame in-place

    // Reads 16-bit PCM audio samples from [pcmDirectBuffer], normalizes them to [-1.0, 1.0] float values,
    // passes them to the DeepFilterNet engine for noise reduction, and writes clean 16-bit PCM
    // audio back into [pcmDirectBuffer].

    // pcmDirectBuffer: Direct [ByteBuffer] containing raw 48kHz 16-bit PCM microphone audio.

    override fun processFrame(pcmDirectBuffer: ByteBuffer) {
        val denoiserInstance = denoiser ?: return

        val numSamples = pcmDirectBuffer.remaining() / 2
        if (numSamples == 0) return

        // 1. Convert 16-bit PCM shorts to normalized float array [-1.0f, 1.0f]
        val floatBuffer = FloatArray(numSamples)
        val shortBuffer = pcmDirectBuffer.asShortBuffer()
        for (i in 0 until numSamples) {
            floatBuffer[i] = shortBuffer.get(i) / 32768.0f
        }

        // 2. Execute C++ native DeepFilterNet speech denoiser
        val cleanFloats = denoiserInstance.run(sampleRate, floatBuffer)

        // 3. Write clean float samples back to pcmDirectBuffer as 16-bit PCM
        pcmDirectBuffer.clear()
        for (f in cleanFloats) {
            val s = (f.coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort()
            pcmDirectBuffer.putShort(s)
        }
        pcmDirectBuffer.flip()
    }


    override fun setAttenuationLimit(maxDb: Float) {
        // Option to configure attenuation ceiling
    }

    // Call this between distinct audio recording sessions to ensure audio context from
    // a previous stream does not leak into a new recording session.
    override fun resetState() {
        denoiser?.reset()
    }

    // Releases pointers and frees allocated memory resources
    // Must be called when live audio recording is stopped to prevent native memory leaks.
    override fun close() {
        denoiser?.release()
        denoiser = null
    }
}
