package com.chicoestudioso.listapp.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cifra el contenido sensible de las notas protegidas (título, texto, checklist y etiquetas)
 * con AES-256-GCM y una clave derivada de la contraseña mediante PBKDF2.
 *
 * La contraseña no se guarda: solo su hash salado para verificarla. La clave de cifrado se
 * deriva con una sal de dominio distinta para que el hash guardado no permita descifrar.
 * El estado cifrado viaja también en los backups, así que una nota protegida sigue siendo
 * legible con su contraseña en otro dispositivo.
 */
object NoteCrypto {

    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val PREFIX = "v1:"
    private const val DOMAIN = "listapp-note-content-v1"
    private val FILE_MAGIC = "LSTENC1".toByteArray(Charsets.US_ASCII)

    /** Devuelve una copia de [note] con los campos sensibles cifrados y vaciados en claro. */
    fun encryptSensitive(note: Note, password: String): Note {
        val salt = note.passwordSalt ?: NoteSecurity.newSalt()
        val payload = JSONObject().apply {
            put("title", note.title)
            put("content", note.content)
            put("tags", JSONArray(note.tags))
            put(
                "checklist",
                JSONArray().apply {
                    note.checklist.forEach { item ->
                        put(
                            JSONObject().apply {
                                put("id", item.id)
                                put("text", item.text)
                                put("done", item.done)
                            }
                        )
                    }
                }
            )
        }.toString()
        val blob = encryptText(payload, password, salt) ?: return note
        return note.copy(
            title = "",
            content = "",
            checklist = emptyList(),
            tags = emptyList(),
            encryptedPayload = blob,
            passwordSalt = salt
        )
    }

