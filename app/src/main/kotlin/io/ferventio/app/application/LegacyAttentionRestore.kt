package io.ferventio.app.application

import io.ferventio.app.domain.AttentionEntry
import io.ferventio.app.domain.ChannelAttention
import io.ferventio.app.domain.ChatChannel

internal data class LiveAttentionUpdate(val entry: AttentionEntry, val unreadDelta: Int)

internal fun reconcileLiveAttention(
    incoming: AttentionEntry,
    entries: List<AttentionEntry>,
): LiveAttentionUpdate {
    val existing = entries.firstOrNull { it.messageId == incoming.messageId }
        ?: return LiveAttentionUpdate(incoming, if (incoming.isRead) 0 else 1)
    val merged = incoming.copy(
        isRead = existing.isRead || incoming.isRead,
        isDirectMention = existing.isDirectMention || incoming.isDirectMention,
        isHighlight = existing.isHighlight || incoming.isHighlight,
    )
    return LiveAttentionUpdate(merged, if (!existing.isRead && merged.isRead) -1 else 0)
}

internal fun remapLegacyAttentionEntries(
    entries: List<AttentionEntry>,
    channels: List<ChatChannel>,
): List<AttentionEntry> {
    if (entries.isEmpty() || channels.isEmpty()) return entries

    val channelsById = HashMap<String, ChatChannel>(channels.size)
    val channelsByLogin = HashMap<String, ChatChannel>(channels.size)
    channels.forEach { channel ->
        channelsById[channel.id] = channel
        channelsByLogin[channel.login.lowercase()] = channel
    }

    var updated: MutableList<AttentionEntry>? = null
    for (index in entries.indices) {
        val current = entries[index]
        val channel = channelsById[current.channelId]
            ?: channelsByLogin[current.channelLogin.lowercase()]
            ?: continue
        if (channel.id == current.channelId) continue

        val target = updated ?: entries.toMutableList().also { updated = it }
        target[index] = current.copy(channelId = channel.id)
    }
    return updated ?: entries
}

internal data class LegacyAttentionSummary(
    val channelAttention: Map<String, ChannelAttention>,
    val unreadCount: Int,
)

internal fun summarizeLegacyAttention(
    entries: List<AttentionEntry>,
    maxCount: Int,
): LegacyAttentionSummary {
    if (entries.isEmpty()) {
        return LegacyAttentionSummary(
            channelAttention = emptyMap(),
            unreadCount = 0,
        )
    }

    data class MutableChannelSummary(
        var count: Int = 0,
        var firstTimestampMillis: Long = Long.MAX_VALUE,
        var firstMessageId: String? = null,
    )

    val byChannel = linkedMapOf<String, MutableChannelSummary>()
    var unreadCount = 0
    entries.forEach { entry ->
        if (entry.isRead) return@forEach
        unreadCount += 1
        val summary = byChannel.getOrPut(entry.channelId) { MutableChannelSummary() }
        if (summary.count < maxCount) {
            summary.count += 1
        }
        if (entry.timestampMillis < summary.firstTimestampMillis) {
            summary.firstTimestampMillis = entry.timestampMillis
            summary.firstMessageId = entry.messageId
        }
    }

    return LegacyAttentionSummary(
        channelAttention = byChannel.mapValues { (_, summary) ->
            ChannelAttention(
                unreadCount = summary.count,
                mentionCount = summary.count,
                firstUnreadMessageId = summary.firstMessageId,
            )
        },
        unreadCount = unreadCount,
    )
}

internal fun mergeLegacyChannelAttention(
    existing: Map<String, ChannelAttention>,
    restored: Map<String, ChannelAttention>,
): Map<String, ChannelAttention> {
    if (restored.isEmpty()) return existing

    var updated: MutableMap<String, ChannelAttention>? = null
    restored.forEach { (channelId, restoredAttention) ->
        val previous = existing[channelId]
        val merged = if (previous == null) {
            restoredAttention
        } else {
            previous.copy(
                unreadCount = maxOf(previous.unreadCount, restoredAttention.unreadCount),
                mentionCount = maxOf(previous.mentionCount, restoredAttention.mentionCount),
                firstUnreadMessageId =
                    previous.firstUnreadMessageId ?: restoredAttention.firstUnreadMessageId,
            )
        }
        if (previous == merged) return@forEach

        val target = updated ?: LinkedHashMap(existing).also { updated = it }
        target[channelId] = merged
    }
    return updated ?: existing
}
