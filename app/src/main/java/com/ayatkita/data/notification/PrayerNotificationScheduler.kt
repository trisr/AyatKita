package com.ayatkita.data.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ayatkita.model.PrayerTimeEntry
import java.util.Calendar

class PrayerNotificationScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun isEnabled(): Boolean = preferences.getBoolean(KEY_ENABLED, false)

    fun enable() {
        preferences.edit().putBoolean(KEY_ENABLED, true).apply()
    }

    fun disable() {
        preferences.edit().putBoolean(KEY_ENABLED, false).apply()
        cancelAll()
    }

    fun schedule(prayerTimes: List<PrayerTimeEntry>) {
        if (!isEnabled()) return
        cancelPrayerAlarms()
        val now = System.currentTimeMillis()

        prayerTimes.forEachIndexed { prayerIndex, prayer ->
            val prayerMillis = prayerTimeMillis(prayer.time) ?: return@forEachIndexed
            listOf(10, 5, 0).forEach { minutesBefore ->
                val triggerAt = prayerMillis - minutesBefore * 60_000L
                if (triggerAt <= now) return@forEach
                val requestCode = prayerIndex * 10 + minutesBefore
                val intent = Intent(appContext, PrayerNotificationReceiver::class.java).apply {
                    action = PrayerNotificationReceiver.ACTION_NOTIFY_PRAYER
                    putExtra(PrayerNotificationReceiver.EXTRA_PRAYER_NAME, prayer.name)
                    putExtra(PrayerNotificationReceiver.EXTRA_PRAYER_TIME, prayer.time)
                    putExtra(PrayerNotificationReceiver.EXTRA_MINUTES_BEFORE, minutesBefore)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleExact(triggerAt, pendingIntent)
            }
        }

        scheduleRefresh()
    }

    private fun scheduleRefresh() {
        val nextMidnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val intent = Intent(appContext, PrayerNotificationReceiver::class.java).apply {
            action = PrayerNotificationReceiver.ACTION_REFRESH_SCHEDULE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REFRESH_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExact(nextMidnight, pendingIntent)
    }

    private fun scheduleExact(triggerAt: Long, pendingIntent: PendingIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            return
        }
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
        )
    }

    private fun cancelAll() {
        cancelPrayerAlarms()
        val intent = Intent(appContext, PrayerNotificationReceiver::class.java).apply {
            action = PrayerNotificationReceiver.ACTION_REFRESH_SCHEDULE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REFRESH_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let(alarmManager::cancel)
    }

    private fun cancelPrayerAlarms() {
        for (prayerIndex in 0 until 5) {
            for (minutesBefore in listOf(10, 5, 0)) {
                val intent = Intent(appContext, PrayerNotificationReceiver::class.java).apply {
                    action = PrayerNotificationReceiver.ACTION_NOTIFY_PRAYER
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    prayerIndex * 10 + minutesBefore,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                pendingIntent?.let(alarmManager::cancel)
            }
        }
    }

    private fun prayerTimeMillis(time: String): Long? {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private companion object {
        const val PREFERENCES_NAME = "ayatkita_notifications"
        const val KEY_ENABLED = "prayer_notifications_enabled"
        const val REFRESH_REQUEST_CODE = 5000
    }
}
