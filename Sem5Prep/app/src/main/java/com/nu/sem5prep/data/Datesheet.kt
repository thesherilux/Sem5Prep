package com.nu.sem5prep.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// Fall-26 final datesheet (revised dates). Exams fall in Jan/Feb 2027.
data class Exam(val code: String, val date: LocalDate, val time: String, val lab: Boolean = false) {
    fun whenText(): String = date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)) + ", " + time
    fun daysAway(): Long = ChronoUnit.DAYS.between(LocalDate.now(), date)
    fun awayText(): String = when (val d = daysAway()) {
        0L -> "Today"
        1L -> "Tomorrow"
        else -> if (d > 0) "In $d days" else "Done"
    }
}

object Datesheet {
    private const val AM = "09:00–12:00"
    private const val PM = "13:00–16:00"
    private const val LAB = "13:00–15:00"
    private fun jan(d: Int) = LocalDate.of(2027, 1, d)
    private fun feb(d: Int) = LocalDate.of(2027, 2, d)

    val all = listOf(
        Exam("GEN-121", jan(20), AM),
        Exam("GEN-128", jan(23), AM),
        Exam("CDC-333", jan(25), PM),
        Exam("CCC-352", jan(27), AM),
        Exam("CDC-353", jan(30), AM),
        Exam("CDE-371", feb(3), AM),
        Exam("CDE-315", feb(8), AM),
        Exam("CCC-352", feb(9), LAB, true),
        Exam("CDE-371", feb(10), LAB, true),
        Exam("CDE-315", feb(11), LAB, true)
    )

    fun theory(code: String) = all.find { !it.lab && it.code.equals(code, true) }
    fun lab(code: String) = all.find { it.lab && it.code.equals(code, true) }
}
