package com.nu.sem5prep.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.nu.sem5prep.data.db.entities.QuizResult
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizDao {
    @Insert
    suspend fun insert(result: QuizResult): Long

    @Query("SELECT * FROM quiz_results ORDER BY takenAt DESC")
    fun getAll(): Flow<List<QuizResult>>

    @Query("SELECT COUNT(*) FROM quiz_results")
    suspend fun count(): Int

    @Query("SELECT * FROM quiz_results WHERE subjectCode = :code ORDER BY takenAt DESC")
    fun bySubject(code: String): Flow<List<QuizResult>>

    @Query("DELETE FROM quiz_results")
    suspend fun deleteAll()
}
