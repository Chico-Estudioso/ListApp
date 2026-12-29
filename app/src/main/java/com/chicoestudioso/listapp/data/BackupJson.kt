package com.chicoestudioso.listapp.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Base64
import java.util.UUID

/** Preferencias de usuario incluidas en las copias (nunca tokens ni credenciales). */
data class BackupSettings(
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val darkMode: Boolean = false,
    val palette: String = "CLASSIC",
    val themeMode: String = ThemeMode.MANUAL.name,
    val themeDarkStart: Int = 20 * 60,
    val themeLightStart: Int = 7 * 60,
    val largeText: Boolean = false,
    val highContrast: Boolean = false,
    val compactMode: Boolean = false,
    val dictationLanguage: String = DictationLanguage.AUTO.name,
    val dictationVocabulary: List<String> = emptyList(),
    val autoBackup: Boolean = false,
    val widgetCategory: String? = null,
    val widgetTag: String? = null,
    val widgetPendingOnly: Boolean = false,
    val widgetMaxRows: Int = 5,
    val customTheme: String? = null
) {
    fun apply(context: Context) {
        AppSettings.setReminder(context, reminderEnabled, reminderHour, reminderMinute)
        val comicPalette = runCatching { com.chicoestudioso.listapp.ui.theme.ComicPalette.valueOf(palette) }
            .getOrDefault(com.chicoestudioso.listapp.ui.theme.ComicPalette.CLASSIC)
        AppSettings.setTheme(context, darkMode, comicPalette)
        val mode = runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.MANUAL)
        AppSettings.setThemeMode(context, mode, themeDarkStart, themeLightStart)
        AppSettings.setAccessibility(context, largeText, highContrast)
        val language = runCatching { DictationLanguage.valueOf(dictationLanguage) }
            .getOrDefault(DictationLanguage.AUTO)
        AppSettings.setDictationLanguage(context, language)
        AppSettings.setDictationVocabulary(context, dictationVocabulary)
        AppSettings.setCompactMode(context, compactMode)
        AppSettings.setAutoBackupEnabled(context, autoBackup)
        AppSettings.setWidgetConfig(
            context,
            widgetCategory,
            widgetTag,
            widgetPendingOnly,
            widgetMaxRows
        )
        customTheme?.let { raw ->
            runCatching { CustomThemeJson.decode(raw) }.getOrNull()?.let {
                AppSettings.setCustomTheme(context, it)
            }
        }
    }

    companion object {
        fun capture(context: Context): BackupSettings = BackupSettings(
            reminderEnabled = AppSettings.isReminderEnabled(context),
            reminderHour = AppSettings.reminderHour(context),
            reminderMinute = AppSettings.reminderMinute(context),
            darkMode = AppSettings.isDarkMode(context),
            palette = AppSettings.palette(context).name,
            themeMode = AppSettings.themeMode(context).name,
            themeDarkStart = AppSettings.themeDarkStart(context),
            themeLightStart = AppSettings.themeLightStart(context),
            largeText = AppSettings.isLargeText(context),
            highContrast = AppSettings.isHighContrast(context),
            compactMode = AppSettings.isCompactMode(context),
            dictationLanguage = AppSettings.dictationLanguage(context).name,
            dictationVocabulary = AppSettings.dictationVocabulary(context),
            autoBackup = AppSettings.isAutoBackupEnabled(context),
            widgetCategory = AppSettings.widgetCategory(context),
            widgetTag = AppSettings.widgetTag(context),
            widgetPendingOnly = AppSettings.widgetPendingOnly(context),
            widgetMaxRows = AppSettings.widgetMaxRows(context),
            customTheme = CustomThemeJson.encode(AppSettings.customTheme(context))
        )

        fun fromJson(obj: JSONObject?): BackupSettings? {
            if (obj == null) return null
            val vocabulary = buildList {
                val array = obj.optJSONArray("dictationVocabulary") ?: JSONArray()
                for (i in 0 until array.length()) {
                    val value = array.optString(i)
                    if (value.isNotBlank()) add(value)
                }
            }
            return BackupSettings(
                reminderEnabled = obj.optBoolean("reminderEnabled", false),
                reminderHour = obj.optInt("reminderHour", 9).coerceIn(0, 23),
                reminderMinute = obj.optInt("reminderMinute", 0).coerceIn(0, 59),
                darkMode = obj.optBoolean("darkMode", false),
                palette = obj.optString("palette", "CLASSIC"),
                themeMode = obj.optString("themeMode", ThemeMode.MANUAL.name),
                themeDarkStart = obj.optInt("themeDarkStart", 20 * 60).coerceIn(0, 1439),
                themeLightStart = obj.optInt("themeLightStart", 7 * 60).coerceIn(0, 1439),
                largeText = obj.optBoolean("largeText", false),
                highContrast = obj.optBoolean("highContrast", false),
                compactMode = obj.optBoolean("compactMode", false),
                dictationLanguage = obj.optString("dictationLanguage", DictationLanguage.AUTO.name),
                dictationVocabulary = vocabulary,
                autoBackup = obj.optBoolean("autoBackup", false),
                widgetCategory = obj.optString("widgetCategory").takeIf { it.isNotBlank() },
                widgetTag = obj.optString("widgetTag").takeIf { it.isNotBlank() },
                widgetPendingOnly = obj.optBoolean("widgetPendingOnly", false),
                widgetMaxRows = obj.optInt("widgetMaxRows", 5).coerceIn(1, 10),
                customTheme = obj.optString("customTheme").takeIf { it.isNotBlank() }
            )
        }

        fun toJson(settings: BackupSettings): JSONObject = JSONObject().apply {
            put("reminderEnabled", settings.reminderEnabled)
            put("reminderHour", settings.reminderHour)
            put("reminderMinute", settings.reminderMinute)
            put("darkMode", settings.darkMode)
            put("palette", settings.palette)
            put("themeMode", settings.themeMode)
            put("themeDarkStart", settings.themeDarkStart)
            put("themeLightStart", settings.themeLightStart)
            put("largeText", settings.largeText)
            put("highContrast", settings.highContrast)
            put("compactMode", settings.compactMode)
            put("dictationLanguage", settings.dictationLanguage)
            put("dictationVocabulary", JSONArray(settings.dictationVocabulary))
            put("autoBackup", settings.autoBackup)
            put("widgetCategory", settings.widgetCategory ?: JSONObject.NULL)
            put("widgetTag", settings.widgetTag ?: JSONObject.NULL)
            put("widgetPendingOnly", settings.widgetPendingOnly)
            put("widgetMaxRows", settings.widgetMaxRows)
            put("customTheme", settings.customTheme ?: JSONObject.NULL)
        }
    }
}

