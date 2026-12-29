package com.nu.sem5prep.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class ExamCountdownConfig(
    val label: String,
    val isoDate: String
)

data class StudyStreak(
    val count: Int,
    val lastDateIso: String
)

object SettingsDataStore {
    val THEME_KEY = stringPreferencesKey("theme_mode")
    val RANGE_KEY = stringPreferencesKey("week_range")
    val EXAM_LABEL_KEY = stringPreferencesKey("exam_label")
    val EXAM_DATE_KEY = stringPreferencesKey("exam_date_iso")
    val STREAK_COUNT_KEY = intPreferencesKey("streak_count")
    val LAST_STUDY_DATE_KEY = stringPreferencesKey("last_study_date_iso")

    fun themeFlow(ctx: Context): Flow<String> =
        ctx.dataStore.data.map { prefs -> prefs[THEME_KEY] ?: "system" }

    suspend fun setTheme(ctx: Context, theme: String) {
        ctx.dataStore.edit { prefs -> prefs[THEME_KEY] = theme }
    }

    fun weekRangeFlow(ctx: Context): Flow<String> =
        ctx.dataStore.data.map { prefs -> prefs[RANGE_KEY] ?: "all" }

    suspend fun setWeekRange(ctx: Context, range: String) {
        ctx.dataStore.edit { prefs -> prefs[RANGE_KEY] = range }
    }

    fun examCountdownFlow(ctx: Context): Flow<ExamCountdownConfig> =
        ctx.dataStore.data.map { prefs ->
            ExamCountdownConfig(
                label = prefs[EXAM_LABEL_KEY] ?: "Midterm Exams",
                isoDate = prefs[EXAM_DATE_KEY] ?: ""
            )
        }

    suspend fun setExamCountdown(ctx: Context, label: String, isoDate: String) {
        ctx.dataStore.edit { prefs ->
            prefs[EXAM_LABEL_KEY] = label.trim().ifEmpty { "Exams" }
            prefs[EXAM_DATE_KEY] = isoDate.trim()
        }
    }

    fun studyStreakFlow(ctx: Context): Flow<StudyStreak> =
        ctx.dataStore.data.map { prefs ->
            StudyStreak(
                count = prefs[STREAK_COUNT_KEY] ?: 0,
                lastDateIso = prefs[LAST_STUDY_DATE_KEY] ?: ""
            )
        }

    suspend fun recordStudyActivity(ctx: Context) {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val todayIso = today.toString()
        val yesterdayIso = yesterday.toString()

        ctx.dataStore.edit { prefs ->
            val lastIso = prefs[LAST_STUDY_DATE_KEY] ?: ""
            val currentCount = prefs[STREAK_COUNT_KEY] ?: 0
            if (lastIso == todayIso) {
                return@edit
            }
            val nextCount = if (lastIso == yesterdayIso) currentCount + 1 else 1
            prefs[STREAK_COUNT_KEY] = nextCount
            prefs[LAST_STUDY_DATE_KEY] = todayIso
        }
    }
}
