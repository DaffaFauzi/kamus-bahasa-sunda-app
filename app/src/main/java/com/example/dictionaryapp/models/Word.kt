package com.example.dictionaryapp.models

data class WordResponse(
    val words: List<Word>?
)

data class Word(
   val sorangan: String,
    val bindo: String
)
