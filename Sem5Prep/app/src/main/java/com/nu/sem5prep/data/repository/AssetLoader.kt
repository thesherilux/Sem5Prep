package com.nu.sem5prep.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.nu.sem5prep.data.model.Course
import com.nu.sem5prep.data.model.CourseOutline
import com.nu.sem5prep.data.model.ExamQuestion
import com.nu.sem5prep.data.model.FlashcardItem
import com.nu.sem5prep.data.model.KbEntry
import com.nu.sem5prep.data.model.QuizQuestion

object AssetLoader {
    private val gson = Gson()

    private fun readAsset(ctx: Context, fileName: String): String =
        ctx.assets.open(fileName).bufferedReader().use { it.readText() }

    fun loadCourses(ctx: Context): List<Course> {
        val type = object : TypeToken<List<Course>>() {}.type
        return gson.fromJson(readAsset(ctx, "courses.json"), type) ?: emptyList()
    }

    fun loadOutlines(ctx: Context): List<CourseOutline> {
        val type = object : TypeToken<List<CourseOutline>>() {}.type
        return gson.fromJson(readAsset(ctx, "outlines.json"), type) ?: emptyList()
    }

    fun loadQuizzes(ctx: Context): List<QuizQuestion> {
        val type = object : TypeToken<List<QuizQuestion>>() {}.type
        return gson.fromJson(readAsset(ctx, "quizzes.json"), type) ?: emptyList()
    }

    fun loadFlashcards(ctx: Context): List<FlashcardItem> {
        val type = object : TypeToken<List<FlashcardItem>>() {}.type
        return gson.fromJson(readAsset(ctx, "flashcards.json"), type) ?: emptyList()
    }

    fun loadExamQuestions(ctx: Context): List<ExamQuestion> {
        val type = object : TypeToken<List<ExamQuestion>>() {}.type
        return gson.fromJson(readAsset(ctx, "questions.json"), type) ?: emptyList()
    }

    fun loadKnowledgeBase(ctx: Context): List<KbEntry> {
        val type = object : TypeToken<List<KbEntry>>() {}.type
        return gson.fromJson(readAsset(ctx, "kb.json"), type) ?: emptyList()
    }
}
