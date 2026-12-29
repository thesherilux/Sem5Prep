package com.nu.sem5prep.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flashcard_reviews")
data class FlashcardReview(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val flashcardId: String,
    val grade: String,
    val reviewedAt: Long = System.currentTimeMillis(),
    val nextIntervalDays: Int
)
