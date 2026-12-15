package com.chicoestudioso.listapp.data

import java.util.UUID

enum class Priority { LOW, MEDIUM, HIGH }

data class Goal(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "General",
    val priority: Priority = Priority.MEDIUM,
    val dueDate: Long? = null,
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isOverdue(now: Long = System.currentTimeMillis()): Boolean =
        !completed && dueDate != null && dueDate < now
}
