package com.chicoestudioso.listapp.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.time.OffsetDateTime
import java.util.UUID

/** Sesión de la cuenta del portfolio web (Firebase Auth REST). */
data class WebSession(
    val idToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAtMillis: Long
)

/** Ficha de miembro del blog secreto (`members/{uid}`). */
data class PortfolioMember(
    val uid: String,
    val displayName: String,
    val email: String,
    val status: String,
    val vip: Boolean,
    val role: String = "member"
) {
    val isAdmin: Boolean get() = role == "admin"

    // Igual que en la web y en las reglas de Firestore: el admin tiene acceso siempre,
    // aunque su ficha de miembro falte o siga en pending.
    val isActive: Boolean get() = isAdmin || status == "active"
}

/** Hilo de la categoría ListApp del foro del portfolio. */
data class PortfolioThread(
    val slug: String,
    val title: String,
    val content: String,
    val excerpt: String,
    val authorId: String,
    val authorName: String,
    val tags: List<String>,
    val createdAtMillis: Long?,
    val publishedAtMillis: Long?,
    val pinned: Boolean,
    val closed: Boolean
)

/** Respuesta de un hilo del foro. */
data class PortfolioComment(
    val id: String,
    val authorId: String,
    val authorName: String,
    val content: String,
    val createdAtMillis: Long?
)

open class PortfolioException(message: String) : Exception(message)

/** Token caducado o inválido: conviene renovar y reintentar. */
open class PortfolioAuthException(message: String) : PortfolioException(message)

class PortfolioUnauthorizedException(message: String) : PortfolioAuthException(message)

/**
 * Cliente REST del portfolio (Firebase Auth + Firestore) para ListApp.
 *
 * Usa la configuración pública de Firebase del proyecto `portfolio-maurosh` (la misma API key
 * restringida del sitio web). Las llamadas de Firebase Auth envían `Referer` del dominio para
 * cumplir la restricción de la API key. La seguridad real la aplican las reglas de Firestore.
 */
object PortfolioApi {

    const val PROJECT_ID = "portfolio-maurosh"
    const val FORUM_CATEGORY = "listapp"
    const val WEB_URL = "https://portfolio-maurosh.web.app"
    const val WEB_ENTER_URL = "$WEB_URL/secreto/entrar"
    private const val WEB_ORIGIN = "$WEB_URL/"
    private const val API_KEY = "AIzaSyCHg5H22hA4GCPVRJvbvrio_tQJ64GYtlE"
    private const val IDENTITY_BASE = "https://identitytoolkit.googleapis.com/v1"
    private const val TOKEN_BASE = "https://securetoken.googleapis.com/v1"
    private const val FIRESTORE_BASE =
        "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val TOKEN_SKEW_MS = 5 * 60 * 1000L
    const val MAX_BACKUP_BYTES = 800_000

    private data class HttpResult(val code: Int, val body: String)

