package com.example.omi.domain

import android.content.ContextWrapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class DeepFilterNetLiveSeparatorTest {

    private lateinit var separator: DeepFilterNetLiveSeparator

    @Before
    fun setUp() {
        val fakeContext = ContextWrapper(null)
        separator = DeepFilterNetLiveSeparator(
            context = fakeContext,
            modelAssetPath = "dpdfnet8.onnx",
            sampleRate = 16000
        )
    }

    @Test
    fun testSampleRateAndFrameLengthDefaults() {
        assertEquals(16000, separator.sampleRate)
        assertEquals(160, separator.frameLengthSamples)
        assertNull("speechPcmBuffer should be null before initialise()", separator.speechPcmBuffer)
        assertNull("backgroundPcmBuffer should be null before initialise()", separator.backgroundPcmBuffer)
    }

    @Test
    fun testProcessFrameUninitialisedDoesNotCrash() {
        val numSamples = 160
        val inputBuffer = ByteBuffer.allocateDirect(numSamples * 2).apply {
            order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until numSamples) {
                putShort((i * 10).toShort())
            }
            flip()
        }

        val initialPosition = inputBuffer.position()
        val initialRemaining = inputBuffer.remaining()

        separator.processFrame(inputBuffer)

        assertEquals("Input buffer position should remain unchanged", initialPosition, inputBuffer.position())
        assertEquals("Input buffer remaining should remain unchanged", initialRemaining, inputBuffer.remaining())
        assertNull("speechPcmBuffer should remain null if denoiser is uninitialised", separator.speechPcmBuffer)
        assertNull("backgroundPcmBuffer should remain null if denoiser is uninitialised", separator.backgroundPcmBuffer)
    }

    @Test
    fun testNonDestructiveRawBufferRead() {
        val numSamples = 160
        val inputBuffer = ByteBuffer.allocateDirect(numSamples * 2).apply {
            order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until numSamples) {
                putShort(1000.toShort())
            }
            flip()
        }

        val startPos = inputBuffer.position()
        val startRem = inputBuffer.remaining()

        separator.processFrame(inputBuffer)

        assertEquals("Input raw buffer position must remain untouched", startPos, inputBuffer.position())
        assertEquals("Input raw buffer remaining must remain untouched", startRem, inputBuffer.remaining())
    }

    @Test
    fun testBufferInstancesAreDistinct() {
        val numSamples = 160
        val inputBuffer = ByteBuffer.allocateDirect(numSamples * 2).apply {
            order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until numSamples) {
                putShort((i * 50).toShort())
            }
            flip()
        }

        separator.processFrame(inputBuffer)

        val speechBuf = separator.speechPcmBuffer
        if (speechBuf != null) {
            assertNotSame("speechPcmBuffer must be a separate instance from inputBuffer", inputBuffer, speechBuf)
            assertEquals(numSamples * 2, speechBuf.capacity())
        }

        val noiseBuf = separator.backgroundPcmBuffer
        if (noiseBuf != null) {
            assertNotSame("backgroundPcmBuffer must be a separate instance from inputBuffer", inputBuffer, noiseBuf)
            assertEquals(numSamples * 2, noiseBuf.capacity())
        }
    }

    @Test
    fun testGetMixedFrameUninitialisedReturnsNull() {
        val mixedFrame = separator.getMixedFrame(speechGain = 1.0f, noiseGain = 0.5f)
        assertNull("getMixedFrame should return null when uninitialised", mixedFrame)
    }

    @Test
    fun testResetStateAndCloseClean() {
        separator.resetState()
        separator.setAttenuationLimit(25.0f)
        separator.close()

        assertNull("speechPcmBuffer should be null after close()", separator.speechPcmBuffer)
        assertNull("backgroundPcmBuffer should be null after close()", separator.backgroundPcmBuffer)
    }
}
