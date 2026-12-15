package com.chicoestudioso.listapp.data

import org.json.JSONObject
import java.text.Normalizer

/** Prompt listo para copiar y pedir a una IA que devuelva la receta en el formato de la app. */
object RecipePrompt {

    val TEXT = """
        Eres un asistente culinario. Transforma la receta que te pegaré al final al siguiente formato EXACTO en Markdown, sin añadir comentarios antes ni después. No inventes ingredientes que no estén en la receta original; si falta algún dato, usa un valor razonable o déjalo vacío.

        # [Título de la receta]
        > [Descripción breve y apetitosa en una o dos frases]

        - Porciones: [n]
        - Tiempo de preparación: [minutos]
        - Tiempo de cocción: [minutos]
        - Dificultad: [Fácil / Media / Difícil]
        - Etiquetas: [etiqueta1, etiqueta2]

        ## Lista de la compra
        - [cantidad y ingrediente 1]
        - [cantidad e ingrediente 2]

        ## Pasos
        1. [Paso 1 claro y ordenado]
        2. [Paso 2]

        ## Recomendaciones
        - [Consejo o recomendación 1]
        - [Consejo o recomendación 2]

        ## Sugerencias para la próxima vez
        - [Sugerencia opcional 1]

        Reglas:
        - Mantén exactamente los encabezados "#", "## Lista de la compra", "## Pasos", "## Recomendaciones" y "## Sugerencias para la próxima vez".
        - Cada ingrediente, paso, recomendación o sugerencia debe ir en su propia línea con viñeta o número.
        - Incluye en "Lista de la compra" las cantidades necesarias para las porciones indicadas.
        - No incluyas HTML, tablas ni texto fuera de este formato.

        Receta original:
        [PEGA AQUÍ TU RECETA]
    """.trimIndent()
}

/**
 * Convierte el texto pegado (formato Markdown del prompt o JSON con los mismos campos)
 * en una [Recipe] estructurada.
 */
object RecipeImport {

    private enum class Section { NONE, INGREDIENTS, STEPS, RECOMMENDATIONS, SUGGESTIONS }

    fun parse(raw: String): Recipe? {
        val cleaned = clean(raw)
        if (cleaned.isBlank()) return null
        if (cleaned.startsWith("{")) {
            parseJson(cleaned)?.let { return it }
        }
        return parseMarkdown(cleaned)
    }

    private fun clean(raw: String): String =
        raw.trim()
            .lines()
            .filterNot { line -> Regex("^```[a-zA-Z]*$").matches(line.trim()) }
            .joinToString("\n")
            .trim()

    private fun parseJson(raw: String): Recipe? = runCatching {
        val obj = JSONObject(raw)

        fun text(vararg keys: String): String {
            for (key in keys) {
                val value = obj.optString(key)
                if (value.isNotBlank()) return value.trim()
            }
            return ""
        }

        fun list(vararg keys: String): List<String> {
            for (key in keys) {
                val array = obj.optJSONArray(key)
                if (array != null) {
                    val values = buildList {
                        for (i in 0 until array.length()) {
                            val value = array.optString(i).trim()
                            if (value.isNotBlank()) add(value)
                        }
                    }
                    if (values.isNotEmpty()) return values
                }
                val value = obj.optString(key)
                if (value.isNotBlank()) {
                    val values = value.lines()
                        .map { stripListMarker(it.trim()) }
                        .filter { it.isNotBlank() }
                    if (values.isNotEmpty()) return values
                }
            }
            return emptyList()
        }

        val title = text("title", "titulo", "nombre")
        val description = text("description", "descripcion")
        val ingredients = list("ingredients", "ingredientes", "shoppingList", "lista_compra")
        val steps = list("steps", "pasos", "preparacion")
        val recommendations = list("recommendations", "recomendaciones", "consejos", "tips")
        val suggestions = list("suggestions", "sugerencias", "notas")
        val rawTags = list("tags", "etiquetas", "categorias")
        val tags = rawTags.flatMap { it.split(",") }.map { it.trim() }.filter { it.isNotBlank() }
        if (title.isBlank() && description.isBlank() && ingredients.isEmpty() && steps.isEmpty() && recommendations.isEmpty()) {
            null
        } else {
            Recipe(
                title = title.ifBlank { "Receta importada" },
                description = description,
                servings = text("servings", "porciones", "raciones"),
                prepTime = text("prepTime", "tiempo_preparacion", "prep_time", "prep"),
                cookTime = text("cookTime", "tiempo_coccion", "cook_time", "cook"),
                difficulty = text("difficulty", "dificultad"),
                tags = tags.distinct(),
                ingredients = ingredients,
                steps = steps,
                recommendations = recommendations,
                suggestions = suggestions.map { RecipeSuggestion(text = it) }
            )
        }
    }.getOrNull()

