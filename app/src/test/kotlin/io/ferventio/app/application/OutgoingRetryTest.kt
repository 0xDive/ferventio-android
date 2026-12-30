package io.ferventio.app.application

import io.ferventio.app.domain.ChatAuthor
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.FerventioUiState
import io.ferventio.app.domain.OutgoingMessageState
import io.ferventio.app.domain.TwitchSession
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.MutableStateFlow

class OutgoingRetryTest {
    private val failed = ChatMessage(
        id = "local", channelId = "1", channelLogin = "chat",
        author = ChatAuthor("me", "login", "Name"),
        text = "hello", timestamp = "2026-09-21T00:00:00Z",
        outgoingState = OutgoingMessageState.FAILED, outgoingError = "offline",
    )
    private val state = MutableStateFlow(
        FerventioUiState(
            session = TwitchSession("client", "me", "login", emptySet(), 120),
            channels = listOf(ChatChannel("1", "chat", "Chat")),
            messagesByChannel = mapOf("1" to listOf(failed)),
        ),
    )

    @Test
    fun concurrentRetryTapsStartOneSend() {
        val start = CountDownLatch(1)
        val claims = AtomicInteger()
        List(4) {
            thread {
                start.await()
                if (state.claimOutgoingRetry("1", "local", "me") != null) claims.incrementAndGet()
            }
        }.also { start.countDown() }.forEach { it.join() }
        assertEquals(1, claims.get())
        val row = state.value.messagesByChannel.getValue("1").single()
        assertEquals(OutgoingMessageState.SENDING, row.outgoingState)
        assertNull(row.outgoingError)
    }

    @Test
    fun rejectsStaleRowsAndAccountChanges() {
        assertNull(state.claimOutgoingRetry("1", "gone", "me"))
        assertNull(state.claimOutgoingRetry("1", "local", "other"))
        state.value = state.value.copy(messagesByChannel = mapOf(
            "1" to listOf(failed.copy(outgoingState = OutgoingMessageState.SENT)),
        ))
        assertNull(state.claimOutgoingRetry("1", "local", "me"))
        state.value = state.value.copy(channels = emptyList(), messagesByChannel = mapOf("1" to listOf(failed)))
        assertNull(state.claimOutgoingRetry("1", "local", "me"))
    }
}
