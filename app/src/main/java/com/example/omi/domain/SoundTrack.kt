package com.example.omi.domain

//need to discuss this with leo and how hes outputting the separated audio tracks
data class SoundTrack(
    val id: String,
    val categoryScore: CategoryScore,
    //val audio___ : blank - need to see how leo is linking the files
    var volume: Float = 1.0f, // default 1.0, range 0.0 - 2.0
    var isMuted: Boolean = false // instead of just setting volume to 0 if ever unmuted it'll go back to og volume
)

//    val label: String,
//    val score: Float,
// change label and score  to category class and change everything
