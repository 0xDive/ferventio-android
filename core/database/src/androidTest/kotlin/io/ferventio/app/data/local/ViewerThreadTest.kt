package io.ferventio.app.data.local

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import io.ferventio.app.domain.ChatAuthor
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.ReplyContext
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ViewerThreadTest {
    @Test
    fun storedParentsAndViewerMessagesAreScopedToOneChannel() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, FerventioDatabase::class.java).build()
        try {
            val history = ChatHistoryRepository(database)
            fun line(id: String, author: String, parent: String? = null) = ChatMessage(
                id, channelId = "7", channelLogin = "river", author = ChatAuthor(author, author, author),
                text = id, timestamp = "2026-12-01T10:00:00Z", timestampMillis = System.currentTimeMillis(),
                reply = parent?.let { ReplyContext(it) },
            )
            val root = line("root", "alex")
            val child = line("child", "mira", "root")
            val leaf = line("leaf", "alex", "child")
            val foreign = line("other", "alex", "root").copy(channelId = "8", channelLogin = "hill")
            history.saveMessages(listOf(root, child, foreign, line("side", "luna")), true, 500, 7)
            assertEquals(setOf("root", "child"), history.loadReplyThread(leaf, listOf(leaf)).map { it.id }.toSet())
            assertEquals(listOf("root"), history.loadViewerMessages("7", "alex").map { it.id })
        } finally {
            database.close()
        }
    }
}
