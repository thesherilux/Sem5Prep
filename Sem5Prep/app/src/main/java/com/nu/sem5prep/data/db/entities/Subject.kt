package com.nu.sem5prep.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey val code: String,
    val name: String,
    val theoryCr: Int,
    val labCr: Int,
    val midtermWeeks: String = "1-8",
    val finalWeeks: String = "10-17",
    val masteryPercent: Int = 0
)
