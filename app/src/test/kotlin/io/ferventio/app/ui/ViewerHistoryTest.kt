package io.ferventio.app.ui

import io.ferventio.app.domain.ChatAuthor
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.IgnoreRule
import io.ferventio.app.domain.IgnoreRuleType
import io.ferventio.app.domain.MessageFlags
import io.ferventio.app.domain.MessageRuleEvaluator
import io.ferventio.app.twitch.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class ViewerHistoryTest {
    private val local = ChatMessage(
        id = "local-id", serverMessageId = "twitch-id", channelId = "1", channelLogin = "river",
        author = ChatAuthor("42", "alex", "Alex"), text = "Local", timestamp = "2026-01-01T10:00:00Z",
    )
    private val remote = ViewerLogRow("twitch-id", local.timestampMillis, "Archived")

    private val rules = MessageRuleEvaluator.compile(
        emptyList(), listOf(IgnoreRule(type = IgnoreRuleType.USER, pattern = "hidden")), null,
    )

    private fun neighbor(i: Int) = local.copy(
        id = "n$i", serverMessageId = null, timestampMillis = local.timestampMillis + i * 1000L,
    )

    @Test
    fun acknowledgedOutgoingRowIsCountedOnceAndDeletedParentPreviewStaysHidden() {
        val pending = local.copy(serverMessageId = null, flags = MessageFlags(isDeleted = true))
        val response = neighbor(1).copy(reply = io.ferventio.app.domain.ReplyContext(remote.id, "hidden body"))
        val entries = viewerHistoryEntries(listOf(pending, local, response), listOf(remote))
        assertEquals(2, entries.size)
        assertEquals(LogKind.DELETED, entries.last().row.kind)
        assertNull(entries.first().message?.reply?.parentMessageBody)
    }

    @Test
    fun activityUsesLocalMidnightAndCountsEachEntryOnlyOnce() {
        val zone = java.time.ZoneId.of("Europe/Minsk")
        val midnight = java.time.Instant.parse("2026-12-27T21:00:00Z").toEpochMilli()
        val rows = viewerHistoryEntries(listOf(local.copy(timestampMillis = midnight)), listOf(
            remote.copy(time = midnight),
            ViewerLogRow("earlier", midnight - 1, "hello"),
            ViewerLogRow("timeout", midnight + 1, "", LogKind.TIMEOUT, "60"),
        ))
        assertEquals(listOf(
            ViewerDay(java.time.LocalDate.of(2026, 12, 28), 1, 1),
            ViewerDay(java.time.LocalDate.of(2026, 12, 27), 1, 0),
        ), viewerActivity(rows, zone))
    }

    @Test
    fun conversationJoinsOnlyMatchingWindowsWithThreeNeighborsEachSide() {
        val stored = (-5..-1).map(::neighbor) + local.copy(id = remote.id, serverMessageId = null, text = "old")
        val live = listOf(local) + (1..5).map(::neighbor)
        val rows = assertNotNull(viewerConversation("1", "42", remote.id, live, stored, emptySet(), rules))
        assertEquals(listOf("n-3", "n-2", "n-1", remote.id, "n1", "n2", "n3"), rows.map { it.historyId })
        assertSame(local, rows[3])
        assertEquals(emptyList(), viewerConversation("2", "42", remote.id, live, stored, emptySet(), rules))
        assertEquals(emptyList(), viewerConversation("1", "other", remote.id, live, stored, emptySet(), rules))
        assertEquals(listOf(local), viewerConversation("1", "42", remote.id, listOf(local), stored.dropLast(1), emptySet(), rules))
    }

    @Test
    fun contextSuppressesDeletedIgnoredAndWrongChannelMessagesIncludingStaleCopies() {
        val stored = listOf(neighbor(-3).copy(channelId = "2"),
            neighbor(-2).copy(author = ChatAuthor("9", "hidden", "Hidden")), neighbor(-1), local, neighbor(1))
        val deleted = MessageFlags(isDeleted = true)
        val live = listOf(neighbor(1).copy(flags = deleted))
        assertEquals(listOf(local), viewerConversation("1", "42", remote.id, live, stored, setOf("n-1"), rules))
        assertNull(viewerConversation("1", "42", remote.id, listOf(local.copy(flags = deleted)), stored, emptySet(), rules))
        assertNull(viewerConversation("1", "42", remote.id, listOf(local), stored, setOf(remote.id), rules))
    }

    @Test
    fun combinesByServerIdAndKeepsLocalFormattingAndDeletionAcrossPages() {
        val removal = ViewerLogRow("event", remote.time + 1, "", LogKind.REMOVAL, remote.id)
        val earlier = ViewerLogRow("earlier", remote.time - 1, "Local")
        val merged = viewerHistoryEntries(listOf(local), listOf(earlier, removal, remote, earlier))
        assertEquals(listOf("event", "twitch-id", "earlier"), merged.map { it.row.id })
        assertSame(local, merged[1].message)
        assertEquals("Local", merged[1].row.text)
        assertEquals(LogKind.DELETED, merged[1].row.kind)
        assertEquals(LogKind.DELETED, viewerHistoryEntries(listOf(local), listOf(remote.copy(kind = LogKind.DELETED))).single().row.kind)
    }

    @Test
    fun fallsBackOnDeniedOrEmptyModeratorLogAndHonorsArchivePreference() = runBlocking {
        for (denied in listOf(true, false)) {
            val history = ViewerHistory(moderator = true, archive = true)
            val calls = mutableListOf<LogSource>()
            history.fetch { source, cursor ->
                calls += source
                assertNull(cursor)
                if (source == LogSource.MODERATOR) {
                    if (denied) throw LogAccessDenied()
                    ViewerLogPage(emptyList(), null, "Twitch")
                } else ViewerLogPage(listOf(remote), null, "archive")
            }
            assertEquals(listOf(LogSource.MODERATOR, LogSource.ARCHIVE), calls)
            assertEquals(listOf(remote), history.rows)
        }
        val offline = ViewerHistory(moderator = false, archive = false)
        offline.fetch { _, _ -> error("Local only") }
        assertFalse(offline.loading)
        assertNull(offline.error)
        val noArchive = ViewerHistory(moderator = true, archive = false)
        noArchive.fetch { source, _ ->
            assertEquals(LogSource.MODERATOR, source)
            throw LogAccessDenied()
        }
        assertEquals(HistoryError.MOD_ACCESS, noArchive.error)
    }

    @Test
    fun olderPageRetriesSameCursorDeduplicatesAndStopsAtRepeatedCursor() = runBlocking {
        val history = ViewerHistory(moderator = true, archive = true)
        history.fetch { _, _ -> ViewerLogPage(listOf(remote), "cursor", "Twitch") }
        assertTrue(history.canLoadOlder)
        history.older()
        history.older()
        assertEquals(1, history.request)
        history.fetch { _, _ -> throw java.io.IOException() }
        assertEquals(HistoryError.UNAVAILABLE, history.error)
        assertEquals(listOf(remote), history.rows)
        history.retry()
        history.fetch { source, cursor ->
            assertEquals(LogSource.MODERATOR, source)
            assertEquals("cursor", cursor)
            ViewerLogPage(listOf(remote.copy(kind = LogKind.DELETED), remote.copy(id = "older")), "cursor", "Twitch")
        }
        assertEquals(2, history.rows.size)
        assertEquals(LogKind.DELETED, history.rows.first().kind)
        assertFalse(history.canLoadOlder)
    }

    @Test
    fun cancellationDoesNotStartAnArchiveRequest() = runBlocking {
        val history = ViewerHistory(moderator = true, archive = true)
        assertFailsWith<CancellationException> {
            history.fetch { source, _ ->
                assertEquals(LogSource.MODERATOR, source)
                throw CancellationException()
            }
        }
        assertNull(history.error)
    }
}
