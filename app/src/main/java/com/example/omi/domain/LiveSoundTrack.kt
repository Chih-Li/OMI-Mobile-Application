package com.example.omi.domain

import com.example.omi.LiveAudioPlayer

data class LiveSoundTrack (
    val label: String,
    val audioPlayback: LiveAudioPlayer,
    val volume: Float = 1.0f, // default 1.0, range 0.0 - 1.0, exoplayer cant go more than 1
    val isMuted: Boolean = false // instead of just setting volume to 0 if ever unmuted it'll go back to og volume
)