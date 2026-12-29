package com.nu.sem5prep.data.model

data class CourseOutline(
    val courseCode: String,
    val title: String,
    val creditHours: String,
    val duration: String,
    val description: String,
    val clos: List<CloItem> = emptyList(),
    val theoryWeeks: List<WeekOutline> = emptyList(),
    val labWeeks: List<WeekOutline> = emptyList(),
    val theoryWeightage: List<WeightageItem> = emptyList(),
    val labWeightage: List<WeightageItem> = emptyList(),
    val recommendedBooks: List<String> = emptyList()
)

data class CloItem(
    val no: String,
    val description: String
)

data class WeekOutline(
    val week: Int,
    val content: String
)

data class WeightageItem(
    val component: String,
    val weight: String
)
