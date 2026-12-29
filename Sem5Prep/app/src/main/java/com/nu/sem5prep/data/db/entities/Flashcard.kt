package com.nu.sem5prep.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey val id: String,
    val subjectCode: String,
    val front: String,
    val back: String,
    val note: String = "",
    val mastery: Int = 0,
    val nextReviewAt: Long = 0L,
    val bookmarked: Boolean = false
)
