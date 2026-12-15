package com.chicoestudioso.listapp.data

import android.content.Context

class AiProjectRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProjects(): List<AiProject> {
        val raw = prefs.getString(KEY_PROJECTS, null) ?: return emptyList()
        return runCatching { AiProjectJson.decode(raw) }.getOrDefault(emptyList())
    }

    fun saveProjects(projects: List<AiProject>) {
        prefs.edit().putString(KEY_PROJECTS, AiProjectJson.encode(projects)).apply()
    }

    companion object {
        private const val PREFS_NAME = "listapp_ai_projects"
        private const val KEY_PROJECTS = "projects"
    }
}
