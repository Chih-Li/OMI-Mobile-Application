package com.example.omi.domain

import android.content.Context
import androidx.annotation.WorkerThread
import com.k2fsa.sherpa.onnx.OnlineSpeechDenoiser
import com.k2fsa.sherpa.onnx.OnlineSpeechDenoiserConfig
import java.nio.ByteBuffer
import java.nio.ByteOrder

// Live speech separator and background noise reducer powered by DeepFilterNet
// via the sherpa-onnx C++ native audio engine.
//
// context: Android Application context used to read ONNX models from 'assets/'.
// modelAssetPath: Asset path to the ONNX model file (default: "dpdfnet8.onnx").
// sampleRate: Target sample rate expected by the model (default: 16000 Hz for dpdfnet8).

class DeepFilterNetLiveSeparator(
    private val context: Context,
    private val modelAssetPath: String = "dpdfnet8.onnx",
    override val sampleRate: Int = 16000
) : LiveAudioClassSeparator {

    // Target frame length in samples (10ms chunk = sampleRate / 100)
    override val frameLengthSamples: Int
        get() = sampleRate / 100

    // Class-owned direct ByteBuffer holding the processed speech-only PCM audio frame.
    override var speechPcmBuffer: ByteBuffer? = null
        private set

    // Class-owned direct ByteBuffer holding the isolated background noise PCM audio frame (raw - speech).
    override var backgroundPcmBuffer: ByteBuffer? = null
        private set

    // Class-owned direct ByteBuffer holding the live mixed PCM audio frame (speech * speechGain + noise * noiseGain).
    private var mixedPcmBuffer: ByteBuffer? = null

    // Native C++ JNI bridge instance responsible for executing DeepFilterNet model inference.
    private var denoiser: OnlineSpeechDenoiser? = null

    // Reusable float buffer pre-allocated during initialisation to eliminate JVM heap GC pauses in processFrame().
    private var reusableFloatBuffer: FloatArray? = null

    // Initialises native JNI C++ speech denoiser and pre-allocates reusable class buffers.
    // Should be called on a background thread prior to starting audio recording callbacks.
    @WorkerThread
    override fun initialise() {
        try {
            val config = OnlineSpeechDenoiserConfig(
                model = com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig(
                    gtcrn = com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig(model = ""),
                    dpdfnet = com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserDpdfNetModelConfig(model = modelAssetPath),
                    numThreads = 1,
                    debug = 0
                )
            )

            // Instantiate native JNI engine reading ONNX model from Android assets
            denoiser = OnlineSpeechDenoiser(
                assetManager = context.assets,
                config = config
            )
        } catch (e: Throwable) {
            android.util.Log.e("DeepFilterNet", "Error initialising OnlineSpeechDenoiser", e)
        }

        val expectedSamples = frameLengthSamples
        val expectedBytes = expectedSamples * 2

        // Pre-allocate class-owned direct ByteBuffers for speech, background noise, and mixed output frames
        speechPcmBuffer = ByteBuffer.allocateDirect(expectedBytes).apply {
            order(ByteOrder.LITTLE_ENDIAN)
        }
        backgroundPcmBuffer = ByteBuffer.allocateDirect(expectedBytes).apply {
            order(ByteOrder.LITTLE_ENDIAN)
        }
        mixedPcmBuffer = ByteBuffer.allocateDirect(expectedBytes).apply {
            order(ByteOrder.LITTLE_ENDIAN)
        }

        // Pre-allocate reusable float array for 10ms frame chunk to avoid GC allocations in processFrame()
        reusableFloatBuffer = FloatArray(expectedSamples)
    }

    // Reads raw audio from inputRawPcmBuffer, normalises to floats [-1.0f, 1.0f],
    // executes DeepFilterNet speech denoising, populates speechPcmBuffer,
    // and calculates backgroundPcmBuffer = inputRawPcmBuffer - speechPcmBuffer.
    // inputRawPcmBuffer: Direct ByteBuffer owned by recorder holding unaltered raw audio.
    @WorkerThread
    override fun processFrame(inputRawPcmBuffer: ByteBuffer) {
        val denoiserInstance = denoiser ?: return

        val numSamples = inputRawPcmBuffer.remaining() / 2
        if (numSamples == 0) return

        val byteCapacity = numSamples * 2

        // Ensure pre-allocated float buffer is large enough if frame size fluctuates
        var floatBuf = reusableFloatBuffer
        if (floatBuf == null || floatBuf.size < numSamples) {
            floatBuf = FloatArray(numSamples)
            reusableFloatBuffer = floatBuf
        }

        // Ensure class-owned speechPcmBuffer is large enough
        var speechBuf = speechPcmBuffer
        if (speechBuf == null || speechBuf.capacity() < byteCapacity) {
            speechBuf = ByteBuffer.allocateDirect(byteCapacity).apply {
                order(ByteOrder.LITTLE_ENDIAN)
            }
            speechPcmBuffer = speechBuf
        }

        // Ensure class-owned backgroundPcmBuffer is large enough
        var noiseBuf = backgroundPcmBuffer
        if (noiseBuf == null || noiseBuf.capacity() < byteCapacity) {
            noiseBuf = ByteBuffer.allocateDirect(byteCapacity).apply {
                order(ByteOrder.LITTLE_ENDIAN)
            }
            backgroundPcmBuffer = noiseBuf
        }

        // 1. Read raw 16-bit PCM shorts from inputRawPcmBuffer without corrupting input buffer position
        val dupBuffer = inputRawPcmBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val rawShortBuffer = dupBuffer.asShortBuffer()
        for (i in 0 until numSamples) {
            floatBuf[i] = rawShortBuffer.get(i) / 32768.0f
        }

        // 2. Execute C++ native DeepFilterNet speech denoiser
        val cleanFloats = denoiserInstance.run(floatBuf, sampleRate)

        // 3. Populate clean speech shorts and calculate background noise shorts (raw - speech)
        speechBuf.clear()
        noiseBuf.clear()
        for (i in 0 until numSamples) {
            val rawShort = rawShortBuffer.get(i).toInt()
            val cleanFloat = if (i < cleanFloats.size) cleanFloats[i] else 0f
            val speechShort = (cleanFloat.coerceIn(-1.0f, 1.0f) * 32767.0f).toInt()

            // Write speech short
            speechBuf.putShort(speechShort.toShort())

            // Write background noise short = raw - speech
            val noiseShort = (rawShort - speechShort).coerceIn(-32768, 32767).toShort()
            noiseBuf.putShort(noiseShort)
        }
        speechBuf.flip()
        noiseBuf.flip()
    }

    // Computes and returns a mixed PCM audio frame based on live speech and background noise volume gain multipliers.
    // speechGain: Multiplier for clean speech (e.g. 1.0f = 100%, 0.5f = 50%, 0.0f = mute)
    // noiseGain: Multiplier for background noise (e.g. 1.0f = 100%, 0.5f = 50%, 0.0f = mute)
    @WorkerThread
    override fun getMixedFrame(speechGain: Float, noiseGain: Float): ByteBuffer? {
        val speechBuf = speechPcmBuffer?.duplicate()?.order(ByteOrder.LITTLE_ENDIAN) ?: return null
        val noiseBuf = backgroundPcmBuffer?.duplicate()?.order(ByteOrder.LITTLE_ENDIAN) ?: return null

        val numSamples = speechBuf.remaining() / 2
        if (numSamples == 0) return null

        val byteCapacity = numSamples * 2

        var mixedBuf = mixedPcmBuffer
        if (mixedBuf == null || mixedBuf.capacity() < byteCapacity) {
            mixedBuf = ByteBuffer.allocateDirect(byteCapacity).apply {
                order(ByteOrder.LITTLE_ENDIAN)
            }
            mixedPcmBuffer = mixedBuf
        }

        val speechShorts = speechBuf.asShortBuffer()
        val noiseShorts = noiseBuf.asShortBuffer()

        mixedBuf.clear()
        for (i in 0 until numSamples) {
            val s = speechShorts.get(i) * speechGain
            val n = noiseShorts.get(i) * noiseGain
            val mixedShort = (s + n).toInt().coerceIn(-32768, 32767).toShort()
            mixedBuf.putShort(mixedShort)
        }
        mixedBuf.flip()

        return mixedBuf.duplicate().order(ByteOrder.LITTLE_ENDIAN)
    }

    override fun setAttenuationLimit(maxDb: Float) {
        // Option to configure attenuation ceiling
    }

    // Resets internal native recurrent states (GRU buffers).
    // Call this between distinct audio recording sessions to prevent state leakage.
    override fun resetState() {
        denoiser?.reset()
    }

    // Releases C++ native JNI pointers and frees allocated memory resources.
    // Must be called when live audio recording is stopped to prevent native memory leaks.
    override fun close() {
        denoiser?.release()
        denoiser = null
        reusableFloatBuffer = null
        speechPcmBuffer = null
        backgroundPcmBuffer = null
        mixedPcmBuffer = null
    }
}
