package com.chicoestudioso.listapp.data

import org.json.JSONArray
import org.json.JSONObject

object GuideJson {

    fun encode(guides: List<Guide>): String {
        val array = JSONArray()
        guides.forEach { guide ->
            array.put(
                JSONObject().apply {
                    put("id", guide.id)
                    put("topic", guide.topic)
                    put("title", guide.title)
                    put("summary", guide.summary)
                    put("content", guide.content)
                    put("tags", JSONArray(guide.tags))
                    put("order", guide.order)
                    put("sourceUrl", guide.sourceUrl)
                    if (guide.reminderAt != null) put("reminderAt", guide.reminderAt)
                    put("createdAt", guide.createdAt)
                    put("updatedAt", guide.updatedAt)
                }
            )
        }
        return array.toString()
    }

    fun decode(raw: String): List<Guide> {
        val array = JSONArray(raw)
        val guides = mutableListOf<Guide>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            guides.add(
                Guide(
                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    topic = obj.optString("topic"),
                    title = obj.optString("title"),
                    summary = obj.optString("summary"),
                    content = obj.optString("content"),
                    tags = NoteJson.parseStringList(obj.optJSONArray("tags")),
                    order = obj.optInt("order", 0),
                    sourceUrl = obj.optString("sourceUrl"),
                    reminderAt = if (obj.has("reminderAt") && !obj.isNull("reminderAt")) {
                        obj.optLong("reminderAt")
                    } else {
                        null
                    },
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return guides
    }
}
