package io.ferventio.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ferventio.app.R
import io.ferventio.app.domain.*
import kotlinx.coroutines.CancellationException

internal typealias LoadThread = suspend (ChatMessage) -> List<ChatMessage>

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReplyThreadSheet(
    target: ChatMessage,
    messages: List<ChatMessage>,
    strings: AppResourceStrings,
    load: LoadThread?,
    ignores: List<IgnoreRule>,
    onDismiss: () -> Unit,
    onNavigate: (ChatMessage) -> Unit,
    onReply: ((ChatMessage) -> Unit)?,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp)) {
            ReplyThreadContent(target, messages, strings, load, ignores, onDismiss, onNavigate, onReply)
        }
    }
}

@Composable
internal fun ReplyThreadContent(
    target: ChatMessage,
    live: List<ChatMessage>,
    strings: AppResourceStrings,
    load: LoadThread?,
    ignores: List<IgnoreRule>,
    onDismiss: () -> Unit,
    onNavigate: ((ChatMessage) -> Unit)? = null,
    onReply: ((ChatMessage) -> Unit)? = null,
    hiddenIds: Set<String> = emptySet(),
) = key(target.channelId, target.id, load != null) {
    var failed by remember { mutableStateOf(false) }
    val stored by produceState<List<ChatMessage>?>(null) {
        value = try {
            load?.invoke(target).orEmpty()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
            emptyList()
        }
    }
    val rules = remember(ignores) { MessageRuleEvaluator.compile(emptyList(), ignores, null) }
    val thread = remember(stored, live, rules, hiddenIds) {
        ReplyThreadResolver.resolve(target, listOf(target) + stored.orEmpty() + live).filter {
            !it.isSystem && !it.isDeleted && it.historyId !in hiddenIds && !rules.evaluate(it).isIgnored
        }
    }
    val byId = remember(thread) {
        buildMap {
            thread.forEach { put(it.id, it); put(it.historyId, it) }
        }
    }
    val participants = thread.distinctBy { it.userId.ifBlank { it.userLogin } }.size
    val inline = onNavigate == null
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (inline) IconButton(onClick = onDismiss) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.string(R.string.thread_back))
        } else Icon(Icons.Default.Forum, null, Modifier.padding(end = 10.dp))
        Column(Modifier.weight(1f)) {
            VerbatimText(strings.string(R.string.chat_reply_thread_title),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            VerbatimText(strings.quantity(R.plurals.history_messages, thread.size, thread.size) + " · " +
                strings.quantity(R.plurals.thread_participants, participants, participants),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!inline) IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, localizedString("Закрыть"))
        }
    }
    if (stored == null) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (failed || (stored != null && thread.none { it.reply == null })) {
        VerbatimText(strings.string(if (failed) R.string.history_local_error else R.string.thread_missing),
            Modifier.padding(vertical = 4.dp), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val list = rememberLazyListState()
    LaunchedEffect(stored != null) {
        val index = thread.indexOfFirst { it.historyId == target.historyId }
        if (index > 0) {
            withFrameNanos { }
            if (list.layoutInfo.visibleItemsInfo.none { it.index == index && it.offset + it.size <= list.layoutInfo.viewportEndOffset }) {
                list.scrollToItem(index, -list.layoutInfo.viewportSize.height / 3)
            }
        }
    }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = if (inline) 320.dp else 520.dp).testTag("reply-thread"),
        state = list, contentPadding = PaddingValues(vertical = 6.dp)) {
        items(thread, key = { it.historyId }) { message ->
            val parent = message.reply?.parentMessageId?.let(byId::get)
            val selected = message.historyId == target.historyId
            val navigate = if (onNavigate != null) Modifier.clickable { onNavigate(message) } else Modifier
            Surface(Modifier.fillMaxWidth().then(navigate),
                color = if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                shape = MaterialTheme.shapes.medium) {
                Row(Modifier.padding(start = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(vertical = 7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VerbatimText(message.userDisplayName.ifBlank { message.userLogin },
                                Modifier.weight(1f, fill = false), fontWeight = FontWeight.SemiBold,
                                color = twitchUserColor(message.color, message.userId),
                                maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                            if (parent != null) VerbatimText(" → " + parent.userDisplayName.ifBlank { parent.userLogin },
                                Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            VerbatimText(formatChatTimestamp(message.timestampMillis), Modifier.padding(start = 8.dp),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        VerbatimText(message.text, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (onReply != null && message.outgoingState != OutgoingMessageState.SENDING &&
                        message.outgoingState != OutgoingMessageState.FAILED) {
                        IconButton(onClick = { onReply(message) }) {
                            Icon(Icons.AutoMirrored.Filled.Reply, strings.string(R.string.thread_reply, message.userLogin),
                                Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }
}
