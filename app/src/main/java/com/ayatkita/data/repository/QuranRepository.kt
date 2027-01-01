package com.ayatkita.data.repository

import com.ayatkita.model.BookmarkAyah
import com.ayatkita.model.Surah
import com.ayatkita.model.SurahDetail
import kotlinx.coroutines.flow.Flow

interface QuranRepository {
    suspend fun getSurahs(forceRefresh: Boolean = false): List<Surah>
    suspend fun searchSurahs(query: String): List<Surah>
    suspend fun getSurahDetail(surahNumber: Int, forceRefresh: Boolean = false): SurahDetail
    fun observeBookmarks(): Flow<List<BookmarkAyah>>
    fun observeBookmarks(surahNumber: Int): Flow<List<BookmarkAyah>>
    suspend fun toggleBookmark(bookmark: BookmarkAyah)
}
