package com.chicoestudioso.listapp.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hash salado para la contraseña de notas. No se guarda la contraseña en claro.
 * La protección es un bloqueo local de la nota (no cifra el texto en disco).
 */
object NoteSecurity {

    private const val ITERATIONS = 60_000
    private const val KEY_LENGTH = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hash(password: String, salt: String): String {
        val saltBytes = runCatching { Base64.decode(salt, Base64.NO_WRAP) }.getOrElse { salt.toByteArray() }
        return runCatching {
            val spec = PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH)
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val hash = factory.generateSecret(spec).encoded
            spec.clearPassword()
            Base64.encodeToString(hash, Base64.NO_WRAP)
        }.getOrElse {
            // Respaldo si el proveedor no soporta PBKDF2WithHmacSHA256.
            val digest = MessageDigest.getInstance("SHA-256")
            var current = password.toByteArray() + saltBytes
            repeat(ITERATIONS) {
                digest.reset()
                current = digest.digest(current + saltBytes)
            }
            Base64.encodeToString(current, Base64.NO_WRAP)
        }
    }

    fun verify(password: String, salt: String?, expectedHash: String?): Boolean {
        if (salt.isNullOrBlank() || expectedHash.isNullOrBlank()) return false
        val candidate = hash(password, salt)
        return MessageDigest.isEqual(candidate.toByteArray(), expectedHash.toByteArray())
    }
}
