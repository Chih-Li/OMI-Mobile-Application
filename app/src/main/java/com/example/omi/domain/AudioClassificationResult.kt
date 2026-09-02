package com.example.omi.domain

data class AudioClassificationResult(
    val categories: List<CategoryScore>,    //contains all the category objects that are returned in the audio
    val durationMs: Long
) {
    fun sorted(): AudioClassificationResult {
        val sortedCategories = categories.sortedByDescending {it.score}
        return copy(categories = sortedCategories)
    }
}



