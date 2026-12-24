package com.chicoestudioso.listapp.repos

import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class RepoSummary(
    val title: String,
    val summary: String,
    val aiGenerated: Boolean
)

class RepoAiException(message: String) : Exception(message)

/** Utilidades de texto para el resumen extractivo (plan B sin IA). */
object RepoSummaryText {

    fun clean(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw.replace("\r\n", "\n").replace('\r', '\n')
        text = text.replace(Regex("```[\\s\\S]*?```"), " ")
        text = text.replace(Regex("!\\[[^]]*]\\([^)]*\\)"), " ")
        text = text.replace(Regex("\\[([^]]+)]\\([^)]*\\)"), "$1")
        text = text.replace(Regex("<[^>]+>"), " ")
        text = text.replace(Regex("(?m)^\\s{0,3}#{1,6}\\s*"), "")
        text = text.replace(Regex("(?m)^\\s*[-*+]\\s+"), "")
        text = text.replace(Regex("(?m)^\\s*\\d+\\.\\s+"), "")
        text = text.replace(Regex("[*_`~>|]+"), " ")
        text = text.replace(Regex("\\s+"), " ").trim()
        return text
    }

    fun extractiveSummary(raw: String, maxChars: Int = 320): String {
        val clean = clean(raw)
        if (clean.isBlank()) return ""
        if (clean.length <= maxChars) return clean
        val cut = clean.substring(0, maxChars)
        val lastSentence = maxOf(cut.lastIndexOf(". "), cut.lastIndexOf("! "), cut.lastIndexOf("? "))
        if (lastSentence >= maxChars / 2) {
            return cut.substring(0, lastSentence + 1).trim()
        }
        val lastSpace = cut.lastIndexOf(' ')
        val end = if (lastSpace >= maxChars / 2) lastSpace else maxChars
        return cut.substring(0, end).trimEnd(' ', ',', ';', ':', '-') + "…"
    }
}

/** Extrae el array JSON que devuelve la IA, aunque venga envuelto en markdown. */
object RepoSummaryParser {

    fun parse(raw: String, expectedIds: Set<String>): Map<String, RepoSummary>? {
        val start = raw.indexOf('[')
        val end = raw.lastIndexOf(']')
        if (start < 0 || end <= start) return null
        val array = runCatching { JSONArray(raw.substring(start, end + 1)) }.getOrNull() ?: return null
        val result = mutableMapOf<String, RepoSummary>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.text("id")
            val title = obj.text("title")
            val summary = obj.text("summary")
            if (id in expectedIds && title.isNotBlank()) {
                result[id] = RepoSummary(
                    title = title.take(180),
                    summary = summary.take(600),
                    aiGenerated = true
                )
            }
        }
        return result.takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.text(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "").trim()
    }
}

/** Habla con Gemini, Anthropic u OpenAI-compatible para traducir y resumir en una sola llamada. */
object RepoAiClient {

    fun defaultModel(provider: RepoAiProvider): String = when (provider) {
        RepoAiProvider.GEMINI -> "gemini-2.5-flash"
        RepoAiProvider.ANTHROPIC -> "claude-haiku-4-5"
        RepoAiProvider.OPENAI_COMPATIBLE -> "gpt-4o-mini"
        RepoAiProvider.NONE -> ""
    }

