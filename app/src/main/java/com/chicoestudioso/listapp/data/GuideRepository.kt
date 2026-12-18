package com.chicoestudioso.listapp.data

import android.content.Context

class GuideRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGuides(): List<Guide> {
        val raw = prefs.getString(KEY_GUIDES, null)
        val seeds = loadSeedGuides()
        if (raw == null) {
            // Primera vez: se cargan las guías Markdown incluidas en assets/guias.
            if (seeds.isNotEmpty()) {
                saveGuides(seeds)
                prefs.edit().putInt(KEY_SEED_VERSION, SEED_VERSION).apply()
            }
            return seeds
        }
        val stored = runCatching { GuideJson.decode(raw) }.getOrDefault(emptyList())
        val seededVersion = prefs.getInt(KEY_SEED_VERSION, INITIAL_SEED_VERSION)
        if (seededVersion >= SEED_VERSION || seeds.isEmpty()) return stored

        // Guías nuevas incluidas en assets en versiones posteriores: se añaden una sola vez
        // para no duplicar las existentes ni resucitar las que el usuario haya borrado.
        val newGuides = seeds.filterIndexed { index, seed ->
            index >= seededVersion &&
                stored.none { it.title.trim().equals(seed.title.trim(), ignoreCase = true) }
        }
        prefs.edit().putInt(KEY_SEED_VERSION, SEED_VERSION).apply()
        if (newGuides.isEmpty()) return stored
        val merged = stored + newGuides
        saveGuides(merged)
        return merged
    }

    fun saveGuides(guides: List<Guide>) {
        prefs.edit().putString(KEY_GUIDES, GuideJson.encode(guides)).apply()
    }

    private fun loadSeedGuides(): List<Guide> {
        val files = runCatching {
            appContext.assets.list(SEED_DIR)?.toList().orEmpty()
        }.getOrDefault(emptyList())
            .filter { it.endsWith(".md", ignoreCase = true) }
            .sorted()

        return files.mapIndexedNotNull { index, name ->
            val raw = runCatching {
                appContext.assets.open("$SEED_DIR/$name")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
            }.getOrNull() ?: return@mapIndexedNotNull null
            val parsed = GuideMarkdown.parse(
                raw = raw,
                fallbackTopic = "General",
                fallbackTitle = name.removeSuffix(".md")
            )
            parsed.toGuide(defaultOrder = index + 1)
        }
    }

    companion object {
        private const val PREFS_NAME = "listapp_guides"
        private const val KEY_GUIDES = "guides"
        private const val KEY_SEED_VERSION = "seed_version"
        private const val SEED_DIR = "guias"
        // Número de guías semilla que tenían las instalaciones anteriores a esta versión.
        private const val INITIAL_SEED_VERSION = 4
        // Debe coincidir con el número de archivos .md de assets/guias.
        private const val SEED_VERSION = 5
    }
}