    private fun parseMarkdown(text: String): Recipe? {
        var title = ""
        var description = ""
        val metadata = mutableMapOf<String, String>()
        val tags = mutableListOf<String>()
        val ingredients = mutableListOf<String>()
        val steps = mutableListOf<String>()
        val recommendations = mutableListOf<String>()
        val suggestions = mutableListOf<String>()
        var section = Section.NONE

        fun appendDescription(value: String) {
            if (value.isBlank()) return
            description = if (description.isBlank()) value.trim() else "$description ${value.trim()}"
        }

        text.lines().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            if (line == "---" || line == "***" || line == "___") return@forEach
            if (line.startsWith("```")) return@forEach

            if (line.startsWith("## ")) {
                val heading = normalize(line.removePrefix("## ").trim())
                section = when {
                    heading.contains("ingrediente") || heading.contains("compra") -> Section.INGREDIENTS
                    heading.contains("paso") || heading.contains("elabora") ||
                        heading.contains("preparacion") || heading.contains("instruccion") -> Section.STEPS
                    heading.contains("recomend") || heading.contains("consejo") -> Section.RECOMMENDATIONS
                    heading.contains("sugerencia") || heading.contains("nota") ||
                        heading.contains("proxima") -> Section.SUGGESTIONS
                    else -> Section.RECOMMENDATIONS
                }
                return@forEach
            }

            if (line.startsWith("# ")) {
                val heading = line.removePrefix("# ").trim()
                if (title.isBlank()) title = heading
                return@forEach
            }
            if (line.startsWith("### ")) return@forEach

            if (section == Section.NONE) {
                if (line.startsWith(">")) {
                    appendDescription(line.removePrefix(">"))
                    return@forEach
                }
                val withoutMarker = stripListMarker(line)
                if (tryMetadata(withoutMarker, metadata, tags)) return@forEach
                val isBullet = line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ")
                if (isBullet) {
                    appendDescription(withoutMarker)
                    return@forEach
                }
                if (title.isBlank() && !line.contains(":")) {
                    title = line
                    return@forEach
                }
                appendDescription(line)
            } else {
                val item = stripListMarker(line)
                if (item.isBlank()) return@forEach
                when (section) {
                    Section.INGREDIENTS -> ingredients.add(item)
                    Section.STEPS -> steps.add(item)
                    Section.RECOMMENDATIONS -> recommendations.add(item)
                    Section.SUGGESTIONS -> suggestions.add(item)
                    Section.NONE -> Unit
                }
            }
        }

        val hasContent = title.isNotBlank() || description.isNotBlank() ||
            ingredients.isNotEmpty() || steps.isNotEmpty() ||
            recommendations.isNotEmpty() || suggestions.isNotEmpty()
        if (!hasContent) return null

        return Recipe(
            title = title.ifBlank { "Receta importada" },
            description = description,
            servings = metadata["servings"].orEmpty(),
            prepTime = metadata["prepTime"].orEmpty(),
            cookTime = metadata["cookTime"].orEmpty(),
            difficulty = metadata["difficulty"].orEmpty(),
            tags = tags.distinct(),
            ingredients = ingredients,
            steps = steps,
            recommendations = recommendations,
            suggestions = suggestions.map { RecipeSuggestion(text = it) }
        )
    }

    private fun tryMetadata(
        line: String,
        metadata: MutableMap<String, String>,
        tags: MutableList<String>
    ): Boolean {
        val cleaned = line.replace("**", "").trim()
        val index = cleaned.indexOf(':')
        if (index <= 0) return false
        val key = normalize(cleaned.substring(0, index))
        val value = cleaned.substring(index + 1).trim()
        if (value.isBlank()) return false
        when {
            key.startsWith("porcion") || key.startsWith("racion") -> metadata["servings"] = value
            key.startsWith("tiempo de prep") || key.startsWith("preparacion") || key == "prep" ->
                metadata["prepTime"] = value
            key.startsWith("tiempo de coc") || key.startsWith("coccion") || key == "cook" ->
                metadata["cookTime"] = value
            key.startsWith("tiempo total") || key == "tiempo" -> {
                if (metadata["cookTime"].isNullOrBlank()) metadata["cookTime"] = value
            }
            key.startsWith("dificultad") -> metadata["difficulty"] = value
            key.startsWith("etiqueta") || key == "tags" || key.startsWith("categoria") ->
                tags.addAll(value.split(",").map { it.trim() }.filter { it.isNotBlank() })
            else -> return false
        }
        return true
    }

    private fun stripListMarker(line: String): String =
        line.replaceFirst(Regex("^(?:[-*•]|\\d+[.)])\\s*"), "")
            .replaceFirst(Regex("^\\[[ xX]?\\]\\s*"), "")
            .trim()

    private fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{M}+"), "").trim()
    }
}
