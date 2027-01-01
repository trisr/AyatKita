package com.ayatkita.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ayatkita.data.repository.SurahListStore
import com.ayatkita.model.SurahListState
import kotlinx.coroutines.flow.StateFlow

class SurahListViewModel(
    private val store: SurahListStore
) : ViewModel() {
    val uiState: StateFlow<SurahListState> = store.state

    init {
        store.loadIfNeeded()
    }

    companion object {
        fun factory(store: SurahListStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SurahListViewModel(store) as T
                }
            }
    }
}
