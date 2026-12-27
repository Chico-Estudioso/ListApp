package com.chicoestudioso.listapp.repos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepoNewsTest {

    @Test
    fun parseaEnlacesDeRepositorio() {
        assertEquals("Chico-Estudioso/ListApp", RepoLinkParser.parse("https://github.com/Chico-Estudioso/ListApp")?.fullName)
        assertEquals("Chico-Estudioso/ListApp", RepoLinkParser.parse("https://github.com/Chico-Estudioso/ListApp.git")?.fullName)
        assertEquals("Chico-Estudioso/ListApp", RepoLinkParser.parse("github.com/Chico-Estudioso/ListApp/issues")?.fullName)
        assertEquals("Chico-Estudioso/ListApp", RepoLinkParser.parse("git@github.com:Chico-Estudioso/ListApp.git")?.fullName)
        assertEquals("Chico-Estudioso/ListApp", RepoLinkParser.parse("Chico-Estudioso/ListApp")?.fullName)
        assertNull(RepoLinkParser.parse(""))
        assertNull(RepoLinkParser.parse("https://gitlab.com/usuario/repo"))
        assertNull(RepoLinkParser.parse("https://github.com/usuario"))
        assertNull(RepoLinkParser.parse("no es un repo"))
    }

    @Test
    fun parseaEventosRelevantesYDescartaRuido() {
        val json = """
            [
              {
                "id": "e1",
                "type": "PullRequestEvent",
                "actor": { "login": "ana" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-20T10:00:00Z",
                "payload": {
                  "action": "opened",
                  "pull_request": {
                    "number": 12,
                    "title": "Add dark mode",
                    "body": "Adds a dark theme toggle.",
                    "html_url": "https://github.com/demo/app/pull/12",
                    "merged": false
                  }
                }
              },
              {
                "id": "e2",
                "type": "PullRequestEvent",
                "actor": { "login": "ana" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-20T11:00:00Z",
                "payload": {
                  "action": "merged",
                  "pull_request": {
                    "number": 12,
                    "title": "Add dark mode",
                    "body": "Adds a dark theme toggle.",
                    "html_url": "https://github.com/demo/app/pull/12",
                    "merged": true
                  }
                }
              },
              {
                "id": "e2b",
                "type": "PullRequestEvent",
                "actor": { "login": "ana" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-20T11:30:00Z",
                "payload": {
                  "action": "closed",
                  "pull_request": {
                    "number": 13,
                    "title": "Old idea",
                    "body": "",
                    "html_url": "https://github.com/demo/app/pull/13",
                    "merged": false
                  }
                }
              },
              {
                "id": "e3",
                "type": "PullRequestEvent",
                "actor": { "login": "ana" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-20T12:00:00Z",
                "payload": {
                  "action": "synchronize",
                  "pull_request": { "number": 12, "title": "Add dark mode" }
                }
              },
              {
                "id": "e4",
                "type": "ReleaseEvent",
                "actor": { "login": "luis" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-21T09:00:00Z",
                "payload": {
                  "action": "published",
                  "release": {
                    "tag_name": "v1.2.0",
                    "name": "Version 1.2",
                    "body": "## Changes\n- Dark mode",
                    "html_url": "https://github.com/demo/app/releases/tag/v1.2.0",
                    "prerelease": false
                  }
                }
              },
              {
                "id": "e5",
                "type": "PushEvent",
                "actor": { "login": "luis" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-21T10:00:00Z",
                "payload": {
                  "ref": "refs/heads/main",
                  "compare": "https://github.com/demo/app/compare/a...b",
                  "commits": [
                    { "sha": "a1", "message": "Fix crash on start" },
                    { "sha": "b2", "message": "Update docs\nMore detail" }
                  ]
                }
              },
              {
                "id": "e6",
                "type": "ForkEvent",
                "actor": { "login": "marta" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-21T11:00:00Z",
                "payload": {
                  "forkee": {
                    "full_name": "marta/app",
                    "html_url": "https://github.com/marta/app",
                    "description": "My fork"
                  }
                }
              },
              {
                "id": "e7",
                "type": "CreateEvent",
                "actor": { "login": "luis" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-21T12:00:00Z",
                "payload": { "ref": "v1.2.0", "ref_type": "tag" }
              },
              {
                "id": "e8",
                "type": "WatchEvent",
                "actor": { "login": "otro" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-21T13:00:00Z",
                "payload": { "action": "started" }
              }
            ]
        """.trimIndent()
        val events = GitHubEventsParser.parse(json, "demo/app")
        assertEquals(7, events.size)
        assertTrue(events.none { it.eventId == "e3" || it.eventId == "e8" })

        val opened = events.first { it.eventId == "e1" }
        assertEquals(RepoEventKind.PULL_REQUEST, opened.kind)
        assertEquals("abierta", opened.actionLabel)
        assertEquals("Add dark mode", opened.headline)
        assertEquals("ana", opened.actor)
        assertEquals("https://github.com/demo/app/pull/12", opened.url)

        val merged = events.first { it.eventId == "e2" }
        assertEquals("mergeada", merged.actionLabel)

        val closed = events.first { it.eventId == "e2b" }
        assertEquals("cerrada", closed.actionLabel)

        val release = events.first { it.eventId == "e4" }
        assertEquals(RepoEventKind.RELEASE, release.kind)
        assertEquals("Version 1.2", release.headline)
        assertEquals("publicada", release.actionLabel)
        assertEquals("https://github.com/demo/app/releases/tag/v1.2.0", release.url)

        val push = events.first { it.eventId == "e5" }
        assertEquals(RepoEventKind.COMMITS, push.kind)
        assertEquals("Fix crash on start", push.headline)
        assertEquals("2 commits", push.actionLabel)
        assertTrue(push.details.contains("Branch main"))
        assertTrue(push.details.contains("Update docs"))

        val fork = events.first { it.eventId == "e6" }
        assertEquals(RepoEventKind.FORK, fork.kind)
        assertEquals("marta/app", fork.headline)
        assertEquals("nuevo fork", fork.actionLabel)

        val tag = events.first { it.eventId == "e7" }
        assertEquals(RepoEventKind.TAG, tag.kind)
        assertEquals("v1.2.0", tag.headline)
        assertEquals("https://github.com/demo/app/tree/v1.2.0", tag.url)
    }

    @Test
    fun redondeaJsonDeReposYNovedades() {
        val repo = WatchedRepo(
            fullName = "demo/app",
            owner = "demo",
            name = "app",
            description = "Demo",
            addedAtMillis = 1000L,
            lastCheckedAtMillis = 2000L,
            lastError = null,
            seenEventIds = listOf("e1", "e2")
        )
        val repos = RepoJson.decodeRepos(RepoJson.encodeRepos(listOf(repo)))
        assertEquals(1, repos.size)
        assertEquals(repo, repos.first())

        val item = RepoNewsItem(
            id = "demo/app:e1",
            repoFullName = "demo/app",
            eventId = "e1",
            kind = RepoEventKind.PULL_REQUEST,
            actionLabel = "abierta",
            title = "Nueva PR",
            summary = "Resumen",
            url = "https://github.com/demo/app/pull/1",
            actor = "ana",
            createdAtMillis = 3000L,
            fetchedAtMillis = 4000L,
            read = false,
            aiGenerated = true
        )
        val news = RepoJson.decodeNews(RepoJson.encodeNews(listOf(item)))
        assertEquals(1, news.size)
        assertEquals(item, news.first())
    }

    @Test
    fun resumenExtractivoRecortaEnFrase() {
        val text = "Primera frase con detalle suficiente para el resumen. Segunda frase que ya sobra porque es demasiado larga."
        val summary = RepoSummaryText.extractiveSummary(text, maxChars = 70)
        assertEquals("Primera frase con detalle suficiente para el resumen.", summary)
        assertEquals("", RepoSummaryText.extractiveSummary("   "))
        assertTrue(RepoSummaryText.clean("## Título\n- uno\n- dos").contains("Título"))
    }

    @Test
    fun parseaRespuestaIAConMarkdown() {
        val raw = """
            ```json
            [
              {"id": "e1", "title": "Nueva PR abierta", "summary": "Añade modo oscuro."},
              {"id": "otro", "title": "Ignorar", "summary": "No esperado"}
            ]
            ```
        """.trimIndent()
        val parsed = RepoSummaryParser.parse(raw, setOf("e1"))
        assertNotNull(parsed)
        parsed!!
        assertEquals(1, parsed.size)
        assertEquals("Nueva PR abierta", parsed["e1"]!!.title)
        assertEquals("Añade modo oscuro.", parsed["e1"]!!.summary)
        assertTrue(parsed["e1"]!!.aiGenerated)
        assertNull(RepoSummaryParser.parse("sin json", setOf("e1")))
    }

    @Test
    fun enriquecePullRequestConPayloadMinimo() {
        val rawEvent = """
            [
              {
                "id": "24717168963",
                "type": "PullRequestEvent",
                "actor": { "login": "Chico-Estudioso" },
                "repo": { "name": "Chico-Estudioso/ListApp" },
                "created_at": "2026-12-27T01:00:00Z",
                "payload": {
                  "action": "merged",
                  "number": 20,
                  "pull_request": {
                    "number": 20,
                    "url": "https://api.github.com/repos/Chico-Estudioso/ListApp/pulls/20"
                  }
                }
              }
            ]
        """.trimIndent()
        val parsed = GitHubEventsParser.parse(rawEvent, "Chico-Estudioso/ListApp")
        assertEquals(1, parsed.size)
        val minimal = parsed.first()
        assertEquals("Pull request #20", minimal.headline)
        assertEquals("", minimal.details)
        assertEquals("https://github.com/Chico-Estudioso/ListApp/pull/20", minimal.url)
        assertTrue(GitHubEventsParser.isPlaceholderPullRequestTitle(minimal.headline))
        assertTrue(GitHubEventsParser.needsPullRequestEnrichment(minimal))
        assertEquals(20, GitHubEventsParser.extractPullRequestNumber(minimal.url))

        val prJson = """
            {
              "number": 20,
              "title": "feat: pestaña Repos con novedades de GitHub",
              "body": "## Resumen\n- Nueva pestaña Repos.",
              "html_url": "https://github.com/Chico-Estudioso/ListApp/pull/20"
            }
        """.trimIndent()
        val prInfo = GitHubClient.parsePullRequestJson(prJson, 20)
        assertNotNull(prInfo)
        val enriched = GitHubEventsParser.mergePullRequestDetails(minimal, prInfo!!)
        assertEquals("feat: pestaña Repos con novedades de GitHub", enriched.headline)
        assertEquals("## Resumen\n- Nueva pestaña Repos.", enriched.details)
        assertEquals("https://github.com/Chico-Estudioso/ListApp/pull/20", enriched.url)
        assertTrue(!GitHubEventsParser.needsPullRequestEnrichment(enriched))
    }

    @Test
    fun extraeNumeroDePullRequestDesdePayloadCuandoFaltaEnObjetoPr() {
        val rawEvent = """
            [
              {
                "id": "e99",
                "type": "PullRequestEvent",
                "actor": { "login": "ana" },
                "repo": { "name": "demo/app" },
                "created_at": "2026-12-27T02:00:00Z",
                "payload": {
                  "action": "opened",
                  "number": 42,
                  "pull_request": {
                    "id": 1234
                  }
                }
              }
            ]
        """.trimIndent()
        val event = GitHubEventsParser.parse(rawEvent, "demo/app").single()
        assertEquals("Pull request #42", event.headline)
        assertEquals("https://github.com/demo/app/pull/42", event.url)
        assertEquals(42, GitHubEventsParser.extractPullRequestNumber(event.url))
        assertEquals(42, GitHubEventsParser.extractPullRequestNumber("https://api.github.com/repos/demo/app/pulls/42"))
        assertNull(GitHubEventsParser.extractPullRequestNumber("https://github.com/demo/app/issues/42"))
    }
}
