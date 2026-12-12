package io.ferventio.shared.push

/** Test the recipient's role in the event channel, never the actor's role. */
object ModerationPushPolicy {
    fun requiresRole(type: String?, destination: String?): Boolean =
        destination?.trim().equals("moderation", ignoreCase = true) ||
            when (type?.trim()?.lowercase()) {
                "automod_hold", "moderation_action", "ban", "timeout" -> true
                else -> false
            }

    fun canReceive(
        channelId: String?,
        userId: String?,
        channels: Collection<String>,
        moderatedChannels: Collection<String>,
    ): Boolean = !userId.isNullOrBlank() && !channelId.isNullOrBlank() &&
        channelId in channels && (channelId == userId || channelId in moderatedChannels)
}
