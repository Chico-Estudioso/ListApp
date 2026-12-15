package com.chicoestudioso.listapp.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupData(
    val goals: List<Goal>,
    val notes: List<Note>,
    val aiProjects: List<AiProject>
)

/**
 * Copia de seguridad unificada (objetivos + notas + proyectos IA).
 * Compatible con backups antiguos: un array JSON se interpreta como objetivos.
 */
object BackupJson {

    private const val CURRENT_VERSION = 3

    fun encode(goals: List<Goal>, notes: List<Note>, aiProjects: List<AiProject>): String =
        JSONObject().apply {
            put("format", "listapp-backup")
            put("version", CURRENT_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("goals", JSONArray(GoalJson.encode(goals)))
            put("notes", JSONArray(NoteJson.encode(notes)))
            put("aiProjects", JSONArray(AiProjectJson.encode(aiProjects)))
        }.toString(2)

    fun decode(raw: String): BackupData? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            if (trimmed.startsWith("[")) {
                BackupData(
                    goals = GoalJson.decode(trimmed),
                    notes = emptyList(),
                    aiProjects = emptyList()
                )
            } else {
                val obj = JSONObject(trimmed)
                BackupData(
                    goals = obj.optJSONArray("goals")?.let { GoalJson.decode(it.toString()) } ?: emptyList(),
                    notes = obj.optJSONArray("notes")?.let { NoteJson.decode(it.toString()) } ?: emptyList(),
                    aiProjects = obj.optJSONArray("aiProjects")?.let { AiProjectJson.decode(it.toString()) } ?: emptyList()
                )
            }
        }.getOrNull()
    }
}
