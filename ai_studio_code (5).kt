package com.example.ui.dictionary

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DictionaryWordEntity
import com.example.data.repository.DictionaryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class DictionaryUiState(
    val isSeeding: Boolean = true,
    val totalCount: Int = 0,
    val masteredCount: Int = 0,
    val favoriteCount: Int = 0,
    val filteredWords: List<DictionaryWordEntity> = emptyList(),
    val allWords: List<DictionaryWordEntity> = emptyList(),
    val favoriteWords: List<DictionaryWordEntity> = emptyList(),
    val recentWords: List<DictionaryWordEntity> = emptyList(),
    val wordOfTheDay: DictionaryWordEntity? = null,
    val searchQuery: String = "",
    val selectedLevel: String = "ALL",
    val selectedCategory: String = "All",
    val selectedLetter: String = "ALL",
    val availableCategories: List<String> = emptyList()
)

class DictionaryViewModel(
    private val repository: DictionaryRepository,
    appContext: Context
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val selectedLevelFlow = MutableStateFlow("ALL")
    private val selectedCategoryFlow = MutableStateFlow("All")
    private val selectedLetterFlow = MutableStateFlow("ALL")

    init {
        viewModelScope.launch {
            repository.ensureSeeded(appContext)
        }
    }

    val uiState: StateFlow<DictionaryUiState> = combine(
        repository.observeAllWords(),
        repository.observeFavorites(),
        repository.observeRecentWords(),
        searchQueryFlow,
        selectedLevelFlow,
        selectedCategoryFlow,
        selectedLetterFlow
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val allWords = args[0] as List<DictionaryWordEntity>
        @Suppress("UNCHECKED_CAST")
        val favorites = args[1] as List<DictionaryWordEntity>
        @Suppress("UNCHECKED_CAST")
        val recent = args[2] as List<DictionaryWordEntity>
        val query = args[3] as String
        val level = args[4] as String
        val category = args[5] as String
        val letter = args[6] as String

        val q = query.trim().lowercase()
        val filtered = allWords.asSequence()
            .filter { level == "ALL" || it.level == level }
            .filter { category == "All" || it.category == category }
            .filter { letter == "ALL" || it.word.startsWith(letter, ignoreCase = true) }
            .filter { entry ->
                if (q.isEmpty()) true
                else entry.word.lowercase().contains(q) ||
                    entry.arabic.contains(q) ||
                    entry.definition.lowercase().contains(q)
            }
            .let { seq ->
                if (q.isEmpty()) seq.toList()
                else seq.sortedWith(
                    compareByDescending<DictionaryWordEntity> { it.word.lowercase() == q }
                        .thenByDescending { it.word.lowercase().startsWith(q) }
                        .thenBy { it.word.lowercase() }
                ).toList()
            }

        val dailyWord = if (allWords.isNotEmpty()) {
            val dayIndex = (TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis()) % allWords.size).toInt()
            allWords[dayIndex]
        } else {
            null
        }

        val categories = if (allWords.isEmpty()) {
            emptyList()
        } else {
            listOf("All") + allWords.map { it.category }.distinct().sorted()
        }

        DictionaryUiState(
            isSeeding = allWords.isEmpty(),
            totalCount = allWords.size,
            masteredCount = allWords.count { it.isMastered },
            favoriteCount = favorites.size,
            filteredWords = filtered,
            allWords = allWords,
            favoriteWords = favorites,
            recentWords = recent,
            wordOfTheDay = dailyWord,
            searchQuery = query,
            selectedLevel = level,
            selectedCategory = category,
            selectedLetter = letter,
            availableCategories = categories
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DictionaryUiState()
    )

    fun updateSearchQuery(query: String) { searchQueryFlow.value = query }
    fun selectLevel(level: String) { selectedLevelFlow.value = level }
    fun selectCategory(category: String) { selectedCategoryFlow.value = category }
    fun selectLetter(letter: String) { selectedLetterFlow.value = letter }

    fun clearFilters() {
        searchQueryFlow.value = ""
        selectedLevelFlow.value = "ALL"
        selectedCategoryFlow.value = "All"
        selectedLetterFlow.value = "ALL"
    }

    fun toggleFavorite(word: DictionaryWordEntity) {
        viewModelScope.launch { repository.toggleFavorite(word.id, word.isFavorite) }
    }

    fun toggleMastered(word: DictionaryWordEntity) {
        viewModelScope.launch { repository.toggleMastered(word.id, word.isMastered) }
    }

    fun saveNote(wordId: Int, note: String) {
        viewModelScope.launch { repository.saveUserNote(wordId, note) }
    }

    fun markViewed(wordId: Int) {
        viewModelScope.launch { repository.markViewed(wordId) }
    }

    class Factory(
        private val repository: DictionaryRepository,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DictionaryViewModel(repository, appContext.applicationContext) as T
        }
    }
}