package io.ferventio.app.ui

import io.ferventio.app.domain.ChatAuthor
import io.ferventio.app.domain.ChatMessage
import kotlin.test.Test
import kotlin.test.assertEquals

class BookmarkSearchTest {
    private val first = ChatMessage(
        "one", channelId = "1", channelLogin = "river", author = ChatAuthor("42", "mira", "Мира"),
        text = "Встреча у моста", timestamp = "2026-12-27T10:00:00Z",
    )
    private val second = first.copy(id = "two", channelId = "2", channelLogin = "lake",
        author = ChatAuthor("7", "nord", "Nord"), text = "Встреча в субботу")
    private val rows = listOf(first, second)

    @Test
    fun matchesTextLoginsAndChannelNamesWithoutLeavingSelectedChannel() {
        assertEquals(rows, filterBookmarks(rows, null, " встреча "))
        assertEquals(listOf(first), filterBookmarks(rows, null, "@Mira"))
        assertEquals(listOf(first), filterBookmarks(rows, null, "мира"))
        assertEquals(listOf(second), filterBookmarks(rows, null, "#Lake"))
        assertEquals(listOf(second), filterBookmarks(rows, null, "Север") { if (it == "7") "Север" else null })
        assertEquals(listOf(first), filterBookmarks(rows, "river", "встреча"))
        assertEquals(emptyList(), filterBookmarks(rows, "river", "@nord"))
    }

    @Test
    fun fallsBackToRussianLayoutAndKeepsOrderWhenClearingQuery() {
        assertEquals(listOf(first), filterBookmarks(rows, null, "vjcnf"))
        assertEquals(rows, filterBookmarks(rows, null, ""))
    }
}
