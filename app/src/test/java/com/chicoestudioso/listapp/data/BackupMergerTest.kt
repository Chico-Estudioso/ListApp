package com.chicoestudioso.listapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupMergerTest {

    private fun backup(
        goals: List<Goal> = emptyList(),
        notes: List<Note> = emptyList(),
        exportedAt: Long? = null
    ) = BackupData(
        goals = goals,
        notes = notes,
        aiProjects = emptyList(),
        aiTemplates = emptyList(),
        recipes = emptyList(),
        mealPlan = emptyList(),
        guides = emptyList(),
        exportedAt = exportedAt
    )

    @Test
    fun detectaConflictoSiAmbosLadosCambiaron() {
        assertTrue(BackupMerger.hasConflict(4000L, 3000L, 1000L))
        assertFalse(BackupMerger.hasConflict(1000L, 3000L, 1000L))
        assertFalse(BackupMerger.hasConflict(2000L, 1000L, 1000L))
        assertFalse(BackupMerger.hasConflict(2000L, 3000L, null))
        assertFalse(BackupMerger.hasConflict(2000L, null, 1000L))
        // Tolerancia de 1,5 s
        assertFalse(BackupMerger.hasConflict(2500L, 3000L, 1000L))
    }

    @Test
    fun fusionaConservandoAmbosYLoMasReciente() {
        val sharedId = "nota-compartida"
        val local = backup(
            goals = listOf(Goal(id = "g-local", title = "Local")),
            notes = listOf(
                Note(id = sharedId, title = "Versión local", updatedAt = 5000L),
                Note(id = "n-local", title = "Solo local", updatedAt = 1000L)
            )
        )
        val remote = backup(
            goals = listOf(
                Goal(id = "g-remote", title = "Remota"),
                Goal(id = "g-local", title = "Local remota", createdAt = 10L)
            ),
            notes = listOf(
                Note(id = sharedId, title = "Versión remota", updatedAt = 6000L),
                Note(id = "n-remote", title = "Solo remota", updatedAt = 1000L)
            )
        )
        val merged = BackupMerger.merge(local, remote)
        assertEquals(setOf("g-local", "g-remote"), merged.goals.map { it.id }.toSet())
        assertEquals(
            "Versión remota",
            merged.notes.first { it.id == sharedId }.title
        )
        assertEquals(setOf(sharedId, "n-local", "n-remote"), merged.notes.map { it.id }.toSet())
        assertNotNull(merged.aiTemplates)
        assertNotNull(merged.recipes)
    }

    @Test
    fun ultimoCambioConsideraTodasLasEntidades() {
        val data = backup(
            goals = listOf(Goal(title = "A", lastCompletedAt = 100L, createdAt = 50L)),
            notes = listOf(Note(title = "N", updatedAt = 700L))
        )
        assertEquals(700L, BackupMerger.latestChangeAt(data))
    }
}
