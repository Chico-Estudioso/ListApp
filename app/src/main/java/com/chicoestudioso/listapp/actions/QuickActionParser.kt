package com.chicoestudioso.listapp.actions

import java.util.Calendar
import java.util.Locale

/** Analiza comandos en español y los convierte en una [QuickAction] ejecutable. */
object QuickActionParser {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun parse(input: String, now: Long = System.currentTimeMillis()): QuickAction {
        val raw = input.trim()
        if (raw.isEmpty()) return QuickAction.Unknown("")
        val norm = normalizeEs(raw)

        parseNote(raw, norm)?.let { return it }
        parseOpenUrl(raw, norm)?.let { return it }
        parseMaps(raw, norm)?.let { return it }
        parseTimer(raw, norm)?.let { return it }
        parseAlarm(raw, norm, now)?.let { return it }
        parseCall(raw, norm)?.let { return it }
        parseOpenApp(raw, norm)?.let { return it }

        val temporal = parseTemporal(raw, norm, now, allowBareAlarmTime = false)
        val hasReminder = REMINDER_WORDS.containsMatchIn(norm)
        val hasGoalWord = GOAL_WORDS.containsMatchIn(norm)
        val hasCalendarKeyword = CALENDAR_KEYWORDS.containsMatchIn(norm)
        val actionStart = ACTION_STARTS.containsMatchIn(norm)
        val createStart = CREATE_GOAL_START.containsMatchIn(norm)

        return when {
            hasReminder || hasGoalWord -> buildGoal(raw, temporal, now) ?: QuickAction.Unknown(raw)
            hasCalendarKeyword -> {
                if (!temporal.hasAnything) QuickAction.Unknown(raw)
                else buildCalendar(raw, temporal, now)
            }
            actionStart -> buildGoal(raw, temporal, now) ?: QuickAction.Unknown(raw)
            createStart -> buildGoal(raw, temporal, now) ?: QuickAction.Unknown(raw)
            temporal.hasAnything -> buildCalendar(raw, temporal, now)
            else -> QuickAction.Unknown(raw)
        }
    }

    // ---------------------------------------------------------------------
    // URL, notas, mapas, temporizador, alarma, llamada y apps
    // ---------------------------------------------------------------------

    private val URL_REGEX = Regex(
        "(https?://[^\\s]+|www\\.[^\\s]+|(?:[a-z0-9-]+\\.)+(?:com|es|org|net|io|dev|app|edu|gob|co|tv|me|info|store|shop|xyz|uk|fr|de|it|pt|mx|ar)(?:/[^\\s]*)?)(?=$|\\s|[),.;!?])"
    )
    private val OPEN_PREFIX = Regex(
        "^(?:abre|abrir|ve\\s+a|ir\\s+a|visita|visitar|entra\\s+en|navega\\s+a|muestrame|muestra|pon|lanza)\\s+(?:(?:la|el|esta)\\s+)?(?:(?:web|pagina|sitio|enlace)\\s+(?:de\\s+)?)?"
    )

    private fun parseOpenUrl(raw: String, norm: String): QuickAction.OpenUrl? {
        val match = URL_REGEX.find(norm) ?: return null
        val prefix = norm.substring(0, match.range.first).trim().trimEnd(':', '-', ' ')
        val allowedPrefix = prefix.isEmpty() || OPEN_PREFIX.matches("$prefix ") ||
            OPEN_PREFIX.matches("$prefix")
        if (!allowedPrefix) return null
        var end = match.range.last + 1
        var url = raw.substring(match.range.first, end)
        while (url.isNotEmpty() && url.last() in ".,;:!?)]}\"'") {
            url = url.dropLast(1)
        }
        if (url.isBlank()) return null
        val normalizedUrl = if (url.startsWith("http://", ignoreCase = true) ||
            url.startsWith("https://", ignoreCase = true)
        ) {
            url
        } else {
            "https://$url"
        }
        // Si el prefijo era "abre la web https://...", el match empieza en el enlace.
        // Si el prefijo era "abre google.com", el match empieza en "google.com".
        return QuickAction.OpenUrl(normalizedUrl)
    }

    private val NOTE_PREFIXES = listOf(
        Regex("^(?:crea(?:me)?|crear|nueva|nuevo|haz(?:me)?|hacer|escribe(?:me)?|escribir|guarda(?:r)?)\\s+(?:una\\s+|un\\s+)?notas?\\b(?:\\s+(?:con|que\\s+diga))?\\s*[:\\-]?\\s*"),
        Regex("^apunta(?:me)?\\s+(?:esto\\s+|todo\\s+)?en\\s+(?:una\\s+|la\\s+|mi\\s+)?(?:nota|notas|bloc\\s+de\\s+notas)\\b\\s*[:\\-]?\\s*"),
        Regex("^apunta(?:me)?\\s+(?:esto|todo)\\s*[:\\-]?\\s*"),
        Regex("^apunta(?:me)?\\s*[:\\-]\\s*"),
        Regex("^guarda(?:r)?\\s+(?:esto\\s+)?(?:en\\s+(?:una\\s+|la\\s+)?nota|como\\s+nota)\\b\\s*[:\\-]?\\s*"),
        Regex("^(?:abre|abrir)\\s+(?:una\\s+|la\\s+|mi\\s+)?notas?\\b\\s*[:\\-]?\\s*"),
        Regex("^notas?\\s*[:\\-]\\s*"),
        Regex("^notas?\\s+")
    )

    private fun parseNote(raw: String, norm: String): QuickAction.CreateNote? {
        val startsWithNote = NOTE_PREFIXES.any { regex ->
            regex.find(norm)?.range?.first == 0
        }
        if (!startsWithNote) return null
        val content = stripLeadingPatterns(raw, NOTE_PREFIXES).trim()
        if (content.isBlank()) return null
        val firstLine = content.lineSequence().firstOrNull()?.trim().orEmpty()
        val title = firstLine.take(48)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
            .ifBlank { "Nota rápida" }
        return QuickAction.CreateNote(title = title, content = content)
    }

