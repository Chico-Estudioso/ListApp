package com.chicoestudioso.listapp.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class GuideViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GuideRepository(application)

    private val _guides = MutableStateFlow(repository.loadGuides())
    val guides: StateFlow<List<Guide>> = _guides.asStateFlow()

    /** Crea o actualiza una guía y devuelve la versión guardada. */
    fun save(guide: Guide): Guide {
        val existing = _guides.value.firstOrNull { it.id == guide.id }
        val now = System.currentTimeMillis()
        val nextOrder = (_guides.value.maxOfOrNull { it.order } ?: 0) + 1
        val clean = guide.copy(
            title = guide.title.trim().ifBlank { "Guía sin título" },
            topic = guide.topic.trim(),
            summary = guide.summary.trim(),
            content = guide.content.trim(),
            tags = guide.tags.map { it.trim().removePrefix("#") }
                .filter { it.isNotBlank() }
                .distinct(),
            sourceUrl = guide.sourceUrl.trim(),
            order = if (existing == null && guide.order == 0) nextOrder else guide.order,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        val updated = _guides.value.filterNot { it.id == clean.id } + clean
        persist(updated)
        return clean
    }

    /** Importa una guía desde texto Markdown (con front matter opcional). */
    fun importMarkdown(raw: String, fallbackTopic: String = "Importadas"): Guide {
        val parsed = GuideMarkdown.parse(raw, fallbackTopic = fallbackTopic)
        val nextOrder = (_guides.value.maxOfOrNull { it.order } ?: 0) + 1
        val guide = parsed.toGuide(
            id = UUID.randomUUID().toString(),
            defaultOrder = nextOrder
        )
        return save(guide)
    }

    fun delete(id: String) {
        persist(_guides.value.filterNot { it.id == id })
    }

    fun replaceAll(guides: List<Guide>) {
        persist(guides)
    }

    private fun persist(guides: List<Guide>) {
        _guides.value = guides
        repository.saveGuides(guides)
    }
}
