package com.chicoestudioso.listapp.data

import java.util.UUID

data class RecipeSuggestion(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class RecipeStepPhoto(
    val id: String = UUID.randomUUID().toString(),
    val stepIndex: Int = 0,
    val attachment: NoteAttachment
)

data class Recipe(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val description: String = "",
    val servings: String = "",
    val prepTime: String = "",
    val cookTime: String = "",
    val difficulty: String = "",
    val tags: List<String> = emptyList(),
    /** Lista de la compra / ingredientes. */
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val recommendations: List<String> = emptyList(),
    /** Sugerencias apuntadas por el usuario después de cocinar. */
    val suggestions: List<RecipeSuggestion> = emptyList(),
    val favorite: Boolean = false,
    val cookCount: Int = 0,
    val lastCookedAt: Long? = null,
    /** Imagen de portada opcional. */
    val coverImage: NoteAttachment? = null,
    /** Fotos asociadas a cada paso (stepIndex empieza en 0). */
    val stepPhotos: List<RecipeStepPhoto> = emptyList(),
    val reminderAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
