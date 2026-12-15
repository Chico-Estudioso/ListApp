package com.chicoestudioso.listapp.data

import android.content.Context

class NoteRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadNotes(): List<Note> {
        val raw = prefs.getString(KEY_NOTES, null) ?: return emptyList()
        return runCatching { NoteJson.decode(raw) }.getOrDefault(emptyList())
    }

    fun saveNotes(notes: List<Note>) {
        prefs.edit().putString(KEY_NOTES, NoteJson.encode(notes)).apply()
    }

    companion object {
        private const val PREFS_NAME = "listapp_notes"
        private const val KEY_NOTES = "notes"
    }
}
