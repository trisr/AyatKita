package com.ayatkita

import android.app.Activity
import androidx.compose.runtime.SideEffect
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.net.Uri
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
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ayatkita.ui.screens.BookmarkScreen
import com.ayatkita.ui.screens.HomeScreen
import com.ayatkita.ui.screens.SplashScreen
import com.ayatkita.ui.screens.SurahDetailScreen
import com.ayatkita.ui.screens.SurahListScreen
import com.ayatkita.ui.screens.SearchResultScreen
import com.ayatkita.ui.components.MainBottomNavigation
import com.ayatkita.ui.theme.AyatKitaTheme
import com.ayatkita.viewmodel.BookmarkViewModel
import com.ayatkita.viewmodel.HomeViewModel
import com.ayatkita.viewmodel.SurahDetailViewModel
import com.ayatkita.viewmodel.SurahListViewModel
import com.ayatkita.viewmodel.SearchResultViewModel
import kotlinx.coroutines.delay

private object AppRoutes {
    const val Splash = "splash"
    const val Surahs = "surahs"
    const val Home = "home"
    const val Progress = "progress"
    const val SearchResults = "search-results"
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
        val view = LocalView.current
        val background = MaterialTheme.colorScheme.background
        val surface = MaterialTheme.colorScheme.surface
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = background.toArgb()
                window.navigationBarColor = surface.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDarkTheme
                    isAppearanceLightNavigationBars = !isDarkTheme
                }
            }
        }
        LaunchedEffect(container) {
            container.surahListStore.loadIfNeeded()
        }
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val mainRoutes = setOf(AppRoutes.Surahs, AppRoutes.Home, AppRoutes.Progress)

        androidx.compose.material3.Scaffold(
            bottomBar = {
                if (currentRoute in mainRoutes) {
                    MainBottomNavigation(
                        currentRoute = currentRoute,
                        onNavigate = { route ->
                            navController.navigate(route) {
                                popUpTo(AppRoutes.Home) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = AppRoutes.Splash,
                modifier = Modifier.padding(paddingValues)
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

            composable(route = AppRoutes.Surahs) {
                val surahListViewModel: SurahListViewModel = viewModel(
                    factory = SurahListViewModel.factory(container.surahListStore)
                )
                SurahListScreen(
                    viewModel = surahListViewModel,
                    onSurahClick = { surahNumber ->
                        navController.navigate("${AppRoutes.SurahDetail}/$surahNumber")
                    }
                )
            }

            composable(route = AppRoutes.Home) {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.factory(
                        repository = container.quranRepository,
                        prayerRepository = container.prayerRepository,
                        locationProvider = container.locationProvider,
                        prayerNotificationScheduler = container.prayerNotificationScheduler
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
                    onSurahsClick = {
                        navController.navigate(AppRoutes.Surahs) { launchSingleTop = true }
                    },
                    onSearchClick = { query ->
                        navController.navigate("${AppRoutes.SearchResults}/${Uri.encode(query)}")
                    },
                    prayerNotificationScheduler = container.prayerNotificationScheduler
                )
            }

            composable(
                route = "${AppRoutes.SearchResults}/{query}",
                arguments = listOf(navArgument("query") { type = NavType.StringType })
            ) { backStackEntry ->
                val query = backStackEntry.arguments?.getString("query").orEmpty()
                val searchResultViewModel: SearchResultViewModel = viewModel(
                    factory = SearchResultViewModel.factory(
                        repository = container.quranRepository,
                        query = query
                    )
                )
                SearchResultScreen(
                    viewModel = searchResultViewModel,
                    query = query,
                    onBackClick = { navController.navigateUp() },
                    onSurahClick = { surahNumber ->
                        navController.navigate("${AppRoutes.SurahDetail}/$surahNumber")
                    }
                )
            }

            composable(route = AppRoutes.Progress) {
                val bookmarkViewModel: BookmarkViewModel = viewModel(
                    factory = BookmarkViewModel.factory(container.quranRepository)
                )
                BookmarkScreen(
                    viewModel = bookmarkViewModel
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
                        audioPlayer = container.audioPlayer,
                        surahListStore = container.surahListStore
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
}
