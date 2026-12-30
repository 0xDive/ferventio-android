package io.ferventio.app.application

import io.ferventio.app.domain.ConnectionStatus

// Both IRC and EventSub can report several intermediate states before the chat is ready.
internal class ChatRecovery {
    private var interrupted = false

    @Synchronized
    fun onStatus(status: ConnectionStatus): Boolean {
        when (status) {
            ConnectionStatus.RECONNECTING, ConnectionStatus.FAILED -> interrupted = true
            ConnectionStatus.CONNECTED -> if (interrupted) {
                interrupted = false
                return true
            }
            else -> Unit
        }
        return false
    }
}
