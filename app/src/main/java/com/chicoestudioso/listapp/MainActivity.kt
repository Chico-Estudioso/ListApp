package com.chicoestudioso.listapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.chicoestudioso.listapp.actions.SharedPayload
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.CustomTheme
import com.chicoestudioso.listapp.data.GoalViewModel
import com.chicoestudioso.listapp.data.ThemeMode
import com.chicoestudioso.listapp.data.ThemeSchedule
import com.chicoestudioso.listapp.repos.ReposNotifier
import com.chicoestudioso.listapp.ui.MainScreen
import com.chicoestudioso.listapp.ui.theme.ComicPalette
import com.chicoestudioso.listapp.ui.theme.ListAppTheme
import com.chicoestudioso.listapp.widget.QuickActionWidgetProvider
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val goalViewModel: GoalViewModel by viewModels()

    private var pendingShare by mutableStateOf<SharedPayload?>(null)
    private var pendingOpenRepos by mutableStateOf(false)
    // Contador (no booleano) para que cada toque del widget disponga otra vez el diálogo:
    // un booleano no re-dispara LaunchedEffect si el valor ya era true (toca 2ª vez sin efecto).
    private var quickActionRequestId by mutableStateOf(0)

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* La app sigue funcionando aunque el usuario deniegue el permiso. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingShare = parseSharedPayload(intent)
        pendingOpenRepos = parseOpenRepos(intent)
        if (parseOpenQuickAction(intent)) quickActionRequestId += 1
        askNotificationPermission()
        setContent {
            val context = LocalContext.current
            val systemDark = isSystemInDarkTheme()
            var manualDark by remember { mutableStateOf(AppSettings.isDarkMode(context)) }
            var palette by remember { mutableStateOf(AppSettings.palette(context)) }
            var themeMode by remember { mutableStateOf(AppSettings.themeMode(context)) }
            var themeDarkStart by remember { mutableIntStateOf(AppSettings.themeDarkStart(context)) }
            var themeLightStart by remember { mutableIntStateOf(AppSettings.themeLightStart(context)) }
            var minuteOfDay by remember { mutableIntStateOf(ThemeSchedule.currentMinuteOfDay()) }
            var largeText by remember { mutableStateOf(AppSettings.isLargeText(context)) }
            var highContrast by remember { mutableStateOf(AppSettings.isHighContrast(context)) }
            var customTheme by remember { mutableStateOf(AppSettings.customTheme(context)) }
            var compactMode by remember { mutableStateOf(AppSettings.isCompactMode(context)) }

            LaunchedEffect(themeMode) {
                if (themeMode == ThemeMode.SCHEDULE) {
                    while (true) {
                        minuteOfDay = ThemeSchedule.currentMinuteOfDay()
                        delay(30_000L)
                    }
                }
            }

            val darkMode = when (themeMode) {
                ThemeMode.MANUAL -> manualDark
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.SCHEDULE -> ThemeSchedule.isDark(
                    minuteOfDay,
                    themeDarkStart,
                    themeLightStart
                )
            }

            val reloadSettings = {
                manualDark = AppSettings.isDarkMode(context)
                palette = AppSettings.palette(context)
                themeMode = AppSettings.themeMode(context)
                themeDarkStart = AppSettings.themeDarkStart(context)
                themeLightStart = AppSettings.themeLightStart(context)
                largeText = AppSettings.isLargeText(context)
                highContrast = AppSettings.isHighContrast(context)
                customTheme = AppSettings.customTheme(context)
                compactMode = AppSettings.isCompactMode(context)
                minuteOfDay = ThemeSchedule.currentMinuteOfDay()
            }

            // La barra superior siempre es amarilla de cómic (iconos oscuros); la de navegación
            // sigue el modo claro/oscuro efectivo de la app.
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = !darkMode
            }

            val baseDensity = LocalDensity.current
            val scaledDensity = Density(
                density = baseDensity.density,
                fontScale = baseDensity.fontScale * if (largeText) 1.25f else 1f
            )

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                ListAppTheme(
                    darkMode = darkMode,
                    palette = palette,
                    highContrast = highContrast,
                    customTheme = customTheme,
                    compactMode = compactMode
                ) {
                    MainScreen(
                        darkMode = darkMode,
                        palette = palette,
                        customTheme = customTheme,
                        compactMode = compactMode,
                        largeText = largeText,
                        highContrast = highContrast,
                        themeMode = themeMode,
                        themeDarkStart = themeDarkStart,
                        themeLightStart = themeLightStart,
                        onThemeChange = { newDark, newPalette ->
                            manualDark = newDark
                            palette = newPalette
                            AppSettings.setTheme(context, newDark, newPalette)
                        },
                        onThemeModeChange = { newMode, newDarkStart, newLightStart ->
                            themeMode = newMode
                            themeDarkStart = newDarkStart
                            themeLightStart = newLightStart
                            minuteOfDay = ThemeSchedule.currentMinuteOfDay()
                            AppSettings.setThemeMode(context, newMode, newDarkStart, newLightStart)
                        },
                        onSettingsRestored = { reloadSettings() },
                        onCustomThemeChange = { newTheme: CustomTheme ->
                            customTheme = newTheme
                            AppSettings.setCustomTheme(context, newTheme)
                        },
                        onCompactModeChange = { enabled ->
                            compactMode = enabled
                            AppSettings.setCompactMode(context, enabled)
                        },
                        onAccessibilityChange = { newLargeText, newHighContrast ->
                            largeText = newLargeText
                            highContrast = newHighContrast
                            AppSettings.setAccessibility(context, newLargeText, newHighContrast)
                        },
                        viewModel = goalViewModel,
                        openReposRequest = pendingOpenRepos,
                        onOpenReposHandled = { pendingOpenRepos = false },
                        openQuickActionRequestId = quickActionRequestId,
                        sharedPayload = pendingShare,
                        onSharedPayloadHandled = { pendingShare = null }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresca por si se marcaron objetivos desde la notificación o el widget.
        goalViewModel.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseSharedPayload(intent)?.let { pendingShare = it }
        if (parseOpenRepos(intent)) pendingOpenRepos = true
        if (parseOpenQuickAction(intent)) quickActionRequestId += 1
    }

    /** True si se abrió la app desde la notificación de novedades de repos. */
    private fun parseOpenRepos(intent: Intent?): Boolean =
        intent?.getBooleanExtra(ReposNotifier.EXTRA_OPEN_REPOS, false) == true

    /** True si se abrió la app desde el widget de acción rápida por voz. */
    private fun parseOpenQuickAction(intent: Intent?): Boolean =
        intent?.getBooleanExtra(QuickActionWidgetProvider.EXTRA_OPEN_QUICK_ACTION, false) == true

    /** Lee texto o imagen compartidos con ListApp desde otra app. */
    private fun parseSharedPayload(intent: Intent?): SharedPayload? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val type = intent.type.orEmpty()
        if (type.startsWith("text/")) {
            val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()
            if (!text.isNullOrBlank()) return SharedPayload.Text(text)
        }
        if (type.startsWith("image/")) {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (uri != null) return SharedPayload.Image(uri)
        }
        return null
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
