package com.chicoestudioso.listapp.ui.components

import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.ThemeMode
import com.chicoestudioso.listapp.data.ThemeSchedule
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

/** Selector del modo de tema (manual, sistema o por horario) con horas configurables. */
@Composable
fun ThemeModeControls(
    themeMode: ThemeMode,
    darkStartMinute: Int,
    lightStartMinute: Int,
    onThemeModeChange: (ThemeMode, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current

    fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked(hour * 60 + minute) },
            current / 60,
            current % 60,
            true
        ).show()
    }

    Column(modifier = modifier) {
        Text(
            "Modo del tema",
            style = MaterialTheme.typography.bodyMedium,
            color = comic.muted
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ThemeMode.entries.forEach { option ->
                FilterChip(
                    selected = themeMode == option,
                    onClick = { onThemeModeChange(option, darkStartMinute, lightStartMinute) },
                    label = { Text(option.label) }
                )
            }
        }
        if (themeMode == ThemeMode.SCHEDULE) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ComicOutlinedButton(
                    onClick = {
                        pickTime(darkStartMinute) { minute ->
                            onThemeModeChange(ThemeMode.SCHEDULE, minute, lightStartMinute)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "Hora de inicio del modo oscuro" }
                ) {
                    Text("🌙 ${ThemeSchedule.formatMinute(darkStartMinute)}")
                }
                ComicOutlinedButton(
                    onClick = {
                        pickTime(lightStartMinute) { minute ->
                            onThemeModeChange(ThemeMode.SCHEDULE, darkStartMinute, minute)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "Hora de inicio del modo claro" }
                ) {
                    Text("☀️ ${ThemeSchedule.formatMinute(lightStartMinute)}")
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Oscuro desde las ${ThemeSchedule.formatMinute(darkStartMinute)} hasta las ${ThemeSchedule.formatMinute(lightStartMinute)}.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
        }
    }
}
