package com.chicoestudioso.listapp.data

import org.json.JSONArray
import org.json.JSONObject

object AiProjectJson {

    fun encode(projects: List<AiProject>): String {
        val array = JSONArray()
        projects.forEach { project ->
            array.put(
                JSONObject().apply {
                    put("id", project.id)
                    put("title", project.title)
                    put("description", project.description)
                    put("prompt", project.prompt)
                    put("status", project.status.name)
                    if (project.reminderAt != null) put("reminderAt", project.reminderAt)
                    put("createdAt", project.createdAt)
                    put("updatedAt", project.updatedAt)
                    put("tags", JSONArray(project.tags))
                    put("structureTemplateIds", JSONArray(project.structureTemplateIds))
                    put(
                        "steps",
                        JSONArray().apply {
                            project.steps.forEach { step ->
                                put(
                                    JSONObject().apply {
                                        put("id", step.id)
                                        put("title", step.title)
                                        put("done", step.done)
                                    }
                                )
                            }
                        }
                    )
                    put("ideas", JSONArray(project.ideas))
                    put("files", AttachmentJson.encode(project.files))
                    put(
                        "transcripts",
                        JSONArray().apply {
                            project.transcripts.forEach { transcript ->
                                put(
                                    JSONObject().apply {
                                        put("id", transcript.id)
                                        put("text", transcript.text)
                                        put("createdAt", transcript.createdAt)
                                        transcript.audio?.let {
                                            put("audio", JSONObject().apply {
                                                put("id", it.id)
                                                put("name", it.name)
                                                put("mimeType", it.mimeType)
                                                put("localPath", it.localPath)
                                                put("sizeBytes", it.sizeBytes)
                                            })
                                        }
                                    }
                                )
                            }
                        }
                    )
                }
            )
        }
        return array.toString()
    }

    fun decode(raw: String): List<AiProject> {
        val array = JSONArray(raw)
        val projects = mutableListOf<AiProject>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            projects.add(
                AiProject(
                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    title = obj.optString("title"),
                    description = obj.optString("description"),
                    prompt = obj.optString("prompt"),
                    status = runCatching {
                        AiProjectStatus.valueOf(obj.optString("status", AiProjectStatus.IDEA.name))
                    }.getOrDefault(AiProjectStatus.IDEA),
                    steps = parseSteps(obj.optJSONArray("steps")),
                    ideas = NoteJson.parseStringList(obj.optJSONArray("ideas")),
                    files = AttachmentJson.decode(obj.optJSONArray("files")),
                    transcripts = parseTranscripts(obj.optJSONArray("transcripts")),
                    tags = NoteJson.parseStringList(obj.optJSONArray("tags")),
                    structureTemplateIds = NoteJson.parseStringList(
                        obj.optJSONArray("structureTemplateIds")
                    ),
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
        return projects
    }

    private fun parseSteps(array: JSONArray?): List<AiStep> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                if (title.isBlank()) continue
                add(
                    AiStep(
                        id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        title = title,
                        done = obj.optBoolean("done", false)
                    )
                )
            }
        }
    }

    private fun parseTranscripts(array: JSONArray?): List<AiTranscript> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val text = obj.optString("text")
                val audioObj = obj.optJSONObject("audio")
                val audio = audioObj?.let { parseSingleAttachment(it) }
                if (text.isBlank() && audio == null) continue
                add(
                    AiTranscript(
                        id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        text = text,
                        audio = audio,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun parseSingleAttachment(obj: JSONObject): NoteAttachment? {
        val path = obj.optString("localPath")
        if (path.isBlank()) return null
        return NoteAttachment(
            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            name = obj.optString("name").ifBlank { "audio.m4a" },
            mimeType = obj.optString("mimeType").ifBlank { "audio/mp4" },
            localPath = path,
            sizeBytes = obj.optLong("sizeBytes", 0L)
        )
    }
}
