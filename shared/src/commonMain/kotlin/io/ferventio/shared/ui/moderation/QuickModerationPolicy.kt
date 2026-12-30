package io.ferventio.shared.ui.moderation

import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.OutgoingMessageState
import io.ferventio.shared.settings.SharedLocalUiPreferences

data class QuickModerationAvailability(
    val canBan: Boolean,
    val canDelete: Boolean,
)

/** Android 0.0.5 quick-moderation visibility and safety contract. */
fun quickModerationAvailability(
    message: ChatMessage,
    ownUserId: String?,
    canModerate: Boolean,
    preferences: SharedLocalUiPreferences,
): QuickModerationAvailability {
    val targets = moderationTargets(message, ownUserId, canModerate)
    return QuickModerationAvailability(
        canBan = preferences.showQuickBan && targets.canBan,
        canDelete = preferences.showQuickDelete && targets.canDelete,
    )
}

fun moderationTargets(
    message: ChatMessage,
    ownUserId: String?,
    canModerate: Boolean,
): QuickModerationAvailability {
    if (!canModerate || ownUserId.isNullOrBlank() || message.isDeleted || message.isSystem ||
        message.outgoingState == OutgoingMessageState.SENDING || message.outgoingState == OutgoingMessageState.FAILED
    ) return QuickModerationAvailability(false, false)
    val broadcaster = message.userId == message.channelId || message.badges.any { badge -> badge.setId == "broadcaster" }
    return QuickModerationAvailability(
        canBan = message.userId.isNotBlank() &&
            message.userId != ownUserId &&
            !broadcaster,
        canDelete = message.id.isNotBlank() &&
            !(message.serverMessageId?.takeIf(String::isNotBlank) ?: message.id).startsWith("local-"),
    )
}
