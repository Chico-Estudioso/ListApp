package com.chicoestudioso.listapp.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class TrashType(val label: String) {
    GOAL("Objetivo"),
    NOTE("Nota"),
    RECIPE("Receta"),
    GUIDE("Guía"),
    AI_PROJECT("Proyecto IA"),
    AI_TEMPLATE("Plantilla IA")
}

data class TrashEntry(
    val id: String = UUID.randomUUID().toString(),
    val type: TrashType,
    val itemId: String,
    val title: String,
    /** JSON del elemento tal como lo entiende su repositorio. */
    val payload: String,
    val deletedAt: Long = System.currentTimeMillis(),
    val filePaths: List<String> = emptyList()
)

/**
 * Papelera local compartida por objetivos, notas, recetas, guías y proyectos.
 * Conserva los elementos 30 días y permite restaurarlos con sus archivos adjuntos.
 */
object TrashStore {

    private const val PREFS = "listapp_trash"
    private const val KEY_ITEMS = "items"
    const val RETENTION_MS = 30L * 24 * 60 * 60 * 1000
    private const val MAX_ENTRIES = 120

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun list(context: Context): List<TrashEntry> {
        purgeExpired(context)
        val raw = prefs(context).getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching { decode(raw) }.getOrDefault(emptyList())
            .sortedByDescending { it.deletedAt }
    }

    fun move(
        context: Context,
        type: TrashType,
        itemId: String,
        title: String,
        payload: String,
        filePaths: List<String> = emptyList()
    ): TrashEntry {
        purgeExpired(context)
        val entry = TrashEntry(
            type = type,
            itemId = itemId,
            title = title,
            payload = payload,
            filePaths = filePaths.filter { it.isNotBlank() }.distinct(),
            deletedAt = System.currentTimeMillis()
        )
        val updated = (list(context).filterNot { it.type == type && it.itemId == itemId } + entry)
            .sortedByDescending { it.deletedAt }
            .take(MAX_ENTRIES)
        save(context, updated)
        return entry
    }

    fun remove(context: Context, entryId: String, deleteFiles: Boolean = false): TrashEntry? {
        val current = list(context)
        val entry = current.firstOrNull { it.id == entryId } ?: return null
        if (deleteFiles) entry.filePaths.forEach { runCatching { File(it).delete() } }
        save(context, current.filterNot { it.id == entryId })
        return entry
    }

    fun clear(context: Context) {
        val current = list(context)
        current.forEach { entry ->
            entry.filePaths.forEach { runCatching { File(it).delete() } }
        }
        prefs(context).edit().remove(KEY_ITEMS).apply()
    }

    fun purgeExpired(context: Context) {
        val raw = prefs(context).getString(KEY_ITEMS, null) ?: return
        val all = runCatching { decode(raw) }.getOrDefault(emptyList())
        val cutoff = System.currentTimeMillis() - RETENTION_MS
        val expired = all.filter { it.deletedAt < cutoff }
        if (expired.isEmpty()) return
        expired.forEach { entry ->
            entry.filePaths.forEach { runCatching { File(it).delete() } }
        }
        save(context, all.filterNot { it.deletedAt < cutoff })
    }

    /** True si el elemento está en la papelera (para no duplicar entradas al restaurar). */
    fun contains(context: Context, type: TrashType, itemId: String): Boolean =
        list(context).any { it.type == type && it.itemId == itemId }

    private fun save(context: Context, entries: List<TrashEntry>) {
        prefs(context).edit().putString(KEY_ITEMS, encode(entries)).apply()
    }

    private fun encode(entries: List<TrashEntry>): String = JSONArray().apply {
        entries.forEach { entry ->
            put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("type", entry.type.name)
                    put("itemId", entry.itemId)
                    put("title", entry.title)
                    put("payload", entry.payload)
                    put("deletedAt", entry.deletedAt)
                    put("filePaths", JSONArray(entry.filePaths))
                }
            )
        }
    }.toString()

    private fun decode(raw: String): List<TrashEntry> {
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val type = runCatching { TrashType.valueOf(obj.optString("type")) }.getOrNull()
                    ?: continue
                val payload = obj.optString("payload")
                val itemId = obj.optString("itemId")
                if (itemId.isBlank() || payload.isBlank()) continue
                add(
                    TrashEntry(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        type = type,
                        itemId = itemId,
                        title = obj.optString("title"),
                        payload = payload,
                        deletedAt = obj.optLong("deletedAt", System.currentTimeMillis()),
                        filePaths = parseStringList(obj.optJSONArray("filePaths"))
                    )
                )
            }
        }
    }

    private fun parseStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }
}
