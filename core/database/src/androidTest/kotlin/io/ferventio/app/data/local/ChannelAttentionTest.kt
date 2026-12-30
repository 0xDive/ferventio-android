package io.ferventio.app.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.ferventio.app.domain.AttentionEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChannelAttentionTest {
    @Test
    fun resolvingGuestRoomAndReadingItLeavesOtherChannelsUnread() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, FerventioDatabase::class.java).build()
        try {
            val history = ChatHistoryRepository(database)
            val first = AttentionEntry(
                messageId = "one", channelId = "irc:river", channelLogin = "river",
                authorId = "1", authorLogin = "alex", authorDisplayName = "Alex",
                text = "Hi", timestamp = "2026-01-01T00:00:00Z", timestampMillis = 1767225600000L,
                isRead = false, isDirectMention = true, isHighlight = false,
            )
            val second = first.copy(messageId = "two", channelId = "irc:sky", channelLogin = "sky")
            history.saveAttentionEntries(listOf(first, second))
            history.remapAttentionChannel(first.channelId, "123")
            history.markChannelAttentionRead("123")
            val entries = history.loadAttentionEntries().associateBy { it.messageId }
            assertEquals(first.copy(channelId = "123", isRead = true), entries[first.messageId])
            assertEquals(second, entries[second.messageId])
        } finally {
            database.close()
        }
    }
}
