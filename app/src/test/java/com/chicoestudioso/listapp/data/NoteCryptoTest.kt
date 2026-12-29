package com.chicoestudioso.listapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteCryptoTest {

    private fun protectedNote(password: String): Note {
        val salt = "sal-de-prueba-fija"
        return Note(
            title = "Diario secreto",
            content = "Contenido privado",
            isChecklist = false,
            tags = listOf("personal"),
            passwordSalt = salt,
            passwordHash = "hash-de-prueba"
        )
    }

    @Test
    fun cifraYDescifraContenidoSensible() {
        val password = "clave-segura-123"
        val original = protectedNote(password)
        val encrypted = NoteCrypto.encryptSensitive(original, password)
        assertEquals("", encrypted.title)
        assertEquals("", encrypted.content)
        assertTrue(encrypted.tags.isEmpty())
        assertNotNull(encrypted.encryptedPayload)
        assertFalse(encrypted.encryptedPayload!!.contains("Diario"))
        assertFalse(encrypted.encryptedPayload!!.contains("privado"))

        val decrypted = NoteCrypto.decryptSensitive(encrypted, password)
        assertNotNull(decrypted)
        decrypted!!
        assertEquals("Diario secreto", decrypted.title)
        assertEquals("Contenido privado", decrypted.content)
        assertEquals(listOf("personal"), decrypted.tags)
        assertNull(decrypted.encryptedPayload)
    }

    @Test
    fun checklistYEtiquetasSobrevivenAlCifrado() {
        val password = "otra-clave"
        val salt = "sal-de-prueba-fija"
        val original = Note(
            title = "Lista",
            isChecklist = true,
            checklist = listOf(
                NoteCheckItem(text = "Comprar pan", done = true),
                NoteCheckItem(text = "Llamar", done = false)
            ),
            tags = listOf("casa", "recados"),
            passwordSalt = salt,
            passwordHash = "hash-de-prueba"
        )
        val encrypted = NoteCrypto.encryptSensitive(original, password)
        assertTrue(encrypted.checklist.isEmpty())
        val decrypted = NoteCrypto.decryptSensitive(encrypted, password)
        assertNotNull(decrypted)
        decrypted!!
        assertEquals(listOf("Comprar pan", "Llamar"), decrypted.checklist.map { it.text })
        assertEquals(listOf(true, false), decrypted.checklist.map { it.done })
        assertEquals(listOf("casa", "recados"), decrypted.tags)
    }

    @Test
    fun contraseñaIncorrectaNoDescifra() {
        val password = "correcta"
        val encrypted = NoteCrypto.encryptSensitive(protectedNote(password), password)
        assertNull(NoteCrypto.decryptSensitive(encrypted, "incorrecta"))
        assertNull(NoteCrypto.decryptText(encrypted.encryptedPayload!!, "incorrecta", encrypted.passwordSalt!!))
    }

    @Test
    fun textoCifradoUsaPrefijoYNoExponeElOriginal() {
        val salt = "sal-de-prueba-fija"
        val blob = NoteCrypto.encryptText("mensaje", "clave", salt)
        assertNotNull(blob)
        assertTrue(blob!!.startsWith("v1:"))
        assertEquals("mensaje", NoteCrypto.decryptText(blob, "clave", salt))
        assertNull(NoteCrypto.decryptText("sin-prefijo", "clave", salt))
    }
}
