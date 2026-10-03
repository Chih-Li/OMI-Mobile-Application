package com.example.omi.domain

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

// SpeechSeparator CLASS BUILT WITH ASSISTANCE FROM AI
// Placeholder speech separation model until server-side AudioSep implementation is completed

class SpeechSeparator(
    private val modelFile: File,
    private val outputFile: File
) : AudioClassSeparator {

    override fun separateAudioClasses(sourceFile: File, categoryScores: List<CategoryScore>): MutableList<SoundTrack> {
        // Takes as input an audio file and an audio class
        // Returns the separated audio streams as a MutableList of SoundTracks
        // NOTE: Ignores input categories and always returns denoised speech

        // Ensure source file exists
        if (!sourceFile.exists()) return mutableListOf()

        // 1. Read WAV info and PCM data
        val wavInfo = try {
            readWavInfo(sourceFile)
        } catch (e: Exception) {
            return mutableListOf()
        }
        
        val rawPcm = readWavPcmData(sourceFile, wavInfo)
        
        // 2. Convert to Mono if necessary
        val monoPcm = if (wavInfo.numChannels > 1) {
            convertToMono(rawPcm, wavInfo.numChannels)
        } else {
            rawPcm
        }

        // 3. Resample to 8kHz
        val floatPcm = FloatArray(monoPcm.size) { monoPcm[it].toFloat() / 32768f }
        val resampledPcm = if (wavInfo.sampleRate != 8000) {
            resample(floatPcm, wavInfo.sampleRate, 8000)
        } else {
            floatPcm
        }

        // 4. Run ONNX Inference in 8000-sample chunks
        val outputFloatData = runInference(resampledPcm)

        // 5. Peak Normalization to -1 dB (0.9 multiplier)
        normalize(outputFloatData)

        // 6. Save to stream0.wav
        saveToWav(outputFloatData, 8000, outputFile)

        return mutableListOf(
            SoundTrack(id = "0",
                       categoryScore = CategoryScore("Speech", 1.0f),
                       //audio = sourceFile
                        audio = outputFile //tian added
            )
        )
    }

    private data class WavInfo(
        val numChannels: Int,
        val sampleRate: Int,
        val bitsPerSample: Int,
        val dataSize: Int,
        val dataOffset: Long
    )

    private fun readWavInfo(file: File): WavInfo {
        val raf = RandomAccessFile(file, "r")
        val header = ByteArray(12)
        raf.readFully(header)
        
        if (String(header.sliceArray(0..3)) != "RIFF" || String(header.sliceArray(8..11)) != "WAVE") {
            raf.close()
            throw Exception("Not a valid WAVE file")
        }

        var numChannels = 1
        var sampleRate = 8000
        var bitsPerSample = 16
        var dataSize = 0
        var dataOffset = 0L

        while (raf.filePointer < raf.length() - 8) {
            val chunkId = ByteArray(4)
            raf.readFully(chunkId)
            val chunkSize = Integer.reverseBytes(raf.readInt())
            val idStr = String(chunkId)

            when (idStr) {
                "fmt " -> {
                    raf.skipBytes(2) // Skip AudioFormat
                    numChannels = java.lang.Short.reverseBytes(raf.readShort()).toInt()
                    sampleRate = Integer.reverseBytes(raf.readInt())
                    raf.skipBytes(6) // Skip ByteRate and BlockAlign
                    bitsPerSample = java.lang.Short.reverseBytes(raf.readShort()).toInt()
                    if (chunkSize > 16) raf.skipBytes(chunkSize - 16)
                }
                "data" -> {
                    dataSize = chunkSize
                    dataOffset = raf.filePointer
                    raf.skipBytes(chunkSize)
                }
                else -> {
                    raf.skipBytes(chunkSize)
                }
            }
        }
        raf.close()
        
        if (dataOffset == 0L) throw Exception("No data chunk found")
        
        return WavInfo(numChannels, sampleRate, bitsPerSample, dataSize, dataOffset)
    }

    private fun readWavPcmData(file: File, info: WavInfo): ShortArray {
        val raf = RandomAccessFile(file, "r")
        raf.seek(info.dataOffset)
        
        val bytesPerSample = maxOf(1, info.bitsPerSample / 8)
        val totalSamples = info.dataSize / bytesPerSample
        val result = ShortArray(totalSamples)
        
        val buffer = ByteArray(info.dataSize)
        raf.readFully(buffer)
        raf.close()
        
        if (info.bitsPerSample == 16) {
            ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(result)
        } else if (info.bitsPerSample == 8) {
            for (i in result.indices) {
                result[i] = ((buffer[i].toInt() and 0xFF - 128) * 256).toShort()
            }
        }
        return result
    }

    private fun convertToMono(pcm: ShortArray, numChannels: Int): ShortArray {
        val numFrames = pcm.size / numChannels
        val mono = ShortArray(numFrames)
        for (i in 0 until numFrames) {
            var sum = 0L
            for (c in 0 until numChannels) {
                sum += pcm[i * numChannels + c]
            }
            mono[i] = (sum / numChannels).toShort()
        }
        return mono
    }

    private fun resample(input: FloatArray, fromRate: Int, toRate: Int): FloatArray {
        if (fromRate == toRate) return input
        val ratio = fromRate.toDouble() / toRate.toDouble()
        val outputSize = (input.size / ratio).toInt()
        val output = FloatArray(outputSize)
        
        for (i in 0 until outputSize) {
            val center = i * ratio
            val index = center.toInt()
            val fraction = (center - index).toFloat()
            
            if (index + 1 < input.size) {
                output[i] = input[index] * (1f - fraction) + input[index + 1] * fraction
            } else {
                output[i] = input[index]
            }
        }
        return output
    }

    private fun runInference(inputData: FloatArray): FloatArray {
        val env = OrtEnvironment.getEnvironment()
        val session = env.createSession(modelFile.absolutePath, OrtSession.SessionOptions())
        
        val chunkSize = 8000
        val outputData = FloatArray(inputData.size)
        
        try {
            for (i in 0 until inputData.size step chunkSize) {
                val actualLength = (inputData.size - i).coerceAtMost(chunkSize)
                
                val chunk = FloatArray(chunkSize)
                System.arraycopy(inputData, i, chunk, 0, actualLength)
                
                val shape = longArrayOf(1, chunkSize.toLong())
                val inputTensor = OnnxTensor.createTensor(env, java.nio.FloatBuffer.wrap(chunk), shape)
                
                inputTensor.use {
                    session.run(mapOf("input" to inputTensor)).use { results ->
                        val outputTensor = results[0]
                        val outputValue = outputTensor.value
                        
                        val resultChunk = when {
                            outputValue is Array<*> && outputValue[0] is FloatArray -> {
                                outputValue[0] as FloatArray
                            }
                            outputValue is Array<*> && outputValue[0] is Array<*> && (outputValue[0] as Array<*>)[0] is FloatArray -> {
                                (outputValue[0] as Array<*>)[0] as FloatArray
                            }
                            else -> FloatArray(chunkSize)
                        }
                        
                        System.arraycopy(resultChunk, 0, outputData, i, actualLength)
                    }
                }
            }
        } finally {
            session.close()
        }
        return outputData
    }

    private fun normalize(data: FloatArray) {
        var maxVal = 0f
        for (sample in data) {
            val a = abs(sample)
            if (a > maxVal) maxVal = a
        }
        if (maxVal > 0) {
            val multiplier = 0.9f / maxVal
            for (i in data.indices) {
                data[i] *= multiplier
            }
        }
    }

    private fun saveToWav(data: FloatArray, sampleRate: Int, outputFile: File) {
        outputFile.parentFile?.mkdirs()
        
        val outputStream = FileOutputStream(outputFile)
        outputStream.write(ByteArray(44)) 
        
        val buffer = ByteBuffer.allocate(data.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (value in data) {
            val shortVal = (value.coerceIn(-1f, 1f) * 32767).toInt().toShort()
            buffer.putShort(shortVal)
        }
        outputStream.write(buffer.array())
        outputStream.close()
        
        writeWavHeader(outputFile, sampleRate, 1, 16)
    }

    private fun writeWavHeader(outputFile: File, sampleRate: Int, channels: Int, bitsPerSample: Int) {
        val totalAudioLength = outputFile.length() - 44
        val totalDataLength = totalAudioLength + 36
        val byteRate = sampleRate * channels * (bitsPerSample / 8)

        val header = ByteBuffer.allocate(44).apply {
            order(ByteOrder.LITTLE_ENDIAN)
            put("RIFF".toByteArray())
            putInt(totalDataLength.toInt())
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * (bitsPerSample / 8)).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray())
            putInt(totalAudioLength.toInt())
        }.array()

        val outputAccessor = RandomAccessFile(outputFile, "rw")
        outputAccessor.seek(0)
        outputAccessor.write(header)
        outputAccessor.close()
    }
}
