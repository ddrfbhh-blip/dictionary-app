package com.example.data.repository

import android.content.Context
import com.example.data.local.DictionaryWordDao
import com.example.data.local.DictionaryWordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class DictionaryRepository(
    private val dao: DictionaryWordDao
) {
    private val seedMutex = Mutex()

    fun observeAllWords(): Flow<List<DictionaryWordEntity>> = dao.observeAllWords()

    fun observeWordById(id: Int): Flow<DictionaryWordEntity?> = dao.observeWordById(id)

    fun observeFavorites(): Flow<List<DictionaryWordEntity>> = dao.observeFavorites()

    fun observeRecentWords(): Flow<List<DictionaryWordEntity>> = dao.observeRecentWords()

    suspend fun ensureSeeded(context: Context) {
        seedMutex.withLock {
            if (dao.getWordCount() >= EXPECTED_WORD_COUNT) return
            val entries = withContext(Dispatchers.IO) {
                parseAssetDictionary(context)
            }
            if (entries.isNotEmpty()) {
                dao.insertAll(entries)
            }
        }
    }

    suspend fun toggleFavorite(id: Int, currentlyFavorite: Boolean) {
        dao.setFavorite(id, !currentlyFavorite)
    }

    suspend fun toggleMastered(id: Int, currentlyMastered: Boolean) {
        dao.setMastered(id, !currentlyMastered)
    }

    suspend fun setMastered(id: Int, mastered: Boolean) {
        dao.setMastered(id, mastered)
    }

    suspend fun saveUserNote(id: Int, note: String) {
        dao.updateUserNote(id, note)
    }

    suspend fun markViewed(id: Int) {
        dao.markViewed(id, System.currentTimeMillis())
    }

    companion object {
        const val EXPECTED_WORD_COUNT = 2000

        fun parseAssetDictionary(context: Context): List<DictionaryWordEntity> {
            val list = ArrayList<DictionaryWordEntity>(EXPECTED_WORD_COUNT)
            context.assets.open("dictionary_2000.tsv").use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    var index = 1
                    reader.forEachLine { rawLine ->
                        val line = rawLine.trim()
                        if (line.isNotEmpty()) {
                            val parts = line.split('|')
                            if (parts.size >= 7) {
                                list.add(
                                    DictionaryWordEntity(
                                        id = index++,
                                        word = parts[0].trim(),
                                        pos = parts[1].trim(),
                                        level = parts[2].trim(),
                                        category = parts[3].trim(),
                                        arabic = parts[4].trim(),
                                        definition = parts[5].trim(),
                                        example = parts[6].trim()
                                    )
                                )
                            }
                        }
                    }
                }
            }
            return list
        }
    }
}