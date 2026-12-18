package com.chicoestudioso.listapp.data

import android.content.Context

class GuideRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGuides(): List<Guide> {
        val raw = prefs.getString(KEY_GUIDES, null) ?: return emptyList()
        return runCatching { GuideJson.decode(raw) }.getOrDefault(emptyList())
    }

    fun saveGuides(guides: List<Guide>) {
        prefs.edit().putString(KEY_GUIDES, GuideJson.encode(guides)).apply()
    }

    companion object {
        private const val PREFS_NAME = "listapp_guides"
        private const val KEY_GUIDES = "guides"
    }
}
