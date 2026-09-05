package com.example.omi.domain

import java.io.File

data class SoundTrack(
    val id: String,
    val categoryScore: CategoryScore, //holds label and score
    val audio : File, //need to determine where we're storing files after Leo's part to connect it
    var volume: Float = 1.0f, // default 1.0, range 0.0 - 1.0, exoplayer cant go more than 1
    var isMuted: Boolean = false // instead of just setting volume to 0 if ever unmuted it'll go back to og volume
)