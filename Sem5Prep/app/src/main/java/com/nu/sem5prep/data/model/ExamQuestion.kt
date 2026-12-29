package com.nu.sem5prep.data.model

data class ExamQuestion(
    val id: String,
    val subjectCode: String,
    val type: String,
    val weeks: String,
    val question: String,
    val modelAnswer: String,
    val markingScheme: List<String> = emptyList()
)
