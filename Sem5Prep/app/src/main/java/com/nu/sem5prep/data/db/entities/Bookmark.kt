package com.nu.sem5prep.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class Bookmark(
    @PrimaryKey val itemId: String,
    val type: String,
    val subjectCode: String,
    val savedAt: Long = System.currentTimeMillis()
)
