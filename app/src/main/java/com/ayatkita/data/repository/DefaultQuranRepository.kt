package com.ayatkita.data.repository

import com.ayatkita.data.api.QuranApiService
import com.ayatkita.data.api.SurahDetailDto
import com.ayatkita.data.api.SurahDto
import com.ayatkita.data.api.VectorSearchRequest
import com.ayatkita.data.local.BookmarkAyahEntity
import com.ayatkita.data.local.BookmarkDao
import com.ayatkita.model.Ayah
import com.ayatkita.model.BookmarkAyah
import com.ayatkita.model.ReciterAudio
import com.ayatkita.model.Surah
import com.ayatkita.model.SurahDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DefaultQuranRepository(
    private val api: QuranApiService,
    private val bookmarkDao: BookmarkDao
) : QuranRepository {

    private val listMutex = Mutex()
    private var cachedSurahs: List<Surah>? = null
    private val detailMutexes = Array(115) { Mutex() }
    private val detailCache = LinkedHashMap<Int, SurahDetail>(16, 0.75f, true)

    override suspend fun getSurahs(forceRefresh: Boolean): List<Surah> {
        return listMutex.withLock {
            if (!forceRefresh) cachedSurahs?.let { return@withLock it }
            api.getSurahs().data.map { it.toModel() }.also { cachedSurahs = it }
        }
    }

    override suspend fun searchSurahs(query: String): List<Surah> {
        return api.searchVector(VectorSearchRequest(cari = query)).hasil
            .filter { it.tipe == "surat" }
            .map { result ->
                Surah(
                    number = result.data.idSurat,
                    nameArabic = result.data.namaArab,
                    nameEnglish = result.data.nama,
                    nameTranslation = result.data.arti,
                    numberOfAyahs = result.data.jumlahAyat,
                    revelationType = result.data.tempatTurun
                )
            }
    }

    override suspend fun getSurahDetail(surahNumber: Int, forceRefresh: Boolean): SurahDetail {
        require(surahNumber in 1..114)
        return detailMutexes[surahNumber].withLock {
            if (!forceRefresh) synchronized(detailCache) { detailCache[surahNumber] }?.let { return@withLock it }
            val detail = fetchSurahDetail(surahNumber)
            synchronized(detailCache) {
                detailCache[surahNumber] = detail
                if (detailCache.size > 12) {
                    val oldest = detailCache.entries.iterator()
                    oldest.next()
                    oldest.remove()
                }
            }
            detail
        }
    }

    private suspend fun fetchSurahDetail(surahNumber: Int): SurahDetail {
        val detail = api.getSurah(surahNumber).data
        val surah = detail.toModel()
        val ayahs = detail.ayat.map { ayah ->
            Ayah(
                surahNumber = surah.number,
                surahName = surah.nameEnglish,
                ayahNumber = ayah.nomorAyat,
                arabicText = ayah.teksArab,
                translationText = ayah.teksIndonesia
            )
        }

        val audioOptions = detail.audioFull.orEmpty().mapNotNull { (id, url) ->
            reciterNames[id]?.let { name ->
                ReciterAudio(id = id, name = name, url = url)
            }
        }.sortedBy { it.id }

        return SurahDetail(
            surah = surah,
            ayahs = ayahs,
            audioOptions = audioOptions
        )
    }

    override fun observeBookmarks(): Flow<List<BookmarkAyah>> {
        return mapBookmarks(bookmarkDao.observeBookmarks())
    }

    override fun observeBookmarks(surahNumber: Int): Flow<List<BookmarkAyah>> {
        return mapBookmarks(bookmarkDao.observeBookmarksForSurah(surahNumber))
    }

    private fun mapBookmarks(source: Flow<List<BookmarkAyahEntity>>): Flow<List<BookmarkAyah>> {
        return source.map { entities ->
            entities.map { entity ->
                BookmarkAyah(
                    surahNumber = entity.surahNumber,
                    surahName = entity.surahName,
                    ayahNumber = entity.ayahNumber,
                    arabicText = entity.arabicText,
                    translationText = entity.translationText,
                    createdAt = entity.createdAt
                )
            }
        }
    }

    override suspend fun toggleBookmark(bookmark: BookmarkAyah) {
        val exists = bookmarkDao.isBookmarked(bookmark.surahNumber, bookmark.ayahNumber)
        if (exists) {
            bookmarkDao.delete(bookmark.surahNumber, bookmark.ayahNumber)
        } else {
            bookmarkDao.insert(
                BookmarkAyahEntity(
                    surahNumber = bookmark.surahNumber,
                    surahName = bookmark.surahName,
                    ayahNumber = bookmark.ayahNumber,
                    arabicText = bookmark.arabicText,
                    translationText = bookmark.translationText,
                    createdAt = bookmark.createdAt
                )
            )
        }
    }

    private fun SurahDto.toModel(): Surah {
        return Surah(
            number = nomor,
            nameArabic = nama,
            nameEnglish = namaLatin,
            nameTranslation = arti,
            numberOfAyahs = jumlahAyat,
            revelationType = tempatTurun
        )
    }

    private fun SurahDetailDto.toModel(): Surah {
        return Surah(
            number = nomor,
            nameArabic = nama,
            nameEnglish = namaLatin,
            nameTranslation = arti,
            numberOfAyahs = jumlahAyat,
            revelationType = tempatTurun
        )
    }

    private companion object {
        val reciterNames = mapOf(
            "01" to "Abdullah Al-Juhany",
            "02" to "Abdul Muhsin Al-Qasim",
            "03" to "Abdurrahman As-Sudais",
            "04" to "Ibrahim Al-Dossari",
            "05" to "Misyari Rasyid Al-Afasy",
            "06" to "Yasser Al-Dosari"
        )
    }
}
