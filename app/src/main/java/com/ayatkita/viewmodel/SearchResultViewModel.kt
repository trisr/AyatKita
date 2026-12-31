package com.ayatkita.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ayatkita.data.repository.QuranRepository
import com.ayatkita.model.Surah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchResultUiState(
    val isLoading: Boolean = true,
    val results: List<Surah> = emptyList(),
    val errorMessage: String? = null
)

class SearchResultViewModel(
    private val repository: QuranRepository,
    private val query: String
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchResultUiState())
    val uiState: StateFlow<SearchResultUiState> = _uiState.asStateFlow()

    init {
        search()
    }

    private fun search() {
        viewModelScope.launch {
            runCatching { repository.searchSurahs(query) }
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            results = results,
                            errorMessage = if (results.isEmpty()) {
                                "Surah tidak ditemukan."
                            } else {
                                null
                            }
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Gagal mencari surah. Periksa koneksi internet Anda."
                        )
                    }
                }
        }
    }

    companion object {
        fun factory(
            repository: QuranRepository,
            query: String
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SearchResultViewModel(repository, query) as T
                }
            }
    }
}
