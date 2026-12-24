package com.chicoestudioso.listapp.claude

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ClaudeUsageParserTest {

    @Test
    fun parseCredencialesDesdeArchivoDeClaudeCode() {
        val raw = """
            {
              "claudeAiOauth": {
                "accessToken": "sk-ant-oat01-abc",
                "refreshToken": "sk-ant-ort01-def",
                "expiresAt": 1790000000000,
                "subscriptionType": "max",
                "scopes": ["user:inference", "user:profile"]
              }
            }
        """.trimIndent()
        val credentials = ClaudeUsageParser.parseCredentials(raw)
        assertNotNull(credentials)
        credentials!!
        assertEquals("sk-ant-oat01-abc", credentials.accessToken)
        assertEquals("sk-ant-ort01-def", credentials.refreshToken)
        assertEquals(1790000000000L, credentials.expiresAtMillis)
        assertEquals("max", credentials.subscriptionType)
    }

    @Test
    fun parseTokenPlano() {
        val credentials = ClaudeUsageParser.parseCredentials("  sk-ant-oat01-token-largo  ")
        assertNotNull(credentials)
        credentials!!
        assertEquals("sk-ant-oat01-token-largo", credentials.accessToken)
        assertNull(credentials.refreshToken)
    }

    @Test
    fun rechazaCredencialesInvalidas() {
        assertNull(ClaudeUsageParser.parseCredentials(""))
        assertNull(ClaudeUsageParser.parseCredentials("hola"))
        assertNull(ClaudeUsageParser.parseCredentials("{}"))
        assertNull(ClaudeUsageParser.parseCredentials("{\"claudeAiOauth\":{}}"))
    }

    @Test
    fun parseaUsoConVentanaDe5HorasYSemanal() {
        val body = """
            {
              "five_hour": {
                "utilization": 33.0,
                "resets_at": "2026-04-11T07:00:00.528743+00:00"
              },
              "seven_day": {
                "utilization": 13.5,
                "resets_at": "2026-04-17T00:59:59.951713+00:00"
              },
              "seven_day_opus": null,
              "seven_day_sonnet": {
                "utilization": 1.0,
                "resets_at": "2026-04-16T03:00:00.951719+00:00"
              }
            }
        """.trimIndent()
        val snapshot = ClaudeUsageParser.parseUsage(body, 123456L)
        assertNotNull(snapshot)
        snapshot!!
        assertEquals(123456L, snapshot.fetchedAtMillis)
        assertEquals(33.0, snapshot.fiveHour!!.usedPercent, 0.001)
        assertEquals(67, snapshot.fiveHour!!.remainingPercent)
        assertEquals(1775890800528L, snapshot.fiveHour!!.resetsAtMillis)
        assertEquals(13.5, snapshot.weekly!!.usedPercent, 0.001)
        assertNull(snapshot.opusWeekly)
        assertEquals(1.0, snapshot.sonnetWeekly!!.usedPercent, 0.001)
    }

    @Test
    fun parseaResetsComoEpochEnSegundosONull() {
        val body = """
            {
              "five_hour": { "utilization": 100, "resets_at": 1775890800 },
              "seven_day": null
            }
        """.trimIndent()
        val snapshot = ClaudeUsageParser.parseUsage(body, 1L)
        assertNotNull(snapshot)
        snapshot!!
        assertEquals(1775890800000L, snapshot.fiveHour!!.resetsAtMillis)
        assertEquals(0, snapshot.fiveHour!!.remainingPercent)
        assertNull(snapshot.weekly)
    }

    @Test
    fun rechazaRespuestaSinVentanas() {
        assertNull(ClaudeUsageParser.parseUsage("{\"error\":\"unauthorized\"}", 1L))
        assertNull(ClaudeUsageParser.parseUsage("no es json", 1L))
    }

    @Test
    fun snapshotYCredencialesHacenRoundtrip() {
        val credentials = ClaudeCredentials(
            accessToken = "token",
            refreshToken = "refresh",
            expiresAtMillis = 999L,
            subscriptionType = "pro"
        )
        val decodedCredentials = ClaudeUsageParser.decodeCredentials(
            ClaudeUsageParser.encodeCredentials(credentials)
        )
        assertEquals(credentials, decodedCredentials)

        val snapshot = ClaudeUsageSnapshot(
            fetchedAtMillis = 1000L,
            fiveHour = ClaudeUsageWindow(usedPercent = 42.5, resetsAtMillis = 2000L),
            weekly = ClaudeUsageWindow(usedPercent = 10.0, resetsAtMillis = 3000L)
        )
        val decodedSnapshot = ClaudeUsageParser.decodeSnapshot(
            ClaudeUsageParser.encodeSnapshot(snapshot)
        )
        assertEquals(snapshot, decodedSnapshot)
    }
}
