package com.ayatkita.data.repository

import com.ayatkita.model.SurahListState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SurahListStore(
    private val repository: QuranRepository,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(SurahListState())
    val state: StateFlow<SurahListState> = _state.asStateFlow()

    @Volatile
    private var hasLoaded = false
    private var isLoading = false

    @Synchronized
    fun loadIfNeeded() {
        if (hasLoaded || isLoading) return
        isLoading = true
        _state.update { it.copy(isLoading = true, errorMessage = null) }

        scope.launch {
            runCatching { repository.getSurahs() }
                .onSuccess { surahs ->
                    hasLoaded = true
                    _state.value = SurahListState(
                        isLoading = false,
                        surahs = surahs
                    )
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Gagal memuat daftar surah. Periksa koneksi internet Anda."
                        )
                    }
                }
            isLoading = false
        }
    }
}
