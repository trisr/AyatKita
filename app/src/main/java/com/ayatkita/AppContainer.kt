package com.ayatkita

import android.content.Context
import com.ayatkita.data.location.AndroidLocationProvider
import com.ayatkita.data.location.LocationProvider
import com.ayatkita.data.api.RetrofitProvider
import com.ayatkita.data.local.AyatKitaDatabase
import com.ayatkita.data.notification.PrayerNotificationScheduler
import com.ayatkita.data.repository.DefaultPrayerRepository
import com.ayatkita.data.repository.DefaultQuranRepository
import com.ayatkita.data.repository.PrayerRepository
import com.ayatkita.data.repository.QuranRepository
import com.ayatkita.data.repository.SurahListStore
import com.ayatkita.data.repository.SurahAudioPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

interface AppContainer {
    val quranRepository: QuranRepository
    val surahListStore: SurahListStore
    val prayerRepository: PrayerRepository
    val locationProvider: LocationProvider
    val prayerNotificationScheduler: PrayerNotificationScheduler
    val audioPlayer: SurahAudioPlayer
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    private val database = AyatKitaDatabase.getDatabase(context)
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val quranRepository: QuranRepository by lazy {
        DefaultQuranRepository(
            api = RetrofitProvider.quranApiService,
            bookmarkDao = database.bookmarkDao()
        )
    }

    override val surahListStore: SurahListStore by lazy {
        SurahListStore(
            repository = quranRepository,
            scope = appScope
        )
    }

    override val prayerRepository: PrayerRepository by lazy {
        DefaultPrayerRepository(RetrofitProvider.prayerApiService)
    }

    override val locationProvider: LocationProvider by lazy {
        AndroidLocationProvider(context)
    }

    override val prayerNotificationScheduler: PrayerNotificationScheduler by lazy {
        PrayerNotificationScheduler(context)
    }

    override val audioPlayer: SurahAudioPlayer by lazy {
        SurahAudioPlayer(context)
    }
}
