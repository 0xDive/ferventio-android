package io.ferventio.app.twitch

import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.TwitchStreamInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChannelSuggestionsTest {
    private val page = parseFollowedChannels(
        """{"data":[
          {"broadcaster_id":"1","broadcaster_login":"one","broadcaster_name":"Первый"},
          {"broadcaster_id":"2","broadcaster_login":"Two","broadcaster_name":""},
          {"broadcaster_id":"3","broadcaster_login":"three","broadcaster_name":"Three"},
          {"broadcaster_id":"4","broadcaster_login":"invalid login"}
        ],"pagination":{"cursor":"next"}}""",
    )

    @Test
    fun mapsFollowsAndPrioritizesLiveWithoutSortingByAudience() {
        assertEquals("next", page.cursor)
        assertEquals("two", page.channels[1].displayName)
        val stream = TwitchStreamInfo("live", "", 0, "Final round", "Chess")
        val live = page.copy(streams = mapOf("2" to stream, "3" to stream.copy(viewerCount = 400)))
        assertEquals(listOf("2", "3", "1"), live.suggestions(emptyList(), "").map { it.id })
    }

    @Test
    fun excludesAlreadyOpenChannelsByLoginOrIdAndSearchesBothNames() {
        val open = listOf(ChatChannel("1", "renamed", "Name"), ChatChannel("irc:two", "TWO", "Two"))
        assertEquals(listOf("3"), page.suggestions(open, "").map { it.id })
        assertEquals("1", page.suggestions(emptyList(), "перв").single().id)
        assertEquals("2", page.suggestions(emptyList(), "https://twitch.tv/Two").single().id)
        assertTrue(page.suggestions(open, "#one").isEmpty())
    }

    @Test
    fun paginationDeduplicatesChannelsAndStopsOnRepeatedCursor() {
        val more = ChannelSuggestionPage(listOf(page.channels.last(), ChatChannel("5", "five", "Five")), "next")
        val merged = page.append(more)
        assertNull(merged.cursor)
        assertEquals(listOf("1", "2", "3", "5"), merged.channels.map { it.id })
        assertNull(parseFollowedChannels("""{"data":[],"pagination":{}}""").cursor)
    }

    @Test
    fun searchesStreamDetailsAcrossPagesAndKeepsOfflineChannels() {
        val stream = TwitchStreamInfo("live", "", 0, "Финал турнира", "Chess")
        val merged = page.append(ChannelSuggestionPage(
            channels = listOf(ChatChannel("5", "five", "Five", "https://example.test/avatar")),
            streams = mapOf("5" to stream),
        ))
        assertEquals("5", merged.suggestions(emptyList(), "cHess").single().id)
        assertEquals("5", merged.suggestions(emptyList(), "турнир").single().id)
        assertEquals("https://example.test/avatar", merged.suggestions(emptyList(), "").first().profileImageUrl)
        assertEquals("1", merged.suggestions(emptyList(), "one").single().id)
        assertTrue(merged.suggestions(merged.channels, "chess").isEmpty())
    }
}
