package com.chicoestudioso.listapp.data

import java.util.UUID

/**
 * Plantilla de estructura reutilizable (prompt o método de trabajo) que se puede
 * vincular a uno o varios proyectos IA para acompañar su exportación a Markdown.
 */
data class AiStructureTemplate(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
