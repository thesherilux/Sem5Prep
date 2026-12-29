package com.nu.sem5prep.data.model

data class QuizQuestion(
    val id: String,
    val subjectCode: String,
    val weekRange: String,
    val difficulty: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val week: Int = 0
)
