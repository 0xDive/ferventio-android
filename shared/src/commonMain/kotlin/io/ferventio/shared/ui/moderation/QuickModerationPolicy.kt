package io.ferventio.shared.ui.moderation

import io.ferventio.app.domain.ChatMessage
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

internal fun moderationTargets(
    message: ChatMessage,
    ownUserId: String?,
    canModerate: Boolean,
): QuickModerationAvailability {
    val broadcaster = message.userId == message.channelId || message.badges.any { badge -> badge.setId == "broadcaster" }
    return QuickModerationAvailability(
        canBan = canModerate &&
            !message.isDeleted &&
            !message.isSystem &&
            message.userId.isNotBlank() &&
            message.userId != ownUserId &&
            !broadcaster,
        canDelete = canModerate &&
            !message.isDeleted &&
            !message.isSystem &&
            message.id.isNotBlank() &&
            !(message.serverMessageId ?: message.id).startsWith("local-"),
    )
}
