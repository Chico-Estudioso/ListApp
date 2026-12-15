package com.chicoestudioso.listapp.data

import android.content.Context

class RecipeRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadRecipes(): List<Recipe> {
        val raw = prefs.getString(KEY_RECIPES, null) ?: return emptyList()
        return runCatching { RecipeJson.decode(raw) }.getOrDefault(emptyList())
    }

    fun saveRecipes(recipes: List<Recipe>) {
        prefs.edit().putString(KEY_RECIPES, RecipeJson.encode(recipes)).apply()
    }

    companion object {
        private const val PREFS_NAME = "listapp_recipes"
        private const val KEY_RECIPES = "recipes"
    }
}
