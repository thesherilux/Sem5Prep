package com.nu.sem5prep.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nu.sem5prep.data.db.entities.Subject
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects")
    fun getAll(): Flow<List<Subject>>

    @Query("SELECT * FROM subjects WHERE code = :code")
    suspend fun getByCode(code: String): Subject?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<Subject>)

    @Query("UPDATE subjects SET masteryPercent = :pct WHERE code = :code")
    suspend fun updateMastery(code: String, pct: Int)
}
