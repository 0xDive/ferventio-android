package io.ferventio.app.ui

import androidx.compose.runtime.Composable
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.ConfirmedModerationCommand
import io.ferventio.app.domain.FerventioUiState
import io.ferventio.app.domain.InteractiveChatOverlayState
import io.ferventio.app.domain.NukeExecutionPlan
import io.ferventio.app.domain.PollDraft
import io.ferventio.app.domain.PredictionDraft
import io.ferventio.app.domain.ThirdPartyEmoteAsset

/**
 * Default chat-content entry point for callers that do not provide custom composer-leading UI.
 * Keeps creation actions beside the composer without coupling workspace/pager code to menu details.
 */
@Composable
internal fun ChannelChatContent(
    onAuthenticate: () -> Unit,
    state: FerventioUiState,
    channelId: String,
    interactiveChatState: InteractiveChatOverlayState = InteractiveChatOverlayState(),
    onSend: (String, String?) -> Boolean,
    onExecuteNuke: (NukeExecutionPlan) -> Unit = {},
    onExecuteModerationCommand: (ConfirmedModerationCommand) -> Unit = {},
    onCreatePoll: (PollDraft) -> Unit = {},
    onCreatePrediction: (PredictionDraft) -> Unit = {},
    onEndPoll: (String, Boolean) -> Unit = { _, _ -> },
    onLockPrediction: (String) -> Unit = {},
    onCancelPrediction: (String) -> Unit = {},
    onResolvePrediction: (String, String) -> Unit = { _, _ -> },
    onRecoverInteractiveMutation: () -> Unit = {},
    onDraftChange: (String) -> Unit = {},
    onRetryMessage: (ChatMessage) -> Unit = {},
    onDeleteMessage: (ChatMessage) -> Unit = {},
    onQuickBan: (ChatMessage) -> Unit = {},
    onQuickTimeout: (ChatMessage, Int) -> Unit = { _, _ -> },
    onPinMessage: (ChatMessage) -> Unit = {},
    onUnpinMessage: (String, String) -> Unit = { _, _ -> },
    onRefreshPinnedMessage: (String) -> Unit = {},
    onAutoModDecision: (String, Boolean) -> Unit = { _, _ -> },
    onEmotesUsed: (List<ThirdPartyEmoteAsset>) -> Unit = {},
    onToggleFavoriteEmote: (ThirdPartyEmoteAsset) -> Unit = {},
    onOpenUser: (ChatMessage) -> Unit,
    onScrollPositionChanged: (String, String?, Int, Int, Boolean) -> Unit,
    onLoadOlderHistory: () -> Unit = {},
    loadThread: LoadThread? = null,
    onOpenStoredMessage: (ChatMessage) -> Unit = {},
    onUserInteraction: () -> Unit,
    filterQuery: String = "",
    unreadCount: Int = 0,
    navigationTargetMessageId: String? = null,
    onNavigationConsumed: (String) -> Unit = {},
    onReplyTargetChange: (ChatMessage?) -> Unit = {},
    onMarkRead: () -> Unit = {},
    isReadActive: Boolean = true,
    onHorizontalGestureLockChanged: (Boolean) -> Unit = {},
    repeatCollapseEnabled: Boolean? = null,
    instanceKey: String = channelId,
) {
    ChannelChatContent(
        onAuthenticate = onAuthenticate,
        state = state,
        channelId = channelId,
        interactiveChatState = interactiveChatState,
        onSend = onSend,
        onExecuteNuke = onExecuteNuke,
        onExecuteModerationCommand = onExecuteModerationCommand,
        onCreatePoll = onCreatePoll,
        onCreatePrediction = onCreatePrediction,
        onEndPoll = onEndPoll,
        onLockPrediction = onLockPrediction,
        onCancelPrediction = onCancelPrediction,
        onResolvePrediction = onResolvePrediction,
        onRecoverInteractiveMutation = onRecoverInteractiveMutation,
        onDraftChange = onDraftChange,
        onRetryMessage = onRetryMessage,
        onDeleteMessage = onDeleteMessage,
        onQuickBan = onQuickBan,
        onQuickTimeout = onQuickTimeout,
        onPinMessage = onPinMessage,
        onUnpinMessage = onUnpinMessage,
        onRefreshPinnedMessage = onRefreshPinnedMessage,
        onAutoModDecision = onAutoModDecision,
        onEmotesUsed = onEmotesUsed,
        onToggleFavoriteEmote = onToggleFavoriteEmote,
        onOpenUser = onOpenUser,
        onScrollPositionChanged = onScrollPositionChanged,
        onLoadOlderHistory = onLoadOlderHistory,
        loadThread = loadThread,
        onOpenStoredMessage = onOpenStoredMessage,
        onUserInteraction = onUserInteraction,
        filterQuery = filterQuery,
        unreadCount = unreadCount,
        navigationTargetMessageId = navigationTargetMessageId,
        onNavigationConsumed = onNavigationConsumed,
        onReplyTargetChange = onReplyTargetChange,
        onMarkRead = onMarkRead,
        isReadActive = isReadActive,
        onHorizontalGestureLockChanged = onHorizontalGestureLockChanged,
        repeatCollapseEnabled = repeatCollapseEnabled,
        composerLeadingContent = {
            InteractiveChatCreationMenu(
                state = state,
                channelId = channelId,
                interactiveChatState = interactiveChatState,
                onCreatePoll = onCreatePoll,
                onCreatePrediction = onCreatePrediction,
            )
        },
        instanceKey = instanceKey,
    )
}
