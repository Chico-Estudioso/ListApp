package com.chicoestudioso.listapp.data

import android.content.Context

class GuideRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGuides(): List<Guide> {
        val raw = prefs.getString(KEY_GUIDES, null)
        if (raw == null) {
            // Primera vez: se cargan las guías Markdown incluidas en assets/guias.
            val seeded = loadSeedGuides()
            if (seeded.isNotEmpty()) saveGuides(seeded)
            return seeded
        }
        return runCatching { GuideJson.decode(raw) }.getOrDefault(emptyList())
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
        private const val SEED_DIR = "guias"
    }
}
