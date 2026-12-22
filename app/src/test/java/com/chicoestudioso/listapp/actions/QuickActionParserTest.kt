package com.chicoestudioso.listapp.actions

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class QuickActionParserTest {

    private lateinit var originalZone: TimeZone
    private lateinit var originalLocale: Locale

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        originalLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Madrid"))
        Locale.setDefault(Locale.forLanguageTag("es-ES"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
        Locale.setDefault(originalLocale)
    }

    private fun dateTime(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }.timeInMillis

    /** Martes 22 de diciembre de 2026 a las 10:00 (Europe/Madrid). */
    private val now: Long
        get() = dateTime(2026, Calendar.DECEMBER, 22, 10, 0)

    private fun parse(input: String): QuickAction = QuickActionParser.parse(input, now)

    private fun tomorrow(hour: Int, minute: Int): Long =
        dateTime(2026, Calendar.DECEMBER, 23, hour, minute)

    // ------------------------------------------------------------------ alarma / temporizador

    @Test
    fun alarmaConHoraExplicita() {
        assertEquals(QuickAction.SetAlarm(7, 30), parse("Alarma a las 7:30"))
        assertEquals(QuickAction.SetAlarm(7, 0), parse("despiértame a las 7"))
        assertEquals(QuickAction.SetAlarm(19, 0), parse("alarma a las 7 de la tarde"))
        assertEquals(QuickAction.SetAlarm(0, 0), parse("alarma a las 12 de la noche"))
        assertEquals(QuickAction.SetAlarm(18, 0), parse("alarma en 8 horas"))
        assertEquals(QuickAction.SetAlarm(6, 45), parse("alarma a las 7 menos cuarto"))
    }

    @Test
    fun temporizadorConDuraciones() {
        assertEquals(QuickAction.SetTimer(600), parse("temporizador de 10 minutos"))
        assertEquals(QuickAction.SetTimer(5400), parse("pon un temporizador de una hora y media"))
        assertEquals(QuickAction.SetTimer(3600), parse("temporizador de 1 hora"))
        assertEquals(QuickAction.SetTimer(45), parse("inicia un temporizador de 45 segundos"))
    }

    // ------------------------------------------------------------------ calendario

    @Test
    fun eventoMananaConHora() {
        val action = parse("evento mañana a las 10:00 reunión de equipo")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Reunión de equipo",
                startMillis = tomorrow(10, 0),
                endMillis = tomorrow(11, 0)
            ),
            action
        )
    }

    @Test
    fun eventoConRangoDeHoras() {
        val action = parse("reunión mañana de 10 a 11:30")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Reunión",
                startMillis = tomorrow(10, 0),
                endMillis = tomorrow(11, 30)
            ),
            action
        )
    }

    @Test
    fun eventoConRangoPorLaTarde() {
        val action = parse("reunión mañana de 4 a 6 de la tarde")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Reunión",
                startMillis = tomorrow(16, 0),
                endMillis = tomorrow(18, 0)
            ),
            action
        )
        val cruce = parse("evento mañana de 10 a 1 de la tarde")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Evento",
                startMillis = tomorrow(10, 0),
                endMillis = tomorrow(13, 0)
            ),
            cruce
        )
    }

    @Test
    fun eventoRangoNocturnoCruzaMedianoche() {
        val action = parse("evento mañana de 11 a 2 de la noche")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Evento",
                startMillis = tomorrow(23, 0),
                endMillis = dateTime(2026, Calendar.DECEMBER, 24, 2, 0)
            ),
            action
        )
        val medianoche = parse("evento mañana de 10 a 12 de la noche")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Evento",
                startMillis = tomorrow(22, 0),
                endMillis = dateTime(2026, Calendar.DECEMBER, 24, 0, 0)
            ),
            medianoche
        )
    }

    @Test
    fun eventoConFechaExplicita() {
        val action = parse("cita médica el 25 de diciembre a las 12:00")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Cita médica",
                startMillis = dateTime(2026, Calendar.DECEMBER, 25, 12, 0),
                endMillis = dateTime(2026, Calendar.DECEMBER, 25, 13, 0)
            ),
            action
        )
    }

    @Test
    fun eventoTodoElDia() {
        val action = parse("evento mañana todo el día")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Evento",
                startMillis = dateTime(2026, Calendar.DECEMBER, 23, 0, 0),
                endMillis = dateTime(2026, Calendar.DECEMBER, 24, 0, 0),
                allDay = true
            ),
            action
        )
    }

    @Test
    fun eventoConDuracion() {
        val action = parse("evento mañana a las 10 durante 2 horas")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Evento",
                startMillis = tomorrow(10, 0),
                endMillis = tomorrow(12, 0)
            ),
            action
        )
    }

    @Test
    fun eventoConPmYAbreviatura() {
        val action = parse("evento mañana a las 7 pm")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Evento",
                startMillis = tomorrow(19, 0),
                endMillis = tomorrow(20, 0)
            ),
            action
        )
    }

    @Test
    fun textoConFechaSinIntencionEsCalendario() {
        val action = parse("mañana a las 10:00 dentista")
        assertEquals(
            QuickAction.CalendarEvent(
                title = "Dentista",
                startMillis = tomorrow(10, 0),
                endMillis = tomorrow(11, 0)
            ),
            action
        )
    }

    // ------------------------------------------------------------------ objetivos y recordatorios

    @Test
    fun recordatorioConFechaYHora() {
        val action = parse("recordar mañana a las 9:00 llamar al médico")
        assertEquals(
            QuickAction.CreateGoal(
                title = "Llamar al médico",
                dueDate = null,
                reminderAt = tomorrow(9, 0)
            ),
            action
        )
    }

    @Test
    fun recordatorioSinFechaNiHora() {
        val action = parse("recuérdame comprar pan")
        assertEquals(
            QuickAction.CreateGoal(title = "Comprar pan", dueDate = null, reminderAt = null),
            action
        )
    }

    @Test
    fun tareaConHoraSeConvierteEnRecordatorio() {
        val action = parse("comprar pan mañana a las 9")
        assertEquals(
            QuickAction.CreateGoal(
                title = "Comprar pan",
                dueDate = null,
                reminderAt = tomorrow(9, 0)
            ),
            action
        )
    }

    @Test
    fun recordarConFechaSinHoraUsaNueveDeLaManana() {
        val action = parse("recordar comprar pan mañana")
        assertEquals(
            QuickAction.CreateGoal(
                title = "Comprar pan",
                dueDate = null,
                reminderAt = tomorrow(9, 0)
            ),
            action
        )
    }

    @Test
    fun tareaSencillaSinFecha() {
        val action = parse("ir a comprar pan")
        assertEquals(
            QuickAction.CreateGoal(title = "Ir a comprar pan"),
            action
        )
    }

    @Test
    fun recordarLlamarNoSeConfundeConLlamadaInmediata() {
        val action = parse("llamar al médico mañana a las 9")
        assertEquals(
            QuickAction.CreateGoal(
                title = "Llamar al médico",
                dueDate = null,
                reminderAt = tomorrow(9, 0)
            ),
            action
        )
    }

    @Test
    fun llamarConNumeroYFechaCreaRecordatorio() {
        val action = parse("llamar al 600123123 mañana a las 9")
        assertEquals(
            QuickAction.CreateGoal(
                title = "Llamar al 600123123",
                dueDate = null,
                reminderAt = tomorrow(9, 0)
            ),
            action
        )
    }

    // ------------------------------------------------------------------ notas

    @Test
    fun notaConPrefijo() {
        val action = parse("nota: ideas para el proyecto")
        assertEquals(
            QuickAction.CreateNote(
                title = "Ideas para el proyecto",
                content = "ideas para el proyecto"
            ),
            action
        )
    }

    @Test
    fun notaCreadaConFrase() {
        val action = parse("crea una nota con la lista de la compra")
        assertEquals(
            QuickAction.CreateNote(
                title = "La lista de la compra",
                content = "la lista de la compra"
            ),
            action
        )
    }

    @Test
    fun notaConEnlaceNoSeConfundeConAbrirUrl() {
        val action = parse("nota: mira https://example.com")
        assertEquals(
            QuickAction.CreateNote(
                title = "Mira https://example.com",
                content = "mira https://example.com"
            ),
            action
        )
    }

    @Test
    fun recordarComprarNotasNoCreaNota() {
        val action = parse("recuérdame comprar notas mañana")
        assertEquals(
            QuickAction.CreateGoal(
                title = "Comprar notas",
                reminderAt = tomorrow(9, 0)
            ),
            action
        )
    }

    // ------------------------------------------------------------------ enlaces, mapas, apps y llamadas

    @Test
    fun abrirEnlaces() {
        assertEquals(QuickAction.OpenUrl("https://example.com"), parse("abre https://example.com"))
        assertEquals(QuickAction.OpenUrl("https://google.com"), parse("abre google.com"))
        assertEquals(QuickAction.OpenUrl("https://www.marca.es"), parse("visita www.marca.es"))
    }

    @Test
    fun mapas() {
        assertEquals(
            QuickAction.OpenMaps(query = "la Puerta del Sol", navigation = true),
            parse("cómo llegar a la Puerta del Sol")
        )
        assertEquals(
            QuickAction.OpenMaps(query = "", navigation = false),
            parse("abrir mapas")
        )
        assertEquals(
            QuickAction.OpenMaps(query = "farmacia", navigation = false),
            parse("buscar en mapas farmacia")
        )
        assertEquals(
            QuickAction.OpenMaps(query = "Museo del Prado", navigation = true),
            parse("llévame a Museo del Prado")
        )
    }

    @Test
    fun abrirApps() {
        assertEquals(
            QuickAction.OpenApp("WhatsApp", packageName = "com.whatsapp"),
            parse("abrir WhatsApp")
        )
        assertEquals(
            QuickAction.OpenApp("Telegram", packageName = "org.telegram.messenger"),
            parse("abre la app de Telegram")
        )
        assertEquals(
            QuickAction.OpenApp("Correo", specialAction = "email"),
            parse("abrir correo")
        )
    }

    @Test
    fun llamadas() {
        assertEquals(
            QuickAction.Call(number = "600123123", contactName = null),
            parse("llamar al 600123123")
        )
        assertEquals(
            QuickAction.Call(number = "+34600123456", contactName = null),
            parse("llamar al +34 600 12 34 56")
        )
        assertEquals(
            QuickAction.Call(number = "112", contactName = null),
            parse("llamar al 112")
        )
        assertEquals(
            QuickAction.Call(number = null, contactName = "Mamá"),
            parse("llamar a mamá")
        )
    }

    @Test
    fun comandoDesconocido() {
        assertTrue(parse("texto cualquiera sin acción") is QuickAction.Unknown)
        assertTrue(parse("   ") is QuickAction.Unknown)
    }
}
