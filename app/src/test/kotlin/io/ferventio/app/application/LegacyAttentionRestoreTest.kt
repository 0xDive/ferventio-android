package io.ferventio.app.application

import io.ferventio.app.domain.AttentionEntry
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ChannelAttention
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LegacyAttentionRestoreTest {
    @Test
    fun matchingChannelIdsReuseOriginalList() {
        val entries = listOf(entry(channelId = "1", channelLogin = "alpha"))
        val channels = listOf(ChatChannel(id = "1", login = "alpha", displayName = "Alpha"))

        val result = remapLegacyAttentionEntries(entries, channels)

        assertTrue(result === entries)
    }

    @Test
    fun attentionSummaryAggregatesUnreadInOnePass() {
        val entries = listOf(
            entry(
                messageId = "later",
                channelId = "1",
                channelLogin = "alpha",
                timestampMillis = 20L,
            ),
            entry(
                messageId = "early",
                channelId = "1",
                channelLogin = "alpha",
                timestampMillis = 10L,
            ),
            entry(
                messageId = "capped",
                channelId = "1",
                channelLogin = "alpha",
                timestampMillis = 30L,
            ),
            entry(
                messageId = "read",
                channelId = "2",
                channelLogin = "beta",
                timestampMillis = 5L,
                isRead = true,
            ),
        )

        val summary = summarizeLegacyAttention(entries, maxCount = 2)

        assertEquals(3, summary.unreadCount)
        assertEquals(2, summary.channelAttention.getValue("1").unreadCount)
        assertEquals(2, summary.channelAttention.getValue("1").mentionCount)
        assertEquals("early", summary.channelAttention.getValue("1").firstUnreadMessageId)
        assertTrue("2" !in summary.channelAttention)
    }

    @Test
    fun unchangedAttentionMergeReusesExistingMap() {
        val existing = mapOf(
            "1" to ChannelAttention(
                unreadCount = 3,
                mentionCount = 2,
                firstUnreadMessageId = "first",
            ),
        )

        val result = mergeLegacyChannelAttention(
            existing = existing,
            restored = mapOf(
                "1" to ChannelAttention(
                    unreadCount = 2,
                    mentionCount = 1,
                    firstUnreadMessageId = "restored",
                ),
            ),
        )

        assertTrue(result === existing)
    }

    @Test
    fun attentionMergeCopiesOnceAndKeepsMaxCounters() {
        val existing = mapOf(
            "1" to ChannelAttention(
                unreadCount = 1,
                mentionCount = 1,
                firstUnreadMessageId = null,
            ),
        )

        val result = mergeLegacyChannelAttention(
            existing = existing,
            restored = mapOf(
                "1" to ChannelAttention(
                    unreadCount = 3,
                    mentionCount = 2,
                    firstUnreadMessageId = "first",
                ),
                "2" to ChannelAttention(
                    unreadCount = 4,
                    mentionCount = 4,
                    firstUnreadMessageId = "second",
                ),
            ),
        )

        assertEquals(3, result.getValue("1").unreadCount)
        assertEquals(2, result.getValue("1").mentionCount)
        assertEquals("first", result.getValue("1").firstUnreadMessageId)
        assertEquals(4, result.getValue("2").unreadCount)
    }

    @Test
    fun legacyLoginRemapCopiesOnlyChangedEntry() {
        val unchanged = entry(
            messageId = "keep",
            channelId = "2",
            channelLogin = "beta",
        )
        val legacy = entry(
            messageId = "move",
            channelId = "legacy-id",
            channelLogin = "Alpha",
        )
        val entries = listOf(unchanged, legacy)
        val channels = listOf(
            ChatChannel(id = "1", login = "alpha", displayName = "Alpha"),
            ChatChannel(id = "2", login = "beta", displayName = "Beta"),
        )

        val result = remapLegacyAttentionEntries(entries, channels)

        assertTrue(result[0] === unchanged)
        assertEquals("1", result[1].channelId)
        assertEquals("move", result[1].messageId)
    }

    @Test
    fun pushThenLiveMentionCountsOnceAndPreservesReadState() {
        val push = entry(channelId = "1", channelLogin = "alpha")
        val live = push.copy(isHighlight = true, isDirectMention = false)
        assertEquals(1, reconcileLiveAttention(live, emptyList()).unreadDelta)
        val repeated = reconcileLiveAttention(live, listOf(push))
        assertEquals(0, repeated.unreadDelta)
        assertTrue(repeated.entry.isDirectMention && repeated.entry.isHighlight)
        val visible = reconcileLiveAttention(live.copy(isRead = true), listOf(push))
        assertEquals(-1, visible.unreadDelta)
        val alreadyRead = reconcileLiveAttention(live, listOf(push.copy(isRead = true)))
        assertTrue(alreadyRead.entry.isRead)
        assertEquals(0, alreadyRead.unreadDelta)
    }

    private fun entry(
        messageId: String = "message",
        channelId: String,
        channelLogin: String,
        timestampMillis: Long = 1L,
        isRead: Boolean = false,
    ) = AttentionEntry(
        messageId = messageId,
        channelId = channelId,
        channelLogin = channelLogin,
        authorId = "author",
        authorLogin = "author",
        authorDisplayName = "Author",
        text = "hello",
        timestamp = "2026-09-20T00:00:00Z",
        timestampMillis = timestampMillis,
        isRead = isRead,
        isDirectMention = true,
        isHighlight = false,
    )
}
