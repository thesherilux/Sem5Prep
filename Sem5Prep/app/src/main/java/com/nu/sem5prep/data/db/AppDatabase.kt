package com.nu.sem5prep.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.nu.sem5prep.data.db.dao.BookmarkDao
import com.nu.sem5prep.data.db.dao.FlashcardDao
import com.nu.sem5prep.data.db.dao.QuizDao
import com.nu.sem5prep.data.db.dao.SubjectDao
import com.nu.sem5prep.data.db.entities.Bookmark
import com.nu.sem5prep.data.db.entities.Flashcard
import com.nu.sem5prep.data.db.entities.FlashcardReview
import com.nu.sem5prep.data.db.entities.QuizResult
import com.nu.sem5prep.data.db.entities.Subject

@Database(
    entities = [
        Subject::class,
        QuizResult::class,
        Flashcard::class,
        Bookmark::class,
        FlashcardReview::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun quizDao(): QuizDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun bookmarkDao(): BookmarkDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sem5prep.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
