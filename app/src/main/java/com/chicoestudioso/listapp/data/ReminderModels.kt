package com.chicoestudioso.listapp.data

/** Elementos que pueden tener un recordatorio individual además de los objetivos. */
enum class ReminderItemType(val label: String) {
    NOTE("Nota"),
    RECIPE("Receta"),
    GUIDE("Guía"),
    AI_PROJECT("Proyecto IA")
}