    suspend fun summarize(
        events: List<RepoRawEvent>,
        settings: RepoAiSettings,
        apiKey: String
    ): Map<String, RepoSummary> = withContext(Dispatchers.IO) {
        if (events.isEmpty()) return@withContext emptyMap()
        val provider = settings.provider
        if (provider == RepoAiProvider.NONE) throw RepoAiException("No hay proveedor de IA configurado.")
        if (apiKey.isBlank()) throw RepoAiException("Falta la clave de API de la IA.")
        val model = settings.model.ifBlank { defaultModel(provider) }
        val expectedIds = events.map { it.eventId }.toSet()
        val payload = JSONArray()
        events.forEach { event ->
            payload.put(
                JSONObject()
                    .put("id", event.eventId)
                    .put("tipo", event.kind.label)
                    .put("accion", event.actionLabel)
                    .put("autor", event.actor)
                    .put("titulo", event.headline.take(300))
                    .put("detalle", event.details.take(1200))
            )
        }
        val systemPrompt = "Eres un asistente que pone al día en español sobre la actividad de repositorios de GitHub. " +
            "Recibes una lista de eventos en JSON. Devuelve SOLO un array JSON válido, sin markdown ni texto adicional, " +
            "con un objeto por evento en el mismo orden: {\"id\":\"...\",\"title\":\"...\",\"summary\":\"...\"}. " +
            "'title' es un titular breve en español (máximo 90 caracteres) que diga qué ha pasado. " +
            "'summary' resume en español lo más importante en 1 a 3 frases (máximo 320 caracteres); " +
            "si el evento no trae detalle suficiente, escribe una frase breve sin inventar datos. " +
            "Traduce al español el contenido y conserva nombres propios, números de versión, rutas y términos técnicos."
        val userPrompt = "Eventos:\n${payload}"
        val rawResponse = when (provider) {
            RepoAiProvider.GEMINI -> callGemini(settings, model, apiKey, systemPrompt, userPrompt)
            RepoAiProvider.ANTHROPIC -> callAnthropic(model, apiKey, systemPrompt, userPrompt)
            RepoAiProvider.OPENAI_COMPATIBLE -> callOpenAiCompatible(settings, model, apiKey, systemPrompt, userPrompt)
            RepoAiProvider.NONE -> throw RepoAiException("No hay proveedor de IA configurado.")
        }
        RepoSummaryParser.parse(rawResponse, expectedIds)
            ?: throw RepoAiException("La IA no devolvió un resumen válido.")
    }

    private fun callGemini(
        settings: RepoAiSettings,
        model: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
            "${URLEncoder.encode(model, "UTF-8")}:generateContent?key=${URLEncoder.encode(apiKey, "UTF-8")}"
        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemPrompt))
                )
            )
            .put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                )
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.2)
                    .put("maxOutputTokens", 2048)
                    .put("responseMimeType", "application/json")
            )
            .toString()
        val response = postJson(url, mapOf(), body)
        val json = runCatching { JSONObject(response) }.getOrNull()
        val text = json
            ?.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?.optJSONObject(0)
            ?.text("text")
            .orEmpty()
        if (text.isBlank()) throw RepoAiException("La IA no devolvió texto.")
        return text
    }

    private fun callAnthropic(
        model: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): String {
        val body = JSONObject()
            .put("model", model)
            .put("max_tokens", 1800)
            .put("system", systemPrompt)
            .put(
                "messages",
                JSONArray().put(
                    JSONObject().put("role", "user").put("content", userPrompt)
                )
            )
            .toString()
        val response = postJson(
            "https://api.anthropic.com/v1/messages",
            mapOf(
                "x-api-key" to apiKey,
                "anthropic-version" to "2023-06-01"
            ),
            body
        )
        val content = runCatching { JSONObject(response).optJSONArray("content") }.getOrNull()
        val text = buildString {
            if (content != null) {
                for (i in 0 until content.length()) {
                    val part = content.optJSONObject(i) ?: continue
                    if (part.text("type") == "text") append(part.text("text"))
                }
            }
        }
        if (text.isBlank()) throw RepoAiException("La IA no devolvió texto.")
        return text
    }

    private fun callOpenAiCompatible(
        settings: RepoAiSettings,
        model: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): String {
        val base = settings.baseUrl.trim().trimEnd('/').ifBlank { "https://api.openai.com/v1" }
        val body = JSONObject()
            .put("model", model)
            .put("temperature", 0.2)
            .put("max_tokens", 1800)
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", systemPrompt))
                    .put(JSONObject().put("role", "user").put("content", userPrompt))
            )
            .toString()
        val response = postJson(
            "$base/chat/completions",
            mapOf("Authorization" to "Bearer $apiKey"),
            body
        )
        val text = runCatching {
            JSONObject(response)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.text("content")
                .orEmpty()
        }.getOrDefault("")
        if (text.isBlank()) throw RepoAiException("La IA no devolvió texto.")
        return text
    }

    private fun postJson(url: String, headers: Map<String, String>, body: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 45_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            headers.forEach { (key, value) -> setRequestProperty(key, value) }
        }
        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = parseErrorMessage(response)
                throw RepoAiException(friendlyError(code, detail))
            }
            return response
        } catch (e: RepoAiException) {
            throw e
        } catch (_: IOException) {
            throw RepoAiException("No se pudo conectar con el servicio de IA.")
        } finally {
            connection.disconnect()
        }
    }

    private fun parseErrorMessage(response: String): String {
        val json = runCatching { JSONObject(response) }.getOrNull() ?: return response.take(180)
        val error = json.optJSONObject("error")
        val message = error?.text("message")
            ?: if (!json.isNull("error")) json.optString("error", "") else ""
        return message.ifBlank { response.take(180) }.take(200)
    }

    private fun friendlyError(code: Int, detail: String): String {
        val lower = detail.lowercase()
        return when {
            code == 401 || code == 403 -> "Clave de IA rechazada o sin permisos (HTTP $code)."
            code == 429 -> "Límite o cuota de la IA alcanzado (HTTP 429)."
            code == 400 && lower.contains("api key") ->
                "Clave de IA no válida: $detail"
            code == 400 -> "Petición de IA rechazada: $detail"
            code == 404 -> "Modelo o endpoint de IA no encontrado: $detail"
            detail.isNotBlank() -> "IA (HTTP $code): $detail"
            else -> "El servicio de IA respondió con error HTTP $code."
        }
    }

    private fun JSONObject.text(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "").trim()
    }
}