/** Adjunto serializado en base64 dentro del JSON de copia. */
data class BackupAttachment(
    val path: String,
    val name: String,
    val mimeType: String,
    val base64: String,
    val sizeBytes: Long
)

data class BackupData(
    val goals: List<Goal>,
    val notes: List<Note>,
    val aiProjects: List<AiProject>,
    /** null si el backup es antiguo y no incluía plantillas IA. */
    val aiTemplates: List<AiStructureTemplate>? = null,
    /** null si el backup es antiguo y no incluía recetas. */
    val recipes: List<Recipe>? = null,
    /** null si el backup es antiguo y no incluía menú semanal. */
    val mealPlan: List<MealPlanEntry>? = null,
    /** null si el backup es antiguo y no incluía guías. */
    val guides: List<Guide>? = null,
    /** Preferencias de usuario; null en backups antiguos. */
    val settings: BackupSettings? = null,
    /** Adjuntos en base64; null en backups antiguos sin sección de adjuntos. */
    val attachments: List<BackupAttachment>? = null,
    val exportedAt: Long? = null
)

/**
 * Copia de seguridad unificada (objetivos + notas + proyectos IA + plantillas IA + recetas +
 * menú semanal + guías + ajustes + adjuntos).
 * Compatible con backups antiguos: un array JSON se interpreta como objetivos.
 */
object BackupJson {

    private const val CURRENT_VERSION = 8

