package com.example.dictionaryapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dictionaryapp.api.WordApi
import com.example.dictionaryapp.models.Word
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class WordViewModel : ViewModel() {
    private val _words = MutableStateFlow<List<Word>>(emptyList())
    val words: StateFlow<List<Word>> = _words

    private val _favorites = MutableStateFlow<List<Word>>(emptyList())
    val favorites: StateFlow<List<Word>> = _favorites

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    var searchQuery by mutableStateOf("")
        private set

    init {
        getAllWords()
    }

    private fun getAllWords() {
        viewModelScope.launch {
            try {
                val response = WordApi.RetrofitInstance.api.getAllWords()
                _words.value = response.words?.sortedBy { it.sorangan } ?: emptyList()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun searchingWords(query: String) {
        searchQuery = query
    }

    fun toggleFavorite(word: Word) {
        val currentFavorites = _favorites.value.toMutableList()
        if (currentFavorites.any { it.sorangan == word.sorangan }) {
            currentFavorites.removeAll { it.sorangan == word.sorangan }
        } else {
            currentFavorites.add(word)
        }
        _favorites.value = currentFavorites
    }
}
