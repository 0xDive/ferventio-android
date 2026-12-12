package io.ferventio.shared.chat

import io.ferventio.app.domain.AutoModHeldMessage
import io.ferventio.app.domain.AutoModMessageStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class AutoModExpiryTest {
    private val hold = AutoModHeldMessage(
        channelId = "channel", channelLogin = "channel", channelName = "Channel",
        userId = "viewer", userLogin = "viewer", userName = "Viewer",
        messageId = "held", text = "test", heldAt = "2026-01-01T00:00:00Z",
    )

    @Test
    fun expiresInQuietChatAndReschedulesWhenAnEarlierHoldIsResolved() = runTest {
        val start = hold.heldAtMillis
        val later = hold.copy(messageId = "later", heldAt = Instant.fromEpochMilliseconds(start + 10_000).toString())
        val queue = MutableStateFlow(listOf(hold))
        val cutoffs = mutableListOf<Long>()
        backgroundScope.launch {
            queue.collectAutoModExpiry({ start + testScheduler.currentTime }) { cutoffs.add(it) }
        }
        advanceTimeBy(10_000)
        queue.value = listOf(hold.copy(status = AutoModMessageStatus.APPROVED), later)
        advanceTimeBy(119_999)
        assertEquals(emptyList(), cutoffs)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf(later.heldAtMillis), cutoffs)
    }

    @Test
    fun expiredHoldAcceptsLateDecisionWithoutReturningToChat() {
        val state = ChatRuntimeStateHolder()
        state.applyAutoMod(hold)
        assertEquals(1, state.expireStaleAutoModHolds(hold.heldAtMillis))
        state.applyAutoMod(hold.copy(status = AutoModMessageStatus.DENIED))
        assertEquals(AutoModMessageStatus.DENIED, state.autoModQueue.single().status)
        assertEquals(emptyList(), state.autoModHeldMessages("channel"))
    }
}
