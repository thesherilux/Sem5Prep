package com.nu.sem5prep.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quiz_results")
data class QuizResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectCode: String,
    val weekRange: String,
    val score: Int,
    val total: Int,
    val accuracy: Float,
    val takenAt: Long = System.currentTimeMillis(),
    val wrongQuestionIds: String = ""
)