    private val MAP_OPEN_REGEX = Regex(
        "^(?:(?:quiero|necesito)\\s+)?(?:abre|abrir|muestra|muestrame|busca|buscar|lanza|lanzar|ver|dame|pon)\\s+(?:en\\s+)?(?:(?:la|el)\\s+app\\s+de\\s+)?(?:google\\s+maps|maps|mapas?)\\b[\\s:,.-]*(?:de\\s+)?"
    )
    private val MAP_NAV_REGEX = Regex(
        "^(?:(?:quiero|necesito)\\s+)?(?:como\\s+(?:llegar|llegas|llego|se\\s+llega|voy|ir)|ruta|navegacion|navegar|llevame)\\s+(?:a|al|hasta|hacia|para)?\\s*"
    )
    private val MAP_DE_REGEX = Regex("^(?:el\\s+|la\\s+)?(?:mapa|mapas|mapa\\s+de)\\s*(?:de\\s+)?")
    private val MAP_WHERE_REGEX = Regex(
        "^(?:(?:quiero|necesito)\\s+)?(?:donde\\s+esta|donde\\s+queda|donde\\s+se\\s+encuentra)\\s+"
    )

    private fun parseMaps(raw: String, norm: String): QuickAction.OpenMaps? {
        val trimmed = norm.trim()
        val open = MAP_OPEN_REGEX.find(trimmed)
        if (open != null) {
            val query = cleanQuery(raw, open.range.last + 1)
            return QuickAction.OpenMaps(query, navigation = false)
        }
        val nav = MAP_NAV_REGEX.find(trimmed)
        if (nav != null) {
            val query = cleanQuery(raw, nav.range.last + 1)
            return QuickAction.OpenMaps(query, navigation = query.isNotBlank())
        }
        val where = MAP_WHERE_REGEX.find(trimmed)
        if (where != null) {
            val query = cleanQuery(raw, where.range.last + 1)
            if (query.isNotBlank()) return QuickAction.OpenMaps(query, navigation = false)
        }
        val mapDe = MAP_DE_REGEX.find(trimmed)
        if (mapDe != null) {
            val query = cleanQuery(raw, mapDe.range.last + 1)
            return QuickAction.OpenMaps(query, navigation = false)
        }
        return null
    }

