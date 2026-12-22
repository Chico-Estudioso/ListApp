package com.chicoestudioso.listapp.actions

/** App del sistema o conocida que se puede abrir sin consultar todas las apps instaladas. */
data class AppTarget(
    val displayName: String,
    val packageName: String? = null,
    val specialAction: String? = null
)

/**
 * Catálogo de apps frecuentes. Evita usar QUERY_ALL_PACKAGES: por paquete se intenta
 * `getLaunchIntentForPackage` y para apps del sistema se usan intents/categorías estándar.
 */
object AppTargets {

    private val entries: List<Pair<List<String>, AppTarget>> = listOf(
        listOf("whatsapp", "wasap", "wassap", "guasap") to
            AppTarget("WhatsApp", packageName = "com.whatsapp"),
        listOf("telegram") to
            AppTarget("Telegram", packageName = "org.telegram.messenger"),
        listOf("chrome") to
            AppTarget("Chrome", packageName = "com.android.chrome"),
        listOf("youtube") to
            AppTarget("YouTube", packageName = "com.google.android.youtube"),
        listOf("gmail") to
            AppTarget("Gmail", packageName = "com.google.android.gm"),
        listOf("correo", "email", "mail") to
            AppTarget("Correo", specialAction = "email"),
        listOf("spotify") to
            AppTarget("Spotify", packageName = "com.spotify.music"),
        listOf("instagram") to
            AppTarget("Instagram", packageName = "com.instagram.android"),
        listOf("facebook") to
            AppTarget("Facebook", packageName = "com.facebook.katana"),
        listOf("tiktok") to
            AppTarget("TikTok", packageName = "com.zhiliaoapp.musically"),
        listOf("twitter", "x") to
            AppTarget("X", packageName = "com.twitter.android"),
        listOf("drive", "google drive") to
            AppTarget("Google Drive", packageName = "com.google.android.apps.docs"),
        listOf("play store", "google play", "play") to
            AppTarget("Google Play", packageName = "com.android.vending"),
        listOf("maps", "google maps", "mapas", "mapa") to
            AppTarget("Google Maps", packageName = "com.google.android.apps.maps", specialAction = "maps_app"),
        listOf("camara") to AppTarget("Cámara", specialAction = "camera"),
        listOf("calculadora") to AppTarget("Calculadora", specialAction = "calculator"),
        listOf("reloj", "despertador") to AppTarget("Reloj", specialAction = "clock"),
        listOf("ajustes", "configuracion") to AppTarget("Ajustes", specialAction = "settings"),
        listOf("calendario") to AppTarget("Calendario", specialAction = "calendar"),
        listOf("contactos") to AppTarget("Contactos", specialAction = "contacts"),
        listOf("telefono", "marcador", "llamadas") to AppTarget("Teléfono", specialAction = "phone"),
        listOf("mensajes", "sms") to AppTarget("Mensajes", specialAction = "messaging"),
        listOf("galeria", "fotos") to AppTarget("Galería", specialAction = "gallery"),
        listOf("musica") to AppTarget("Música", specialAction = "music"),
        listOf("navegador", "internet") to AppTarget("Navegador", specialAction = "browser"),
        listOf("notas", "nota", "keep", "google keep") to AppTarget(
            "Notas",
            packageName = "com.google.android.keep"
        )
    )

    fun resolve(rawName: String): AppTarget? {
        var clean = normalizeEs(rawName).trim().trim('"', '\'', ':', ',', '.')
        clean = clean
            .removePrefix("la aplicacion de ")
            .removePrefix("la aplicacion ")
            .removePrefix("el app de ")
            .removePrefix("la app de ")
            .removePrefix("la app ")
            .removePrefix("app ")
            .removePrefix("aplicacion ")
            .removePrefix("el ")
            .removePrefix("la ")
            .trim()
        return entries.firstOrNull { (aliases, _) -> clean in aliases }?.second
    }
}
