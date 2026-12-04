package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dictionary_words",
    indices = [
        Index(value = ["word"]),
        Index(value = ["level"]),
        Index(value = ["category"])
    ]
)
data class DictionaryWordEntity(
    @PrimaryKey
    val id: Int,
    val word: String,
    val pos: String,
    val level: String,
    val category: String,
    val arabic: String,
    val definition: String,
    val example: String,
    val isFavorite: Boolean = false,
    val isMastered: Boolean = false,
    val userNote: String = "",
    val lastViewedAt: Long = 0L
)