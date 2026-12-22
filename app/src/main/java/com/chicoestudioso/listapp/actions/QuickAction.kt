package com.chicoestudioso.listapp.actions

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Acciones que ListApp puede ejecutar desde el diálogo de acción rápida o desde un texto compartido. */
sealed interface QuickAction {
    data class SetAlarm(
        val hour: Int,
        val minute: Int,
        val label: String? = null
    ) : QuickAction

    data class SetTimer(
        val seconds: Int,
        val label: String? = null
    ) : QuickAction

    data class CalendarEvent(
        val title: String,
        val startMillis: Long,
        val endMillis: Long,
        val allDay: Boolean = false,
        val location: String? = null
    ) : QuickAction

    data class CreateGoal(
        val title: String,
        val dueDate: Long? = null,
        val reminderAt: Long? = null
    ) : QuickAction

    data class CreateNote(
        val title: String,
        val content: String
    ) : QuickAction

    data class OpenUrl(val url: String) : QuickAction

    data class OpenMaps(
        val query: String = "",
        val navigation: Boolean = false
    ) : QuickAction

    data class Call(
        val number: String? = null,
        val contactName: String? = null
    ) : QuickAction

    data class OpenApp(
        val appName: String,
        val packageName: String? = null,
        val specialAction: String? = null
    ) : QuickAction

    data class Unknown(val raw: String) : QuickAction
}

/** Textos y formato en español para la vista previa de una [QuickAction]. */
object QuickActionText {

    private val spanishLocale = Locale.forLanguageTag("es-ES")
    private val dayTimeFormat = SimpleDateFormat("EEEE d 'de' MMMM 'a las' HH:mm", spanishLocale)
    private val dayFormat = SimpleDateFormat("EEEE d 'de' MMMM", spanishLocale)

    fun glyph(action: QuickAction): String = when (action) {
        is QuickAction.SetAlarm -> "⏰"
        is QuickAction.SetTimer -> "⏱️"
        is QuickAction.CalendarEvent -> "📅"
        is QuickAction.CreateGoal -> "✅"
        is QuickAction.CreateNote -> "📝"
        is QuickAction.OpenUrl -> "🌐"
        is QuickAction.OpenMaps -> "🗺️"
        is QuickAction.Call -> "📞"
        is QuickAction.OpenApp -> "📱"
        is QuickAction.Unknown -> "❓"
    }

    fun title(action: QuickAction): String = when (action) {
        is QuickAction.SetAlarm -> "Fijar alarma a las ${twoDigits(action.hour)}:${twoDigits(action.minute)}"
        is QuickAction.SetTimer -> "Iniciar temporizador"
        is QuickAction.CalendarEvent -> "Añadir evento al calendario"
        is QuickAction.CreateGoal -> if (action.reminderAt != null) "Crear recordatorio" else "Crear objetivo"
        is QuickAction.CreateNote -> "Crear nota"
        is QuickAction.OpenUrl -> "Abrir enlace"
        is QuickAction.OpenMaps -> if (action.navigation) "Cómo llegar" else "Buscar en mapas"
        is QuickAction.Call -> "Llamar"
        is QuickAction.OpenApp -> "Abrir ${action.appName}"
        is QuickAction.Unknown -> "No he entendido el comando"
    }

    fun details(action: QuickAction): List<String> = buildList {
        when (action) {
            is QuickAction.SetAlarm -> {
                add("Se fijará en la app de reloj del sistema.")
            }
            is QuickAction.SetTimer -> {
                add("Duración: ${formatDuration(action.seconds)}")
            }
            is QuickAction.CalendarEvent -> {
                add(action.title)
                if (action.allDay) {
                    add("${capitalize(dayFormat.format(Date(action.startMillis)))} · todo el día")
                } else {
                    add(
                        "${capitalize(dayTimeFormat.format(Date(action.startMillis)))}" +
                            " – ${dayTimeFormat.format(Date(action.endMillis)).substringAfterLast("las ")}"
                    )
                }
                add("Se guardará directamente en tu calendario (o se abrirá para confirmar si falta permiso).")
            }
            is QuickAction.CreateGoal -> {
                add(action.title)
                action.reminderAt?.let { add("Recordatorio: ${describeDate(it)}") }
                action.dueDate?.let { add("Fecha límite: ${capitalize(dayFormat.format(Date(it)))}") }
                if (action.reminderAt == null && action.dueDate == null) add("Se añadirá a la pestaña Objetivos.")
            }
            is QuickAction.CreateNote -> {
                add(action.title)
                if (action.content.isNotBlank() && action.content != action.title) {
                    add(action.content.lineSequence().take(3).joinToString(" ").take(140))
                }
                add("Se guardará en la pestaña Notas.")
            }
            is QuickAction.OpenUrl -> add(action.url)
            is QuickAction.OpenMaps -> add(
                when {
                    action.query.isBlank() -> "Se abrirá la app de mapas."
                    action.navigation -> "Ruta hasta «${action.query}»."
                    else -> "Buscar «${action.query}» en mapas."
                }
            )
            is QuickAction.Call -> {
                val target = action.number ?: action.contactName ?: "contacto"
                add("Se abrirá el marcador para $target.")
                if (action.number == null && !action.contactName.isNullOrBlank()) {
                    add("Busca a ${action.contactName} en Contactos y pulsa llamar.")
                }
            }
            is QuickAction.OpenApp -> add("Se abrirá ${action.appName}.")
            is QuickAction.Unknown -> {
                add("Prueba con: «alarma a las 7:30», «evento mañana a las 10 reunión», «recordar mañana a las 9 llamar al médico», «nota: ideas», «temporizador de 10 minutos», «abrir WhatsApp» o «llamar al 600123123».")
            }
        }
    }

    fun primaryLabel(action: QuickAction): String = when (action) {
        is QuickAction.SetAlarm -> "Fijar alarma"
        is QuickAction.SetTimer -> "Iniciar"
        is QuickAction.CalendarEvent -> "Añadir al calendario"
        is QuickAction.CreateGoal -> if (action.reminderAt != null) "Crear recordatorio" else "Crear objetivo"
        is QuickAction.CreateNote -> "Crear nota"
        is QuickAction.OpenUrl -> "Abrir enlace"
        is QuickAction.OpenMaps -> if (action.navigation) "Abrir ruta" else "Buscar en mapas"
        is QuickAction.Call -> "Abrir marcador"
        is QuickAction.OpenApp -> "Abrir app"
        is QuickAction.Unknown -> "Ejecutar"
    }

    fun formatDuration(seconds: Int): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return buildList {
            if (hours > 0) add("$hours h")
            if (minutes > 0) add("$minutes min")
            if (secs > 0 || isEmpty()) add("$secs s")
        }.joinToString(" ")
    }

    private fun describeDate(millis: Long): String {
        val formatted = dayTimeFormat.format(Date(millis))
        return capitalize(formatted)
    }

    private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

    private fun capitalize(text: String): String =
        text.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(spanishLocale) else ch.toString() }
}
