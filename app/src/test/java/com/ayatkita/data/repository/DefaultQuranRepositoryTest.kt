package com.ayatkita.data.repository

import com.ayatkita.data.api.*
import com.ayatkita.data.local.BookmarkAyahEntity
import com.ayatkita.data.local.BookmarkDao
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultQuranRepositoryTest {
    @Test
    fun cachesListUntilRefresh() = runBlocking {
        val api = FakeApi()
        val repository = DefaultQuranRepository(api, FakeBookmarks())
        repository.getSurahs()
        repository.getSurahs()
        assertEquals(1, api.listCalls)
        repository.getSurahs(forceRefresh = true)
        assertEquals(2, api.listCalls)
    }

    @Test
    fun sharesConcurrentDetailRequestsAndRefreshes() = runBlocking {
        val api = FakeApi()
        val repository = DefaultQuranRepository(api, FakeBookmarks())
        (1..5).map { async { repository.getSurahDetail(1) } }.awaitAll()
        assertEquals(1, api.detailCalls)
        repository.getSurahDetail(1, forceRefresh = true)
        assertEquals(2, api.detailCalls)
    }

    @Test
    fun evictsLeastRecentlyUsedDetail() = runBlocking {
        val api = FakeApi()
        val repository = DefaultQuranRepository(api, FakeBookmarks())
        (1..12).forEach { repository.getSurahDetail(it) }
        repository.getSurahDetail(1)
        repository.getSurahDetail(13)
        repository.getSurahDetail(1)
        assertEquals(13, api.detailCalls)
        repository.getSurahDetail(2)
        assertEquals(14, api.detailCalls)
    }

    private class FakeApi : QuranApiService {
        var listCalls = 0
        var detailCalls = 0
        override suspend fun getSurahs(): ApiResponse<List<SurahDto>> {
            listCalls++
            return ApiResponse(200, "", emptyList())
        }
        override suspend fun getSurah(surahNumber: Int): ApiResponse<SurahDetailDto> {
            detailCalls++
            delay(5)
            return ApiResponse(200, "", SurahDetailDto(surahNumber, "", "", 0, "", "", ayat = emptyList()))
        }
        override suspend fun searchVector(request: VectorSearchRequest): VectorSearchResponse = error("Unused")
    }

    private class FakeBookmarks : BookmarkDao {
        override fun observeBookmarks(): Flow<List<BookmarkAyahEntity>> = flowOf(emptyList())
        override fun observeBookmarksForSurah(surahNumber: Int): Flow<List<BookmarkAyahEntity>> = flowOf(emptyList())
        override suspend fun insert(entity: BookmarkAyahEntity) = Unit
        override suspend fun delete(surahNumber: Int, ayahNumber: Int) = Unit
        override suspend fun isBookmarked(surahNumber: Int, ayahNumber: Int) = false
    }
}
