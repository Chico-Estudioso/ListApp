package com.chicoestudioso.listapp.actions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings

data class ExecutionOutcome(
    val success: Boolean,
    val message: String
)

/** Ejecuta acciones externas con intents estándar de Android. */
object QuickActionExecutor {

    fun execute(context: Context, action: QuickAction): ExecutionOutcome = when (action) {
        is QuickAction.SetAlarm -> setAlarm(context, action)
        is QuickAction.SetTimer -> setTimer(context, action)
        is QuickAction.OpenUrl -> openUrl(context, action)
        is QuickAction.OpenMaps -> openMaps(context, action)
        is QuickAction.Call -> call(context, action)
        is QuickAction.OpenApp -> openApp(context, action)
        is QuickAction.CalendarEvent -> openCalendarFallback(context, action)
        is QuickAction.CreateGoal, is QuickAction.CreateNote ->
            ExecutionOutcome(false, "Esta acción se guarda dentro de ListApp")
        is QuickAction.Unknown -> ExecutionOutcome(false, "No he entendido el comando")
    }

    private fun setAlarm(context: Context, action: QuickAction.SetAlarm): ExecutionOutcome {
        val time = "%02d:%02d".format(action.hour, action.minute)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, action.hour)
            putExtra(AlarmClock.EXTRA_MINUTES, action.minute)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            action.label?.takeIf { it.isNotBlank() }?.let {
                putExtra(AlarmClock.EXTRA_MESSAGE, it)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launch(
            context,
            intent,
            "Alarma preparada para las $time",
            "No se encontró la app de reloj para fijar la alarma"
        )
    }

    private fun setTimer(context: Context, action: QuickAction.SetTimer): ExecutionOutcome {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, action.seconds)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            action.label?.takeIf { it.isNotBlank() }?.let {
                putExtra(AlarmClock.EXTRA_MESSAGE, it)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val duration = QuickActionText.formatDuration(action.seconds)
        return launch(
            context,
            intent,
            "Temporizador iniciado: $duration",
            "No se encontró la app de reloj para iniciar el temporizador"
        )
    }

    private fun openUrl(context: Context, action: QuickAction.OpenUrl): ExecutionOutcome {
        val uri = runCatching { Uri.parse(action.url) }.getOrNull()
            ?: return ExecutionOutcome(false, "El enlace no es válido")
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launch(
            context,
            intent,
            "Abriendo ${action.url}",
            "No hay ninguna app para abrir el enlace"
        )
    }

    private fun openMaps(context: Context, action: QuickAction.OpenMaps): ExecutionOutcome {
        val query = action.query.trim()
        if (action.navigation && query.isNotBlank()) {
            val navIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("google.navigation:q=${Uri.encode(query)}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(navIntent) }.isSuccess) {
                return ExecutionOutcome(true, "Abriendo ruta a «$query»")
            }
        }
        val geoUri = if (query.isBlank()) {
            Uri.parse("geo:0,0")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        }
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(mapIntent) }.isSuccess) {
            return ExecutionOutcome(
                true,
                when {
                    query.isBlank() -> "Abriendo mapas"
                    action.navigation -> "Abriendo ruta a «$query»"
                    else -> "Buscando «$query» en mapas"
                }
            )
        }
        val webQuery = query.ifBlank { "mapas" }
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(webQuery)}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launch(
            context,
            webIntent,
            "Abriendo mapas en el navegador",
            "No se encontró ninguna app de mapas"
        )
    }

    private fun call(context: Context, action: QuickAction.Call): ExecutionOutcome {
        val number = action.number
        val intent = if (number != null) {
            Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
        } else {
            Intent(Intent.ACTION_DIAL)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        return when {
            !launched -> ExecutionOutcome(false, "No se encontró la app de teléfono")
            number != null -> ExecutionOutcome(true, "Abriendo el marcador para $number")
            else -> ExecutionOutcome(
                true,
                "Elige a ${action.contactName ?: "el contacto"} en la app de teléfono"
            )
        }
    }

    private fun openApp(context: Context, action: QuickAction.OpenApp): ExecutionOutcome {
        val packageManager = context.packageManager
        action.packageName?.takeIf { it.isNotBlank() }?.let { packageName ->
            val launch = packageManager.getLaunchIntentForPackage(packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(launch) }.isSuccess) {
                    return ExecutionOutcome(true, "Abriendo ${action.appName}")
                }
            }
        }
        specialIntent(action.specialAction)?.let { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return ExecutionOutcome(true, "Abriendo ${action.appName}")
            }
        }
        // Búsqueda por nombre entre las actividades visibles de otras apps (sin QUERY_ALL_PACKAGES).
        val query = normalizeEs(action.appName).trim()
        if (query.isNotBlank()) {
            val match = runCatching {
                val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                packageManager.queryIntentActivities(launcherIntent, 0).firstOrNull { info ->
                    val label = normalizeEs(info.loadLabel(packageManager).toString())
                    label == query || label.contains(query) || query.contains(label)
                }
            }.getOrNull()
            if (match != null) {
                val launch = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(match.activityInfo.packageName, match.activityInfo.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(launch) }.isSuccess) {
                    return ExecutionOutcome(true, "Abriendo ${action.appName}")
                }
            }
        }
        return ExecutionOutcome(false, "No se encontró la app «${action.appName}» en este dispositivo")
    }

    private fun specialIntent(special: String?): Intent? = when (special) {
        "email" -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        "maps_app" -> Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0"))
        "camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        "calculator" -> Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            "android.intent.category.APP_CALCULATOR"
        )
        "clock" -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
        "settings" -> Intent(Settings.ACTION_SETTINGS)
        "calendar" -> Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            "android.intent.category.APP_CALENDAR"
        )
        "contacts" -> Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            "android.intent.category.APP_CONTACTS"
        )
        "phone" -> Intent(Intent.ACTION_DIAL)
        "messaging" -> Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            "android.intent.category.APP_MESSAGING"
        )
        "gallery" -> Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            "android.intent.category.APP_GALLERY"
        )
        "music" -> Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            "android.intent.category.APP_MUSIC"
        )
        "browser" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
        else -> null
    }

    private fun openCalendarFallback(
        context: Context,
        event: QuickAction.CalendarEvent
    ): ExecutionOutcome = if (QuickActionCalendar.openFallback(context, event)) {
        ExecutionOutcome(true, "Abriendo el calendario para guardar el evento")
    } else {
        ExecutionOutcome(false, "No se encontró una app de calendario")
    }

    private fun launch(
        context: Context,
        intent: Intent,
        successMessage: String,
        failureMessage: String
    ): ExecutionOutcome = if (runCatching { context.startActivity(intent) }.isSuccess) {
        ExecutionOutcome(true, successMessage)
    } else {
        ExecutionOutcome(false, failureMessage)
    }
}
