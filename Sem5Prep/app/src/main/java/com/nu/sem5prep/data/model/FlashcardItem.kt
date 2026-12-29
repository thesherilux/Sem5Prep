package com.nu.sem5prep.data.model

data class FlashcardItem(
    val id: String,
    val subjectCode: String,
    val front: String,
    val back: String,
    val note: String = ""
)
