package io.ferventio.app.push

internal fun PushNotificationPayload.deliveryKey(): String? {
    val message = messageId?.trim()?.takeIf(String::isNotEmpty)
    val kind = type.trim().lowercase()
    val group = when (kind) {
        "reply", "mention", "highlight", "selected_user" -> "chat"
        "automod_hold" -> "automod_hold"
        else -> null
    }
    val channel = channelId?.trim()?.takeIf(String::isNotEmpty)
        ?: channelLogin.orEmpty().trim().removePrefix("#").lowercase()
    if (message != null && group != null) return "$group:$channel:$message"
    val event = eventId?.trim()?.takeIf(String::isNotEmpty)
    if (event != null) return "event:$event"
    return message?.let { "message:$kind:$channel:$it" }
}

internal fun PushSocketServerMessage.notificationPayload(): PushNotificationPayload? {
    val content = payload ?: return null
    return if (content.eventId.isNullOrBlank()) content.copy(eventId = eventId) else content
}

// A sound-only rule may fire before a server notification. Still show the card, silently.
internal class NotificationDelivery(
    recent: List<String> = emptyList(),
    private val save: (List<String>) -> Unit = {},
) {
    private val shown = recent.toCollection(linkedSetOf())
    private val sounded = linkedSetOf<String>()

    @Synchronized
    fun show(payload: PushNotificationPayload, post: (PushNotificationPayload) -> Boolean) {
        val key = payload.deliveryKey()
        if (key == null) {
            post(payload)
            return
        }
        if (key in shown) return
        if (post(if (key in sounded) payload.copy(silent = true) else payload)) {
            shown.remember(key)
            save(shown.toList())
        }
    }

    @Synchronized
    fun playSound(payload: PushNotificationPayload, play: () -> Unit) {
        val key = payload.deliveryKey()
        if (key in shown || key in sounded) return
        play()
        if (key != null) sounded.remember(key)
    }

    private fun LinkedHashSet<String>.remember(key: String) {
        add(key)
        if (size > 128) remove(first())
    }
}
