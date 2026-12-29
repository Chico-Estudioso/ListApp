package com.chicoestudioso.listapp.data

import java.util.UUID

/**
 * Guía de consulta dentro de la app.
 *
 * [topic] agrupa las guías por tema (se definirá más adelante) y [sourceUrl] queda
 * preparado para enlazar o sincronizar guías con el sitio web del usuario.
 */
data class Guide(
    val id: String = UUID.randomUUID().toString(),
    val topic: String = "",
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val tags: List<String> = emptyList(),
    val order: Int = 0,
    val sourceUrl: String = "",
    val reminderAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
