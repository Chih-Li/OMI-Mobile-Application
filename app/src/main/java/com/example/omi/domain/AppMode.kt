package com.example.omi.domain

// Which version of the app is showing
// RECORDED VERSION - records audio using Yamnet, Audiosep on server, per sound sliders
// LIVE - Live Monitoring using DeepFilterNet with Speech and background noise only

enum class AppMode { RECORDED, LIVE }