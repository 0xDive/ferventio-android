package io.ferventio.app.data

import androidx.test.platform.app.InstrumentationRegistry
import io.ferventio.app.domain.ChatAuthor
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.MessageFlags
import io.ferventio.app.domain.OutgoingMessageState
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.flow.first

class MessageBookmarksTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val isolatedPrefs get() = context.getSharedPreferences("test_bookmarks", android.content.Context.MODE_PRIVATE)
    private val row = ChatMessage(
        id = "test-bookmark-local", serverMessageId = "test-bookmark-twitch",
        channelId = "irc:bookmarkfixture", channelLogin = "bookmarkfixture",
        author = ChatAuthor("42", "mira", "Mira"), text = "Завтра у моста", timestamp = "2026-12-27T15:40:00Z",
    )

    @Test
    fun clearingLocalHistoryAlsoNotifiesTheActiveAccount() = kotlinx.coroutines.runBlocking {
        val store = MessageBookmarks(isolatedPrefs)
        store.save(null, row)
        store.save("test-clear", row)
        kotlinx.coroutines.withTimeout(5000) {
            store.observe(null).first { messages ->
                if (messages.isNotEmpty()) store.clear()
                messages.isEmpty()
            }
        }
        assertTrue(store.load("test-clear").isEmpty())
    }

    @Test
    fun isolatesOwnersAndKeepsOneCopyAcrossAcknowledgementAndReload() {
        val store = MessageBookmarks(isolatedPrefs)
        val owners = listOf(null, "test-owner", "test-other")
        try {
            store.save(null, row)
            store.save(owners[1], row)
            val echo = row.copy(id = row.bookmarkId, serverMessageId = null, channelId = "77777")
            store.save(owners[1], echo)
            val reopened = MessageBookmarks(isolatedPrefs)
            assertEquals(row.text, reopened.load(null).single { it.bookmarkId == row.bookmarkId }.text)
            assertEquals(echo.id, reopened.load(owners[1]).single().id)
            assertTrue(reopened.load(owners[2]).isEmpty())
            reopened.remove(owners[1], echo)
            assertTrue(store.load(owners[1]).isEmpty())
            assertTrue(store.load(null).any { it.id == row.id })
        } finally {
            owners.forEach { store.remove(it, row) }
        }
    }

    @Test
    fun moderationRemovesEveryCopyAndPreservesUnrelatedBookmarks() {
        val store = MessageBookmarks(isolatedPrefs)
        val owners = listOf("bookmark-test-a", "bookmark-test-b")
        val second = row.copy(id = "test-bookmark-2", serverMessageId = null, author = ChatAuthor("12", "alex", "Alex"))
        val foreign = row.copy(id = "test-bookmark-3", serverMessageId = null, channelId = "99999", channelLogin = "otherfixture")
        try {
            owners.forEach { owner ->
                listOf(row, second, foreign).forEach { store.save(owner, it) }
            }
            store.purge("77777", row.channelLogin, messageId = row.bookmarkId)
            owners.forEach { owner ->
                assertEquals(setOf(second.id, foreign.id), store.load(owner).map { it.id }.toSet())
                store.save(owner, row)
            }
            store.purge("77777", row.channelLogin, userId = row.userId)
            assertEquals(setOf(second.id, foreign.id), store.load(owners.first()).map { it.id }.toSet())
            store.purge("77777", row.channelLogin)
            owners.forEach { assertEquals(foreign.id, store.load(it).single().id) }
        } finally {
            owners.forEach { owner -> listOf(row, second, foreign).forEach { store.remove(owner, it) } }
        }
    }

    @Test
    fun cannotSaveDeletedSystemOrPendingMessages() {
        val store = MessageBookmarks(isolatedPrefs)
        val owner = "test-bookmark-blocked"
        try {
            store.save(owner, row.copy(flags = MessageFlags(isDeleted = true)))
            store.save(owner, row.copy(flags = MessageFlags(isSystem = true)))
            store.save(owner, row.copy(outgoingState = OutgoingMessageState.SENDING))
            store.save(owner, row.copy(outgoingState = OutgoingMessageState.FAILED))
            assertTrue(store.load(owner).isEmpty())
        } finally {
            store.remove(owner, row)
        }
    }
}
