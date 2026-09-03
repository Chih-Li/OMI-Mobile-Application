package com.example.omi.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

// SpeechSeparatorTest FILE BUILT WITH ASSISTANCE FROM AI

class SpeechSeparatorTest {

    private lateinit var speechSeparator: SpeechSeparator
    private val testAudioDir = "src/androidTest/wave test files"
    private val outputFilePath = "src/audio/stream0.wav"

    @Before
    fun setUp() {
        val modelFile = File("src/main/assets/speech_separator.onnx")
        val outputFile = File(outputFilePath)
        // Ensure the output directory exists
        outputFile.parentFile?.mkdirs()
        
        speechSeparator = SpeechSeparator(modelFile, outputFile)
    }

    @Test
    fun separateAudioClasses_busyRestaurant_returnsSpeechTrack() {
        val sourceFile = File("$testAudioDir/busy_restaurant_sound.wav")
        assertTrue("Test file should exist: ${sourceFile.absolutePath}", sourceFile.exists())

        val result = speechSeparator.separateAudioClasses(sourceFile, emptyList())

        assertSpeechResult(result)
    }

    @Test
    fun separateAudioClasses_spongebobMovie_returnsSpeechTrack() {
        val sourceFile = File("$testAudioDir/spongebob_movie.wav")
        assertTrue("Test file should exist: ${sourceFile.absolutePath}", sourceFile.exists())

        val result = speechSeparator.separateAudioClasses(sourceFile, emptyList())

        assertSpeechResult(result)
    }

    @Test
    fun separateAudioClasses_startlinkAd_returnsSpeechTrack() {
        val sourceFile = File("$testAudioDir/startlink ad sound.wav")
        assertTrue("Test file should exist: ${sourceFile.absolutePath}", sourceFile.exists())

        val result = speechSeparator.separateAudioClasses(sourceFile, emptyList())

        assertSpeechResult(result)
    }

    private fun assertSpeechResult(result: MutableList<SoundTrack>) {
        assertEquals(1, result.size)
        assertEquals("0", result[0].id)
        assertEquals("Speech", result[0].categoryScore.label)
        assertEquals(1.0f, result[0].categoryScore.score)

        // Check if output file was created
        val outputFile = File(outputFilePath)
        assertTrue("Output file should be created: ${outputFile.absolutePath}", outputFile.exists())
        assertTrue("Output file should not be empty", outputFile.length() > 44)
    }
}
