package com.ayatkita.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ayatkita.AyatKitaApplication
import com.ayatkita.MainActivity
import com.ayatkita.R
import com.ayatkita.model.PrayerTimeEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrayerNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val container = (appContext as AyatKitaApplication).container
        if (!container.prayerNotificationScheduler.isEnabled()) return

        when (intent.action) {
            ACTION_NOTIFY_PRAYER -> showPrayerNotification(appContext, intent)
            ACTION_REFRESH_SCHEDULE,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> refreshSchedule(appContext)
        }
    }

    private fun showPrayerNotification(context: Context, intent: Intent) {
        if (
            android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        createNotificationChannel(context)
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME).orEmpty()
        val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 0)
        val title = if (minutesBefore == 0) {
            "Saatnya sholat $prayerName"
        } else {
            "Sholat $prayerName dalam $minutesBefore menit"
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            prayerTime.hashCode(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText("Waktu sholat: $prayerTime")
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(context)
            .notify(prayerTime.hashCode() + minutesBefore, notification)
    }

    private fun refreshSchedule(context: Context) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val application = context.applicationContext as AyatKitaApplication
                val location = application.container.locationProvider.getCurrentLocation()
                val date = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
                val prayerTimes = application.container.prayerRepository
                    .getTodayPrayerTimes(date, location)
                val entries = prayerTimes.timings.entries.mapNotNull { (key, value) ->
                    prayerNames[key]?.let { PrayerTimeEntry(it, value.substringBefore(" ")) }
                }
                application.container.prayerNotificationScheduler.schedule(entries)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (android.os.Build.VERSION.SDK_INT < 26) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Jadwal Sholat",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat waktu sholat AyatKita"
        }
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "prayer_times"
        const val ACTION_NOTIFY_PRAYER = "com.ayatkita.NOTIFY_PRAYER"
        const val ACTION_REFRESH_SCHEDULE = "com.ayatkita.REFRESH_PRAYER_SCHEDULE"
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_PRAYER_TIME = "prayer_time"
        const val EXTRA_MINUTES_BEFORE = "minutes_before"
        val prayerNames = mapOf(
            "Fajr" to "Subuh",
            "Dhuhr" to "Dzuhur",
            "Asr" to "Ashar",
            "Maghrib" to "Magrib",
            "Isha" to "Isya"
        )
    }
}
