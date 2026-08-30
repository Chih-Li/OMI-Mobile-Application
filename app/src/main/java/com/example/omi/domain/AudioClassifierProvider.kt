package com.example.omi.domain
//interface used for classify method for ease of change between recorded and live implementation of yamnet

interface AudioClassifierProvider {
    fun classify(): AudioClassificationResult
}