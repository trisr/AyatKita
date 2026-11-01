package com.ayatkita

import android.content.Context
import com.ayatkita.data.location.AndroidLocationProvider
import com.ayatkita.data.location.LocationProvider
import com.ayatkita.data.api.RetrofitProvider
import com.ayatkita.data.local.AyatKitaDatabase
import com.ayatkita.data.repository.DefaultPrayerRepository
import com.ayatkita.data.repository.DefaultQuranRepository
import com.ayatkita.data.repository.PrayerRepository
import com.ayatkita.data.repository.QuranRepository
import com.ayatkita.data.repository.SurahAudioPlayer

interface AppContainer {
    val quranRepository: QuranRepository
    val prayerRepository: PrayerRepository
    val locationProvider: LocationProvider
    val audioPlayer: SurahAudioPlayer
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    private val database = AyatKitaDatabase.getDatabase(context)

    override val quranRepository: QuranRepository by lazy {
        DefaultQuranRepository(
            api = RetrofitProvider.quranApiService,
            bookmarkDao = database.bookmarkDao()
        )
    }

    override val prayerRepository: PrayerRepository by lazy {
        DefaultPrayerRepository(RetrofitProvider.prayerApiService)
    }

    override val locationProvider: LocationProvider by lazy {
        AndroidLocationProvider(context)
    }

    override val audioPlayer: SurahAudioPlayer by lazy {
        SurahAudioPlayer(context)
    }
}
