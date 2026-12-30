package io.ferventio.app.twitch

import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.network.ResourceStatus
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.*

class ChatResourcesTest {
    private val channel = ChatChannel("7", "river", "River")

    @Test
    fun acceptsOnlyRecognizedVideoHostsAndImageTypes() {
        for (link in listOf("youtu.be/AbC_def-123?t=42", "www.youtube.com/watch?v=AbC_def-123",
            "m.youtube.com/shorts/AbC_def-123", "youtube.com/live/AbC_def-123")) {
            assertEquals("AbC_def-123", chatPreview("https://$link")?.id)
        }
        assertEquals("Blue-Clip", chatPreview("https://twitch.tv/river/clip/Blue-Clip")?.id)
        assertEquals(MediaKind.CLIP, chatPreview("https://clips.twitch.tv/Blue-Clip")?.kind)
        assertEquals(MediaKind.IMAGE, chatPreview("https://images.example.com/photo.WEBP?size=4")?.kind)
        listOf("file:///example.jpg", "https://youtube.com.example.org/watch?v=AbC_def-123",
            "https://clips.twitch.tv.evil.org/slug", "https://youtu.be/short", "http://host.com/a.png",
            "https://127.0.0.1/a.jpg", "https://other@host.com/img.jpg", "https://intranet/a.gif",
            "https://host.com/img.svg", "https://host.com/?img=x.jpg").forEach { assertNull(chatPreview(it), it) }
    }

    @Test
    fun moderatorLogPreservesReasonsAndRejectsOtherViewers() {
        val root = """{"data":{"channel":{"moderationSettings":{"canAccessViewerCardModLogs":true}},
        "viewerCardModLogs":{"messages":{"pageInfo":{"hasNextPage":true},"edges":[
          {"node":{"__typename":"ViewerCardModLogsChatMessage","sender":{"id":"99"},"id":"x",
          "sentAt":"2026-01-03T00:00:00Z","content":{"text":"other"}}},
          {"node":{"__typename":"ViewerCardModLogsChatMessage","sender":{"id":"42"},"id":"y",
          "sentAt":"2026-01-02T00:00:00Z","isDeleted":true,"content":{"text":"removed"}}},
          {"node":{"__typename":"ViewerCardModLogsCaughtMessage","id":"z","status":"DENIED","category":"SWEARING",
          "sentAt":"2026-01-01T00:00:00Z","content":{"text":"held"}}},
          {"cursor":"c","node":{"__typename":"ViewerCardModLogsModActionsMessage",
          "timestamp":"2026-01-03T00:00:00Z","content":{"fallbackString":"Timeout. Reason: spam"}}}
        ]}}}}"""
        val page = parseModeratorLogs(Json.parseToJsonElement(root).jsonObject, "42")
        assertEquals(listOf(LogKind.ACTION, LogKind.DELETED, LogKind.AUTOMOD), page.rows.map { it.kind })
        assertEquals("Timeout. Reason: spam", page.rows.first().text)
        assertEquals("c", page.next)
        assertFailsWith<LogAccessDenied> {
            parseModeratorLogs(Json.parseToJsonElement(root.replace("true", "false")).jsonObject, "42")
        }
    }

    private val archive = """{"messages":[
        {"raw":"@id=1;user-id=42;room-id=7;tmi-sent-ts=1700000000000 :alex!alex PRIVMSG #river :hello"},
        {"raw":"@id=1;user-id=42;room-id=7;tmi-sent-ts=1700000000000 :alex!alex PRIVMSG #river :hello"},
        {"raw":"@id=2;user-id=42;room-id=7;tmi-sent-ts=1700000000001 :alex!alex PRIVMSG #river :hi"},
        {"raw":"@id=3;user-id=99;room-id=7;tmi-sent-ts=1700000000002 :other!other PRIVMSG #river :other"},
        {"raw":"@id=4;user-id=42;room-id=8;tmi-sent-ts=1700000000002 :alex!alex PRIVMSG #other :elsewhere"},
        {"raw":"@target-msg-id=1;room-id=7;tmi-sent-ts=1700000000003 :tmi.twitch.tv CLEARMSG #river :hello"},
        {"raw":"@target-user-id=42;room-id=7;ban-duration=60;tmi-sent-ts=1700000000004 :tmi.twitch.tv CLEARCHAT #river :alex"}
    ]}"""

    @Test
    fun archiveExcludesBoundaryAndDuplicatesAndPreservesDeletion() {
        val page = parseArchiveLogs(archive, channel, "42", 1700000000005, "test")
        assertEquals(listOf(LogKind.TIMEOUT, LogKind.REMOVAL, LogKind.CHAT, LogKind.DELETED), page.rows.map { it.kind })
        assertEquals("60", page.rows.first().detail)
        assertEquals("hello", parseArchiveLogs(archive, channel, "42", 1700000000001, "test").rows.single().text)
    }

    @Test
    fun archiveFallbackNeverSendsCredentialsAndStopsAtOptOut() = runBlocking {
        val attempts = mutableListOf<String>()
        val page = archiveLogs(channel, "42", "1700000000005") { request ->
            assertNull(request.header("Authorization"))
            assertNull(request.header("Client-ID"))
            assertEquals("/channel/river/userid/42", request.url.encodedPath)
            assertEquals("true", request.url.queryParameter("reverse"))
            attempts += request.url.host
            if (attempts.size == 1) throw ResourceStatus(503)
            archive
        }
        assertEquals(2, attempts.size)
        assertEquals(attempts.last(), page.host)
        attempts.clear()
        assertFailsWith<LogAccessDenied> {
            archiveLogs(channel, "42", null) {
                attempts += it.url.host
                throw ResourceStatus(403)
            }
        }
        assertEquals(1, attempts.size)
    }
}
