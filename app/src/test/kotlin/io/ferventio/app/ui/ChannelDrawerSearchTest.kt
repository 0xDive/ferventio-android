package io.ferventio.app.ui

import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ChannelAttention
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ChannelDrawerSearchTest {
    private val channels = listOf(
        ChatChannel("1", "winter", "Зима"),
        ChatChannel("2", "spring", "Весна"),
        ChatChannel("3", "summer", "Лето"),
    )
    private val titles = mapOf("3" to "Зимние игры")

    @Test
    fun jumpsToPushMentionsBeforeOrdinaryUnreadAndSkipsCurrentChannel() {
        val mention = ChannelAttention(mentionCount = 1)
        val counts = mapOf("1" to mention, "2" to ChannelAttention(unreadCount = 5), "3" to mention)
        assertEquals(1, mention.displayUnreadCount)
        assertEquals("3", nextUnreadChannel(channels, "1", counts)?.id)
        assertEquals("1", nextUnreadChannel(channels, "3", counts)?.id)
        assertEquals("2", nextUnreadChannel(channels, "1", counts - "3")?.id)
        assertEquals(null, nextUnreadChannel(channels, "1", mapOf("1" to mention)))
    }

    @Test
    fun unreadNavigationWrapsAndIgnoresRemovedChannels() {
        val unread = ChannelAttention(unreadCount = 5, mentionCount = 1)
        assertEquals(5, unread.displayUnreadCount)
        val counts = mapOf("1" to unread, "removed" to unread)
        assertEquals("1", nextUnreadChannel(channels, "3", counts)?.id)
        assertEquals("1", nextUnreadChannel(channels, null, counts)?.id)
        assertEquals(null, nextUnreadChannel(emptyList(), null, counts))
        assertEquals(null, nextUnreadChannel(channels, "2", counts - "1"))
    }

    @Test
    fun searchesLoginDisplayNameAndTabTitleInSwipeOrder() {
        assertEquals(listOf(channels[1]), filterDrawerChannels(channels, titles, " #SPRING "))
        assertEquals(listOf(channels[0], channels[2]), filterDrawerChannels(channels, titles, "зим"))
        assertEquals(emptyList(), filterDrawerChannels(channels, titles, "осень"))
    }

    @Test
    fun clearingSearchRestoresOriginalChannels() {
        assertSame(channels, filterDrawerChannels(channels, titles, "  "))
        assertSame(channels, filterDrawerChannels(channels, titles, "#"))
    }

    @Test
    fun favoritesIntersectSearchAndLivePriorityPreservesSwipeOrderWithinGroups() {
        val pins = setOf("1", "3", "removed")
        assertEquals(listOf("3", "1"), filterDrawerChannels(channels, titles, "зим", pins, setOf("3")).map { it.id })
        assertEquals(emptyList(), filterDrawerChannels(channels, titles, "spring", pins))
        assertEquals(emptyList(), filterDrawerChannels(channels, titles, "", emptySet()))
        assertEquals(listOf("2", "3", "1"), filterDrawerChannels(
            channels, titles, "", liveFirst = setOf("3", "2"),
        ).map { it.id })
        assertEquals(listOf("1", "2", "3"), channels.map { it.id })
    }

    @Test
    fun pinsPrecedeLiveSortWithoutRewritingSwipeOrder() {
        val pins = setOf("3", "1")
        assertEquals(listOf("1", "3", "2"), filterDrawerChannels(channels, titles, "", pinnedFirst = pins).map { it.id })
        assertEquals(listOf("3", "1", "2"), filterDrawerChannels(
            channels, titles, "", pinnedFirst = pins, liveFirst = setOf("2", "3"),
        ).map { it.id })
        assertSame(channels, filterDrawerChannels(channels, titles, ""))
    }

    @Test
    fun streamUptimeHandlesLongSessionsAndInvalidDates() {
        assertEquals("27:02:03", streamDuration("1970-01-01T00:00:00Z", 97_323_000))
        assertEquals("0:00:00", streamDuration("1970-01-01T01:00:00Z", 1000))
        assertEquals(null, streamDuration("invalid", 1000))
    }
}
