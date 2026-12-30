package io.ferventio.app.application

import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.FerventioUiState
import io.ferventio.app.domain.OutgoingMessageState
import kotlinx.coroutines.flow.MutableStateFlow

// Only the caller that changes the live row from FAILED to SENDING may send it.
internal fun MutableStateFlow<FerventioUiState>.claimOutgoingRetry(
    channelId: String,
    messageId: String,
    userId: String,
): ChatMessage? {
    while (true) {
        val state = value
        if (state.session?.userId != userId || state.channels.none { it.id == channelId }) return null
        val messages = state.messagesByChannel[channelId] ?: return null
        val index = messages.indexOfLast { it.id == messageId }
        val row = messages.getOrNull(index) ?: return null
        if (row.userId != userId || row.outgoingState != OutgoingMessageState.FAILED) return null
        val sending = row.copy(outgoingState = OutgoingMessageState.SENDING, outgoingError = null)
        val updated = messages.toMutableList().apply { this[index] = sending }
        val next = state.copy(
            messagesByChannel = state.messagesByChannel + (channelId to updated),
            rateLimitsByChannel = state.rateLimitsByChannel - channelId,
        )
        if (compareAndSet(state, next)) return sending
    }
}
