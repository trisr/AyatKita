package com.ayatkita.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ayatkita.data.location.LocationProvider
import com.ayatkita.data.notification.PrayerNotificationScheduler
import com.ayatkita.data.repository.PrayerRepository
import com.ayatkita.data.repository.QuranRepository
import com.ayatkita.model.Ayah
import com.ayatkita.model.PrayerTimes
import com.ayatkita.model.PrayerTimeEntry
import com.ayatkita.model.Surah
import com.ayatkita.model.UserLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HomeUiState(
    val isLoading: Boolean = false,
    val surahs: List<Surah> = emptyList(),
    val surahSearchQuery: String = "",
    val selectedSurah: Surah? = null,
    val ayahSearchQuery: String = "",
    val ayahResults: List<Ayah> = emptyList(),
    val isAyahSearchLoading: Boolean = false,
    val ayahSearchError: String? = null,
    val errorMessage: String? = null,
    val isPrayerLoading: Boolean = false,
    val prayerLocation: String? = null,
    val prayerTimes: List<PrayerTimeEntry> = emptyList(),
    val prayerError: String? = null
)

class HomeViewModel(
    private val repository: QuranRepository,
    private val prayerRepository: PrayerRepository,
    private val locationProvider: LocationProvider,
    private val prayerNotificationScheduler: PrayerNotificationScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    private var prayerLoadStarted = false
    private var ayahSearchJob: Job? = null

    private fun cancelAyahSearch() {
        ayahSearchJob?.cancel()
        ayahSearchJob = null
        _uiState.update { it.copy(isAyahSearchLoading = false) }
    }

    fun loadSurahs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.getSurahs() }
                .onSuccess { surahs ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            surahs = surahs,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Gagal memuat daftar surat. Periksa koneksi internet Anda."
                        )
                    }
                }
        }
    }

    fun loadPrayerTimes() {
        if (prayerLoadStarted || _uiState.value.isPrayerLoading) return
        prayerLoadStarted = true
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPrayerLoading = true,
                    prayerError = null
                )
            }

            val date = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
            runCatching {
                val location = locationProvider.getCurrentLocation()
                val prayerTimes = prayerRepository.getTodayPrayerTimes(date, location)
                location to prayerTimes
            }.onSuccess { (location, prayerTimes) ->
                _uiState.update {
                    it.copy(
                        isPrayerLoading = false,
                        prayerLocation = location.displayName(),
                        prayerTimes = prayerTimes.toEntries(),
                        prayerError = null
                    )
                }
                if (prayerNotificationScheduler.isEnabled()) {
                    prayerNotificationScheduler.schedule(prayerTimes.toEntries())
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isPrayerLoading = false,
                        prayerError = "Gagal memuat jadwal salat. Aktifkan izin lokasi dan periksa koneksi internet."
                    )
                }
            }
        }
    }

    fun retryPrayerTimes() {
        prayerLoadStarted = false
        loadPrayerTimes()
    }

    fun onPrayerLocationDenied() {
        _uiState.update {
            it.copy(
                isPrayerLoading = false,
                prayerError = "Izin lokasi diperlukan untuk menampilkan jadwal salat di kota Anda."
            )
        }
    }

    fun onSurahSearchQueryChange(query: String) {
        cancelAyahSearch()
        _uiState.update {
            it.copy(
                surahSearchQuery = query,
                selectedSurah = null,
                ayahSearchQuery = "",
                ayahResults = emptyList(),
                ayahSearchError = null
            )
        }
    }

    fun selectSurah(surah: Surah) {
        cancelAyahSearch()
        _uiState.update {
            it.copy(
                surahSearchQuery = surah.nameEnglish,
                selectedSurah = surah,
                ayahSearchQuery = "",
                ayahResults = emptyList(),
                ayahSearchError = null
            )
        }
    }

    fun onAyahSearchQueryChange(query: String) {
        cancelAyahSearch()
        _uiState.update { it.copy(ayahSearchQuery = query, ayahSearchError = null) }
    }

    fun searchAyahs() {
        val selectedSurah = uiState.value.selectedSurah ?: return
        val query = uiState.value.ayahSearchQuery.trim()
        if (query.isBlank()) {
            _uiState.update { it.copy(ayahSearchError = "Masukkan nomor atau kata kunci ayat.") }
            return
        }

        ayahSearchJob?.cancel()
        ayahSearchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAyahSearchLoading = true,
                    ayahResults = emptyList(),
                    ayahSearchError = null
                )
            }

            val result = runCatching { repository.getSurahDetail(selectedSurah.number) }
            currentCoroutineContext().ensureActive()
            result
                .onSuccess { detail ->
                    val ayahs = detail.ayahs.filter { ayah ->
                        ayah.ayahNumber.toString() == query ||
                            ayah.arabicText.contains(query, ignoreCase = true) ||
                            ayah.translationText.contains(query, ignoreCase = true)
                    }
                    _uiState.update {
                        it.copy(
                            isAyahSearchLoading = false,
                            ayahResults = ayahs,
                            ayahSearchError = if (ayahs.isEmpty()) {
                                "Ayat yang cocok tidak ditemukan."
                            } else {
                                null
                            }
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isAyahSearchLoading = false,
                            ayahSearchError = "Gagal mencari ayat. Periksa koneksi internet Anda."
                        )
                    }
                }
        }
    }

    private fun PrayerTimes.toEntries(): List<PrayerTimeEntry> {
        return listOf(
            "Fajr" to "Subuh",
            "Dhuhr" to "Dzuhur",
            "Asr" to "Ashar",
            "Maghrib" to "Magrib",
            "Isha" to "Isya"
        ).mapNotNull { (key, name) ->
            timings[key]?.let { rawTime ->
                PrayerTimeEntry(name = name, time = cleanPrayerTime(rawTime))
            }
        }
    }

    private fun cleanPrayerTime(rawTime: String): String {
        return Regex("\\d{1,2}:\\d{2}").find(rawTime)?.value ?: rawTime
    }

    private fun UserLocation.displayName(): String {
        return "$city, $state, $country"
    }

    companion object {
        fun factory(
            repository: QuranRepository,
            prayerRepository: PrayerRepository,
            locationProvider: LocationProvider,
            prayerNotificationScheduler: PrayerNotificationScheduler
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(
                        repository,
                        prayerRepository,
                        locationProvider,
                        prayerNotificationScheduler
                    ) as T
                }
            }
    }
}