    private fun cleanQuery(raw: String, fromIndex: Int): String {
        if (fromIndex >= raw.length) return ""
        return raw.substring(fromIndex)
            .trim()
            .trim(':', ',', '.', '-', ';')
            .replace(Regex("^(?:a|al|de|del|en|hasta|hacia|para)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private val TIMER_KEYWORDS = Regex("\\b(?:temporizador|timer|cuenta\\s+atras)\\b")

    private fun parseTimer(raw: String, norm: String): QuickAction.SetTimer? {
        if (!TIMER_KEYWORDS.containsMatchIn(norm)) return null
        val duration = parseDuration(norm) ?: return null
        if (duration.seconds <= 0 || duration.seconds > 86_400) return null
        return QuickAction.SetTimer(duration.seconds)
    }

    private val ALARM_KEYWORDS = Regex("\\b(?:alarma|alarmas|despertador)\\b")
    private val WAKE_START = Regex("^(?:despiertame|despierta(?:me)?|despertar)\\b")

    private fun parseAlarm(raw: String, norm: String, now: Long): QuickAction.SetAlarm? {
        if (!ALARM_KEYWORDS.containsMatchIn(norm) && !WAKE_START.containsMatchIn(norm)) return null
        // "alarma en 8 horas" / "despiértame dentro de 30 minutos".
        if (Regex("\\b(?:en|dentro\\s+de)\\b").containsMatchIn(norm)) {
            val duration = parseDuration(norm)
            if (duration != null && duration.seconds in 1..86_400) {
                val target = Calendar.getInstance().apply {
                    timeInMillis = now
                    add(Calendar.SECOND, duration.seconds)
                }
                return QuickAction.SetAlarm(
                    hour = target.get(Calendar.HOUR_OF_DAY),
                    minute = target.get(Calendar.MINUTE)
                )
            }
        }
        val temporal = parseTemporal(raw, norm, now, allowBareAlarmTime = true)
        if (!temporal.hasTime) return null
        val hour = temporal.hour ?: return null
        val minute = temporal.minute ?: 0
        return QuickAction.SetAlarm(hour = hour, minute = minute)
    }

    private val CALL_START = Regex(
        "^(?:llama(?:r)?|marca(?:r)?|telefonea(?:r)?|haz\\s+una\\s+llamada|llamada)\\b[\\s:,.-]*"
    )
    private val PHONE_REGEX = Regex("\\+?\\d[\\d\\s().-]*\\d")
    private val TEMPORAL_HINT = Regex(
        "\\b(?:manana|hoy|pasado|lunes|martes|miercoles|jueves|viernes|sabado|domingo|a\\s+las?|\\d{1,2}[:/]\\d{2}|recordar|recordatorio|recuerdame|avisame)\\b"
    )

    private fun parseCall(raw: String, norm: String): QuickAction.Call? {
        val start = CALL_START.find(norm.trim()) ?: return null
        val remainderRaw = raw.trim().substring(start.range.last + 1)
        val remainderNorm = normalizeEs(remainderRaw)
        // "llamar al médico mañana a las 9" o "recuérdame llamar..." no es una llamada inmediata.
        if (TEMPORAL_HINT.containsMatchIn(norm) || REMINDER_WORDS.containsMatchIn(norm)) return null
        val phoneMatch = PHONE_REGEX.findAll(remainderNorm).firstOrNull { match ->
            match.value.count { it.isDigit() } >= 3
        }
        if (phoneMatch != null) {
            val phoneRaw = remainderRaw.substring(phoneMatch.range.first, phoneMatch.range.last + 1)
            val digits = phoneRaw.filter { it.isDigit() }
            val number = if (phoneRaw.trimStart().startsWith("+")) "+$digits" else digits
            val withoutPhone = remainderRaw.removeRange(phoneMatch.range.first, phoneMatch.range.last + 1)
            val contact = cleanTitle(withoutPhone, CALL_LEADING)
            return QuickAction.Call(number = number, contactName = contact.takeIf { it.isNotBlank() })
        }
        val contact = cleanTitle(remainderRaw, CALL_LEADING)
        if (contact.isBlank()) return null
        return QuickAction.Call(number = null, contactName = contact)
    }

    private val CALL_LEADING = listOf(Regex("^(?:a|al|para)\\s+"))

    private val OPEN_APP_START = Regex(
        "^(?:abre|abrir|lanza|lanzar|inicia|iniciar|entra\\s+en|ve\\s+a\\s+la\\s+app\\s+de)\\b[\\s:,.-]*"
    )
    private val PACKAGE_NAME = Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")

    private fun parseOpenApp(raw: String, norm: String): QuickAction.OpenApp? {
        val m = OPEN_APP_START.find(norm) ?: return null
        val appRaw = raw.substring(m.range.last + 1).trim().trim(':', ',', '.', '-', '"', '\'')
        if (appRaw.isBlank()) return null
        // "abre una nota" ya se intentó como nota; si no tiene contenido, no es una app.
        if (Regex("^(?:una\\s+|la\\s+|mi\\s+)?notas?\\b").containsMatchIn(normalizeEs(appRaw))) return null
        val target = AppTargets.resolve(appRaw)
        val display = target?.displayName
            ?: appRaw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
        val pkg = target?.packageName ?: appRaw.takeIf { PACKAGE_NAME.matches(it.trim()) }
        return QuickAction.OpenApp(
            appName = display,
            packageName = pkg,
            specialAction = target?.specialAction
        )
    }

    // ---------------------------------------------------------------------
    // Clasificación y construcción de calendario / objetivos
    // ---------------------------------------------------------------------

    private val REMINDER_WORDS = Regex(
        "\\b(?:recordar|recordatorio|recuerdame|recuerda(?:me)?|avisame|avisa(?:me)?)\\b"
    )
    private val GOAL_WORDS = Regex("\\b(?:objetivo|objetivos|tarea|tareas|meta|metas)\\b")
    private val CALENDAR_KEYWORDS = Regex(
        "\\b(?:calendario|evento|eventos|reunion|reuniones|cita|citas|quedada|comida|cena|desayuno|cumpleanos|concierto|vuelo|tren|boda|viaje|entrevista|examen|clase|partido|conferencia)\\b"
    )
    private val CREATE_GOAL_START = Regex(
        "^(?:apunta(?:me)?|anade(?:me)?|anadir|agrega(?:me)?|agregar|crea(?:me)?|crear|pon(?:me)?|poner)\\b[\\s:,.-]*"
    )
    private val ACTION_STARTS = Regex(
        "^(?:llamar|comprar|pagar|estudiar|enviar|hacer|terminar|acabar|preparar|revisar|hablar|escribir|leer|recoger|limpiar|lavar|planchar|cocinar|pedir|reservar|renovar|entregar|presentar|ir\\s+a|sacar|devolver|buscar|mirar|ver|organizar|planificar|empezar|continuar|practicar|entrenar|correr|nadar|meditar|descansar|dormir|despertar|levantarse|ducharse|vestirse|desayunar|comer|cenar|caminar|conducir|viajar|ahorrar|invertir|registrar|anotar)\\b"
    )

    private val GOAL_LEADING = listOf(
        Regex("^(?:recuerdame|recordar|recordatorio|avisame|avisa(?:me)?|recuerda(?:me)?)\\b[\\s:,.-]*"),
        Regex("^(?:(?:un|una|el|la|nuevo|nueva)\\s+)?(?:objetivo|objetivos|tarea|tareas|meta|metas)\\b[\\s:,.-]*"),
        Regex("^(?:anade(?:me)?|anadir|agrega(?:me)?|agregar|apunta(?:me)?|apuntar|crea(?:me)?|crear|pon(?:me)?|poner)\\b[\\s:,.-]*"),
        Regex("^que\\b[\\s:,.-]*"),
        Regex("^(?:un|una)\\s+(?=(?:objetivo|tarea|meta|recordatorio)\\b)")
    )

    private val CALENDAR_LEADING = listOf(
        Regex("^(?:crea(?:me)?|crear|anade(?:me)?|anadir|agrega(?:me)?|agregar|pon(?:me)?|poner|apunta(?:me)?|apuntar|agenda(?:me)?|agendar|mete(?:me)?|meter|inserta(?:me)?|insertar|programa(?:me)?|programar)\\b[\\s:,.-]*"),
        Regex("^(?:(?:un|una|el|la|nuevo|nueva)\\s+)?(?:evento|eventos|calendario)\\b[\\s:,.-]*"),
        Regex("^(?:al|en\\s+el|en\\s+mi|en|para\\s+el|para\\s+mi)\\s+calendario\\b[\\s:,.-]*"),
        Regex("^(?:un|una)\\s+(?=(?:cita|reunion|comida|cena|quedada|evento)\\b)"),
        Regex("^(?:llamado|llamada|titulado|titulada)\\b[\\s:,.-]*"),
        Regex("^que\\b[\\s:,.-]*")
    )
    private val CALENDAR_ANYWHERE = listOf(
        Regex("\\b(?:al|en\\s+el|en\\s+mi|en|para\\s+el|para\\s+mi)\\s+calendario\\b")
    )

    private fun buildGoal(raw: String, temporal: ParsedTemporal, now: Long): QuickAction.CreateGoal? {
        val title = cleanTitle(stripSpans(raw, temporal.spans), GOAL_LEADING)
        if (title.isBlank()) return null
        val start = resolveStart(temporal, now)
        val reminderAt = when {
            temporal.hasTime -> start
            temporal.hasDate -> temporal.dayStart?.let { addHours(it, 9) }
            else -> null
        }
        val dueDate = if (reminderAt == null && temporal.hasDate) temporal.dayStart else null
        return QuickAction.CreateGoal(title = title, dueDate = dueDate, reminderAt = reminderAt)
    }

    private fun buildCalendar(raw: String, temporal: ParsedTemporal, now: Long): QuickAction.CalendarEvent {
        val title = cleanTitle(stripSpans(raw, temporal.spans), CALENDAR_LEADING, CALENDAR_ANYWHERE)
            .ifBlank { "Evento" }
        val allDay = temporal.allDayPhrase || !temporal.hasTime
        val start = if (allDay) {
            temporal.dayStart ?: startOfDay(now)
        } else {
            resolveStart(temporal, now) ?: System.currentTimeMillis()
        }
        val end = if (allDay) {
            addDays(start, 1)
        } else {
            resolveEnd(temporal, start)
        }
        return QuickAction.CalendarEvent(
            title = title,
            startMillis = start,
            endMillis = end,
            allDay = allDay,
            location = null
        )
    }

    // ---------------------------------------------------------------------
    // Fechas, horas y duraciones
    // ---------------------------------------------------------------------

    private data class Span(val start: Int, val end: Int)

    private fun MatchResult.toSpan() = Span(range.first, range.last + 1)

    private fun overlaps(a: Span, b: Span): Boolean = a.start < b.end && b.start < a.end

    private fun overlapsAny(span: Span, spans: List<Span>): Boolean = spans.any { overlaps(span, it) }

    private fun stripSpans(text: String, spans: List<Span>): String {
        if (spans.isEmpty()) return text
        val merged = mutableListOf<Span>()
        spans.sortedBy { it.start }.forEach { span ->
            val clamped = Span(span.start.coerceIn(0, text.length), span.end.coerceIn(0, text.length))
            if (clamped.start >= clamped.end) return@forEach
            if (merged.isNotEmpty() && clamped.start <= merged.last().end) {
                val last = merged.removeAt(merged.lastIndex)
                merged.add(Span(last.start, maxOf(last.end, clamped.end)))
            } else {
                merged.add(clamped)
            }
        }
        val builder = StringBuilder(text)
        merged.sortedByDescending { it.start }.forEach { span ->
            builder.replace(span.start, span.end, " ")
        }
        return builder.toString().replace(Regex("\\s+"), " ").trim()
    }

    private data class DurationResult(val seconds: Int, val spans: List<Span>)

    private fun parseDuration(norm: String): DurationResult? {
        if (norm.isBlank()) return null
        var total = 0
        val spans = mutableListOf<Span>()
        fun add(match: MatchResult, seconds: Int) {
            val span = Span(match.range.first, match.range.last + 1)
            if (overlapsAny(span, spans)) return
            spans += span
            total += seconds
        }

        val specials: List<Pair<Regex, (MatchResult) -> Int>> = listOf(
            Regex("\\b(\\d{1,3})\\s+horas?\\s+y\\s+media\\b") to { m ->
                m.groupValues[1].toInt() * 3600 + 1800
            },
            Regex("\\b(\\d{1,3})\\s+minutos?\\s+y\\s+medio\\b") to { m ->
                m.groupValues[1].toInt() * 60 + 30
            },
            Regex("\\bmedia\\s+hora\\b") to { _ -> 1800 },
            Regex("\\btres\\s+cuartos\\s+de\\s+hora\\b") to { _ -> 2700 },
            Regex("\\b(?:un\\s+)?cuarto\\s+de\\s+hora\\b") to { _ -> 900 },
            Regex("\\bhora\\s+y\\s+media\\b") to { _ -> 5400 },
            Regex("\\bminuto\\s+y\\s+medio\\b") to { _ -> 90 }
        )
        specials.forEach { (regex, secondsFor) ->
            regex.findAll(norm).forEach { add(it, secondsFor(it)) }
        }

        val decimalRegex = Regex(
            "\\b(\\d{1,3})[,.](\\d{1,2})\\s*(horas?|h(?![a-z])|minutos?|mins?\\b|min\\b|segundos?|segs?\\b|seg\\b)"
        )
        decimalRegex.findAll(norm).forEach { m ->
            val whole = m.groupValues[1].toIntOrNull() ?: return@forEach
            val fracText = m.groupValues[2]
            val frac = fracText.toDouble() / Math.pow(10.0, fracText.length.toDouble())
            val unit = m.groupValues[3]
            val multiplier = when {
                unit.startsWith("h") -> 3600
                unit.startsWith("min") -> 60
                else -> 1
            }
            add(m, Math.round((whole + frac) * multiplier).toInt())
        }

        val unitRegex = Regex(
            "\\b(?:(\\d{1,4})|(un|una|uno))\\s*(horas?|h(?![a-z])|minutos?|mins?\\b|min\\b|m\\b|segundos?|segs?\\b|seg\\b|s\\b)"
        )
        unitRegex.findAll(norm).forEach { m ->
            val amount = m.groupValues[1].toIntOrNull() ?: 1
            val unit = m.groupValues[3]
            val multiplier = when {
                unit.startsWith("h") -> 3600
                unit.startsWith("min") || unit == "m" -> 60
                else -> 1
            }
            add(m, amount * multiplier)
        }

        if (total <= 0) return null
        return DurationResult(total, spans)
    }

    private data class DateSpec(
        val relativeDays: Int? = null,
        val weekday: Int? = null,
        val forceNextWeek: Boolean = false,
        val day: Int? = null,
        val month: Int? = null,
        val year: Int? = null
    )

    private data class DateCandidate(
        val start: Int,
        val end: Int,
        val spec: DateSpec,
        val explicit: Boolean,
        val weekdayOnly: Boolean
    )

    private data class ParsedTemporal(
        val dayStart: Long?,
        val explicitDate: Boolean,
        val weekdayOnly: Boolean,
        val hasTime: Boolean,
        val hour: Int?,
        val minute: Int?,
        val endMinutesFromDayStart: Int?,
        val durationSeconds: Int?,
        val allDayPhrase: Boolean,
        val spans: List<Span>
    ) {
        val hasDate: Boolean get() = dayStart != null
        val hasAnything: Boolean get() = hasDate || hasTime
    }

    private fun parseTemporal(
        raw: String,
        norm: String,
        now: Long,
        allowBareAlarmTime: Boolean
    ): ParsedTemporal {
        val today = startOfDay(now)
        val occupied = mutableListOf<Span>()
        val periodSpans = mutableListOf<Span>()
        val dateCandidates = mutableListOf<DateCandidate>()
        var period: String? = null

        // "esta mañana/tarde/noche/madrugada" se considera fecha de hoy y periodo del día.
        val estaRegex = Regex("\\besta\\s+(manana|tarde|noche|madrugada)\\b")
        estaRegex.findAll(norm).forEach { m ->
            val span = m.toSpan()
            if (!overlapsAny(span, occupied)) {
                occupied += span
                periodSpans += span
                if (period == null) period = m.groupValues[1]
                dateCandidates += DateCandidate(
                    start = span.start,
                    end = span.end,
                    spec = DateSpec(relativeDays = 0),
                    explicit = true,
                    weekdayOnly = false
                )
            }
        }

        // "de la mañana/tarde/noche/madrugada", "por la ...".
        val periodRegex = Regex("\\b(?:de|por)\\s+la\\s+(manana|tarde|noche|madrugada)\\b")
        periodRegex.findAll(norm).forEach { m ->
            val span = m.toSpan()
            if (!overlapsAny(span, occupied)) {
                occupied += span
                periodSpans += span
                if (period == null) period = m.groupValues[1]
            }
        }

        fun addDate(match: MatchResult, spec: DateSpec, explicit: Boolean, weekdayOnly: Boolean = false) {
            val span = match.toSpan()
            if (overlapsAny(span, occupied)) return
            occupied += span
            dateCandidates += DateCandidate(
                start = span.start,
                end = span.end,
                spec = spec,
                explicit = explicit,
                weekdayOnly = weekdayOnly
            )
        }

        Regex("\\bpasado\\s+manana\\b").findAll(norm).forEach { m ->
            addDate(m, DateSpec(relativeDays = 2), explicit = true)
        }
        Regex("\\bhoy\\b").findAll(norm).forEach { m ->
            addDate(m, DateSpec(relativeDays = 0), explicit = true)
        }
        Regex("\\b(?:en|dentro\\s+de)\\s+(\\d{1,2})\\s+dias?\\b").findAll(norm).forEach { m ->
            val days = m.groupValues[1].toIntOrNull() ?: return@forEach
            if (days in 0..366) addDate(m, DateSpec(relativeDays = days), explicit = true)
        }

        Regex("\\b(\\d{1,2})\\s*[/-]\\s*(\\d{1,2})(?:\\s*[/-]\\s*(\\d{2,4}))?\\b").findAll(norm).forEach { m ->
            val day = m.groupValues[1].toIntOrNull() ?: return@forEach
            val month = m.groupValues[2].toIntOrNull() ?: return@forEach
            val yearRaw = m.groupValues.getOrNull(3).orEmpty()
            val year = yearRaw.toIntOrNull()?.let { if (it < 100) 2000 + it else it }
            if (day in 1..31 && month in 1..12) {
                addDate(m, DateSpec(day = day, month = month - 1, year = year), explicit = true)
            }
        }

        val monthNames = "enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|setiembre|octubre|noviembre|diciembre"
        val monthRegex = Regex("\\b(\\d{1,2})\\s+(?:de\\s+)?($monthNames)(?:\\s+(?:de|del)\\s+(\\d{4}))?\\b")
        monthRegex.findAll(norm).forEach { m ->
            val day = m.groupValues[1].toIntOrNull() ?: return@forEach
            val month = monthNumber(m.groupValues[2]) ?: return@forEach
            val year = m.groupValues.getOrNull(3)?.toIntOrNull()
            if (day in 1..31) {
                addDate(m, DateSpec(day = day, month = month, year = year), explicit = true)
            }
        }

        val weekdayNames = mapOf(
            "domingo" to Calendar.SUNDAY,
            "lunes" to Calendar.MONDAY,
            "martes" to Calendar.TUESDAY,
            "miercoles" to Calendar.WEDNESDAY,
            "jueves" to Calendar.THURSDAY,
            "viernes" to Calendar.FRIDAY,
            "sabado" to Calendar.SATURDAY
        )
        Regex("\\b(?:(el|este|proximo|proxima)\\s+)?(lunes|martes|miercoles|jueves|viernes|sabado|domingo)\\b")
            .findAll(norm).forEach { m ->
                val weekday = weekdayNames[m.groupValues[2]] ?: return@forEach
                val prefix = m.groupValues[1]
                addDate(
                    m,
                    DateSpec(
                        weekday = weekday,
                        forceNextWeek = prefix == "proximo" || prefix == "proxima"
                    ),
                    explicit = false,
                    weekdayOnly = true
                )
            }

        Regex("\\bmanana\\b").findAll(norm).forEach { m ->
            addDate(m, DateSpec(relativeDays = 1), explicit = true)
        }

        val chosenDate = dateCandidates.minByOrNull { it.start }
        val dateSpan = chosenDate?.let { Span(it.start, it.end) }
        var dayStart: Long? = null
        var explicitDate = false
        var weekdayOnly = false
        if (chosenDate != null) {
            val resolved = resolveDateCandidate(chosenDate.spec, today)
            if (resolved != null) {
                dayStart = resolved
                explicitDate = chosenDate.explicit
                weekdayOnly = chosenDate.weekdayOnly
            }
        }

        val allDayMatch = Regex("\\btodo\\s+el\\s+dia\\b").find(norm)
        val allDaySpan = allDayMatch?.toSpan()?.takeIf { !overlapsAny(it, listOfNotNull(dateSpan)) }
        val blocked = listOfNotNull(dateSpan, allDaySpan)

        var hour: Int? = null
        var minute: Int? = null
        var endMinutes: Int? = null
        var timeSpan: Span? = null
        var extraSpan: Span? = null
        var durationSeconds: Int? = null
        var durationSpan: Span? = null

        fun applyTimeBase(rawHour: Int, rawMinute: Int, ampm: String?): Pair<Int, Int>? {
            var h = rawHour
            var m = rawMinute
            if (m < 0) {
                m += 60
                h -= 1
                if (h < 0) h = 23
            }
            if (m !in 0..59) return null
            if (!ampm.isNullOrBlank()) {
                if (h !in 1..12) return null
                if (ampm == "p" && h < 12) h += 12
                if (ampm == "a" && h == 12) h = 0
            } else {
                if (h !in 0..23) return null
                h = applyPeriod(h, period)
            }
            return h to m
        }

        // 1) Palabras especiales: mediodía / medianoche.
        Regex("\\b(?:(?:a|para)\\s+)?(?:la\\s+|el\\s+)?(mediodia|medianoche)\\b").findAll(norm).forEach { m ->
            if (timeSpan == null) {
                val span = m.toSpan()
                if (!overlapsAny(span, blocked)) {
                    timeSpan = span
                    hour = if (m.groupValues[1] == "mediodia") 12 else 0
                    minute = 0
                }
            }
        }

        // 2) Rango explícito: "de 10 a 11:30", "desde las 16 hasta las 18".
        val rangeRegex = Regex(
            "\\b(?:de|desde)\\s+(?:las?\\s+)?(\\d{1,2})(?:(?:[:.](\\d{2}))|(?:\\s*h(?![a-z])\\s*(\\d{2})?))?\\s+(?:a|hasta)\\s+(?:las?\\s+)?(\\d{1,2})(?:(?:[:.](\\d{2}))|(?:\\s*h(?![a-z])\\s*(\\d{2})?))?\\b"
        )
        if (timeSpan == null) {
            rangeRegex.findAll(norm).forEach { m ->
                if (timeSpan == null) {
                    val span = m.toSpan()
                    if (!overlapsAny(span, blocked)) {
                        val h1 = m.groupValues[1].toIntOrNull()
                        val m1Colon = m.groupValues[2]
                        val m1H = m.groupValues[3]
                        val h2 = m.groupValues[4].toIntOrNull()
                        val m2Colon = m.groupValues[5]
                        val m2H = m.groupValues[6]
                        val min1 = when {
                            m1Colon.isNotBlank() -> m1Colon.toIntOrNull() ?: -1
                            m1H.isNotBlank() -> m1H.toIntOrNull() ?: -1
                            else -> 0
                        }
                        val min2 = when {
                            m2Colon.isNotBlank() -> m2Colon.toIntOrNull() ?: -1
                            m2H.isNotBlank() -> m2H.toIntOrNull() ?: -1
                            else -> 0
                        }
                        if (h1 != null && h2 != null && h1 in 0..23 && h2 in 0..23 && min1 in 0..59 && min2 in 0..59) {
                            val (a, b) = adjustRangeHours(h1, h2, period)
                            val startTotal = a * 60 + min1
                            val endTotal = b * 60 + min2
                            if (a in 0..23 && endTotal > startTotal) {
                                timeSpan = span
                                hour = a
                                minute = min1
                                endMinutes = endTotal
                            }
                        }
                    }
                }
            }
        }

        // 3) Hora única: "a las 7", "a las 7:30", "7h", "10:15", "7 pm", "7 y media".
        if (timeSpan == null) {
            data class TimeCandidate(
                val span: Span,
                val hour: Int,
                val minute: Int,
                val ampm: String
            )

            val candidates = mutableListOf<TimeCandidate>()
            val lasRegex = Regex(
                "\\b(?:(?:a|hasta|desde|sobre|para)\\s+)?las?\\s+(\\d{1,2})(?:(?:[:.](\\d{2}))|(?:\\s*h(?![a-z])\\s*(\\d{2})?)|(?:\\s*y\\s*(media|cuarto))|(?:\\s*menos\\s+cuarto))?(?:\\s*([ap])\\.?\\s*m\\.?)?(?!\\d)"
            )
            lasRegex.findAll(norm).forEach { m ->
                if (overlapsAny(m.toSpan(), blocked)) return@forEach
                val h = m.groupValues[1].toIntOrNull() ?: return@forEach
                val minColon = m.groupValues[2]
                val minH = m.groupValues[3]
                val yWord = m.groupValues[4]
                val matchedValue = m.value
                val minute = when {
                    minColon.isNotBlank() -> minColon.toIntOrNull() ?: -1
                    minH.isNotBlank() -> minH.toIntOrNull() ?: -1
                    yWord == "media" -> 30
                    yWord == "cuarto" -> 15
                    matchedValue.contains("menos cuarto") -> -15
                    else -> 0
                }
                candidates += TimeCandidate(m.toSpan(), h, minute, m.groupValues[5])
            }

            val colonHRegex = Regex(
                "\\b(\\d{1,2})(?:(?:[:.](\\d{2}))|(?:\\s*h(?![a-z])\\s*(\\d{2})?))(?:\\s*([ap])\\.?\\s*m\\.?)?(?!\\d)"
            )
            colonHRegex.findAll(norm).forEach { m ->
                if (overlapsAny(m.toSpan(), blocked)) return@forEach
                val h = m.groupValues[1].toIntOrNull() ?: return@forEach
                val minColon = m.groupValues[2]
                val minH = m.groupValues[3]
                val minute = when {
                    minColon.isNotBlank() -> minColon.toIntOrNull() ?: -1
                    minH.isNotBlank() -> minH.toIntOrNull() ?: -1
                    else -> 0
                }
                candidates += TimeCandidate(m.toSpan(), h, minute, m.groupValues[4])
            }

            val ampmRegex = Regex("\\b(\\d{1,2})\\s*([ap])\\.?\\s*m\\.?\\b")
            ampmRegex.findAll(norm).forEach { m ->
                if (overlapsAny(m.toSpan(), blocked)) return@forEach
                val h = m.groupValues[1].toIntOrNull() ?: return@forEach
                candidates += TimeCandidate(m.toSpan(), h, 0, m.groupValues[2])
            }

            val chosenTime = candidates
                .sortedWith(compareBy<TimeCandidate> { it.span.start }.thenByDescending { it.span.end - it.span.start })
                .firstOrNull { candidate ->
                    val base = applyTimeBase(candidate.hour, candidate.minute, candidate.ampm.ifBlank { null })
                    base != null
                }
            if (chosenTime != null) {
                val base = applyTimeBase(chosenTime.hour, chosenTime.minute, chosenTime.ampm.ifBlank { null })
                if (base != null) {
                    hour = base.first
                    minute = base.second
                    timeSpan = chosenTime.span
                }
            }
        }

        // 4) Alarma sin "a las": "alarma 7", "despiértame 7:30" (7:30 ya lo cazó el patrón anterior).
        if (allowBareAlarmTime && timeSpan == null) {
            Regex("\\b(\\d{1,2})(?:[:.](\\d{2}))?\\b").findAll(norm).forEach { m ->
                if (timeSpan == null && !overlapsAny(m.toSpan(), blocked)) {
                    val h = m.groupValues[1].toIntOrNull() ?: return@forEach
                    val min = m.groupValues[2].ifBlank { "0" }.toIntOrNull() ?: return@forEach
                    if (h in 0..23 && min in 0..59) {
                        timeSpan = m.toSpan()
                        hour = applyPeriod(h, period)
                        minute = min
                    }
                }
            }
        }

        // 5) Fin explícito tras la hora de inicio: "a las 10 hasta las 11:30".
        if (timeSpan != null && endMinutes == null && hour != null && minute != null) {
            val startTotal = hour!! * 60 + minute!!
            val fromEnd = timeSpan!!.end
            val tail = norm.substring(fromEnd)
            val endMatch = Regex(
                "^\\s*(?:hasta|a)\\s+(?:las?\\s+)?(\\d{1,2})(?:(?:[:.](\\d{2}))|(?:\\s*h(?![a-z])\\s*(\\d{2})?)|(?:\\s*y\\s*(media|cuarto)))?(?:\\s*([ap])\\.?\\s*m\\.?)?(?!\\d)"
            ).find(tail)
            if (endMatch != null) {
                val h2raw = endMatch.groupValues[1].toIntOrNull()
                val m2Colon = endMatch.groupValues[2]
                val m2H = endMatch.groupValues[3]
                val yWord = endMatch.groupValues[4]
                val ampm = endMatch.groupValues[5]
                val min2 = when {
                    m2Colon.isNotBlank() -> m2Colon.toIntOrNull() ?: -1
                    m2H.isNotBlank() -> m2H.toIntOrNull() ?: -1
                    yWord == "media" -> 30
                    yWord == "cuarto" -> 15
                    else -> 0
                }
                if (h2raw != null && min2 in 0..59) {
                    val base = applyTimeBase(h2raw, min2, ampm.ifBlank { null })
                    if (base != null) {
                        var endTotal = base.first * 60 + base.second
                        var guard = 0
                        while (endTotal <= startTotal && guard < 3) {
                            endTotal += 12 * 60
                            guard++
                        }
                        if (endTotal > startTotal) {
                            endMinutes = endTotal
                            val spanStart = fromEnd + endMatch.range.first
                            val spanEnd = fromEnd + endMatch.range.last + 1
                            extraSpan = Span(spanStart, spanEnd)
                        }
                    }
                }
            }
        }

        // 6) Duración: "durante 1 hora y media".
        if (timeSpan != null && endMinutes == null) {
            val durante = Regex("\\bdurante\\b").find(norm)
            if (durante != null) {
                val offset = durante.range.last + 1
                val tail = norm.substring(offset)
                val duration = parseDuration(tail)
                if (duration != null && duration.seconds > 0) {
                    val lastEnd = duration.spans.maxOfOrNull { it.end } ?: 0
                    durationSeconds = duration.seconds
                    durationSpan = Span(durante.range.first, (offset + lastEnd).coerceAtMost(norm.length))
                }
            }
        }

        var resolvedDayStart = dayStart
        var resolvedExplicit = explicitDate
        if (allDaySpan != null && timeSpan == null && resolvedDayStart == null) {
            resolvedDayStart = today
            resolvedExplicit = true
        }

        val spans = mutableListOf<Span>()
        dateSpan?.let { if (dayStart != null) spans += it }
        spans += periodSpans
        allDaySpan?.let { spans += it }
        timeSpan?.let { spans += it }
        extraSpan?.let { spans += it }
        durationSpan?.let { spans += it }

        return ParsedTemporal(
            dayStart = resolvedDayStart,
            explicitDate = resolvedExplicit,
            weekdayOnly = weekdayOnly,
            hasTime = timeSpan != null && hour != null,
            hour = hour,
            minute = minute,
            endMinutesFromDayStart = endMinutes,
            durationSeconds = durationSeconds,
            allDayPhrase = allDaySpan != null,
            spans = spans
        )
    }

    private fun resolveDateCandidate(spec: DateSpec, today: Long): Long? {
        val cal = Calendar.getInstance()
        cal.timeInMillis = today
        when {
            spec.relativeDays != null -> {
                cal.add(Calendar.DAY_OF_YEAR, spec.relativeDays)
                return cal.timeInMillis
            }
            spec.weekday != null -> {
                val current = cal.get(Calendar.DAY_OF_WEEK)
                var diff = (spec.weekday - current + 7) % 7
                if (spec.forceNextWeek && diff == 0) diff = 7
                cal.add(Calendar.DAY_OF_YEAR, diff)
                return cal.timeInMillis
            }
            spec.day != null && spec.month != null -> {
                val year = spec.year ?: cal.get(Calendar.YEAR)
                cal.clear()
                cal.set(year, spec.month, spec.day)
                if (cal.get(Calendar.YEAR) != year ||
                    cal.get(Calendar.MONTH) != spec.month ||
                    cal.get(Calendar.DAY_OF_MONTH) != spec.day
                ) return null
                if (spec.year == null && cal.timeInMillis < today) cal.add(Calendar.YEAR, 1)
                return cal.timeInMillis
            }
        }
        return null
    }

    private fun resolveStart(temporal: ParsedTemporal, now: Long): Long? {
        if (!temporal.hasAnything) return null
        if (!temporal.hasTime) return temporal.dayStart
        val base = temporal.dayStart ?: startOfDay(now)
        val cal = Calendar.getInstance().apply {
            timeInMillis = base
            set(Calendar.HOUR_OF_DAY, temporal.hour ?: 0)
            set(Calendar.MINUTE, temporal.minute ?: 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (temporal.dayStart == null) {
            if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
        } else if (temporal.weekdayOnly) {
            if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 7)
        }
        return cal.timeInMillis
    }

    private fun resolveEnd(temporal: ParsedTemporal, start: Long): Long {
        if (temporal.allDayPhrase || !temporal.hasTime) return addDays(start, 1)
        val endMinutes = temporal.endMinutesFromDayStart
        if (endMinutes != null) {
            val dayBase = startOfDayInCurrentZone(start)
            var end = dayBase + endMinutes * 60_000L
            if (end <= start) end += DAY_MS
            return end
        }
        val duration = temporal.durationSeconds ?: 3600
        return start + duration * 1000L
    }

    private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun startOfDayInCurrentZone(millis: Long): Long = startOfDay(millis)

    private fun addDays(millis: Long, days: Int): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        add(Calendar.DAY_OF_YEAR, days)
    }.timeInMillis

    private fun addHours(millis: Long, hours: Int): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        add(Calendar.HOUR_OF_DAY, hours)
    }.timeInMillis

    private fun applyPeriod(hour: Int, period: String?): Int {
        val adjusted = when (period) {
            "tarde" -> if (hour in 1..11) hour + 12 else hour
            "noche" -> when (hour) {
                12 -> 0
                in 1..11 -> hour + 12
                else -> hour
            }
            "madrugada" -> if (hour == 12) 0 else hour
            else -> hour
        }
        return ((adjusted % 24) + 24) % 24
    }

    private fun adjustRangeHours(h1: Int, h2: Int, period: String?): Pair<Int, Int> {
        val startAdjusted = applyPeriod(h1, period)
        val endAdjusted = applyPeriod(h2, period)
        if (endAdjusted > startAdjusted) return startAdjusted to endAdjusted
        // Rangos nocturnos que cruzan medianoche: "de 11 a 2 de la noche" = 23:00–02:00.
        if (period == "noche" && startAdjusted >= 18) {
            val crossDayEnd = when (h2) {
                12 -> 24
                in 1..11 -> h2 + 24
                else -> endAdjusted
            }
            if (crossDayEnd > startAdjusted) return startAdjusted to crossDayEnd
        }
        // Casos como "de 10 a 1 de la tarde": el periodo se aplica al final, no a la hora de inicio.
        if (period != null && endAdjusted > h1) return h1 to endAdjusted
        var end = endAdjusted
        var guard = 0
        while (end <= startAdjusted && guard < 3) {
            end += 12
            guard++
        }
        return startAdjusted to end
    }

    // ---------------------------------------------------------------------
    // Limpieza de títulos
    // ---------------------------------------------------------------------

    private fun cleanTitle(
        raw: String,
        leadingPatterns: List<Regex>,
        anywherePatterns: List<Regex> = emptyList()
    ): String {
        var text = raw.replace(Regex("\\s+"), " ").trim()
        text = removePatternsAnywhere(text, anywherePatterns)
        repeat(4) {
            val matched = leadingPatterns.firstNotNullOfOrNull { regex ->
                regex.find(normalizeEs(text))?.takeIf { it.range.first == 0 }
            } ?: return@repeat
            val cut = matched.range.last + 1
            if (cut >= text.length) {
                text = ""
            } else {
                text = text.substring(cut).trimStart(' ', ':', ',', '.', '-', '–', '—', ';')
            }
        }
        text = trimDanglingConnectors(text)
        // Quita conectores iniciales que quedan tras eliminar la fecha o la hora ("el 25", "para el lunes").
        repeat(2) {
            if (text.isBlank()) return@repeat
            val norm = normalizeEs(text)
            val match = Regex("^(?:que|a|al|de|del|el|para|en)\\b[\\s,:-]*").find(norm)
            if (match != null && match.range.first == 0) {
                text = text.substring(match.range.last + 1).trim()
            }
        }
        text = text.trim().trim(':', ',', '.', '-', '–', '—', ';')
        if (text.isBlank()) return ""
        return text.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(spanishLocale) else ch.toString() }
    }

    private fun trimDanglingConnectors(raw: String): String {
        var text = raw.trim()
        val regex = Regex("\\s+(?:a|al|de|del|el|la|los|las|para|que|en|por|y|e|o|u)$")
        repeat(3) {
            val match = regex.find(normalizeEs(text)) ?: return@repeat
            text = text.substring(0, match.range.first).trimEnd(' ', ',', ':', '-', '–', '—', ';')
        }
        return text
    }

    private fun removePatternsAnywhere(raw: String, patterns: List<Regex>): String {
        if (patterns.isEmpty()) return raw
        var current = raw
        repeat(2) {
            val norm = normalizeEs(current)
            val spans = patterns.flatMap { regex ->
                regex.findAll(norm).map { Span(it.range.first, it.range.last + 1) }
            }.filter { it.end <= current.length && it.start < it.end }
            if (spans.isEmpty()) return current
            val sorted = mutableListOf<Span>()
            spans.sortedBy { it.start }.forEach { span ->
                if (sorted.isNotEmpty() && span.start <= sorted.last().end) {
                    val last = sorted.removeAt(sorted.lastIndex)
                    sorted.add(Span(last.start, maxOf(last.end, span.end)))
                } else {
                    sorted.add(span)
                }
            }
            current = stripSpans(current, sorted)
        }
        return current
    }

    private fun stripLeadingPatterns(raw: String, patterns: List<Regex>): String {
        var text = raw.trim()
        val norm = normalizeEs(text)
        val match = patterns.firstOrNull { regex ->
            regex.find(norm)?.range?.first == 0
        }?.find(norm) ?: return text
        val cut = match.range.last + 1
        text = if (cut >= text.length) "" else text.substring(cut).trimStart()
        return text
    }

    private fun monthNumber(name: String): Int? = when (name) {
        "enero" -> 0
        "febrero" -> 1
        "marzo" -> 2
        "abril" -> 3
        "mayo" -> 4
        "junio" -> 5
        "julio" -> 6
        "agosto" -> 7
        "septiembre", "setiembre" -> 8
        "octubre" -> 9
        "noviembre" -> 10
        "diciembre" -> 11
        else -> null
    }

    private val spanishLocale = Locale.forLanguageTag("es-ES")
}

/** Normaliza a minúsculas y sin tildes conservando la longitud del texto original. */
internal fun normalizeEs(text: String): String {
    val builder = StringBuilder(text.length)
    for (rawChar in text) {
        val ch = rawChar.lowercaseChar()
        val mapped = when (ch) {
            'á', 'à', 'ä', 'â', 'ã' -> 'a'
            'é', 'è', 'ë', 'ê' -> 'e'
            'í', 'ì', 'ï', 'î' -> 'i'
            'ó', 'ò', 'ö', 'ô', 'õ' -> 'o'
            'ú', 'ù', 'ü', 'û' -> 'u'
            'ñ' -> 'n'
            'ç' -> 'c'
            else -> ch
        }
        builder.append(mapped)
    }
    return builder.toString()
}
