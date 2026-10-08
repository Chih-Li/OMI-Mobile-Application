package com.k2fsa.sherpa.onnx

import android.content.res.AssetManager

class OfflineSpeechDenoiserGtcrnModelConfig(
    var model: String = ""
)

class OfflineSpeechDenoiserDpdfNetModelConfig(
    var model: String = "dpdfnet8.onnx",
    var attenuationLimitDb: Float = 0.0f
)

class OfflineSpeechDenoiserModelConfig(
    var gtcrn: OfflineSpeechDenoiserGtcrnModelConfig = OfflineSpeechDenoiserGtcrnModelConfig(),
    var dpdfnet: OfflineSpeechDenoiserDpdfNetModelConfig = OfflineSpeechDenoiserDpdfNetModelConfig(),
    var numThreads: Int = 1,
    var debug: Int = 0,
    var provider: String = "cpu"
)

class OnlineSpeechDenoiserConfig(
    var model: OfflineSpeechDenoiserModelConfig = OfflineSpeechDenoiserModelConfig()
)

class OnlineSpeechDenoiser(
    assetManager: AssetManager? = null,
    config: OnlineSpeechDenoiserConfig
) {
    private var ptr: Long = 0

    init {
        try {
            ptr = if (assetManager != null) {
                newFromAsset(assetManager, config)
            } else {
                newFromFile(config)
            }
        } catch (e: Throwable) {
            android.util.Log.e("SherpaOnnx", "Error in newFromAsset / newFromFile", e)
            ptr = 0L
        }
    }

    fun run(samples: FloatArray, sampleRate: Int = 16000): FloatArray {
        if (ptr == 0L) return samples
        return try {
            run(ptr, samples, sampleRate)
        } catch (e: Throwable) {
            android.util.Log.e("SherpaOnnx", "Error running denoiser", e)
            samples
        }
    }

    fun reset() {
        if (ptr != 0L) {
            try {
                reset(ptr)
            } catch (e: Throwable) {
                android.util.Log.e("SherpaOnnx", "Error resetting denoiser", e)
            }
        }
    }

    fun release() {
        if (ptr != 0L) {
            val oldPtr = ptr
            ptr = 0L
            try {
                delete(oldPtr)
            } catch (e: Throwable) {
                android.util.Log.e("SherpaOnnx", "Error deleting denoiser", e)
            }
        }
    }

    protected fun finalize() {
        release()
    }

    companion object {
        init {
            try {
                System.loadLibrary("onnxruntime")
            } catch (e: Throwable) {
                // Ignore if onnxruntime is linked directly
            }
            try {
                System.loadLibrary("sherpa-onnx-jni")
            } catch (e: Throwable) {
                android.util.Log.e("SherpaOnnx", "Error loading sherpa-onnx-jni", e)
            }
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
            samples: FloatArray,
            sampleRate: Int
        ): FloatArray

        @JvmStatic
        private external fun reset(ptr: Long)

        @JvmStatic
        private external fun delete(ptr: Long)
    }
}
