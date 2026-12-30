package io.ferventio.app.application

import io.ferventio.app.domain.ChatAuthor
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.FerventioUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ReplyDraftTest {
    private val first = ChatMessage(
        id = "m1", channelId = "1", channelLogin = "one",
        author = ChatAuthor("author", "user", "User"),
        text = "first", timestamp = "2026-09-20T10:00:00Z",
    )
    private val second = first.copy(id = "m2", channelId = "2", channelLogin = "two", text = "second")
    private val initial = FerventioUiState(
        channels = listOf(ChatChannel("1", "one", "One"), ChatChannel("2", "two", "Two")),
        selectedChannelId = "1",
        messagesByChannel = mapOf("1" to listOf(first)),
        draftsByChannel = mapOf("1" to "my draft"),
    )

    @Test
    fun switchingChannelsAndEvictingHistoryPreservesIndependentReplyTargets() {
        val state = initial.withReplyTarget("1", first)
            .copy(selectedChannelId = "2", messagesByChannel = emptyMap())
            .withReplyTarget("2", second)
            .copy(selectedChannelId = "1")
        assertEquals(first, state.replyComposerTargets["1"])
        assertEquals(second, state.replyComposerTargets["2"])
        val cancelled = state.withReplyTarget("1", null)
        assertEquals(mapOf("2" to second), cancelled.replyComposerTargets)
        assertEquals(initial.draftsByChannel, cancelled.draftsByChannel)
    }

    @Test
    fun rejectsCrossChannelAndClosedChannelReplies() {
        assertSame(initial, initial.withReplyTarget("2", first))
        val closed = initial.copy(channels = emptyList())
        assertSame(closed, closed.withReplyTarget("1", first))
    }
}
