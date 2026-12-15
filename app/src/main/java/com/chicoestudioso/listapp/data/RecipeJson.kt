package com.chicoestudioso.listapp.data

import org.json.JSONArray
import org.json.JSONObject

object RecipeJson {

    fun encode(recipes: List<Recipe>): String {
        val array = JSONArray()
        recipes.forEach { recipe ->
            array.put(
                JSONObject().apply {
                    put("id", recipe.id)
                    put("title", recipe.title)
                    put("description", recipe.description)
                    put("servings", recipe.servings)
                    put("prepTime", recipe.prepTime)
                    put("cookTime", recipe.cookTime)
                    put("difficulty", recipe.difficulty)
                    put("tags", JSONArray(recipe.tags))
                    put("ingredients", JSONArray(recipe.ingredients))
                    put("steps", JSONArray(recipe.steps))
                    put("recommendations", JSONArray(recipe.recommendations))
                    put(
                        "suggestions",
                        JSONArray().apply {
                            recipe.suggestions.forEach { suggestion ->
                                put(
                                    JSONObject().apply {
                                        put("id", suggestion.id)
                                        put("text", suggestion.text)
                                        put("createdAt", suggestion.createdAt)
                                    }
                                )
                            }
                        }
                    )
                    put("favorite", recipe.favorite)
                    put("cookCount", recipe.cookCount)
                    recipe.lastCookedAt?.let { put("lastCookedAt", it) }
                    put("createdAt", recipe.createdAt)
                    put("updatedAt", recipe.updatedAt)
                }
            )
        }
        return array.toString()
    }

    fun decode(raw: String): List<Recipe> {
        val array = JSONArray(raw)
        val recipes = mutableListOf<Recipe>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            recipes.add(
                Recipe(
                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    title = obj.optString("title"),
                    description = obj.optString("description"),
                    servings = obj.optString("servings"),
                    prepTime = obj.optString("prepTime"),
                    cookTime = obj.optString("cookTime"),
                    difficulty = obj.optString("difficulty"),
                    tags = NoteJson.parseStringList(obj.optJSONArray("tags")),
                    ingredients = NoteJson.parseStringList(obj.optJSONArray("ingredients")),
                    steps = NoteJson.parseStringList(obj.optJSONArray("steps")),
                    recommendations = NoteJson.parseStringList(obj.optJSONArray("recommendations")),
                    suggestions = parseSuggestions(obj.optJSONArray("suggestions")),
                    favorite = obj.optBoolean("favorite", false),
                    cookCount = obj.optInt("cookCount", 0).coerceAtLeast(0),
                    lastCookedAt = if (obj.has("lastCookedAt") && !obj.isNull("lastCookedAt")) {
                        obj.optLong("lastCookedAt")
                    } else {
                        null
                    },
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return recipes
    }

    private fun parseSuggestions(array: JSONArray?): List<RecipeSuggestion> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val text = obj.optString("text")
                if (text.isBlank()) continue
                add(
                    RecipeSuggestion(
                        id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        text = text,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }
}
