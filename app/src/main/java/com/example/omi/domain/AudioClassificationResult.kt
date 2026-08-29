package com.example.omi.domain

data class AudioClassificationResult(
    val categories: List<CategoryScore>,    //contains all the category objects that are returned in the audio
    val durationMs: Long
)

fun get_sorted_result(input: AudioClassificationResult):AudioClassificationResult{
    val sortedCategories = input.categories.sortedByDescending {it.score}
    return input.copy(categories = sortedCategories)
}