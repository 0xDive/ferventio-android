package io.ferventio.app.ui

import androidx.compose.runtime.*
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.MessageRuleEvaluator
import io.ferventio.app.domain.IgnoreRule
import io.ferventio.app.twitch.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class HistoryEntry(val row: ViewerLogRow, val message: ChatMessage? = null)

// Keep the local row (badges, emotes and reply context), but never undo a deletion.
internal fun viewerHistoryEntries(
    recent: List<ChatMessage>,
    logs: List<ViewerLogRow>,
): List<HistoryEntry> {
    val entries = linkedMapOf<String, HistoryEntry>()
    val removed = hashSetOf<String>()
    // Room may contain the outgoing local ID from before Twitch acknowledged the message.
    val aliases = recent.mapNotNull { m -> m.serverMessageId?.takeIf(String::isNotBlank)?.let { m.id to it } }.toMap()
    for (message in recent) {
        val id = aliases[message.id] ?: message.id
        if (message.isDeleted) removed += id
        entries[id] = HistoryEntry(ViewerLogRow(id, message.timestampMillis, message.text), message)
    }
    for (row in logs) {
        if (row.kind == LogKind.REMOVAL) removed += aliases[row.detail] ?: row.detail
        if (row.kind == LogKind.DELETED) removed += row.id
        val existing = entries[row.id]
        if (existing == null) entries[row.id] = HistoryEntry(row, row.message)
        else if (row.kind == LogKind.AUTOMOD) entries[row.id] = existing.copy(row = row)
    }
    return entries.values.map { entry ->
        val reply = entry.message?.reply
        when {
            entry.row.id in removed -> entry.copy(row = entry.row.copy(kind = LogKind.DELETED))
            reply != null && (aliases[reply.parentMessageId] ?: reply.parentMessageId) in removed ->
                entry.copy(message = entry.message.copy(reply = reply.copy(parentMessageBody = null)))
            else -> entry
        }
    }.sortedByDescending { it.row.time }
}

internal enum class HistoryError { UNAVAILABLE, MOD_ACCESS, PRIVATE }

@Stable
internal class ViewerHistory(
    moderator: Boolean,
    private val archive: Boolean,
) {
    var selectedId by mutableStateOf<String?>(null)
    var threadOpen by mutableStateOf(false)
    private var source = when {
        moderator -> LogSource.MODERATOR
        archive -> LogSource.ARCHIVE
        else -> null
    }
    var rows by mutableStateOf(emptyList<ViewerLogRow>())
        private set
    var error by mutableStateOf<HistoryError?>(null)
        private set
    var loading by mutableStateOf(source != null)
        private set
    private var cursor: String? = null
    private var hasNext = source != null
    var request by mutableIntStateOf(0)
        private set

    fun older() {
        if (loading || !hasNext) return
        loading = true
        request++
    }

    fun retry() {
        if (error == HistoryError.UNAVAILABLE) older()
    }

    val canLoadOlder: Boolean get() = hasNext && !loading && error == null

    suspend fun fetch(load: LoadViewerLogs) {
        if (!loading) return
        error = null
        try {
            while (true) {
                val current = source ?: return
                val page = try {
                    load(current, cursor)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    currentCoroutineContext().ensureActive()
                    if (current == LogSource.MODERATOR && archive && rows.isEmpty()) {
                        source = LogSource.ARCHIVE
                        cursor = null
                        continue
                    }
                    if (failure is LogAccessDenied) {
                        rows = emptyList()
                        error = if (current == LogSource.ARCHIVE) HistoryError.PRIVATE else HistoryError.MOD_ACCESS
                    } else error = HistoryError.UNAVAILABLE
                    return
                }
                currentCoroutineContext().ensureActive()
                if (current == LogSource.MODERATOR && archive && rows.isEmpty() && page.rows.isEmpty() && page.next == null) {
                    source = LogSource.ARCHIVE
                    cursor = null
                    continue
                }
                val merged = rows.associateByTo(linkedMapOf()) { it.id }
                for (row in page.rows) {
                    val previous = merged[row.id]
                    if (previous == null || row.kind == LogKind.DELETED ||
                        (row.kind == LogKind.AUTOMOD && previous.kind == LogKind.CHAT)
                    ) merged[row.id] = row
                }
                rows = merged.values.toList()
                hasNext = !page.next.isNullOrBlank() && page.next != cursor
                cursor = page.next
                return
            }
        } finally {
            loading = false
        }
    }
}

@Composable
internal fun rememberViewerHistory(
    accountId: String?,
    channelId: String,
    viewerId: String,
    canReadModLog: Boolean,
    useArchive: Boolean,
    load: LoadViewerLogs,
): ViewerHistory {
    val history = remember(accountId, channelId, viewerId, canReadModLog, useArchive) {
        ViewerHistory(canReadModLog, useArchive)
    }
    val currentLoad by rememberUpdatedState(load)
    // Keep requests scoped to the profile, even when its messages scroll out of composition.
    LaunchedEffect(history, history.request) { history.fetch(currentLoad) }
    return history
}

internal val ChatMessage.historyId: String get() = serverMessageId?.takeIf(String::isNotBlank) ?: id

internal class ViewerChat(
    val channelId: String,
    val viewerId: String,
    val live: List<ChatMessage>,
    val ignores: List<IgnoreRule>,
    val loadStored: (suspend (String) -> List<ChatMessage>)?,
    val loadThread: LoadThread?,
    val loadViewer: (suspend () -> List<ChatMessage>)?,
    val reply: ((ChatMessage) -> Unit)?,
    val copy: (String) -> Unit,
)

// Only join windows containing this exact message. A timestamp match can splice two unrelated conversations.
// An empty window means no local match. Null means the target itself is hidden.
internal fun viewerConversation(
    channelId: String,
    viewerId: String,
    targetId: String,
    live: List<ChatMessage>,
    stored: List<ChatMessage>,
    hiddenIds: Set<String>,
    rules: MessageRuleEvaluator,
): List<ChatMessage>? {
    fun window(messages: List<ChatMessage>): List<ChatMessage> {
        val index = messages.indexOfFirst {
            it.channelId == channelId && it.userId == viewerId && it.historyId == targetId
        }
        if (index < 0) return emptyList()
        return messages.subList(maxOf(index - 3, 0), minOf(messages.size, index + 4))
    }
    val candidates = (window(stored) + window(live)).filter { it.channelId == channelId }
    val deleted = candidates.filter { it.isDeleted }.mapTo(mutableSetOf()) { it.historyId }
    if (stored.isNotEmpty()) {
        // A stored window can overlap the live buffer even if its anchor has scrolled out.
        for (row in live) if (row.channelId == channelId && row.isDeleted) deleted += row.historyId
    }
    val visible = candidates.associateBy { it.historyId }.values.filter {
        it.historyId !in deleted && it.historyId !in hiddenIds && !it.isSystem &&
            !rules.evaluate(it).isIgnored
    }.sortedBy { it.timestampMillis }
    return window(visible).takeUnless { candidates.isNotEmpty() && it.isEmpty() }
}
