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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.data.AppSettings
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

            ListAppTheme(darkMode = darkMode, palette = palette) {
                MainScreen(
                    darkMode = darkMode,
                    palette = palette,
                    onThemeChange = { newDark, newPalette ->
                        darkMode = newDark
                        palette = newPalette
                        AppSettings.setTheme(context, newDark, newPalette)
                    },
                    viewModel = goalViewModel
                )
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
