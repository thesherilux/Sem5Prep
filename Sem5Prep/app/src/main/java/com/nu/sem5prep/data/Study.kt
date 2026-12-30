package com.nu.sem5prep.data

import android.content.Context
import java.time.LocalDate

data class Topic(val code: String, val week: Int, val text: String) {
    val id get() = "$code#$week"
}

object Study {
    private fun p(c: Context) = c.getSharedPreferences("study", Context.MODE_PRIVATE)
    private fun today() = LocalDate.now().toEpochDay()

    // Topic id -> day it was ticked
    fun studied(c: Context): Map<String, String> =
        p(c).all.filterKeys { it.startsWith("s:") }.map { it.key.drop(2) to it.value.toString() }.toMap()

    fun setStudied(c: Context, id: String, done: Boolean) = p(c).edit().apply {
        if (done) putString("s:$id", LocalDate.now().toString()) else remove("s:$id")
    }.apply()

    // Even daily load that still finishes every course before its paper.
    fun plan(topics: List<Topic>, studied: Map<String, String>): List<Topic> {
        val now = LocalDate.now().toString()
        val queue = mutableListOf<Topic>()
        var quota = 0
        Datesheet.all.filter { !it.lab && it.daysAway() > 0 }.forEach { exam ->
            queue += topics.filter { it.code == exam.code && (studied[it.id] ?: now) == now }
            quota = maxOf(quota, Math.ceil(queue.size / exam.daysAway().toDouble()).toInt())
        }
        return queue.take(quota)
    }

    fun missed(c: Context): Set<String> = p(c).getStringSet("missed", emptySet())!!.toSet()

    fun answered(c: Context, id: String, correct: Boolean) =
        p(c).edit().putStringSet("missed", if (correct) missed(c) - id else missed(c) + id).apply()

    // One-time import of mistakes saved by the old version
    fun seedMissed(c: Context, ids: List<String>) {
        if (ids.isEmpty() || p(c).getBoolean("seeded", false)) return
        p(c).edit().putStringSet("missed", missed(c) + ids.filter { it.isNotBlank() })
            .putBoolean("seeded", true).apply()
    }

    private fun card(c: Context, id: String) =
        p(c).getString("c:$id", null)?.split(",")?.map { it.toLong() } ?: listOf(0L, 0L)

    fun isDue(c: Context, id: String) = card(c, id)[1] <= today()

    // Leitner boxes: 1, 3, 7, 14, 30 days, pulled in so each card returns before the paper.
    fun grade(c: Context, id: String, code: String, known: Boolean) {
        if (known && !isDue(c, id)) return
        val box = card(c, id)[0].toInt()
        var due = today() + if (known) listOf(1, 3, 7, 14, 30)[minOf(box, 4)] else 0
        val exam = if (code.endsWith("-LAB", ignoreCase = true)) Datesheet.lab(code.dropLast(4)) else Datesheet.theory(code)
        val eve = exam?.date?.toEpochDay()?.minus(1)
        if (eve != null && eve > today()) due = minOf(due, eve)
        p(c).edit().putString("c:$id", "${if (known) box + 1 else 0},$due").apply()
    }
}
