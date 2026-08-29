package com.example.omi.domain

data class CategoryScore(
    val label: String,  //label returned
    val score: Float    //confidence score of label
)

//is_significant method returns true if score over _____ else false
//yamnet >0.5 = significant, 0.2-0.5 = secondary/audible background, 0.05-0.19 = brief transient and not noticeable

fun is_significant(label: CategoryScore): Boolean{ //returns true if sound is significant
    return label.score >= 0.5
}

fun is_secondary(label: CategoryScore): Boolean{  //returns true if sound is secondary
    if (label.score >= 0.2 && label.score <= 0.49) {return true}
    else return false
}

fun is_insignificant(label: CategoryScore): Boolean{
    if (label.score <= 0.19) {return true}
    else return false
}

