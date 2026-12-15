package com.chicoestudioso.listapp.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class RecipeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RecipeRepository(application)

    private val _recipes = MutableStateFlow(repository.loadRecipes())
    val recipes: StateFlow<List<Recipe>> = _recipes.asStateFlow()

    fun saveRecipe(recipe: Recipe) {
        val now = System.currentTimeMillis()
        val exists = _recipes.value.any { it.id == recipe.id }
        val saved = if (exists) {
            recipe.copy(updatedAt = now)
        } else {
            recipe.copy(createdAt = now, updatedAt = now)
        }
        val updated = if (exists) {
            _recipes.value.map { if (it.id == saved.id) saved else it }
        } else {
            _recipes.value + saved
        }
        persist(updated)
    }

    fun deleteRecipe(recipeId: String) {
        persist(_recipes.value.filterNot { it.id == recipeId })
    }

    fun toggleFavorite(recipeId: String) {
        val now = System.currentTimeMillis()
        persist(
            _recipes.value.map { recipe ->
                if (recipe.id == recipeId) {
                    recipe.copy(favorite = !recipe.favorite, updatedAt = now)
                } else {
                    recipe
                }
            }
        )
    }

    fun markCooked(recipeId: String) {
        val now = System.currentTimeMillis()
        persist(
            _recipes.value.map { recipe ->
                if (recipe.id == recipeId) {
                    recipe.copy(
                        cookCount = recipe.cookCount + 1,
                        lastCookedAt = now,
                        updatedAt = now
                    )
                } else {
                    recipe
                }
            }
        )
    }

    fun addSuggestion(recipeId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        persist(
            _recipes.value.map { recipe ->
                if (recipe.id == recipeId) {
                    recipe.copy(
                        suggestions = recipe.suggestions + RecipeSuggestion(text = clean, createdAt = now),
                        updatedAt = now
                    )
                } else {
                    recipe
                }
            }
        )
    }

    fun deleteSuggestion(recipeId: String, suggestionId: String) {
        val now = System.currentTimeMillis()
        persist(
            _recipes.value.map { recipe ->
                if (recipe.id == recipeId) {
                    recipe.copy(
                        suggestions = recipe.suggestions.filterNot { it.id == suggestionId },
                        updatedAt = now
                    )
                } else {
                    recipe
                }
            }
        )
    }

    fun replaceAll(recipes: List<Recipe>) {
        persist(recipes)
    }

    private fun persist(recipes: List<Recipe>) {
        _recipes.value = recipes
        repository.saveRecipes(recipes)
    }
}
