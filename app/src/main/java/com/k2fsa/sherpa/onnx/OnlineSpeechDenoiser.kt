package com.k2fsa.sherpa.onnx

import android.content.res.AssetManager

class OnlineSpeechDenoiserModelConfig(
    var deepfilter: String = "deepfilternet3.onnx",
    var numThreads: Int = 1,
    var debug: Boolean = false,
    var provider: String = "cpu"
)

class OnlineSpeechDenoiserConfig(
    var model: OnlineSpeechDenoiserModelConfig = OnlineSpeechDenoiserModelConfig()
)

class OnlineSpeechDenoiser(
    assetManager: AssetManager? = null,
    config: OnlineSpeechDenoiserConfig
) {
    private var ptr: Long = 0

    init {
        if (assetManager != null) {
            ptr = newFromAsset(assetManager, config)
        } else {
            ptr = newFromFile(config)
        }
    }

    fun run(sampleRate: Int, samples: FloatArray): FloatArray {
        return run(ptr, sampleRate, samples)
    }

    fun reset() {
        reset(ptr)
    }

    fun release() {
        if (ptr != 0L) {
            delete(ptr)
            ptr = 0L
        }
    }

    protected fun finalize() {
        release()
    }

    companion object {
        init {
            System.loadLibrary("sherpa-onnx-jni")
        }

        @JvmStatic
        private external fun newFromAsset(
            assetManager: AssetManager,
            config: OnlineSpeechDenoiserConfig
        ): Long

        @JvmStatic
        private external fun newFromFile(
            config: OnlineSpeechDenoiserConfig
        ): Long

        @JvmStatic
        private external fun run(
            ptr: Long,
            sampleRate: Int,
            samples: FloatArray
        ): FloatArray

        @JvmStatic
        private external fun reset(ptr: Long)

        @JvmStatic
        private external fun delete(ptr: Long)
    }
}
