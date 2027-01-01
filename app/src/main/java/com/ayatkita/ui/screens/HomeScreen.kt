package com.ayatkita.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ayatkita.data.notification.PrayerNotificationScheduler
import com.ayatkita.model.PrayerTimeEntry
import com.ayatkita.viewmodel.HomeViewModel
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    onSearchClick: (String) -> Unit,
    onSurahsClick: () -> Unit,
    prayerNotificationScheduler: PrayerNotificationScheduler
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var notificationsEnabled by rememberSaveable {
        mutableStateOf(prayerNotificationScheduler.isEnabled())
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) {
            viewModel.loadPrayerTimes()
        } else {
            viewModel.onPrayerLocationDenied()
        }
    }

    val enableNotifications = {
        prayerNotificationScheduler.enable()
        notificationsEnabled = true
        if (uiState.prayerTimes.isNotEmpty()) {
            prayerNotificationScheduler.schedule(uiState.prayerTimes)
        }
    }
    val exactAlarmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (hasExactAlarmPermission(context)) enableNotifications()
    }
    val requestExactAlarm = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasExactAlarmPermission(context)) {
            exactAlarmLauncher.launch(
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:${context.packageName}")
                )
            )
        } else {
            enableNotifications()
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) requestExactAlarm()
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission(context)) {
            viewModel.loadPrayerTimes()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(com.ayatkita.ui.theme.Emerald),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.MenuBook, null, tint = Color(0xFFF5E7B8), modifier = Modifier.size(22.dp))
                    }
                    Text("AyatKita", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(onClick = onThemeToggle, modifier = Modifier.size(44.dp)) {
                        Icon(
                            if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            if (isDarkTheme) "Aktifkan mode terang" else "Aktifkan mode gelap"
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                PrayerHero(
                    isLoading = uiState.isPrayerLoading,
                    location = uiState.prayerLocation,
                    prayerTimes = uiState.prayerTimes,
                    errorMessage = uiState.prayerError,
                    notificationsEnabled = notificationsEnabled,
                    onNotificationsToggle = { enabled ->
                        if (enabled) {
                            if (Build.VERSION.SDK_INT >= 33 && !hasNotificationPermission(context)) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                requestExactAlarm()
                            }
                        } else {
                            prayerNotificationScheduler.disable()
                            notificationsEnabled = false
                        }
                    },
                    onRetry = {
                        if (hasLocationPermission(context)) viewModel.retryPrayerTimes()
                        else locationPermissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                        )
                    }
                )
            }
            item {
                SearchForm(
                    query = uiState.surahSearchQuery,
                    onQueryChange = viewModel::onSurahSearchQueryChange,
                    onSearch = { onSearchClick(uiState.surahSearchQuery.trim()) }
                )
            }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onSurahsClick),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        Modifier.padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.surface) {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.MenuBook, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Jelajahi Surah", style = MaterialTheme.typography.titleMedium)
                            Text("114 surat Al-Qur’an", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerHero(
    isLoading: Boolean,
    location: String?,
    prayerTimes: List<PrayerTimeEntry>,
    errorMessage: String?,
    notificationsEnabled: Boolean,
    onNotificationsToggle: (Boolean) -> Unit,
    onRetry: () -> Unit
) {
    val minuteClock by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val nextIndex = remember(prayerTimes, minuteClock) {
        val now = Calendar.getInstance().apply { timeInMillis = minuteClock }
        nextPrayerIndex(prayerTimes, now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE))
    }
    val heroText = Color(0xFFFFFDF1)
    val heroMuted = Color(0xFFD4E8DC)
    val dark = MaterialTheme.colorScheme.background == com.ayatkita.ui.theme.Night
    val heroGradient = if (dark) listOf(Color(0xFF124E3C), Color(0xFF12382D))
        else listOf(Color(0xFF075E4B), Color(0xFF064B3E))
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(heroGradient))
    ) {
        Canvas(Modifier.matchParentSize()) {
            val cell = 27.dp.toPx()
            val right = size.width
            val tint = Color(0xFFE8D6A6)
            for (row in 0..3) for (col in 0..3) {
                val x = right - (col + 1) * cell
                val y = (row - 1) * cell
                val points = listOf(0.5f to 0f, .65f to .35f, 1f to .5f, .65f to .65f,
                    .5f to 1f, .35f to .65f, 0f to .5f, .35f to .35f)
                val path = Path().apply {
                    moveTo(x + points[0].first * cell, y + points[0].second * cell)
                    points.drop(1).forEach { (px, py) -> lineTo(x + px * cell, y + py * cell) }
                    close()
                }
                val alpha = .18f * (1f - row * .2f) * (1f - col * .15f)
                drawPath(path, tint.copy(alpha = alpha), style = Stroke(1.dp.toPx()))
                drawRect(tint.copy(alpha = alpha * .7f),
                    topLeft = Offset(x + cell * .17f, y + cell * .17f),
                    size = androidx.compose.ui.geometry.Size(cell * .66f, cell * .66f),
                    style = Stroke(.7.dp.toPx()))
            }
        }
        Column(Modifier.fillMaxWidth().padding(19.dp)) {
            Text("JADWAL SALAT", color = Color(0xFFE7D3A0), style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold, letterSpacing = androidx.compose.ui.unit.TextUnit.Unspecified)
            if (location != null) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.LocationOn, null, tint = heroMuted, modifier = Modifier.size(16.dp))
                    Text(location, color = heroMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
            when {
                isLoading -> Text("Memuat jadwal salat…", Modifier.padding(vertical = 16.dp), color = heroText)
                errorMessage != null -> {
                    Text(errorMessage, Modifier.padding(top = 12.dp), color = heroText)
                    TextButton(onClick = onRetry) { Text("Coba lagi", color = Color(0xFFE7D3A0)) }
                }
                nextIndex >= 0 -> {
                    val next = prayerTimes[nextIndex]
                    Text(next.name, Modifier.padding(top = 14.dp), color = heroText,
                        style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Salat berikutnya · ${next.time}", color = heroMuted, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = heroMuted.copy(alpha = .25f))
                    Spacer(Modifier.height(12.dp))
                    val fontScale = LocalDensity.current.fontScale
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        if (maxWidth < 300.dp || fontScale > 1.2f) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                prayerTimes.forEachIndexed { index, entry ->
                                    PrayerTimeCell(entry, index == nextIndex, Modifier.fillMaxWidth())
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                prayerTimes.forEachIndexed { index, entry ->
                                    PrayerTimeCell(entry, index == nextIndex, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Pengingat salat", color = heroMuted, style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = notificationsEnabled, onCheckedChange = onNotificationsToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF075E4B), checkedTrackColor = Color(0xFFDCEBE3),
                        uncheckedThumbColor = heroMuted, uncheckedTrackColor = Color(0xFF376A58),
                        uncheckedBorderColor = heroMuted.copy(alpha = .5f)
                    )
                )
            }
        }
    }
}

@Composable
private fun PrayerTimeCell(entry: PrayerTimeEntry, active: Boolean, modifier: Modifier) {
    val color = if (active) Color(0xFF164A37) else Color(0xFFFFFDF1)
    Column(
        modifier.clip(RoundedCornerShape(12.dp))
            .background(if (active) Color(0xFFDCEBE3) else Color.Transparent)
            .padding(vertical = 7.dp, horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(entry.name, color = color, style = MaterialTheme.typography.labelSmall)
        Text(entry.time, color = color, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SearchForm(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("Cari surat", style = MaterialTheme.typography.titleLarge)
        Text("Temukan surat yang ingin kamu baca.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = query, onValueChange = onQueryChange, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(17.dp), singleLine = true,
            placeholder = { Text("Nama atau kata kunci") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Close, "Hapus pencarian")
                        }
                    }
                    IconButton(onClick = onSearch, enabled = query.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primary) {
                            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.ArrowForward, "Cari", tint = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) onSearch() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
    }
}

private fun hasLocationPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
}

private fun hasNotificationPermission(context: Context): Boolean {
    return Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
}

private fun hasExactAlarmPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
    return alarmManager.canScheduleExactAlarms()
}
