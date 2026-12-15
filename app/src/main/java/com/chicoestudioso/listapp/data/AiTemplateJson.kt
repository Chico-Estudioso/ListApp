package com.chicoestudioso.listapp.data

import org.json.JSONArray
import org.json.JSONObject

object AiTemplateJson {

    fun encode(templates: List<AiStructureTemplate>): String {
        val array = JSONArray()
        templates.forEach { template ->
            array.put(
                JSONObject().apply {
                    put("id", template.id)
                    put("title", template.title)
                    put("content", template.content)
                    put("createdAt", template.createdAt)
                    put("updatedAt", template.updatedAt)
                }
            )
        }
        return array.toString()
    }

    fun decode(raw: String): List<AiStructureTemplate> {
        val array = JSONArray(raw)
        val templates = mutableListOf<AiStructureTemplate>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val title = obj.optString("title")
            val content = obj.optString("content")
            if (title.isBlank() && content.isBlank()) continue
            templates.add(
                AiStructureTemplate(
                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    title = title,
                    content = content,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return templates
    }
}
