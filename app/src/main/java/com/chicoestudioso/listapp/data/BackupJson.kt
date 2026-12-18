package com.chicoestudioso.listapp.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupData(
    val goals: List<Goal>,
    val notes: List<Note>,
    val aiProjects: List<AiProject>,
    /** null si el backup es antiguo y no incluía plantillas IA. */
    val aiTemplates: List<AiStructureTemplate>? = null,
    /** null si el backup es antiguo y no incluía recetas. */
    val recipes: List<Recipe>? = null,
    /** null si el backup es antiguo y no incluía menú semanal. */
    val mealPlan: List<MealPlanEntry>? = null,
    /** null si el backup es antiguo y no incluía guías. */
    val guides: List<Guide>? = null
)

/**
 * Copia de seguridad unificada (objetivos + notas + proyectos IA + plantillas IA + recetas +
 * menú semanal + guías).
 * Compatible con backups antiguos: un array JSON se interpreta como objetivos.
 */
object BackupJson {

    private const val CURRENT_VERSION = 7

    fun encode(
        goals: List<Goal>,
        notes: List<Note>,
        aiProjects: List<AiProject>,
        aiTemplates: List<AiStructureTemplate>,
        recipes: List<Recipe>,
        mealPlan: List<MealPlanEntry> = emptyList(),
        guides: List<Guide> = emptyList()
    ): String =
        JSONObject().apply {
            put("format", "listapp-backup")
            put("version", CURRENT_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("goals", JSONArray(GoalJson.encode(goals)))
            put("notes", JSONArray(NoteJson.encode(notes)))
            put("aiProjects", JSONArray(AiProjectJson.encode(aiProjects)))
            put("aiTemplates", JSONArray(AiTemplateJson.encode(aiTemplates)))
            put("recipes", JSONArray(RecipeJson.encode(recipes)))
            put("mealPlan", JSONArray(MealPlanJson.encode(mealPlan)))
            put("guides", JSONArray(GuideJson.encode(guides)))
        }.toString(2)

    fun decode(raw: String): BackupData? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            if (trimmed.startsWith("[")) {
                BackupData(
                    goals = GoalJson.decode(trimmed),
                    notes = emptyList(),
                    aiProjects = emptyList(),
                    aiTemplates = null,
                    recipes = null,
                    mealPlan = null,
                    guides = null
                )
            } else {
                val obj = JSONObject(trimmed)
                BackupData(
                    goals = obj.optJSONArray("goals")?.let { GoalJson.decode(it.toString()) } ?: emptyList(),
                    notes = obj.optJSONArray("notes")?.let { NoteJson.decode(it.toString()) } ?: emptyList(),
                    aiProjects = obj.optJSONArray("aiProjects")?.let { AiProjectJson.decode(it.toString()) } ?: emptyList(),
                    aiTemplates = obj.optJSONArray("aiTemplates")?.let { AiTemplateJson.decode(it.toString()) },
                    recipes = obj.optJSONArray("recipes")?.let { RecipeJson.decode(it.toString()) },
                    mealPlan = obj.optJSONArray("mealPlan")?.let { MealPlanJson.decode(it.toString()) },
                    guides = obj.optJSONArray("guides")?.let { GuideJson.decode(it.toString()) }
                )
            }
        }.getOrNull()
    }
}
