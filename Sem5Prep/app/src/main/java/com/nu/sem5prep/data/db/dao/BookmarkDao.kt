package com.nu.sem5prep.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nu.sem5prep.data.db.entities.Bookmark
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(b: Bookmark)

    @Query("DELETE FROM bookmarks WHERE itemId = :id")
    suspend fun remove(id: String)

    @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
    fun all(): Flow<List<Bookmark>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE itemId = :id)")
    suspend fun isBookmarked(id: String): Boolean
}
