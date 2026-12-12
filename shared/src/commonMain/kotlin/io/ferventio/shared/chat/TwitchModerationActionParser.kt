package io.ferventio.shared.chat

import io.ferventio.app.domain.RemoteModerationAction
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlin.time.Instant

object TwitchModerationActionParser {
    fun parse(
        event: JsonObject,
        timestamp: String,
        eventSubMessageId: String,
    ): RemoteModerationAction {
        val action = event.string("action").orEmpty()
        val details = event[action] as? JsonObject ?: JsonObject(emptyMap())
        return RemoteModerationAction(
            id = eventSubMessageId.ifBlank { "$action:${event.string("broadcaster_user_id")}:$timestamp" },
            channelId = event.string("broadcaster_user_id").orEmpty(),
            channelLogin = event.string("broadcaster_user_login").orEmpty(),
            channelName = event.string("broadcaster_user_name")
                ?: event.string("broadcaster_user_login").orEmpty(),
            moderatorId = event.string("moderator_user_id").orEmpty(),
            moderatorLogin = event.string("moderator_user_login").orEmpty(),
            moderatorName = event.string("moderator_user_name")
                ?: event.string("moderator_user_login").orEmpty(),
            action = action,
            targetUserId = details.string("user_id") ?: details.string("target_user_id"),
            targetUserLogin = details.string("user_login") ?: details.string("target_user_login"),
            targetUserName = details.string("user_name") ?: details.string("target_user_name"),
            messageId = details.string("message_id"),
            reason = details.string("reason"),
            durationSeconds = moderationDurationSeconds(action, details, timestamp),
            createdAt = timestamp,
        )
    }

    private fun moderationDurationSeconds(
        action: String,
        details: JsonObject,
        timestamp: String,
    ): Int? {
        details.int("duration_seconds")?.let { return it }
        details.int("duration")?.let { return it }
        details.int("wait_time_seconds")?.let { return it }
        details.int("follow_duration_minutes")?.let { return it * 60 }
        if (action == "timeout" || action == "shared_chat_timeout") {
            val expiresAt = details.string("expires_at") ?: return null
            return runCatching {
                val started = Instant.parse(timestamp)
                val expires = Instant.parse(expiresAt)
                (expires - started).inWholeSeconds
                    .coerceAtLeast(0L)
                    .coerceAtMost(Int.MAX_VALUE.toLong())
                    .toInt()
            }.getOrNull()
        }
        return null
    }

    private fun JsonObject.string(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.int(key: String) = (this[key] as? JsonPrimitive)?.intOrNull
}
