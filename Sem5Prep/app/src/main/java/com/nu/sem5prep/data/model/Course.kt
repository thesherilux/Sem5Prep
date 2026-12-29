package com.nu.sem5prep.data.model

data class Course(
    val code: String,
    val name: String,
    val theoryCr: Int,
    val labCr: Int,
    val midtermWeeks: String,
    val finalWeeks: String,
    val topics: List<String>
)
