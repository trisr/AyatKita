package com.ayatkita.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ayatkita.data.location.LocationProvider
import com.ayatkita.data.repository.PrayerRepository
import com.ayatkita.data.repository.QuranRepository
import com.ayatkita.model.Ayah
import com.ayatkita.model.PrayerTimes
import com.ayatkita.model.Surah
import com.ayatkita.model.UserLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HomeUiState(
    val isLoading: Boolean = true,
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
    val nextPrayerName: String? = null,
    val nextPrayerTime: String? = null,
    val prayerError: String? = null
)

class HomeViewModel(
    private val repository: QuranRepository,
    private val prayerRepository: PrayerRepository,
    private val locationProvider: LocationProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadSurahs()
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
        if (_uiState.value.isPrayerLoading) return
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
                val nextPrayer = findNextPrayer(prayerTimes)
                if (nextPrayer == null) {
                    _uiState.update {
                        it.copy(
                            isPrayerLoading = false,
                            prayerError = "Jadwal salat berikutnya tidak ditemukan."
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isPrayerLoading = false,
                            prayerLocation = location.displayName(),
                            nextPrayerName = nextPrayer.name,
                            nextPrayerTime = nextPrayer.time,
                            prayerError = null
                        )
                    }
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

    fun onPrayerLocationDenied() {
        _uiState.update {
            it.copy(
                isPrayerLoading = false,
                prayerError = "Izin lokasi diperlukan untuk menampilkan jadwal salat di kota Anda."
            )
        }
    }

    fun onSurahSearchQueryChange(query: String) {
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
        _uiState.update { it.copy(ayahSearchQuery = query, ayahSearchError = null) }
    }

    fun searchAyahs() {
        val selectedSurah = uiState.value.selectedSurah ?: return
        val query = uiState.value.ayahSearchQuery.trim()
        if (query.isBlank()) {
            _uiState.update { it.copy(ayahSearchError = "Masukkan nomor atau kata kunci ayat.") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAyahSearchLoading = true,
                    ayahResults = emptyList(),
                    ayahSearchError = null
                )
            }

            runCatching { repository.getSurahDetail(selectedSurah.number) }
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

    private fun findNextPrayer(prayerTimes: PrayerTimes): NextPrayer? {
        val prayers = listOf(
            "Fajr" to "Subuh",
            "Dhuhr" to "Zuhur",
            "Asr" to "Asar",
            "Maghrib" to "Maghrib",
            "Isha" to "Isya"
        )
        val now = System.currentTimeMillis()
        prayers.forEach { (key, name) ->
            val rawTime = prayerTimes.timings[key] ?: return@forEach
            val targetMillis = prayerTimeMillis(rawTime, dayOffset = 0) ?: return@forEach
            if (targetMillis > now) {
                return NextPrayer(name, cleanPrayerTime(rawTime))
            }
        }

        val fajr = prayerTimes.timings["Fajr"] ?: return null
        prayerTimeMillis(fajr, dayOffset = 1) ?: return null
        return NextPrayer("Subuh besok", cleanPrayerTime(fajr))
    }

    private fun prayerTimeMillis(rawTime: String, dayOffset: Int): Long? {
        val match = Regex("\\d{1,2}:\\d{2}").find(rawTime)?.value ?: return null
        val parts = match.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }.timeInMillis
    }

    private fun cleanPrayerTime(rawTime: String): String {
        return Regex("\\d{1,2}:\\d{2}").find(rawTime)?.value ?: rawTime
    }

    private fun UserLocation.displayName(): String {
        return "$city, $state, $country"
    }

    private data class NextPrayer(
        val name: String,
        val time: String
    )

    companion object {
        fun factory(
            repository: QuranRepository,
            prayerRepository: PrayerRepository,
            locationProvider: LocationProvider
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(repository, prayerRepository, locationProvider) as T
                }
            }
    }
}