    fun encode(
        goals: List<Goal>,
        notes: List<Note>,
        aiProjects: List<AiProject>,
        aiTemplates: List<AiStructureTemplate>,
        recipes: List<Recipe>,
        mealPlan: List<MealPlanEntry> = emptyList(),
        guides: List<Guide> = emptyList(),
        settings: BackupSettings? = null,
        attachments: List<BackupAttachment> = emptyList(),
        exportedAt: Long = System.currentTimeMillis()
    ): String =
        JSONObject().apply {
            put("format", "listapp-backup")
            put("version", CURRENT_VERSION)
            put("exportedAt", exportedAt)
            put("goals", JSONArray(GoalJson.encode(goals)))
            put("notes", JSONArray(NoteJson.encode(notes)))
            put("aiProjects", JSONArray(AiProjectJson.encode(aiProjects)))
            put("aiTemplates", JSONArray(AiTemplateJson.encode(aiTemplates)))
            put("recipes", JSONArray(RecipeJson.encode(recipes)))
            put("mealPlan", JSONArray(MealPlanJson.encode(mealPlan)))
            put("guides", JSONArray(GuideJson.encode(guides)))
            settings?.let { put("settings", BackupSettings.toJson(it)) }
            put(
                "attachments",
                JSONArray().apply {
                    attachments.forEach { attachment ->
                        put(
                            JSONObject().apply {
                                put("path", attachment.path)
                                put("name", attachment.name)
                                put("mimeType", attachment.mimeType)
                                put("base64", attachment.base64)
                                put("sizeBytes", attachment.sizeBytes)
                            }
                        )
                    }
                }
            )
        }.toString(2)

    /** Recoge los adjuntos referenciados por notas, recetas y proyectos para incluirlos. */
    fun collectAttachments(
        notes: List<Note>,
        recipes: List<Recipe>,
        aiProjects: List<AiProject>,
        maxDecodedBytes: Long? = null
    ): List<BackupAttachment> {
        val refs = mutableListOf<NoteAttachment>()
        notes.forEach { refs += it.attachments }
        recipes.forEach { recipe ->
            recipe.coverImage?.let { refs += it }
            recipe.stepPhotos.forEach { refs += it.attachment }
        }
        aiProjects.forEach { project ->
            refs += project.files
            project.transcripts.forEach { transcript ->
                transcript.audio?.let { refs += it }
            }
        }
        val result = mutableListOf<BackupAttachment>()
        val seenPaths = mutableSetOf<String>()
        var used = 0L
        for (attachment in refs) {
            val path = attachment.localPath
            if (path.isBlank() || !seenPaths.add(path)) continue
            val file = File(path)
            if (!file.exists() || !file.isFile) continue
            val length = file.length()
            if (length <= 0) continue
            if (maxDecodedBytes != null && used + length > maxDecodedBytes) continue
            val bytes = runCatching { file.readBytes() }.getOrNull() ?: continue
            result += BackupAttachment(
                path = path,
                name = attachment.name,
                mimeType = attachment.mimeType,
                base64 = Base64.getEncoder().encodeToString(bytes),
                sizeBytes = length
            )
            used += length
        }
        return result
    }

    /** Construye una copia completa a partir de los datos y ajustes actuales. */
    fun buildFromContext(
        context: Context,
        goals: List<Goal>,
        notes: List<Note>,
        aiProjects: List<AiProject>,
        aiTemplates: List<AiStructureTemplate>,
        recipes: List<Recipe>,
        mealPlan: List<MealPlanEntry>,
        guides: List<Guide>,
        includeAttachments: Boolean = true,
        maxDecodedAttachmentBytes: Long? = null
    ): String {
        val attachments = if (includeAttachments) {
            collectAttachments(notes, recipes, aiProjects, maxDecodedAttachmentBytes)
        } else {
            emptyList()
        }
        return encode(
            goals = goals,
            notes = notes,
            aiProjects = aiProjects,
            aiTemplates = aiTemplates,
            recipes = recipes,
            mealPlan = mealPlan,
            guides = guides,
            settings = BackupSettings.capture(context),
            attachments = attachments
        )
    }

