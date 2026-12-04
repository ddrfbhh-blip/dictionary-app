package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DictionaryWordDao {

    @Query("SELECT * FROM dictionary_words ORDER BY word COLLATE NOCASE ASC")
    fun observeAllWords(): Flow<List<DictionaryWordEntity>>

    @Query("SELECT * FROM dictionary_words WHERE id = :id LIMIT 1")
    fun observeWordById(id: Int): Flow<DictionaryWordEntity?>

    @Query("SELECT * FROM dictionary_words WHERE isFavorite = 1 ORDER BY word COLLATE NOCASE ASC")
    fun observeFavorites(): Flow<List<DictionaryWordEntity>>

    @Query("SELECT * FROM dictionary_words WHERE lastViewedAt > 0 ORDER BY lastViewedAt DESC LIMIT 40")
    fun observeRecentWords(): Flow<List<DictionaryWordEntity>>

    @Query("SELECT COUNT(*) FROM dictionary_words")
    suspend fun getWordCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(words: List<DictionaryWordEntity>)

    @Query("UPDATE dictionary_words SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Int, favorite: Boolean)

    @Query("UPDATE dictionary_words SET isMastered = :mastered WHERE id = :id")
    suspend fun setMastered(id: Int, mastered: Boolean)

    @Query("UPDATE dictionary_words SET userNote = :note WHERE id = :id")
    suspend fun updateUserNote(id: Int, note: String)

    @Query("UPDATE dictionary_words SET lastViewedAt = :timestamp WHERE id = :id")
    suspend fun markViewed(id: Int, timestamp: Long)
}