    /**
     * Descifra el contenido de una nota protegida con [password].
     * Devuelve la nota con los campos en claro y `encryptedPayload = null`, o null si falla.
     * Las notas antiguas sin `encryptedPayload` se devuelven tal cual.
     */
    fun decryptSensitive(note: Note, password: String): Note? {
        val blob = note.encryptedPayload ?: return note
        val salt = note.passwordSalt ?: return null
        val raw = decryptText(blob, password, salt) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val checklist = buildList {
                val array = obj.optJSONArray("checklist") ?: JSONArray()
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val text = item.optString("text")
                    if (text.isBlank()) continue
                    add(
                        NoteCheckItem(
                            id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            text = text,
                            done = item.optBoolean("done", false)
                        )
                    )
                }
            }
            val tags = buildList {
                val array = obj.optJSONArray("tags") ?: JSONArray()
                for (i in 0 until array.length()) {
                    val value = array.optString(i)
                    if (value.isNotBlank()) add(value)
                }
            }
            note.copy(
                title = obj.optString("title"),
                content = obj.optString("content"),
                checklist = checklist,
                tags = tags,
                encryptedPayload = null
            )
        }.getOrNull()
    }

    fun encryptText(plain: String, password: String, salt: String): String? = runCatching {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        cipher.init(
            Cipher.ENCRYPT_MODE,
            deriveKey(password, salt),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        PREFIX + encoder.encodeToString(iv) + ":" + encoder.encodeToString(encrypted)
    }.getOrNull()

    fun decryptText(blob: String, password: String, salt: String): String? = runCatching {
        if (!blob.startsWith(PREFIX)) return@runCatching null
        val parts = blob.removePrefix(PREFIX).split(":", limit = 2)
        if (parts.size != 2) return@runCatching null
        val decoder = Base64.getDecoder()
        val iv = decoder.decode(parts[0])
        val encrypted = decoder.decode(parts[1])
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            deriveKey(password, salt),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrNull()

    /**
     * Cifra los adjuntos pendientes de una nota protegida con la misma clave derivada de la
     * contraseña. Los adjuntos que ya estaban cifrados en disco se dejan intactos.
     */
    fun encryptAttachments(context: Context, note: Note, password: String): Note {
        val salt = note.passwordSalt ?: return note
        val attachments = note.attachments.map { attachment ->
            if (attachment.encrypted && attachment.encryptedPath == null) {
                attachment
            } else {
                val source = File(attachment.localPath)
                val targetPath = attachment.encryptedPath ?: attachment.localPath
                val target = File(targetPath)
                if (source.exists()) {
                    if (!encryptFile(source, target, password, salt)) return@map attachment
                    if (source.absolutePath != target.absolutePath) {
                        runCatching { source.delete() }
                    }
                }
                attachment.copy(
                    localPath = targetPath,
                    encrypted = true,
                    encryptedPath = null
                )
            }
        }
        return note.copy(attachments = attachments)
    }

    /**
     * Descifra los adjuntos de una nota protegida a una caché temporal para poder mostrarlos
     * y abrirlos durante la sesión desbloqueada. Devuelve null si la contraseña no es válida.
     */
    fun decryptAttachments(context: Context, note: Note, password: String): Note? {
        val salt = note.passwordSalt ?: return null
        val dir = File(context.cacheDir, "note_unlocked/${note.id}").apply { mkdirs() }
        val attachments = mutableListOf<NoteAttachment>()
        for (attachment in note.attachments) {
            when {
                attachment.encryptedPath != null -> attachments += attachment
                !attachment.encrypted -> attachments += attachment
                else -> {
                    val source = File(attachment.localPath)
                    if (!source.exists()) {
                        attachments += attachment
                        continue
                    }
                    val safeName = attachment.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                        .take(60).ifBlank { "archivo" }
                    val target = File(dir, "${attachment.id}_$safeName")
                    if (!decryptFile(source, target, password, salt)) return null
                    attachments += attachment.copy(
                        localPath = target.absolutePath,
                        encrypted = false,
                        encryptedPath = attachment.localPath
                    )
                }
            }
        }
        return note.copy(attachments = attachments)
    }

    /** Convierte los adjuntos descifrados en caché a archivos normales al quitar la contraseña. */
    fun materializeAttachments(context: Context, note: Note): Note {
        val attachments = note.attachments.map { attachment ->
            if (attachment.encryptedPath == null) {
                attachment
            } else {
                val source = File(attachment.localPath)
                val dir = NoteFileStore.attachmentsDir(context)
                val safeName = attachment.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .take(60).ifBlank { "archivo" }
                val target = File(dir, "${java.util.UUID.randomUUID()}_$safeName")
                if (source.exists() && runCatching {
                        source.inputStream().use { input ->
                            target.outputStream().use { output -> input.copyTo(output) }
                        }
                    }.isSuccess) {
                    runCatching { File(attachment.encryptedPath!!).delete() }
                    attachment.copy(localPath = target.absolutePath, encrypted = false, encryptedPath = null)
                } else {
                    attachment.copy(encryptedPath = null, encrypted = false)
                }
            }
        }
        return note.copy(attachments = attachments)
    }

    private fun encryptFile(source: File, target: File, password: String, salt: String): Boolean =
        runCatching {
            val plain = source.readBytes()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
            cipher.init(
                Cipher.ENCRYPT_MODE,
                deriveKey(password, salt),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            val encrypted = cipher.doFinal(plain)
            val temp = File(target.parentFile, target.name + ".tmp")
            temp.outputStream().use { output ->
                output.write(FILE_MAGIC)
                output.write(iv)
                output.write(encrypted)
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        }.isSuccess

    private fun decryptFile(source: File, target: File, password: String, salt: String): Boolean =
        runCatching {
            val bytes = source.readBytes()
            if (bytes.size < FILE_MAGIC.size + IV_BYTES) return@runCatching false
            for (i in FILE_MAGIC.indices) {
                if (bytes[i] != FILE_MAGIC[i]) return@runCatching false
            }
            val iv = bytes.copyOfRange(FILE_MAGIC.size, FILE_MAGIC.size + IV_BYTES)
            val encrypted = bytes.copyOfRange(FILE_MAGIC.size + IV_BYTES, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                deriveKey(password, salt),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            val plain = cipher.doFinal(encrypted)
            target.parentFile?.mkdirs()
            target.writeBytes(plain)
            true
        }.getOrDefault(false)

    private fun deriveKey(password: String, salt: String): SecretKeySpec {
        val saltBytes = (DOMAIN + ":" + salt).toByteArray(Charsets.UTF_8)
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_BITS)
        return try {
            val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            SecretKeySpec(key, "AES")
        } catch (_: Exception) {
            // Respaldo determinista si el proveedor no soporta PBKDF2WithHmacSHA256.
            val digest = MessageDigest.getInstance("SHA-256")
            var current = password.toByteArray(Charsets.UTF_8) + saltBytes
            repeat(ITERATIONS) {
                digest.reset()
                current = digest.digest(current + saltBytes)
            }
            SecretKeySpec(current.copyOf(32), "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
