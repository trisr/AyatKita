package com.ayatkita

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ayatkita.ui.screens.BookmarkScreen
import com.ayatkita.ui.screens.HomeScreen
import com.ayatkita.ui.screens.SplashScreen
import com.ayatkita.ui.screens.SurahDetailScreen
import com.ayatkita.ui.theme.AyatKitaTheme
import com.ayatkita.viewmodel.BookmarkViewModel
import com.ayatkita.viewmodel.HomeViewModel
import com.ayatkita.viewmodel.SurahDetailViewModel
import kotlinx.coroutines.delay

private object AppRoutes {
    const val Splash = "splash"
    const val Home = "home"
    const val Bookmarks = "bookmarks"
    const val SurahDetail = "surah-detail"
}

@Composable
fun AyatKitaApp(container: AppContainer) {
    val context = LocalContext.current
    val systemDarkTheme = isSystemInDarkTheme()
    val preferences = remember {
        context.getSharedPreferences("ayatkita_preferences", Context.MODE_PRIVATE)
    }
    var isDarkTheme by rememberSaveable {
        mutableStateOf(
            preferences.getBoolean("dark_theme", systemDarkTheme)
        )
    }

    AyatKitaTheme(darkTheme = isDarkTheme) {
        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = AppRoutes.Splash
        ) {
            composable(route = AppRoutes.Splash) {
                SplashScreen()
                LaunchedEffect(Unit) {
                    delay(1200)
                    navController.navigate(AppRoutes.Home) {
                        popUpTo(AppRoutes.Splash) { inclusive = true }
                    }
                }
            }

            composable(route = AppRoutes.Home) {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.factory(
                        repository = container.quranRepository,
                        prayerRepository = container.prayerRepository,
                        locationProvider = container.locationProvider
                    )
                )
                HomeScreen(
                    viewModel = homeViewModel,
                    isDarkTheme = isDarkTheme,
                    onThemeToggle = {
                        val newValue = !isDarkTheme
                        isDarkTheme = newValue
                        preferences.edit()
                            .putBoolean("dark_theme", newValue)
                            .apply()
                    },
                    onSurahClick = { surahNumber ->
                        navController.navigate("${AppRoutes.SurahDetail}/$surahNumber")
                    },
                    onBookmarksClick = {
                        navController.navigate(AppRoutes.Bookmarks)
                    }
                )
            }

            composable(route = AppRoutes.Bookmarks) {
                val bookmarkViewModel: BookmarkViewModel = viewModel(
                    factory = BookmarkViewModel.factory(container.quranRepository)
                )
                BookmarkScreen(
                    viewModel = bookmarkViewModel,
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(
                route = "${AppRoutes.SurahDetail}/{surahNumber}",
                arguments = listOf(navArgument("surahNumber") { type = NavType.IntType })
            ) { backStackEntry ->
                val surahNumber = backStackEntry.arguments?.getInt("surahNumber") ?: 1
                val detailViewModel: SurahDetailViewModel = viewModel(
                    factory = SurahDetailViewModel.factory(
                        surahNumber = surahNumber,
                        repository = container.quranRepository,
                        audioPlayer = container.audioPlayer
                    )
                )
                SurahDetailScreen(
                    viewModel = detailViewModel,
                    onBackClick = { navController.navigateUp() },
                    onPreviousSurahClick = {
                        if (surahNumber > 1) {
                            navController.navigate("${AppRoutes.SurahDetail}/${surahNumber - 1}") {
                                popUpTo(AppRoutes.Home)
                            }
                        }
                    },
                    onNextSurahClick = {
                        if (surahNumber < 114) {
                            navController.navigate("${AppRoutes.SurahDetail}/${surahNumber + 1}") {
                                popUpTo(AppRoutes.Home)
                            }
                        }
                    }
                )
            }
        }
    }
}
