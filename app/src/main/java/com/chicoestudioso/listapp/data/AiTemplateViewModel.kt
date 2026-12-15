package com.chicoestudioso.listapp.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class AiTemplateViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AiTemplateRepository(application)

    private val _templates = MutableStateFlow(repository.loadTemplates())
    val templates: StateFlow<List<AiStructureTemplate>> = _templates.asStateFlow()

    fun saveTemplate(template: AiStructureTemplate) {
        val now = System.currentTimeMillis()
        val exists = _templates.value.any { it.id == template.id }
        val saved = if (exists) {
            template.copy(updatedAt = now)
        } else {
            template.copy(createdAt = now, updatedAt = now)
        }
        val updated = if (exists) {
            _templates.value.map { if (it.id == saved.id) saved else it }
        } else {
            _templates.value + saved
        }
        persist(updated)
    }

    fun deleteTemplate(templateId: String) {
        persist(_templates.value.filterNot { it.id == templateId })
    }

    fun duplicateTemplate(template: AiStructureTemplate) {
        val now = System.currentTimeMillis()
        val copy = template.copy(
            id = UUID.randomUUID().toString(),
            title = if (template.title.isBlank()) "Plantilla (copia)" else "${template.title} (copia)",
            createdAt = now,
            updatedAt = now
        )
        persist(_templates.value + copy)
    }

    fun replaceAll(templates: List<AiStructureTemplate>) {
        persist(templates)
    }

    private fun persist(templates: List<AiStructureTemplate>) {
        _templates.value = templates
        repository.saveTemplates(templates)
    }
}
