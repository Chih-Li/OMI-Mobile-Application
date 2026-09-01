package com.example.omi.domain

// data class output from AudioClassSeparator's separateAudioClass function
data class AudioSeparationResult(
    val categoryScore: CategoryScore,
    val durationMs: Long
    // val path: Path ? needs some way to link to output audio file
)