    suspend fun signIn(email: String, password: String): WebSession = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("email", email.trim())
            .put("password", password)
            .put("returnSecureToken", true)
            .toString()
        val result = execute(
            method = "POST",
            url = "$IDENTITY_BASE/accounts:signInWithPassword?key=$API_KEY",
            body = body,
            headers = mapOf("Referer" to WEB_ORIGIN)
        )
        if (result.code !in 200..299) {
            val errorCode = firebaseErrorMessage(result.body)
            throw PortfolioException(mapAuthError(errorCode, result.code))
        }
        val json = parseJsonObject(result.body)
            ?: throw PortfolioException("La respuesta del portfolio no es válida.")
        val idToken = json.optString("idToken")
        val refreshToken = json.optString("refreshToken")
        val localId = json.optString("localId")
        if (idToken.isBlank() || refreshToken.isBlank() || localId.isBlank()) {
            throw PortfolioException("La respuesta del portfolio no es válida.")
        }
        val expiresIn = json.optString("expiresIn").toLongOrNull() ?: 3600L
        WebSession(
            idToken = idToken,
            refreshToken = refreshToken,
            userId = localId,
            email = json.optString("email").ifBlank { email.trim() },
            expiresAtMillis = System.currentTimeMillis() + expiresIn * 1000L
        )
    }

    suspend fun refresh(session: WebSession): WebSession = withContext(Dispatchers.IO) {
        val body = "grant_type=refresh_token&refresh_token=" +
            URLEncoder.encode(session.refreshToken, "UTF-8")
        val result = execute(
            method = "POST",
            url = "$TOKEN_BASE/token?key=$API_KEY",
            body = body,
            headers = mapOf(
                "Referer" to WEB_ORIGIN,
                "Content-Type" to "application/x-www-form-urlencoded"
            )
        )
        if (result.code !in 200..299) {
            val errorCode = firebaseErrorMessage(result.body)
            if (errorCode == "INVALID_REFRESH_TOKEN" || errorCode == "TOKEN_EXPIRED" ||
                errorCode == "USER_DISABLED" || result.code == 400
            ) {
                throw PortfolioAuthException("La sesión del portfolio ha caducado. Vuelve a iniciar sesión.")
            }
            throw PortfolioException(mapAuthError(errorCode, result.code))
        }
        val json = parseJsonObject(result.body)
            ?: throw PortfolioException("La respuesta del portfolio no es válida.")
        val idToken = json.optString("id_token")
        val refreshToken = json.optString("refresh_token").ifBlank { session.refreshToken }
        val userId = json.optString("user_id").ifBlank { session.userId }
        if (idToken.isBlank()) {
            throw PortfolioException("La respuesta del portfolio no es válida.")
        }
        val expiresIn = json.optString("expires_in").toLongOrNull() ?: 3600L
        session.copy(
            idToken = idToken,
            refreshToken = refreshToken,
            userId = userId,
            expiresAtMillis = System.currentTimeMillis() + expiresIn * 1000L
        )
    }

    fun needsRefresh(session: WebSession): Boolean =
        session.expiresAtMillis <= System.currentTimeMillis() + TOKEN_SKEW_MS

    suspend fun fetchMember(session: WebSession): PortfolioMember = withContext(Dispatchers.IO) {
        val role = tokenRole(session.idToken)
        val result = firestoreGet(session, "documents/members/${session.userId}")
        if (result.code == 404) {
            if (role == "admin") {
                return@withContext PortfolioMember(
                    uid = session.userId,
                    displayName = "",
                    email = session.email,
                    status = "active",
                    vip = false,
                    role = role
                )
            }
            throw PortfolioException(
                "Tu cuenta no tiene ficha de miembro en el portfolio. " +
                    "Regístrate o pide que te aprueben desde la web."
            )
        }
        ensureFirestoreOk(result, "No se pudo comprobar tu cuenta del portfolio")
        val json = parseJsonObject(result.body)
            ?: throw PortfolioException("La respuesta del portfolio no es válida.")
        val fields = json.optJSONObject("fields")
        val storedStatus = parseString(fields, "status").ifBlank { "pending" }
        PortfolioMember(
            uid = session.userId,
            displayName = parseString(fields, "displayName"),
            email = parseString(fields, "email").ifBlank { session.email },
            status = if (role == "admin") "active" else storedStatus,
            vip = parseBoolean(fields, "vip"),
            role = role
        )
    }

    suspend fun listThreads(session: WebSession): List<PortfolioThread> = withContext(Dispatchers.IO) {
        val query = JSONObject()
            .put(
                "structuredQuery",
                JSONObject()
                    .put("from", JSONArray().put(JSONObject().put("collectionId", "posts")))
                    .put(
                        "where",
                        JSONObject().put(
                            "compositeFilter",
                            JSONObject()
                                .put("op", "AND")
                                .put(
                                    "filters",
                                    JSONArray()
                                        .put(
                                            fieldFilter(
                                                "categoryId",
                                                "EQUAL",
                                                stringValue(FORUM_CATEGORY)
                                            )
                                        )
                                        .put(
                                            fieldFilter(
                                                "status",
                                                "EQUAL",
                                                stringValue("published")
                                            )
                                        )
                                        .put(
                                            fieldFilter(
                                                "vipOnly",
                                                "EQUAL",
                                                booleanValue(false)
                                            )
                                        )
                                )
                        )
                    )
                    .put("limit", 100)
            )
        val result = firestorePost(session, "documents:runQuery", query.toString())
        ensureFirestoreOk(result, "No se pudieron cargar los hilos del foro")
        val array = parseJsonArray(result.body)
            ?: throw PortfolioException("La respuesta del foro no es válida.")
        val threads = mutableListOf<PortfolioThread>()
        for (i in 0 until array.length()) {
            val entry = array.optJSONObject(i) ?: continue
            val doc = entry.optJSONObject("document") ?: continue
            val fields = doc.optJSONObject("fields") ?: continue
            threads += PortfolioThread(
                slug = doc.optString("name").substringAfterLast('/'),
                title = parseString(fields, "title"),
                content = parseString(fields, "content"),
                excerpt = parseString(fields, "excerpt"),
                authorId = parseString(fields, "authorId"),
                authorName = parseString(fields, "authorName").ifBlank { "Miembro anónimo" },
                tags = parseStringList(fields, "tags"),
                createdAtMillis = parseTimestamp(fields, "createdAt"),
                publishedAtMillis = parseTimestamp(fields, "publishedAt"),
                pinned = parseBoolean(fields, "pinned"),
                closed = parseBoolean(fields, "closed")
            )
        }
        threads.sortedWith(
            compareByDescending<PortfolioThread> { it.pinned }
                .thenByDescending { it.publishedAtMillis ?: it.createdAtMillis ?: 0L }
        )
    }

    suspend fun listComments(session: WebSession, slug: String): List<PortfolioComment> =
        withContext(Dispatchers.IO) {
            val result = firestoreGet(session, "documents/posts/$slug/comments?pageSize=100")
            ensureFirestoreOk(result, "No se pudieron cargar las respuestas")
            val json = parseJsonObject(result.body) ?: return@withContext emptyList()
            val docs = json.optJSONArray("documents") ?: return@withContext emptyList()
            val comments = mutableListOf<PortfolioComment>()
            for (i in 0 until docs.length()) {
                val doc = docs.optJSONObject(i) ?: continue
                val fields = doc.optJSONObject("fields") ?: continue
                comments += PortfolioComment(
                    id = doc.optString("name").substringAfterLast('/'),
                    authorId = parseString(fields, "authorId"),
                    authorName = parseString(fields, "authorName").ifBlank { "Miembro anónimo" },
                    content = parseString(fields, "content"),
                    createdAtMillis = parseTimestamp(fields, "createdAt")
                )
            }
            comments.sortedBy { it.createdAtMillis ?: 0L }
        }

    suspend fun createThread(
        session: WebSession,
        member: PortfolioMember,
        title: String,
        content: String,
        tags: List<String>
    ): String = withContext(Dispatchers.IO) {
        val slug = buildSlug(title)
        val cleanTitle = title.trim().take(150)
        val cleanContent = content.trim().take(50000)
        val fields = JSONObject()
            .put("title", stringValue(cleanTitle))
            .put("slug", stringValue(slug))
            .put("content", stringValue(cleanContent))
            .put("excerpt", stringValue(buildExcerpt(cleanContent)))
            .put("categoryId", stringValue(FORUM_CATEGORY))
            .put("tags", stringArrayValue(
                tags.map { it.trim().take(30) }.filter { it.isNotEmpty() }.distinct().take(10)
            ))
            .put("coverUrl", nullValue())
            .put("authorId", stringValue(session.userId))
            .put("authorName", stringValue(authorName(member)))
            .put("status", stringValue("pending"))
            .put("kind", stringValue("thread"))
            .put("vipOnly", booleanValue(false))
            .put("review", nullValue())
            .put("pinned", booleanValue(false))
            .put("closed", booleanValue(false))
            .put("publishedAt", nullValue())
        val write = JSONObject()
            .put(
                "update",
                JSONObject()
                    .put("name", "projects/$PROJECT_ID/databases/(default)/documents/posts/$slug")
                    .put("fields", fields)
            )
            .put(
                "updateTransforms",
                JSONArray()
                    .put(serverTimestamp("createdAt"))
                    .put(serverTimestamp("updatedAt"))
            )
            .put("currentDocument", JSONObject().put("exists", false))
        val body = JSONObject().put("writes", JSONArray().put(write)).toString()
        val result = firestorePost(session, "documents:commit", body)
        ensureFirestoreOk(result, "No se pudo publicar el hilo")
        slug
    }

    suspend fun addComment(
        session: WebSession,
        member: PortfolioMember,
        slug: String,
        content: String
    ) = withContext(Dispatchers.IO) {
        val commentId = UUID.randomUUID().toString().replace("-", "")
        val fields = JSONObject()
            .put("authorId", stringValue(session.userId))
            .put("authorName", stringValue(authorName(member)))
            .put("content", stringValue(content.trim().take(2000)))
        val write = JSONObject()
            .put(
                "update",
                JSONObject()
                    .put(
                        "name",
                        "projects/$PROJECT_ID/databases/(default)/documents/posts/$slug/comments/$commentId"
                    )
                    .put("fields", fields)
            )
            .put("updateTransforms", JSONArray().put(serverTimestamp("createdAt")))
            .put("currentDocument", JSONObject().put("exists", false))
        val body = JSONObject().put("writes", JSONArray().put(write)).toString()
        val result = firestorePost(session, "documents:commit", body)
        ensureFirestoreOk(result, "No se pudo enviar la respuesta")
    }

    /** Descarga la copia JSON de ListApp del usuario (`listapp/{uid}`). null si no existe. */
    suspend fun downloadListAppBackup(session: WebSession): String? = withContext(Dispatchers.IO) {
        val result = firestoreGet(session, "documents/listapp/${session.userId}")
        if (result.code == 404) return@withContext null
        ensureFirestoreOk(result, "No se pudo descargar la copia de ListApp")
        val json = parseJsonObject(result.body) ?: return@withContext null
        val fields = json.optJSONObject("fields") ?: return@withContext null
        parseString(fields, "payload").ifBlank { null }
    }

    /** Sube la copia JSON de ListApp al documento `listapp/{uid}` del usuario. */
    suspend fun uploadListAppBackup(
        session: WebSession,
        payload: String,
        updatedAt: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        if (payload.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            throw PortfolioException(
                "Los datos de ListApp ocupan demasiado para guardarlos en la web (máximo 800 KB)."
            )
        }
        val fields = JSONObject()
            .put("uid", stringValue(session.userId))
            .put("payload", stringValue(payload))
            .put("updatedAt", integerValue(updatedAt))
            .put("updatedBy", stringValue(session.userId))
        val write = JSONObject().put(
            "update",
            JSONObject()
                .put(
                    "name",
                    "projects/$PROJECT_ID/databases/(default)/documents/listapp/${session.userId}"
                )
                .put("fields", fields)
        )
        val body = JSONObject().put("writes", JSONArray().put(write)).toString()
        val result = firestorePost(session, "documents:commit", body)
        ensureFirestoreOk(result, "No se pudo guardar la copia de ListApp en la web")
        updatedAt
    }

    private fun firestoreGet(session: WebSession, path: String): HttpResult =
        execute(
            method = "GET",
            url = "$FIRESTORE_BASE/$path",
            body = null,
            headers = mapOf("Authorization" to "Bearer ${session.idToken}")
        )

    private fun firestorePost(session: WebSession, path: String, body: String): HttpResult =
        execute(
            method = "POST",
            url = "$FIRESTORE_BASE/$path",
            body = body,
            headers = mapOf("Authorization" to "Bearer ${session.idToken}")
        )

    private fun ensureFirestoreOk(result: HttpResult, what: String) {
        if (result.code in 200..299) return
        val detail = firebaseErrorMessage(result.body)
        if (result.code == 401 ||
            detail?.startsWith("UNAUTHENTICATED") == true ||
            detail?.contains("invalid authentication credentials", ignoreCase = true) == true
        ) {
            throw PortfolioUnauthorizedException("La sesión del portfolio ha caducado.")
        }
        if (result.code == 403) {
            throw PortfolioException(
                "El portfolio denegó la operación (¿cuenta pendiente de aprobación o baneada?)."
            )
        }
        throw PortfolioException(
            "$what (error ${result.code}${if (!detail.isNullOrBlank()) ": $detail" else ""})."
        )
    }

    private fun execute(
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>
    ): HttpResult {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ListApp/Portfolio")
            headers.forEach { (key, value) -> setRequestProperty(key, value) }
            if (body != null) {
                doOutput = true
                if (!headers.containsKey("Content-Type")) {
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
        }
        try {
            if (body != null) {
                connection.outputStream.use { output -> output.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return HttpResult(code, text)
        } catch (e: IOException) {
            throw PortfolioException(
                "No se pudo conectar con el portfolio. Comprueba tu conexión a Internet."
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun firebaseErrorMessage(body: String): String? {
        if (body.isBlank()) return null
        return runCatching {
            val json = JSONObject(body)
            val error = json.opt("error")
            when (error) {
                is JSONObject -> error.optString("message").takeIf { it.isNotBlank() }
                is String -> error.takeIf { it.isNotBlank() }
                else -> null
            }
        }.getOrNull()
    }

    private fun mapAuthError(code: String?, httpCode: Int): String = when (code) {
        "INVALID_LOGIN_CREDENTIALS", "EMAIL_NOT_FOUND", "INVALID_PASSWORD" ->
            "Correo o contraseña incorrectos."
        "INVALID_EMAIL" -> "El correo no tiene un formato válido."
        "MISSING_PASSWORD" -> "Escribe la contraseña."
        "USER_DISABLED" -> "La cuenta está deshabilitada."
        "TOO_MANY_ATTEMPTS_TRY_LATER" ->
            "Demasiados intentos. Espera unos minutos e inténtalo de nuevo."
        "PERMISSION_DENIED", "API_KEY_INVALID" ->
            "La app no está autorizada para usar la sesión del portfolio."
        "INVALID_REFRESH_TOKEN", "TOKEN_EXPIRED" ->
            "La sesión del portfolio ha caducado. Vuelve a iniciar sesión."
        else -> "No se pudo iniciar sesión con el portfolio (error $httpCode" +
            (if (code != null) ": $code" else "") + ")."
    }

    /** Rol del usuario a partir de los custom claims del ID token (`role`). */
    private fun tokenRole(idToken: String): String = runCatching {
        val payload = idToken.split('.').getOrNull(1) ?: return "member"
        val json = JSONObject(String(java.util.Base64.getUrlDecoder().decode(payload), Charsets.UTF_8))
        json.optString("role", "member").ifBlank { "member" }
    }.getOrDefault("member")

    private fun parseJsonObject(body: String): JSONObject? =
        runCatching { JSONObject(body) }.getOrNull()

    private fun parseJsonArray(body: String): JSONArray? =
        runCatching { JSONArray(body) }.getOrNull()

    private fun fieldFilter(field: String, op: String, value: JSONObject): JSONObject =
        JSONObject().put(
            "fieldFilter",
            JSONObject()
                .put("field", JSONObject().put("fieldPath", field))
                .put("op", op)
                .put("value", value)
        )

    private fun serverTimestamp(fieldPath: String): JSONObject =
        JSONObject().put("fieldPath", fieldPath).put("setToServerValue", "REQUEST_TIME")

    private fun stringValue(value: String): JSONObject =
        JSONObject().put("stringValue", value)

    private fun integerValue(value: Long): JSONObject =
        JSONObject().put("integerValue", value.toString())

    private fun booleanValue(value: Boolean): JSONObject =
        JSONObject().put("booleanValue", value)

    private fun nullValue(): JSONObject =
        JSONObject().put("nullValue", JSONObject.NULL)

    private fun stringArrayValue(values: List<String>): JSONObject {
        val array = JSONArray()
        values.forEach { array.put(stringValue(it)) }
        return JSONObject().put("arrayValue", JSONObject().put("values", array))
    }

    private fun parseString(fields: JSONObject?, name: String): String =
        fields?.optJSONObject(name)?.optString("stringValue", "").orEmpty()

    private fun parseBoolean(fields: JSONObject?, name: String): Boolean =
        fields?.optJSONObject(name)?.optBoolean("booleanValue", false) ?: false

    private fun parseStringList(fields: JSONObject?, name: String): List<String> {
        val values = fields?.optJSONObject(name)
            ?.optJSONObject("arrayValue")
            ?.optJSONArray("values")
            ?: return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until values.length()) {
            val item = values.optJSONObject(i) ?: continue
            val text = item.optString("stringValue", "")
            if (text.isNotEmpty()) result += text
        }
        return result
    }

    private fun parseTimestamp(fields: JSONObject?, name: String): Long? {
        val raw = fields?.optJSONObject(name)?.optString("timestampValue", "").orEmpty()
        if (raw.isBlank()) return null
        return runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
    }

    private fun authorName(member: PortfolioMember): String =
        member.displayName.trim()
            .ifBlank { member.email.substringBefore('@') }
            .ifBlank { "Miembro" }
            .take(100)

    private fun buildSlug(title: String): String {
        val normalized = Normalizer.normalize(title.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        val base = normalized
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(40)
            .ifBlank { "hilo" }
        return "$base-${System.currentTimeMillis().toString(36)}"
    }

    private fun buildExcerpt(content: String): String =
        content
            .replace(Regex("[#>*_`\\[\\]()!-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(280)
}
