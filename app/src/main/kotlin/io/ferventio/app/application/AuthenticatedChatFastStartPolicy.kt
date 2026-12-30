package io.ferventio.app.application

import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.ChatScrollPosition
import io.ferventio.app.domain.ConnectionStatus
import io.ferventio.app.domain.FerventioUiState
import io.ferventio.shared.chat.AuthenticatedChatFastStartAttemptTracker as SharedAuthenticatedChatFastStartAttemptTracker
import io.ferventio.shared.chat.AuthenticatedChatFastStartPolicy as SharedAuthenticatedChatFastStartPolicy

/** Compatibility adapter while the legacy Android controller still lives in the app module. */
object AuthenticatedChatFastStartPolicy {
    fun candidateKey(
        isAuthenticated: Boolean,
        isBootstrapping: Boolean,
        isChannelsLoading: Boolean,
        connectionStatus: ConnectionStatus,
        userId: String?,
        channels: List<ChatChannel>,
    ): String? = SharedAuthenticatedChatFastStartPolicy.candidateKey(
        isAuthenticated = isAuthenticated,
        isBootstrapping = isBootstrapping,
        isChannelsLoading = isChannelsLoading,
        connectionStatus = connectionStatus,
        userId = userId,
        channels = channels,
    )
}

/** Compatibility adapter for the Android controller's existing one-shot state holder. */
internal class AuthenticatedChatFastStartAttemptTracker {
    private val delegate = SharedAuthenticatedChatFastStartAttemptTracker()

    fun consumeCandidate(
        isAuthenticated: Boolean,
        isChannelsLoading: Boolean,
        candidateKey: String?,
    ): String? = delegate.consumeCandidate(
        isAuthenticated = isAuthenticated,
        isChannelsLoading = isChannelsLoading,
        candidateKey = candidateKey,
    )
}

// The cached chat is interactive while Twitch metadata loads. Only hydrate new channels
// from disk, otherwise the older snapshot can overwrite live messages and pending sends.
internal fun FerventioUiState.finishChannelRefresh(
    refreshed: List<ChatChannel>,
    preferredLogin: String?,
    cachedIds: Set<String>,
    savedMessages: Map<String, List<ChatMessage>>,
    savedPositions: Map<String, ChatScrollPosition>,
    historyError: String?,
    messageLimit: Int,
): FerventioUiState {
    val selected = refreshed.firstOrNull { it.login.equals(preferredLogin, ignoreCase = true) }
        ?: refreshed.firstOrNull()
    val positions = buildMap {
        for (channel in refreshed) {
            val current = scrollPositionsByChannel[channel.id]?.takeIf { channel.id in cachedIds }
            (current ?: savedPositions[channel.id])?.let { put(channel.id, it) }
        }
    }
    return copy(
        channels = refreshed,
        selectedChannelId = selected?.id,
        messagesByChannel = refreshed.associate { channel ->
            val live = messagesByChannel[channel.id]?.takeIf { channel.id in cachedIds }
            channel.id to (live ?: savedMessages[channel.id].orEmpty().takeLast(messageLimit))
        },
        scrollPositionsByChannel = positions,
        isBootstrapping = false,
        isChannelsLoading = false,
        isHistoryLoading = false,
        restoredHistoryMessageCount = savedMessages.values.sumOf { it.size },
        historyErrorMessage = historyError ?: historyErrorMessage,
    )
}
