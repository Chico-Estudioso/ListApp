package com.chicoestudioso.listapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.CustomTheme
import com.chicoestudioso.listapp.data.GoalViewModel
import com.chicoestudioso.listapp.ui.MainScreen
import com.chicoestudioso.listapp.ui.theme.ComicPalette
import com.chicoestudioso.listapp.ui.theme.ListAppTheme

class MainActivity : ComponentActivity() {

    private val goalViewModel: GoalViewModel by viewModels()

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* La app sigue funcionando aunque el usuario deniegue el permiso. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        askNotificationPermission()
        setContent {
            val context = LocalContext.current
            var darkMode by remember { mutableStateOf(AppSettings.isDarkMode(context)) }
            var palette by remember { mutableStateOf(AppSettings.palette(context)) }
            var largeText by remember { mutableStateOf(AppSettings.isLargeText(context)) }
            var highContrast by remember { mutableStateOf(AppSettings.isHighContrast(context)) }
            var customTheme by remember { mutableStateOf(AppSettings.customTheme(context)) }
            var compactMode by remember { mutableStateOf(AppSettings.isCompactMode(context)) }

            // La barra superior siempre es amarilla de cómic (iconos oscuros); la de navegación
            // sigue el modo claro/oscuro elegido en la app.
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
                        onThemeChange = { newDark, newPalette ->
                            darkMode = newDark
                            palette = newPalette
                            AppSettings.setTheme(context, newDark, newPalette)
                        },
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
                        viewModel = goalViewModel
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
