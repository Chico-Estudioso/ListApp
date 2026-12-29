package com.chicoestudioso.listapp.data

import org.json.JSONArray
import org.json.JSONObject

internal object AttachmentJson {
    fun encode(list: List<NoteAttachment>): JSONArray = JSONArray().apply {
        list.forEach { attachment ->
            put(
                JSONObject().apply {
                    put("id", attachment.id)
                    put("name", attachment.name)
                    put("mimeType", attachment.mimeType)
                    put("localPath", attachment.localPath)
                    put("sizeBytes", attachment.sizeBytes)
                    put("encrypted", attachment.encrypted)
                }
            )
        }
    }

    fun decode(array: JSONArray?): List<NoteAttachment> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val path = obj.optString("localPath")
                if (path.isBlank()) continue
                add(
                    NoteAttachment(
                        id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        name = obj.optString("name").ifBlank { "archivo" },
                        mimeType = obj.optString("mimeType").ifBlank { "application/octet-stream" },
                        localPath = path,
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        encrypted = obj.optBoolean("encrypted", false)
                    )
                )
            }
        }
    }
}

object NoteJson {

    fun encode(notes: List<Note>): String {
        val array = JSONArray()
        notes.forEach { note ->
            array.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("content", note.content)
                    put("createdAt", note.createdAt)
                    put("updatedAt", note.updatedAt)
                    put("color", note.color.name)
                    put("pinned", note.pinned)
                    put("isChecklist", note.isChecklist)
                    put(
                        "checklist",
                        JSONArray().apply {
                            note.checklist.forEach { item ->
                                put(
                                    JSONObject().apply {
                                        put("id", item.id)
                                        put("text", item.text)
                                        put("done", item.done)
                                    }
                                )
                            }
                        }
                    )
                    put("tags", JSONArray(note.tags))
                    put("attachments", AttachmentJson.encode(note.attachments))
                    if (note.passwordHash != null) put("passwordHash", note.passwordHash)
                    if (note.passwordSalt != null) put("passwordSalt", note.passwordSalt)
                    if (note.encryptedPayload != null) put("encryptedPayload", note.encryptedPayload)
                    if (note.reminderAt != null) put("reminderAt", note.reminderAt) else put("reminderAt", JSONObject.NULL)
                }
            )
        }
        return array.toString()
    }

    fun decode(raw: String): List<Note> {
        val array = JSONArray(raw)
        val notes = mutableListOf<Note>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            notes.add(
                Note(
                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    title = obj.optString("title"),
                    content = obj.optString("content"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                    color = runCatching {
                        NoteColor.valueOf(obj.optString("color", NoteColor.DEFAULT.name))
                    }.getOrDefault(NoteColor.DEFAULT),
                    pinned = obj.optBoolean("pinned", false),
                    isChecklist = obj.optBoolean("isChecklist", false),
                    checklist = parseChecklist(obj.optJSONArray("checklist")),
                    tags = parseStringList(obj.optJSONArray("tags")),
                    attachments = AttachmentJson.decode(obj.optJSONArray("attachments")),
                    passwordHash = obj.optString("passwordHash").takeIf { it.isNotBlank() },
                    passwordSalt = obj.optString("passwordSalt").takeIf { it.isNotBlank() },
                    encryptedPayload = obj.optString("encryptedPayload").takeIf { it.isNotBlank() },
                    reminderAt = if (obj.has("reminderAt") && !obj.isNull("reminderAt")) {
                        obj.optLong("reminderAt")
                    } else {
                        null
                    }
                )
            )
        }
        return notes
    }

    private fun parseChecklist(array: JSONArray?): List<NoteCheckItem> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val text = obj.optString("text")
                if (text.isBlank()) continue
                add(
                    NoteCheckItem(
                        id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        text = text,
                        done = obj.optBoolean("done", false)
                    )
                )
            }
        }
    }

    internal fun parseStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }
}