    fun decode(raw: String): BackupData? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            if (trimmed.startsWith("[")) {
                BackupData(
                    goals = GoalJson.decode(trimmed),
                    notes = emptyList(),
                    aiProjects = emptyList(),
                    aiTemplates = null,
                    recipes = null,
                    mealPlan = null,
                    guides = null
                )
            } else {
                val obj = JSONObject(trimmed)
                BackupData(
                    goals = obj.optJSONArray("goals")?.let { GoalJson.decode(it.toString()) } ?: emptyList(),
                    notes = obj.optJSONArray("notes")?.let { NoteJson.decode(it.toString()) } ?: emptyList(),
                    aiProjects = obj.optJSONArray("aiProjects")?.let { AiProjectJson.decode(it.toString()) } ?: emptyList(),
                    aiTemplates = obj.optJSONArray("aiTemplates")?.let { AiTemplateJson.decode(it.toString()) },
                    recipes = obj.optJSONArray("recipes")?.let { RecipeJson.decode(it.toString()) },
                    mealPlan = obj.optJSONArray("mealPlan")?.let { MealPlanJson.decode(it.toString()) },
                    guides = obj.optJSONArray("guides")?.let { GuideJson.decode(it.toString()) },
                    settings = BackupSettings.fromJson(obj.optJSONObject("settings")),
                    attachments = obj.optJSONArray("attachments")?.let { parseAttachments(it) },
                    exportedAt = if (obj.has("exportedAt")) obj.optLong("exportedAt") else null
                )
            }
        }.getOrNull()
    }

    /**
     * Escribe en disco los adjuntos del backup y reescribe las rutas de notas, recetas y
     * proyectos para que apunten a los archivos restaurados en este dispositivo.
     */
    fun materializeAttachments(context: Context, data: BackupData): BackupData {
        val attachments = data.attachments
        if (attachments.isNullOrEmpty()) return data.copy(attachments = null)
        val dir = NoteFileStore.attachmentsDir(context)
        val mapping = mutableMapOf<String, String>()
        for (attachment in attachments) {
            val bytes = runCatching { Base64.getDecoder().decode(attachment.base64) }.getOrNull()
                ?: continue
            val safeName = attachment.name
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .take(60)
                .ifBlank { "archivo" }
            val target = File(dir, "${UUID.randomUUID()}_$safeName")
            val saved = runCatching { target.writeBytes(bytes) }.isSuccess
            if (saved) mapping[attachment.path] = target.absolutePath
        }
        if (mapping.isEmpty()) return data.copy(attachments = null)

        fun remapAttachment(att: NoteAttachment): NoteAttachment = att.copy(
            localPath = mapping[att.localPath] ?: att.localPath,
            encryptedPath = att.encryptedPath?.let { mapping[it] ?: it }
        )

        val notes = data.notes.map { note ->
            note.copy(attachments = note.attachments.map(::remapAttachment))
        }
        val recipes = data.recipes?.map { recipe ->
            recipe.copy(
                coverImage = recipe.coverImage?.let(::remapAttachment),
                stepPhotos = recipe.stepPhotos.map { photo ->
                    photo.copy(attachment = remapAttachment(photo.attachment))
                }
            )
        }
        val projects = data.aiProjects.map { project ->
            project.copy(
                files = project.files.map(::remapAttachment),
                transcripts = project.transcripts.map { transcript ->
                    transcript.copy(audio = transcript.audio?.let(::remapAttachment))
                }
            )
        }
        return data.copy(
            notes = notes,
            recipes = recipes,
            aiProjects = projects,
            attachments = null
        )
    }

    private fun parseAttachments(array: JSONArray): List<BackupAttachment> {
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val path = obj.optString("path")
                val base64 = obj.optString("base64")
                if (path.isBlank() || base64.isBlank()) continue
                add(
                    BackupAttachment(
                        path = path,
                        name = obj.optString("name").ifBlank { "archivo" },
                        mimeType = obj.optString("mimeType").ifBlank { "application/octet-stream" },
                        base64 = base64,
                        sizeBytes = obj.optLong("sizeBytes", 0L)
                    )
                )
            }
        }
    }
}
