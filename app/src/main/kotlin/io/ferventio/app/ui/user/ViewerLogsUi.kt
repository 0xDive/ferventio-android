package io.ferventio.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ferventio.app.R
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.MessageRuleEvaluator
import io.ferventio.app.domain.OutgoingMessageState
import io.ferventio.app.domain.searchWithLayoutFallback
import io.ferventio.app.twitch.*
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class DisplayEntry(val entry: HistoryEntry, val label: String?, val body: String)

private fun AppResourceStrings.displayEntry(entry: HistoryEntry, showDeleted: Boolean): DisplayEntry {
    val row = entry.row
    val label = when (row.kind) {
        LogKind.CHAT -> null
        LogKind.DELETED -> string(R.string.logs_deleted)
        LogKind.ACTION -> string(R.string.logs_action)
        LogKind.AUTOMOD -> string(R.string.logs_caught, autoModStatus(row.detail))
        LogKind.BAN -> string(R.string.logs_ban)
        LogKind.TIMEOUT -> string(R.string.logs_timeout, row.detail.toIntOrNull() ?: 0)
        LogKind.REMOVAL -> string(R.string.logs_deletion)
    }
    val body = when {
        row.kind == LogKind.DELETED && !showDeleted -> string(R.string.logs_hidden)
        row.kind == LogKind.ACTION -> moderationDescription(row.text)
        else -> row.text
    }
    return DisplayEntry(entry, label, body)
}

