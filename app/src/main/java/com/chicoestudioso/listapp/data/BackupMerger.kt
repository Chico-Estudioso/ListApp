package com.chicoestudioso.listapp.data

/**
 * Detección de conflictos y fusión de copias de ListApp.
 * Se usa al importar o descargar de la web para no pisar cambios locales recientes.
 */
object BackupMerger {

    private const val TOLERANCE_MS = 1_500L

    fun latestChangeAt(data: BackupData): Long {
        var latest = 0L
        data.goals.forEach { goal ->
            latest = maxOf(
                latest,
                goal.createdAt,
                goal.lastCompletedAt ?: 0L,
                goal.completedAt ?: 0L
            )
        }
        data.notes.forEach { latest = maxOf(latest, it.updatedAt) }
        data.aiProjects.forEach { latest = maxOf(latest, it.updatedAt) }
        data.aiTemplates?.forEach { latest = maxOf(latest, it.updatedAt) }
        data.recipes?.forEach { latest = maxOf(latest, it.updatedAt) }
        data.guides?.forEach { latest = maxOf(latest, it.updatedAt) }
        return latest
    }

    /**
     * Hay conflicto si tanto los datos locales como la copia remota tienen cambios
     * posteriores a la última sincronización.
     */
    fun hasConflict(localLatestChangeAt: Long, remoteExportedAt: Long?, lastSyncAt: Long?): Boolean {
        if (lastSyncAt == null || remoteExportedAt == null) return false
        return localLatestChangeAt > lastSyncAt + TOLERANCE_MS &&
            remoteExportedAt > lastSyncAt + TOLERANCE_MS
    }

    /** Fusiona dos copias conservando los elementos de ambas y lo más reciente por id. */
    fun merge(local: BackupData, remote: BackupData): BackupData {
        val remoteIsNewer = (remote.exportedAt ?: 0L) > (local.exportedAt ?: 0L)
        return BackupData(
            goals = mergeBy(
                local.goals,
                remote.goals,
                id = { it.id },
                timestamp = { maxOf(it.createdAt, it.lastCompletedAt ?: 0L, it.completedAt ?: 0L) }
            ),
            notes = mergeBy(
                local.notes,
                remote.notes,
                id = { it.id },
                timestamp = { it.updatedAt }
            ),
            aiProjects = mergeBy(
                local.aiProjects,
                remote.aiProjects,
                id = { it.id },
                timestamp = { it.updatedAt }
            ),
            aiTemplates = when {
                local.aiTemplates == null -> remote.aiTemplates
                remote.aiTemplates == null -> local.aiTemplates
                else -> mergeBy(
                    local.aiTemplates,
                    remote.aiTemplates,
                    id = { it.id },
                    timestamp = { it.updatedAt }
                )
            },
            recipes = when {
                local.recipes == null -> remote.recipes
                remote.recipes == null -> local.recipes
                else -> mergeBy(
                    local.recipes,
                    remote.recipes,
                    id = { it.id },
                    timestamp = { it.updatedAt }
                )
            },
            mealPlan = mergeMealPlan(local.mealPlan, remote.mealPlan),
            guides = when {
                local.guides == null -> remote.guides
                remote.guides == null -> local.guides
                else -> mergeBy(
                    local.guides,
                    remote.guides,
                    id = { it.id },
                    timestamp = { it.updatedAt }
                )
            },
            settings = if (remoteIsNewer) {
                remote.settings ?: local.settings
            } else {
                local.settings ?: remote.settings
            },
            attachments = null,
            exportedAt = maxOf(local.exportedAt ?: 0L, remote.exportedAt ?: 0L).takeIf { it > 0L }
        )
    }

    private fun <T> mergeBy(
        local: List<T>,
        remote: List<T>,
        id: (T) -> String,
        timestamp: (T) -> Long
    ): List<T> {
        val merged = LinkedHashMap<String, T>()
        local.forEach { merged[id(it)] = it }
        remote.forEach { item ->
            val key = id(item)
            val existing = merged[key]
            if (existing == null || timestamp(item) > timestamp(existing)) {
                merged[key] = item
            }
        }
        return merged.values.toList()
    }

    private fun mergeMealPlan(
        local: List<MealPlanEntry>?,
        remote: List<MealPlanEntry>?
    ): List<MealPlanEntry>? {
        if (local == null) return remote
        if (remote == null) return local
        val byDate = LinkedHashMap<String, MealPlanEntry>()
        local.forEach { byDate[it.date] = it }
        remote.forEach { byDate[it.date] = it }
        return byDate.values.sortedBy { it.date }
    }
}
