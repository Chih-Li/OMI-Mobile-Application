package com.example.omi.domain
import java.io.File

// Interface used for audio class separation

interface AudioClassSeparator {

    fun separateAudioClasses(sourceFile: File, categoryScores: List<CategoryScore>): MutableList<SoundTrack>
        // Takes as input an audio file and an audio class
        // Returns the separated audio streams as a MutableList of SoundTracks

}