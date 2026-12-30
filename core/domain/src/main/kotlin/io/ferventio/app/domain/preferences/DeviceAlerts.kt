package io.ferventio.app.domain

/** Local to this device. Hours follow its current time zone. */
data class DeviceAlerts(
    val favoritesOnly: Boolean = false,
    val quietEnabled: Boolean = false,
    val startMinute: Int = 22 * 60,
    val endMinute: Int = 8 * 60,
) {
    fun isQuietAt(minute: Int): Boolean = quietEnabled && when {
        startMinute < endMinute -> minute in startMinute until endMinute
        startMinute > endMinute -> minute >= startMinute || minute < endMinute
        else -> true
    }

    fun allowsStream(channelId: String?, pinned: Collection<String>): Boolean =
        !favoritesOnly || channelId in pinned
}
