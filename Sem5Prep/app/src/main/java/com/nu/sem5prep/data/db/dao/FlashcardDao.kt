package com.nu.sem5prep.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nu.sem5prep.data.db.entities.Flashcard
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards WHERE subjectCode = :code")
    fun bySubject(code: String): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE nextReviewAt <= :now ORDER BY nextReviewAt ASC")
    fun due(now: Long = System.currentTimeMillis()): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE bookmarked = 1")
    fun bookmarked(): Flow<List<Flashcard>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<Flashcard>)

    @Query("UPDATE flashcards SET mastery = :m, nextReviewAt = :next, bookmarked = :bm WHERE id = :id")
    suspend fun updateReview(id: String, m: Int, next: Long, bm: Boolean)
}
