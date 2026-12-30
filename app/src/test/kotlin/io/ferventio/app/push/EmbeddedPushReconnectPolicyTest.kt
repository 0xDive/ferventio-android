package io.ferventio.app.push

import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EmbeddedPushReconnectPolicyTest {
    @Test
    fun idleSocketProducesRetryableFailure() = runBlocking {
        assertFailsWith<SocketTimeoutException> {
            receivePushFrame<String>(10) { awaitCancellation() }
        }
        assertEquals("heartbeat", receivePushFrame(1_000) { "heartbeat" })
    }

    @Test
    fun serviceCancellationStillStopsConnection() {
        assertFailsWith<CancellationException> {
            runBlocking {
                receivePushFrame<String>(1_000) { throw CancellationException("stopped") }
            }
        }
    }

    @Test
    fun backoffGrowsAndCapsAtOneMinute() {
        assertEquals(1_000L, EmbeddedPushReconnectPolicy.delayMillis(1, 0.0))
        assertEquals(2_000L, EmbeddedPushReconnectPolicy.delayMillis(2, 0.0))
        assertEquals(32_000L, EmbeddedPushReconnectPolicy.delayMillis(6, 0.0))
        assertEquals(60_000L, EmbeddedPushReconnectPolicy.delayMillis(20, 0.0))
    }

    @Test
    fun jitterIsClampedToTwentyPercent() {
        assertEquals(800L, EmbeddedPushReconnectPolicy.delayMillis(1, -1.0))
        assertEquals(1_200L, EmbeddedPushReconnectPolicy.delayMillis(1, 1.0))
        assertTrue(EmbeddedPushReconnectPolicy.delayMillis(1, -0.2) >= 500L)
    }
}
