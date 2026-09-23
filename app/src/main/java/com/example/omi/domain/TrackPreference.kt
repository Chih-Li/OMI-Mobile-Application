package com.example.omi.domain

// Track Preference class used by User Preference
data class TrackPreference(
    val label: String,
    val volume: Float,
    val isMuted: Boolean
)
