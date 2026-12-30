package io.ferventio.app.push

import io.ferventio.shared.push.PushNotificationPolicy

// Build the server projection without overwriting the user's saved per-channel rules.
internal fun restrictStreamAlerts(
    channels: List<String>,
    favorites: Set<String>,
    defaults: List<String>,
    overrides: Map<String, List<String>>,
): Map<String, List<String>> = overrides.toMutableMap().apply {
    for (id in channels) {
        if (id in favorites) continue
        val rules = overrides[id] ?: defaults
        if ("stream_online" in rules) {
            this[id] = (rules - "stream_online").ifEmpty { listOf(PushNotificationPolicy.BACKEND_DISABLED_RULE) }
        }
    }
}
