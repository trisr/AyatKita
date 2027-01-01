# AyatKita

AyatKita is an Indonesian Android Quran app built with Kotlin and Jetpack Compose. It provides Quran reading, Indonesian translations, surah audio, local bookmarks, prayer schedules, and semantic surah search.

## Design

AyatKita uses a warm ivory and emerald Material 3 theme, with a matching dark mode. The Home dashboard highlights the next prayer, today's schedule, search, and a shortcut to the Surah list. The reading view uses larger Arabic text and consistent bookmark controls.

### Home design previews

These concept previews use representative prayer data.

| Light | Dark |
| --- | --- |
| ![Light Home concept](design-preview/home-light.png) | ![Dark Home concept](design-preview/home-dark.png) |

## Features

- Home screen with today's prayer schedule for Subuh, Dzuhur, Ashar, Magrib, and Isya.
- Current-location prayer times using the AlAdhan API and KEMENAG calculation method `20`.
- Prayer notifications 10 minutes before, 5 minutes before, and at the exact prayer time.
- Exact prayer alarms that continue working when the app is in the background or its process is killed.
- Automatic prayer notification rescheduling after reboot, timezone changes, and at midnight.
- Global prayer notification toggle in the `Jadwal salat` card.
- Search field with a dedicated `Hasil pencarian` screen.
- Semantic surah search using the eQuran Vector API.
- Bottom navigation for `Home`, `Surah`, and `Progres`.
- Home highlights the next prayer and provides a shortcut to all surahs.
- Dedicated Surah screen showing all 114 surahs.
- Surah detail screen with Arabic text and Indonesian translation.
- Previous and next surah navigation.
- Surah audio playback with qari selection, play, pause, and stop controls.
- Local ayat bookmarks grouped by surah using Room.
- Light and dark mode toggle with saved preference and matching reading styles.
- Indonesian user interface.

## Tech Stack

- Kotlin
- Jetpack Compose and Navigation Compose
- MVVM architecture
- Retrofit and Gson
- Room Database
- Coroutines and Flow
- Media3 ExoPlayer
- Material 3
- Android AlarmManager and BroadcastReceiver

## API Endpoints

Quran data:

- `GET https://equran.id/api/v2/surat`
- `GET https://equran.id/api/v2/surat/{nomor}`

Vector surah search:

- `POST https://equran.id/api/vector`
- Request defaults: `batas=5`, `tipe=["surat"]`, `skorMin=0.275`

Prayer times:

- `GET https://api.aladhan.com/v1/timingsByCity/{date}`
- Uses the current user's city, country, and state.
- Uses `method=20` for KEMENAG Indonesia.

Prayer notifications:

- Uses Android `AlarmManager.setExactAndAllowWhileIdle()` for precise reminders.
- Uses a local notification channel named `Jadwal Sholat`.
- Requires notification permission on Android 13+.
- Requires exact-alarm access on Android 12+.

## Project Structure

```text
app/src/main/java/com/ayatkita/
  data/
    api/
    local/
    location/
    repository/
  model/
  ui/
    components/
    screens/
    theme/
  viewmodel/
```

## Run The App

1. Open the project in Android Studio.
2. Sync the Gradle project.
3. Start an Android emulator or connect a physical Android device.
4. Run the `app` configuration.

The minimum supported Android version is API 24.

## Build From Terminal

```bash
./gradlew assembleDebug
```

Run local unit tests with `./gradlew testDebugUnitTest`.

The generated APK is located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Notes

- Location permission is required for prayer times.
- Prayer times load once in the background during app startup and are reused by the Home and Surah screens.
- The Surah screen shows a loading state while the shared surah list request is still running.
- Enable prayer notifications from the switch in the `Jadwal salat` card and approve the required Android permissions.
- Audio uses the surah audio URLs returned by eQuran.id.
- Bookmarks are stored locally and do not require an account.