@Composable
internal fun ViewerHistoryList(
    history: ViewerHistory,
    recent: List<ChatMessage>,
    listState: LazyListState,
    strings: AppResourceStrings,
    showDeleted: Boolean,
    showTimestamp: Boolean,
    chat: ViewerChat,
    messageContent: @Composable (HistoryEntry, (() -> Unit)?) -> Unit,
) = key(history) {
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var moderationOnly by remember { mutableStateOf(false) }
    val zone = remember { ZoneId.systemDefault() }
    var activityOpen by remember { mutableStateOf(false) }
    var day by remember { mutableStateOf<LocalDate?>(null) }
    var loadLocal by remember { mutableStateOf(false) }
    var localFailed by remember { mutableStateOf(false) }
    val local by produceState<List<ChatMessage>?>(null, loadLocal, chat.loadViewer != null) {
        if (loadLocal) {
            value = try {
                chat.loadViewer?.invoke().orEmpty().filter {
                    it.channelId == chat.channelId && it.userId == chat.viewerId && !it.isSystem
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                localFailed = true
                emptyList()
            }
        }
    }
    val extra = remember(local, chat.ignores) {
        val rules = MessageRuleEvaluator.compile(emptyList(), chat.ignores, null)
        local.orEmpty().filterNot { rules.evaluate(it).isIgnored }
    }
    val entries = remember(recent, history.rows, extra) { viewerHistoryEntries(extra + recent, history.rows) }
    val rows = remember(entries, strings, showDeleted) { entries.map { strings.displayEntry(it, showDeleted) } }
    val dated = remember(rows, day) { if (day == null) rows else rows.filter { it.entry.day(zone) == day } }
    val count = remember(dated) { dated.count { it.label != null } }
    val (visible, term) = remember(dated, query, moderationOnly) {
        val candidates = if (moderationOnly) dated.filter { it.label != null } else dated
        var match = query.trim()
        val results = if (match.isEmpty()) candidates else searchWithLayoutFallback(match) { text ->
            match = text
            candidates.filter { it.body.contains(text, true) || it.label?.contains(text, true) == true }
        }
        results to match
    }
    val date = remember { DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(zone) }
    val clock = remember { DateTimeFormatter.ofPattern("HH:mm").withZone(zone) }
    val selectedId = history.selectedId
    val selected = selectedId?.let { id -> visible.firstOrNull { it.entry.row.id == id && it.label == null } }
    LaunchedEffect(selected) {
        if (selected == null) {
            history.selectedId = null
            history.threadOpen = false
        }
    }
    val focusManager = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(searching) { if (searching) focus.requestFocus() }
    val closeSearch = { query = ""; searching = false }
    val backFromThread = {
        history.threadOpen = false
        history.selectedId = null
    }
    BackHandler(enabled = searching || selected != null || activityOpen || day != null) {
        when {
            history.threadOpen -> backFromThread()
            selected != null -> history.selectedId = null
            activityOpen -> activityOpen = false
            searching -> closeSearch()
            else -> day = null
        }
    }
    LaunchedEffect(query, moderationOnly, day) { listState.scrollToItem(0) }
    LaunchedEffect(listState, history) {
        snapshotFlow {
            history.selectedId == null && !activityOpen && day == null && listState.canScrollBackward && !listState.canScrollForward &&
                listState.layoutInfo.visibleItemsInfo.lastOrNull()?.key == "older"
        }.collect { atTop -> if (atTop && history.canLoadOlder) history.older() }
    }
    val bringIntoView = remember { BringIntoViewRequester() }
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(searching, imeBottom, visible.size, selectedId, activityOpen, day) {
        if (searching || selected != null || activityOpen || day != null) {
            withFrameNanos { }
            bringIntoView.bringIntoView()
        }
    }
    Column(Modifier.fillMaxWidth().bringIntoViewRequester(bringIntoView)) {
        if (activityOpen) {
            ViewerActivity(entries, zone, history, strings, day, local == null, localFailed,
                back = { activityOpen = false },
                select = { day = it; activityOpen = false })
            return@Column
        }
        if (selected != null) {
            key(selectedId) {
                val hidden = remember(rows) {
                    buildSet {
                        for (item in rows) {
                            if (item.label != null) add(item.entry.row.id)
                            if (item.entry.row.kind == LogKind.REMOVAL) add(item.entry.row.detail)
                        }
                    }
                }
                val threadMessages = remember(entries, chat.live) { entries.mapNotNull { it.message } + chat.live }
                val message = selected.entry.message
                if (history.threadOpen && message != null) {
                    ReplyThreadContent(message, threadMessages, strings, chat.loadThread, chat.ignores,
                        onDismiss = backFromThread, hiddenIds = hidden)
                } else {
                    ViewerMessageContext(selected.entry, chat, threadMessages, hidden, strings, date, clock,
                        { history.selectedId = null }, messageContent)
                }
            }
            return@Column
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (searching) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(160) }, singleLine = true,
                    modifier = Modifier.weight(1f).focusRequester(focus).testTag("viewer-log-query"),
                    placeholder = { VerbatimText(strings.string(R.string.logs_search)) },
                    shape = MaterialTheme.shapes.large,
                    suffix = { VerbatimText(visible.size.toString()) },
                    trailingIcon = {
                        IconButton(onClick = closeSearch) {
                            Icon(Icons.Default.Close, strings.string(R.string.logs_close_search))
                        }
                    },
                )
            } else {
                Column(Modifier.weight(1f)) {
                    LocalizedText("Последние сообщения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val status = when (history.error) {
                        HistoryError.UNAVAILABLE -> strings.string(R.string.logs_unavailable)
                        HistoryError.MOD_ACCESS -> strings.string(R.string.logs_access)
                        HistoryError.PRIVATE -> strings.string(R.string.logs_private)
                        null -> when {
                            moderationOnly -> strings.string(R.string.logs_events, visible.size)
                            history.loading -> strings.string(R.string.chat_preview_loading)
                            else -> null
                        }
                    }
                    if (status != null) VerbatimText(status,
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (history.loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                if (history.error == HistoryError.UNAVAILABLE) IconButton(onClick = history::retry) {
                    Icon(Icons.Default.Refresh, strings.string(R.string.chat_preview_retry))
                }
                IconButton(onClick = { searching = true }) {
                    Icon(Icons.Default.Search, strings.string(R.string.logs_search))
                }
            }
            IconButton(onClick = {
                focusManager.clearFocus(force = true)
                loadLocal = true
                activityOpen = true
            }) {
                Icon(Icons.Default.DateRange, strings.string(R.string.activity_title))
            }
            if (count > 0 || moderationOnly) {
                FilledTonalIconToggleButton(
                    checked = moderationOnly, onCheckedChange = { moderationOnly = it },
                    colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer) { VerbatimText(count.toString()) } }) {
                        Icon(Icons.Default.Gavel, strings.string(R.string.logs_filter))
                    }
                }
            }
        }
        day?.let { active ->
            InputChip(selected = true, onClick = { day = null },
                label = { VerbatimText(date.format(active) + " · " + visible.size) },
                trailingIcon = { Icon(Icons.Default.Close, strings.string(R.string.activity_clear), Modifier.size(16.dp)) })
        }
        Surface(Modifier.fillMaxWidth().padding(top = 4.dp), shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow) {
            if (visible.isEmpty() && (day != null || !history.canLoadOlder)) {
                VerbatimText(strings.string(when {
                    history.loading -> R.string.chat_preview_loading
                    day != null -> R.string.activity_empty
                    rows.isEmpty() -> R.string.logs_empty
                    else -> R.string.logs_no_matches
                }), Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(
                    state = listState, reverseLayout = true,
                    modifier = Modifier.fillMaxWidth().heightIn(max = if (searching) 224.dp else 320.dp).testTag("viewer-history"),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                ) {
                    itemsIndexed(visible, key = { _, item -> item.entry.row.id }) { index, item ->
                        val entry = item.entry
                        val instant = Instant.ofEpochMilli(entry.row.time)
                        val older = visible.getOrNull(index + 1)?.entry?.row
                        Column {
                            if (day == null && (older == null || date.format(instant) != date.format(Instant.ofEpochMilli(older.time)))) {
                                VerbatimText(date.format(instant), Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val select: (() -> Unit)? = if (item.label == null) {
                                {
                                    focusManager.clearFocus(force = true)
                                    history.selectedId = entry.row.id
                                }
                            } else null
                            HistoryRow(item, term, if (showTimestamp) clock.format(instant) else null,
                                strings.string(R.string.logs_open_context), select, messageContent)
                        }
                    }
                    if (day == null && (history.canLoadOlder || history.loading)) item(key = "older") {
                        if (history.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        else TextButton(onClick = history::older, modifier = Modifier.fillMaxWidth()) {
                            VerbatimText(strings.string(R.string.logs_older))
                        }
                    }
                    if (visible.isEmpty() && !history.loading) item {
                        VerbatimText(strings.string(R.string.logs_no_matches), Modifier.padding(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    item: DisplayEntry,
    term: String,
    timestamp: String?,
    openLabel: String,
    select: (() -> Unit)?,
    messageContent: @Composable (HistoryEntry, (() -> Unit)?) -> Unit,
) {
    val action = if (select != null) Modifier.clickable(onClickLabel = openLabel, onClick = select) else Modifier
    Row(Modifier.fillMaxWidth().then(action), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (item.label == null && term.isEmpty()) {
                messageContent(item.entry, select)
            } else {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                    if (timestamp != null) VerbatimText(timestamp,
                        Modifier.padding(top = 2.dp, end = 8.dp), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f)) {
                        if (item.label != null) VerbatimText(highlightLogText(item.label, term),
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.body.isNotBlank()) {
                            val body = highlightLogText(item.body, term)
                            if (select == null) SelectionContainer { VerbatimText(body, style = MaterialTheme.typography.bodyMedium) }
                            else VerbatimText(body, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        if (select != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ViewerMessageContext(
    entry: HistoryEntry,
    chat: ViewerChat,
    threadMessages: List<ChatMessage>,
    hidden: Set<String>,
    strings: AppResourceStrings,
    date: DateTimeFormatter,
    clock: DateTimeFormatter,
    onBack: () -> Unit,
    messageContent: @Composable (HistoryEntry, (() -> Unit)?) -> Unit,
) {
    val id = entry.row.id
    val load = chat.loadStored
    val localId = entry.message?.id ?: id
    val stored by produceState<List<ChatMessage>?>(null, localId, load != null) {
        value = load?.invoke(localId).orEmpty()
    }
    val rules = remember(chat.ignores) { MessageRuleEvaluator.compile(emptyList(), chat.ignores, null) }
    val messages = remember(chat.live, stored, hidden, rules) {
        viewerConversation(chat.channelId, chat.viewerId, id, chat.live, stored.orEmpty(), hidden, rules)
    }
    val target = messages?.firstOrNull { it.historyId == id }
    var inThread by remember { mutableStateOf(false) }
    val threadTarget = target ?: entry.message
    if (inThread && threadTarget != null && messages != null) {
        BackHandler { inThread = false }
        ReplyThreadContent(threadTarget, threadMessages, strings, chat.loadThread, chat.ignores,
            onDismiss = { inThread = false }, hiddenIds = hidden)
        return
    }
    val time = Instant.ofEpochMilli(entry.row.time)
    val available = stored != null && messages != null
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.string(R.string.logs_back_context))
        }
        Column(Modifier.weight(1f)) {
            VerbatimText(strings.string(R.string.logs_context), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            VerbatimText(date.format(time) + " · " + clock.format(time), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (available) {
            if (threadTarget != null) IconButton(onClick = { inThread = true }) {
                Icon(Icons.Default.Forum, strings.string(R.string.logs_open_reply_thread))
            }
            var copied by remember { mutableStateOf(false) }
            LaunchedEffect(copied) {
                if (copied) {
                    kotlinx.coroutines.delay(1500)
                    copied = false
                }
            }
            IconButton(onClick = {
                chat.copy(target?.text ?: entry.row.text)
                copied = true
            }) {
                if (copied) Icon(Icons.Default.Check, strings.string(R.string.logs_copied))
                else Icon(Icons.Default.ContentCopy, strings.string(R.string.logs_copy))
            }
            if (chat.reply != null && target != null && target.id.isNotBlank() &&
                target.outgoingState != OutgoingMessageState.SENDING && target.outgoingState != OutgoingMessageState.FAILED) {
                IconButton(onClick = { chat.reply.invoke(target) }) {
                    Icon(Icons.AutoMirrored.Filled.Reply, strings.string(R.string.logs_reply))
                }
            }
        }
    }
    Surface(Modifier.fillMaxWidth().padding(top = 4.dp), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow) {
        when {
            stored == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            messages == null -> VerbatimText(strings.string(R.string.logs_hidden), Modifier.padding(12.dp))
            else -> {
                val state = androidx.compose.foundation.lazy.rememberLazyListState()
                val index = messages.indexOfFirst { it.historyId == id }
                LaunchedEffect(index) {
                    if (index > 0) {
                        withFrameNanos { }
                        if (state.layoutInfo.visibleItemsInfo.none { it.index == index && it.offset + it.size <= state.layoutInfo.viewportEndOffset }) {
                            state.scrollToItem(index, -state.layoutInfo.viewportSize.height / 3)
                        }
                    }
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp).testTag("viewer-context"),
                    state = state, contentPadding = PaddingValues(vertical = 6.dp)) {
                    if (messages.isEmpty()) item { messageContent(entry, null) }
                    itemsIndexed(messages, key = { _, message -> message.historyId }) { _, message ->
                        val row = ViewerLogRow(message.historyId, message.timestampMillis, message.text)
                        Box(Modifier.fillMaxWidth().then(if (row.id == id) Modifier.background(
                            MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.medium,
                        ) else Modifier).padding(horizontal = 4.dp, vertical = 2.dp)) {
                            messageContent(HistoryEntry(row, message.copy(reply = null)), null)
                        }
                    }
                    if (messages.size <= 1) item {
                        VerbatimText(strings.string(R.string.logs_no_context), Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun highlightLogText(text: String, term: String) = buildAnnotatedString {
    append(text)
    if (term.isNotBlank()) {
        val style = SpanStyle(background = MaterialTheme.colorScheme.inverseSurface,
            color = MaterialTheme.colorScheme.inverseOnSurface, fontWeight = FontWeight.Bold)
        var at = text.indexOf(term, ignoreCase = true)
        while (at >= 0) {
            addStyle(style, at, at + term.length)
            at = text.indexOf(term, at + term.length, ignoreCase = true)
        }
    }
}

private val actionText = Regex(
    """^(\S+) (timed out|untimed out|banned|unbanned|warned|deleted a message from) (\w+)(?: for (\d+) seconds?)?\.?(?: Reason: (.+))?$""",
    RegexOption.IGNORE_CASE,
)

private fun AppResourceStrings.moderationDescription(raw: String): String {
    val (actor, action, viewer, seconds, reason) = actionText.matchEntire(raw.trim())?.destructured ?: return raw
    val resource = when (action.lowercase()) {
        "timed out" -> if (seconds.isNotEmpty()) R.string.logs_timed_out else return raw
        "untimed out" -> R.string.logs_untimeout
        "banned" -> R.string.logs_banned
        "unbanned" -> R.string.logs_unbanned
        "warned" -> R.string.logs_warned
        else -> R.string.logs_removed
    }
    val description = string(resource, actor, viewer, seconds)
    return if (reason.isEmpty()) description else description + " · " + string(R.string.logs_reason, reason)
}

private fun AppResourceStrings.autoModStatus(value: String): String = when (value.substringBefore(" · ")) {
    "ALLOWED" -> value.replaceFirst("ALLOWED", string(R.string.logs_allowed))
    "DENIED" -> value.replaceFirst("DENIED", string(R.string.logs_denied))
    "PENDING" -> value.replaceFirst("PENDING", string(R.string.logs_pending))
    else -> value
}
