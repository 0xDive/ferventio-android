package io.ferventio.app.application

import io.ferventio.app.domain.ConnectionStatus
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChatRecoveryTest {
    @Test
    fun firstConnectionAndRepeatedConnectedEventsDoNotReloadHistory() {
        val recovery = ChatRecovery()
        assertFalse(recovery.onStatus(ConnectionStatus.CONNECTING))
        repeat(2) { assertFalse(recovery.onStatus(ConnectionStatus.CONNECTED)) }
    }

    @Test
    fun waitsForReadyAfterEachInterruption() {
        val recovery = ChatRecovery()
        for (failure in listOf(ConnectionStatus.RECONNECTING, ConnectionStatus.FAILED)) {
            repeat(3) { assertFalse(recovery.onStatus(failure)) }
            assertFalse(recovery.onStatus(ConnectionStatus.CONNECTING))
            assertFalse(recovery.onStatus(ConnectionStatus.CREATING_SUBSCRIPTIONS))
            assertTrue(recovery.onStatus(ConnectionStatus.CONNECTED))
            assertFalse(recovery.onStatus(ConnectionStatus.CONNECTED))
        }
    }
}
