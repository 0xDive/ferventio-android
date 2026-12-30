package io.ferventio.app.domain

data class ReplyLink(val id: String, val parentId: String?, val rootId: String?)

object ReplyThreadResolver {
    fun rootMessageId(message: ChatMessage): String =
        message.reply?.threadMessageId?.takeIf(String::isNotBlank)
            ?: message.reply?.parentMessageId?.takeIf(String::isNotBlank)
            ?: message.serverMessageId?.takeIf(String::isNotBlank) ?: message.id

    // Traverse both ways. A legacy nested reply may only know its immediate parent.
    fun connectedIds(
        target: ChatMessage,
        messages: List<ChatMessage>,
        storedLinks: List<ReplyLink> = emptyList(),
    ): Set<String> {
        val edges = mutableMapOf<String, MutableList<String>>()
        fun connect(id: String, other: String?) {
            if (other.isNullOrBlank() || id.isBlank() || id == other) return
            edges.getOrPut(id) { mutableListOf() }.add(other)
            edges.getOrPut(other) { mutableListOf() }.add(id)
        }
        fun add(message: ChatMessage) {
            if (message.channelId != target.channelId) return
            connect(message.id, message.serverMessageId)
            connect(message.id, message.reply?.parentMessageId)
            connect(message.id, message.reply?.threadMessageId)
        }
        add(target)
        messages.forEach(::add)
        storedLinks.forEach {
            connect(it.id, it.parentId)
            connect(it.id, it.rootId)
        }
        val seen = mutableSetOf<String>()
        val pending = ArrayDeque<String>()
        pending.add(target.id)
        while (pending.isNotEmpty()) {
            val id = pending.removeFirst()
            if (seen.add(id)) pending.addAll(edges[id].orEmpty())
        }
        return seen
    }

    fun resolve(target: ChatMessage, messages: List<ChatMessage>): List<ChatMessage> {
        val ids = connectedIds(target, messages)
        val rows = mutableMapOf<String, ChatMessage>()
        val aliases = messages.mapNotNull { m ->
            m.serverMessageId?.takeIf { it.isNotBlank() && m.channelId == target.channelId }?.let { m.id to it }
        }.toMap()
        for (row in messages) {
            if (row.channelId != target.channelId || row.id !in ids) continue
            val key = aliases[row.id] ?: row.id
            if (rows[key]?.isDeleted != true) rows[key] = row
        }
        return rows.values.sortedWith(compareBy(ChatMessage::timestampMillis, ChatMessage::id))
    }
}
