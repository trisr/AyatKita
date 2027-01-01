package com.ayatkita.model

data class SurahListState(
    val isLoading: Boolean = true,
    val surahs: List<Surah> = emptyList(),
    val errorMessage: String? = null
)
