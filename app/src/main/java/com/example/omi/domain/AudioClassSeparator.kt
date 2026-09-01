package com.example.omi.domain

// Interface used for audio class separation

interface AudioClassSeparator {

    fun separateAudioClass(): AudioSeparationResult
    // Takes as input an audio file and an audio class
    // Returns the separated audio class as audio data

}