/** Traducción y resumen local (ML Kit) como plan B sin clave de IA. */
object RepoLocalSummarizer {

    suspend fun summarize(events: List<RepoRawEvent>): Map<String, RepoSummary> {
        if (events.isEmpty()) return emptyMap()
        val fallback = events.associate { raw ->
            raw.eventId to RepoSummary(
                title = raw.headline.take(140).ifBlank { raw.kind.label },
                summary = RepoSummaryText.extractiveSummary(raw.details),
                aiGenerated = false
            )
        }
        return try {
            kotlinx.coroutines.withContext(Dispatchers.IO) { translateAndSummarize(events) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            fallback
        }
    }

    private suspend fun translateAndSummarize(events: List<RepoRawEvent>): Map<String, RepoSummary> {
        val identifier = LanguageIdentification.getClient()
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.SPANISH)
            .build()
        val translator = Translation.getClient(options)
        try {
            translator.downloadModelIfNeeded().awaitResult()
            val cache = mutableMapOf<String, String>()

            suspend fun translateText(raw: String): String {
                val text = raw.trim().take(1200)
                if (text.isBlank()) return ""
                cache[text]?.let { return it }
                val language = runCatching {
                    identifier.identifyLanguage(text.take(300)).awaitResult()
                }.getOrDefault("und")
                val translated = when {
                    language == "es" -> text
                    language == "en" || language == "und" || language.isBlank() ->
                        runCatching { translator.translate(text).awaitResult() }.getOrDefault(text)
                    else -> text
                }
                cache[text] = translated
                return translated
            }

            return events.associate { raw ->
                val title = translateText(raw.headline).take(160).ifBlank { raw.headline.take(140) }
                val details = translateText(raw.details)
                val summary = RepoSummaryText.extractiveSummary(details)
                raw.eventId to RepoSummary(title = title, summary = summary, aiGenerated = false)
            }
        } finally {
            runCatching { translator.close() }
            runCatching { identifier.close() }
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(result)
        }
        addOnFailureListener { error ->
            if (continuation.isActive) continuation.resumeWithException(error)
        }
    }
}
