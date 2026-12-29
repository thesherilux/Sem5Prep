package com.nu.sem5prep.data.model

data class KbEntry(
    val id: String,
    val subjectCode: String,
    val title: String,
    val content: String,
    val tags: List<String> = emptyList(),
    val followUps: List<String> = emptyList()
)
