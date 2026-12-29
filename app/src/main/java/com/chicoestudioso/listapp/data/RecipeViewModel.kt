package com.chicoestudioso.listapp.data

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.chicoestudioso.listapp.data.NoteFileStore
import com.chicoestudioso.listapp.notifications.ItemReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class RecipeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RecipeRepository(application)
    private val mealPlanRepository = MealPlanRepository(application)
    private val app: Application get() = getApplication()

    private val _recipes = MutableStateFlow(repository.loadRecipes())
    val recipes: StateFlow<List<Recipe>> = _recipes.asStateFlow()

    private val _mealPlan = MutableStateFlow(mealPlanRepository.load())
    val mealPlan: StateFlow<List<MealPlanEntry>> = _mealPlan.asStateFlow()

    fun saveRecipe(recipe: Recipe) {
        val now = System.currentTimeMillis()
        val existing = _recipes.value.firstOrNull { it.id == recipe.id }
        val exists = existing != null
        val saved = if (exists) {
            recipe.copy(updatedAt = now)
        } else {
            recipe.copy(createdAt = now, updatedAt = now)
        }
        if (existing != null) {
            // Borra adjuntos de fotos que se hayan quitado al editar.
            existing.coverImage?.let { old ->
                if (saved.coverImage?.localPath != old.localPath) NoteFileStore.delete(old.localPath)
            }
            val newPaths = saved.stepPhotos.map { it.attachment.localPath }.toSet()
            existing.stepPhotos
                .filterNot { it.attachment.localPath in newPaths }
                .forEach { NoteFileStore.delete(it.attachment.localPath) }
        }
        val updated = if (exists) {
            _recipes.value.map { if (it.id == saved.id) saved else it }
        } else {
            _recipes.value + saved
        }
        persist(updated)
        syncReminder(saved)
    }

    fun deleteRecipe(recipeId: String) {
        val target = _recipes.value.firstOrNull { it.id == recipeId } ?: return
        val filePaths = buildList {
            target.coverImage?.let { add(it.localPath) }
            target.stepPhotos.forEach { add(it.attachment.localPath) }
        }
        TrashStore.move(
            context = app,
            type = TrashType.RECIPE,
            itemId = target.id,
            title = target.title.ifBlank { "Receta sin título" },
            payload = RecipeJson.encode(listOf(target)),
            filePaths = filePaths
        )
        ItemReminderScheduler.cancel(app, ReminderItemType.RECIPE, recipeId)
        persist(_recipes.value.filterNot { it.id == recipeId })
        // Elimina también las entradas del menú semanal que apuntaban a esta receta.
        if (_mealPlan.value.any { it.recipeId == recipeId }) {
            replaceMealPlan(_mealPlan.value.filterNot { it.recipeId == recipeId })
        }
    }

    fun restoreRecipe(recipe: Recipe) {
        val exists = _recipes.value.any { it.id == recipe.id }
        val updated = if (exists) {
            _recipes.value.map { if (it.id == recipe.id) recipe else it }
        } else {
            _recipes.value + recipe
        }
        persist(updated)
        syncReminder(recipe)
    }

    fun importRecipePhoto(uri: Uri): NoteAttachment? = NoteFileStore.import(app, uri)

    fun addStepPhoto(recipeId: String, stepIndex: Int, uri: Uri) {
        val attachment = NoteFileStore.import(app, uri) ?: return
        val now = System.currentTimeMillis()
        persist(
            _recipes.value.map { recipe ->
                if (recipe.id == recipeId) {
                    recipe.copy(
                        stepPhotos = recipe.stepPhotos + RecipeStepPhoto(
                            stepIndex = stepIndex,
                            attachment = attachment
                        ),
                        updatedAt = now
                    )
                } else {
                    recipe
                }
            }
        )
    }

    fun removeStepPhoto(recipeId: String, photoId: String) {
        val target = _recipes.value.firstOrNull { it.id == recipeId } ?: return
        val photo = target.stepPhotos.firstOrNull { it.id == photoId } ?: return
        NoteFileStore.delete(photo.attachment.localPath)
        persist(
            _recipes.value.map { recipe ->
                if (recipe.id == recipeId) {
                    recipe.copy(
                        stepPhotos = recipe.stepPhotos.filterNot { it.id == photoId },
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    recipe
                }
            }
        )
    }

    fun assignMeal(date: String, recipeId: String) {
        val filtered = _mealPlan.value.filterNot { it.date == date }
        replaceMealPlan(filtered + MealPlanEntry(date = date, recipeId = recipeId))
    }

    fun removeMeal(date: String) {
        replaceMealPlan(_mealPlan.value.filterNot { it.date == date })
    }

    fun replaceMealPlan(entries: List<MealPlanEntry>) {
        _mealPlan.value = entries
        mealPlanRepository.save(entries)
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
        val oldIds = _recipes.value.map { it.id }.toSet()
        persist(recipes)
        (oldIds - recipes.map { it.id }.toSet()).forEach {
            ItemReminderScheduler.cancel(app, ReminderItemType.RECIPE, it)
        }
        recipes.forEach { syncReminder(it) }
    }

    private fun syncReminder(recipe: Recipe) {
        val reminder = recipe.reminderAt
        if (reminder != null) {
            ItemReminderScheduler.schedule(app, ReminderItemType.RECIPE, recipe.id, reminder)
        } else {
            ItemReminderScheduler.cancel(app, ReminderItemType.RECIPE, recipe.id)
        }
    }

    private fun persist(recipes: List<Recipe>) {
        _recipes.value = recipes
        repository.saveRecipes(recipes)
    }
}
