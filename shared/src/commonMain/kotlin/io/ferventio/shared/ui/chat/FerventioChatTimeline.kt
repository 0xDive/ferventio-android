package io.ferventio.shared.ui.chat

import coil3.compose.AsyncImage
import io.ferventio.shared.settings.SwipeAction
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import io.ferventio.app.domain.AutoModHeldMessage
import io.ferventio.app.domain.AutoModMessageStatus
import io.ferventio.app.domain.ChatBadge
import io.ferventio.app.domain.ChatBadgeAsset
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.ChatNameStyle
import io.ferventio.app.domain.ChatScrollPosition
import io.ferventio.app.domain.ChatRepeatCollapseConfig
import io.ferventio.app.domain.ChatRepeatCollapsePlan
import io.ferventio.app.domain.ChatRepeatCollapser
import io.ferventio.app.domain.ChatRepeatSummary
import io.ferventio.app.domain.CheermoteAsset
import io.ferventio.app.domain.ConnectionStatus
import io.ferventio.app.domain.IgnoreDisplayMode
import io.ferventio.app.domain.MessageDecoration
import io.ferventio.app.domain.MessageDensity
import io.ferventio.app.domain.OutgoingMessageState
import io.ferventio.app.domain.ThirdPartyEmoteAsset
import io.ferventio.shared.chat.ChatRuntimeStateHolder
import io.ferventio.shared.generated.resources.Res
import io.ferventio.shared.generated.resources.chat_jump_to_live
import io.ferventio.shared.generated.resources.chat_message_deleted
import io.ferventio.shared.generated.resources.chat_action_thread
import io.ferventio.shared.generated.resources.chat_replying_to
import io.ferventio.shared.generated.resources.chat_retry
import io.ferventio.shared.generated.resources.chat_send_failed
import io.ferventio.shared.generated.resources.chat_sending
import io.ferventio.shared.generated.resources.chat_status_connecting
import io.ferventio.shared.generated.resources.chat_status_creating_subscriptions
import io.ferventio.shared.generated.resources.chat_status_disconnected
import io.ferventio.shared.generated.resources.chat_status_failed
import io.ferventio.shared.generated.resources.chat_eventsub_transport_limit
import io.ferventio.shared.generated.resources.chat_status_reconnecting
import io.ferventio.shared.generated.resources.chat_status_waiting_welcome
import io.ferventio.shared.generated.resources.chat_waiting_for_messages
import io.ferventio.shared.generated.resources.message_rules_collapsed
import io.ferventio.shared.generated.resources.message_rules_tap_hidden
import io.ferventio.shared.runtime.LocalFerventioRuntimeState
import io.ferventio.shared.settings.SharedAppPreferences
import io.ferventio.shared.settings.SharedLocalUiPreferences
import io.ferventio.shared.ui.color.colorFromArgb
import io.ferventio.shared.ui.moderation.quickModerationAvailability
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val URL_ANNOTATION_TAG = "url"
private const val AUTHOR_ANNOTATION_TAG = "author"

@Composable
fun FerventioChatTimeline(
    channel: ChatChannel,
    filterQuery: String = "",
    modifier: Modifier = Modifier,
    canModerate: Boolean = false,
    onAuthorClick: ((ChatMessage) -> Unit)? = null,
    onMention: ((ChatMessage) -> Unit)? = null,
    onSwipeAction: ((ChatMessage, SwipeAction) -> Unit)? = null,
    onReplyRequest: ((ChatMessage) -> Unit)? = null,
    onMessageLongPress: ((ChatMessage) -> Unit)? = null,
    onRetryMessage: ((ChatMessage) -> Unit)? = null,
    onQuickBan: ((ChatMessage) -> Unit)? = null,
    onQuickDelete: ((ChatMessage) -> Unit)? = null,
    autoModHeldMessages: List<AutoModHeldMessage> = emptyList(),
    onAutoModDecision: ((String, Boolean) -> Unit)? = null,
    providedThirdPartyEmotes: Map<String, ThirdPartyEmoteAsset>? = null,
    onOpenThread: ((ChatMessage) -> Unit)? = null,
) {
    val runtime = LocalFerventioRuntimeState.current
    val coroutineScope = rememberCoroutineScope()
    val chat = runtime.chat
    val attention = runtime.attention
    val preferences = runtime.settings.preferences
    val localUiPreferences by remember(runtime.localUiPreferences) {
        derivedStateOf(structuralEqualityPolicy()) {
            runtime.localUiPreferences.preferences.copy(
                draftsByChannel = emptyMap(),
                sentMessageHistoryByChannel = emptyMap(),
            )
        }
    }
    val ownUserId = runtime.authentication.state.authentication?.accessLease?.session?.userId
    val messageRules = runtime.messageRules
    val savedFilters = runtime.savedFilters.filters
    val canonicalMessages = chat.messages(channel.id)
    val decorations by remember(messageRules, canonicalMessages) {
        derivedStateOf(structuralEqualityPolicy()) {
            selectTimelineDecorations(
                messages = canonicalMessages,
                decorations = messageRules.decorationsByMessageId,
            )
        }
    }
    val workspaceFilter = remember(filterQuery, savedFilters) {
        compileWorkspaceSplitMessageFilter(
            filterQuery = filterQuery,
            savedFilters = savedFilters,
        )
    }
    val sourceMessages = remember(
        canonicalMessages,
        workspaceFilter,
        preferences.showSystemMessages,
        canModerate,
        decorations,
    ) {
        filterWorkspaceSplitMessages(
            messages = canonicalMessages,
            filter = workspaceFilter,
            decorations = decorations,
            showSystemMessages = preferences.showSystemMessages,
            canModerate = canModerate,
        )
    }
    val collapsePlan = remember(sourceMessages, preferences.repeatCollapseEnabled) {
        if (preferences.repeatCollapseEnabled) {
            ChatRepeatCollapser.build(
                messages = sourceMessages,
                config = ChatRepeatCollapseConfig(enabled = true),
            )
        } else {
            ChatRepeatCollapsePlan.Empty
        }
    }
    val messages = if (preferences.repeatCollapseEnabled) {
        remember(sourceMessages, collapsePlan.visibleMessageIds) {
            projectVisibleTimelineMessages(
                messages = sourceMessages,
                visibleMessageIds = collapsePlan.visibleMessageIds,
            )
        }
    } else {
        sourceMessages
    }
    val heldAutoModMessages = remember(autoModHeldMessages, canModerate) {
        if (!canModerate) return@remember emptyList()
        normalizeHeldAutoModTimelineMessages(autoModHeldMessages)
    }
    val timelineItemCount = messages.size + heldAutoModMessages.size
    val lastTimelineIndex = (timelineItemCount - 1).coerceAtLeast(0)
    val loadedThirdPartyEmotes = if (providedThirdPartyEmotes == null) {
        rememberThirdPartyEmoteCatalog(
            channelId = channel.id,
            betterTtvEnabled = preferences.betterTtvEnabled,
            frankerFaceZEnabled = preferences.frankerFaceZEnabled,
            sevenTvEnabled = preferences.sevenTvEnabled,
        )
    } else {
        emptyMap()
    }
    val thirdPartyEmotes = providedThirdPartyEmotes ?: loadedThirdPartyEmotes
    val cheermoteAssets = chat.cheermoteAssets(channel.id)
    val savedScrollPosition = chat.scrollPosition(channel.id)
    val listState = rememberLazyListState()
    val navigationTarget = attention.navigationTarget(channel.id)
    var restoredScrollPosition by remember(channel.id) { mutableStateOf(false) }
    var followTail by remember(channel.id) {
        mutableStateOf(
            navigationTarget == null &&
                preferences.autoScrollEnabled &&
                (savedScrollPosition?.isAtBottom != false),
        )
    }
    val latestMessages by rememberUpdatedState(messages)
    val latestFollowTail by rememberUpdatedState(followTail)

    fun saveCurrentScrollPosition() {
        val currentMessages = latestMessages
        if (currentMessages.isEmpty()) {
            chat.clearScrollPosition(channel.id)
            return
        }
        val index = listState.firstVisibleItemIndex.coerceIn(0, currentMessages.lastIndex)
        val atBottom = latestFollowTail || listState.isTimelineAtLiveTail(empty = false)
        chat.updateScrollPosition(
            ChatScrollPosition(
                channelId = channel.id,
                anchorMessageId = currentMessages.getOrNull(index)?.id,
                firstVisibleItemIndex = index,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset.coerceAtLeast(0),
                isAtBottom = atBottom,
            ),
        )
    }

    DisposableEffect(channel.id, attention, chat, listState) {
        attention.updateViewport(
            channelId = channel.id,
            visible = true,
            isAtLiveTail = false,
        )
        onDispose {
            saveCurrentScrollPosition()
            attention.updateViewport(
                channelId = channel.id,
                visible = false,
                isAtLiveTail = false,
            )
        }
    }

    LaunchedEffect(
        channel.id,
        savedScrollPosition,
        messages,
        heldAutoModMessages,
        navigationTarget,
        preferences.autoScrollEnabled,
    ) {
        if (restoredScrollPosition || timelineItemCount == 0) return@LaunchedEffect
        if (navigationTarget != null) {
            restoredScrollPosition = true
            return@LaunchedEffect
        }

        val saved = savedScrollPosition
        when {
            saved == null && preferences.autoScrollEnabled -> {
                listState.scrollToItem(lastTimelineIndex)
                followTail = true
            }
            saved != null && saved.isAtBottom -> {
                listState.scrollToItem(lastTimelineIndex)
                followTail = preferences.autoScrollEnabled
            }
            messages.isEmpty() -> {
                listState.scrollToItem(lastTimelineIndex)
                followTail = false
            }
            saved != null -> {
                val anchorIndex = saved.anchorMessageId
                    ?.let { anchor ->
                        messages.indexOfFirst { message ->
                            message.id == anchor || message.serverMessageId == anchor
                        }
                    }
                    ?.takeIf { it >= 0 }
                val targetIndex = (
                    anchorIndex ?: saved.firstVisibleItemIndex
                    ).coerceIn(0, messages.lastIndex)
                listState.scrollToItem(
                    targetIndex,
                    saved.firstVisibleItemScrollOffset.coerceAtLeast(0),
                )
                followTail = false
            }
        }
        restoredScrollPosition = true
    }

    LaunchedEffect(channel.id, listState, attention, messages.size, heldAutoModMessages.size) {
        snapshotFlow {
            attention.navigationTarget(channel.id) == null &&
                listState.isTimelineAtLiveTail(timelineItemCount == 0)
        }
            .distinctUntilChanged()
            .collect { isAtLiveTail ->
                attention.updateViewport(
                    channelId = channel.id,
                    visible = true,
                    isAtLiveTail = isAtLiveTail,
                )
            }
    }
    LaunchedEffect(channel.id, navigationTarget, messages, sourceMessages) {
        val target = navigationTarget ?: return@LaunchedEffect
        followTail = false
        attention.updateViewport(
            channelId = channel.id,
            visible = true,
            isAtLiveTail = false,
        )
        val index = resolveNavigationIndex(
            visibleMessages = messages,
            sourceMessages = sourceMessages,
            targetMessageId = target,
        ) ?: return@LaunchedEffect
        listState.scrollToItem(index)
        restoredScrollPosition = true
        saveCurrentScrollPosition()
        attention.consumeMessageNavigation(channel.id, target)
    }
    LaunchedEffect(
        preferences.autoScrollEnabled,
        navigationTarget,
        restoredScrollPosition,
    ) {
        if (!restoredScrollPosition) return@LaunchedEffect
        followTail = navigationTarget == null &&
            preferences.autoScrollEnabled &&
            listState.isTimelineAtLiveTail(timelineItemCount == 0)
    }
    LaunchedEffect(listState, preferences.autoScrollEnabled, attention, channel.id) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { scrolling -> !scrolling }
            .collect {
                followTail = attention.navigationTarget(channel.id) == null &&
                    preferences.autoScrollEnabled &&
                    listState.isTimelineAtLiveTail(timelineItemCount == 0)
                saveCurrentScrollPosition()
            }
    }
    LaunchedEffect(messages.size, heldAutoModMessages.size, followTail) {
        if (followTail && timelineItemCount > 0) {
            listState.animateScrollToItem(lastTimelineIndex)
        }
    }
    ChatHistoryPagingEffect(
        channel = channel,
        listState = listState,
        isFollowingTail = followTail,
        onPagingStarted = { followTail = false },
    )

    Column(modifier = modifier.fillMaxSize()) {
        ChatConnectionBanner(chat)
        if (timelineItemCount == 0) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.chat_waiting_for_messages),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = messages,
                        key = ChatMessage::id,
                    ) { message ->
                        ModerationSwipeRow(
                            message = message,
                            ownUserId = ownUserId,
                            canModerate = canModerate && onSwipeAction != null,
                            swipes = localUiPreferences.moderationSwipes,
                            confirm = localUiPreferences.confirmModerationActions,
                            onAction = { onSwipeAction?.invoke(message, it) },
                        ) {
                            ChatMessageRow(
                                message = message,
                                preferences = preferences,
                                localUiPreferences = localUiPreferences,
                                ownUserId = ownUserId,
                                canModerate = canModerate,
                                repeatSummary = collapsePlan.summaryFor(message.id),
                                decoration = decorations[message.id] ?: MessageDecoration(),
                                thirdPartyEmotes = thirdPartyEmotes,
                                cheermoteAssets = cheermoteAssets,
                                onAuthorClick = onAuthorClick,
                                onMention = onMention,
                                onReplyRequest = onReplyRequest,
                                onMessageLongPress = onMessageLongPress,
                                onOpenThread = onOpenThread,
                                onRetryMessage = onRetryMessage,
                                onQuickBan = onQuickBan,
                                onQuickDelete = onQuickDelete,
                            )
                        }
                    }
                    items(
                        items = heldAutoModMessages,
                        key = { message -> "automod:${message.messageId}" },
                    ) { message ->
                        AutoModSwipeRow(
                            enabled = onAutoModDecision != null,
                            onDecision = { onAutoModDecision?.invoke(message.messageId, it) },
                        ) {
                            SharedAutoModReviewCard(
                                message = message,
                                enabled = onAutoModDecision != null,
                                onApprove = {
                                    onAutoModDecision?.invoke(message.messageId, true)
                                },
                                onDeny = {
                                    onAutoModDecision?.invoke(message.messageId, false)
                                },
                            )
                        }
                    }
                }

                if (
                    restoredScrollPosition &&
                    navigationTarget == null &&
                    !followTail &&
                    listState.canScrollForward
                ) {
                    FilledTonalButton(
                        onClick = {
                            coroutineScope.launch {
                                listState.animateScrollToItem(lastTimelineIndex)
                                followTail = preferences.autoScrollEnabled
                                saveCurrentScrollPosition()
                                attention.updateViewport(
                                    channelId = channel.id,
                                    visible = true,
                                    isAtLiveTail = true,
                                )
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(Res.string.chat_jump_to_live))
                    }
                }
            }
        }
    }
}

internal fun normalizeHeldAutoModTimelineMessages(
    messages: List<AutoModHeldMessage>,
): List<AutoModHeldMessage> {
    if (messages.size < 2) {
        return if (messages.firstOrNull()?.status == AutoModMessageStatus.HELD || messages.isEmpty()) {
            messages
        } else {
            emptyList()
        }
    }
    var previous: AutoModHeldMessage? = null
    var requiresNormalization = false
    messages.forEach { message ->
        if (message.status != AutoModMessageStatus.HELD) {
            requiresNormalization = true
            return@forEach
        }
        val prior = previous
        if (
            prior != null &&
            compareHeldAutoModTimelineMessages(prior, message) > 0
        ) {
            requiresNormalization = true
        }
        previous = message
    }
    if (!requiresNormalization) return messages
    return messages
        .asSequence()
        .filter { it.status == AutoModMessageStatus.HELD }
        .sortedWith(Comparator(::compareHeldAutoModTimelineMessages))
        .toList()
}

private fun compareHeldAutoModTimelineMessages(
    left: AutoModHeldMessage,
    right: AutoModHeldMessage,
): Int {
    val heldAtComparison = left.heldAtMillis.compareTo(right.heldAtMillis)
    return if (heldAtComparison != 0) {
        heldAtComparison
    } else {
        left.messageId.compareTo(right.messageId)
    }
}

internal fun projectVisibleTimelineMessages(
    messages: List<ChatMessage>,
    visibleMessageIds: Set<String>,
): List<ChatMessage> {
    var filtered: MutableList<ChatMessage>? = null
    for (index in messages.indices) {
        val message = messages[index]
        if (message.id in visibleMessageIds) {
            filtered?.add(message)
        } else if (filtered == null) {
            filtered = ArrayList<ChatMessage>(messages.size - 1).apply {
                for (prefixIndex in 0 until index) {
                    add(messages[prefixIndex])
                }
            }
        }
    }
    return filtered ?: messages
}

internal fun selectTimelineDecorations(
    messages: List<ChatMessage>,
    decorations: Map<String, MessageDecoration>,
): Map<String, MessageDecoration> {
    if (messages.isEmpty() || decorations.isEmpty()) return emptyMap()
    var selected: MutableMap<String, MessageDecoration>? = null
    messages.forEach { message ->
        decorations[message.id]?.let { decoration ->
            val target = selected ?: LinkedHashMap<String, MessageDecoration>().also {
                selected = it
            }
            target[message.id] = decoration
        }
    }
    return selected ?: emptyMap()
}

private fun LazyListState.isTimelineAtLiveTail(empty: Boolean): Boolean {
    val layout = layoutInfo
    if (layout.totalItemsCount == 0) return empty
    val lastVisibleIndex = layout.visibleItemsInfo.lastOrNull()?.index ?: return false
    return lastVisibleIndex >= layout.totalItemsCount - 1 && !canScrollForward
}

private fun resolveNavigationIndex(
    visibleMessages: List<ChatMessage>,
    sourceMessages: List<ChatMessage>,
    targetMessageId: String,
): Int? {
    fun ChatMessage.matchesTarget(): Boolean =
        id == targetMessageId || serverMessageId == targetMessageId

    val directIndex = visibleMessages.indexOfFirst(ChatMessage::matchesTarget)
    if (directIndex >= 0) return directIndex

    val sourceIndex = sourceMessages.indexOfFirst(ChatMessage::matchesTarget)
    if (sourceIndex < 0) return null
    val visibleIds = visibleMessages.mapTo(hashSetOf()) { it.id }
    val representative = sourceMessages
        .subList(0, sourceIndex + 1)
        .asReversed()
        .firstOrNull { it.id in visibleIds }
        ?: sourceMessages.drop(sourceIndex + 1).firstOrNull { it.id in visibleIds }
        ?: return null
    return visibleMessages.indexOfFirst { it.id == representative.id }.takeIf { it >= 0 }
}

@Composable
private fun ChatConnectionBanner(chat: ChatRuntimeStateHolder) {
    if (chat.connectionStatus == ConnectionStatus.CONNECTED) return

    val label = when (chat.connectionStatus) {
        ConnectionStatus.DISCONNECTED -> stringResource(Res.string.chat_status_disconnected)
        ConnectionStatus.CONNECTING -> stringResource(Res.string.chat_status_connecting)
        ConnectionStatus.WAITING_WELCOME -> stringResource(Res.string.chat_status_waiting_welcome)
        ConnectionStatus.CREATING_SUBSCRIPTIONS ->
            stringResource(Res.string.chat_status_creating_subscriptions)
        ConnectionStatus.RECONNECTING -> stringResource(Res.string.chat_status_reconnecting)
        ConnectionStatus.FAILED -> stringResource(Res.string.chat_status_failed)
        ConnectionStatus.CONNECTED -> return
    }
    val rawError = chat.connectionErrorMessage?.takeIf(String::isNotBlank)
    val transportLimit = rawError
        ?.lowercase()
        ?.let { error ->
            "websocket" in error &&
                "transport" in error &&
                ("limit" in error || "exceeded" in error)
        } == true
    val detail = when {
        chat.connectionStatus != ConnectionStatus.FAILED -> label
        transportLimit -> stringResource(Res.string.chat_eventsub_transport_limit)
        rawError != null -> "$label: $rawError"
        else -> label
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (chat.connectionStatus == ConnectionStatus.FAILED) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Text(
            text = detail,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (chat.connectionStatus == ConnectionStatus.FAILED) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun IgnoredMessageRow(
    message: ChatMessage,
    preferences: SharedAppPreferences,
    decoration: MessageDecoration,
    onReveal: () -> Unit,
) {
    val mode = decoration.ignoreDisplayMode ?: return
    val masked = mode == IgnoreDisplayMode.TAP_TO_REVEAL
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .clickable(onClick = onReveal),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (masked) 0.72f else 0.42f),
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (masked) 7.dp else 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (preferences.showTimestamps && !masked) {
                Text(
                    text = formatChatTimestamp(message.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!masked) {
                Text(
                    text = message.authorLabel(preferences.nameStyle),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (masked) {
                    stringResource(Res.string.message_rules_tap_hidden)
                } else {
                    stringResource(
                        Res.string.message_rules_collapsed,
                        decoration.ignoreReason.orEmpty(),
                    )
                },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChatMessageRow(
    message: ChatMessage,
    preferences: SharedAppPreferences,
    localUiPreferences: SharedLocalUiPreferences,
    ownUserId: String?,
    canModerate: Boolean,
    repeatSummary: ChatRepeatSummary?,
    decoration: MessageDecoration,
    thirdPartyEmotes: Map<String, ThirdPartyEmoteAsset>,
    cheermoteAssets: Map<String, List<CheermoteAsset>>,
    onAuthorClick: ((ChatMessage) -> Unit)?,
    onMention: ((ChatMessage) -> Unit)?,
    onReplyRequest: ((ChatMessage) -> Unit)?,
    onMessageLongPress: ((ChatMessage) -> Unit)?,
    onOpenThread: ((ChatMessage) -> Unit)?,
    onRetryMessage: ((ChatMessage) -> Unit)?,
    onQuickBan: ((ChatMessage) -> Unit)?,
    onQuickDelete: ((ChatMessage) -> Unit)?,
) {
    var revealIgnored by remember(message.id, decoration.ignoreDisplayMode) { mutableStateOf(false) }
    if (decoration.isIgnored && !revealIgnored) {
        when (decoration.ignoreDisplayMode) {
            IgnoreDisplayMode.COLLAPSE,
            IgnoreDisplayMode.TAP_TO_REVEAL,
            -> {
                IgnoredMessageRow(
                    message = message,
                    preferences = preferences,
                    decoration = decoration,
                    onReveal = { revealIgnored = true },
                )
                return
            }
            IgnoreDisplayMode.HIDE,
            null,
            -> return
        }
    }

    val chat = LocalFerventioRuntimeState.current.chat
    val deletedPlaceholder = stringResource(Res.string.chat_message_deleted)
    val presentation = remember(
        message,
        deletedPlaceholder,
        thirdPartyEmotes,
        cheermoteAssets,
        preferences.animateEmotes,
        preferences.showDeletedMessageContent,
    ) {
        projectChatMessage(
            message = message,
            deletedPlaceholder = deletedPlaceholder,
            thirdPartyEmotes = thirdPartyEmotes,
            cheermoteAssetsByPrefix = cheermoteAssets,
            animatedMediaSupported = preferences.animateEmotes,
            showDeletedMessageContent = preferences.showDeletedMessageContent,
        )
    }
    val renderSegments = remember(presentation.segments) {
        groupChatMessageSegments(presentation.segments)
    }
    val uriHandler = LocalUriHandler.current
    val linkColor = MaterialTheme.colorScheme.primary
    val metadataColor = MaterialTheme.colorScheme.onSurfaceVariant
    val bodyColor = MaterialTheme.colorScheme.onSurface
    val authorLabel = message.authorLabel(preferences.nameStyle)
    val background = MaterialTheme.colorScheme.background
    val mentionColor = remember(preferences.mentionColorArgb, background) {
        chatMentionColor(preferences.mentionColorArgb, background)
    }
    val authorColor = remember(message.author.color, background, linkColor) {
        readableAuthorColor(message.author.color, background, linkColor)
    }
    val rowVerticalPadding = chatRowPadding(preferences.messageDensity)
    val emoteScale = preferences.emoteScalePercent / 100f
    val badges = if (preferences.showBadges) presentation.badges else emptyList()
    val avatarImageUrl = message.author.profileImageUrl
        ?.trim()
        ?.takeIf(String::isNotEmpty)
        .takeIf { preferences.showAvatars }
    val replyMessageId = message.serverMessageId?.trim()?.takeIf(String::isNotEmpty) ?: message.id
    val canReply = onReplyRequest != null &&
        !message.isSystem &&
        !message.isDeleted &&
        !replyMessageId.startsWith("local-")
    val quickAvailability = quickModerationAvailability(
        message = message,
        ownUserId = ownUserId,
        canModerate = canModerate,
        preferences = localUiPreferences,
    )
    val canQuickBan = quickAvailability.canBan && onQuickBan != null
    val canQuickDelete = quickAvailability.canDelete && onQuickDelete != null
    val showQuickActionStrip = canQuickBan || canQuickDelete
    var textLayoutResult by remember(message.id) { mutableStateOf<TextLayoutResult?>(null) }
    val rowModifier = decoration.highlightColorArgb?.let { argb ->
        Modifier
            .fillMaxWidth()
            .background(
                color = colorFromArgb(argb).copy(alpha = 0.24f),
                shape = MaterialTheme.shapes.small,
            )
    } ?: Modifier.fillMaxWidth()

    Column(modifier = rowModifier) {
        presentation.reply?.let { reply ->
            val attention = LocalFerventioRuntimeState.current.attention
            val parent = message.reply
            ChatReplyPreview(
                author = stringResource(Res.string.chat_replying_to, "@${reply.authorLabel.removePrefix("@")}"),
                body = reply.bodyPreview,
                threadLabel = stringResource(Res.string.chat_action_thread),
                onParent = {
                    parent?.parentMessageId?.takeIf(String::isNotBlank)?.let { id ->
                        attention.requestMessageNavigation(channelId = message.channelId, messageId = id)
                    }
                },
                onThread = onOpenThread?.let { open -> { open(message) } },
                modifier = Modifier.padding(horizontal = 12.dp).padding(top = rowVerticalPadding),
                highlighted = ownUserId != null && parent?.parentUserId == ownUserId,
            )
        }

        val timestampSize = MaterialTheme.typography.labelSmall.fontSize
        val text = remember(
            message.id,
            message.timestampMillis,
            message.isAction,
            preferences.showTimestamps,
            timestampSize,
            authorColor,
            metadataColor,
            avatarImageUrl,
            authorLabel,
            badges,
            presentation.isDeleted,
            renderSegments,
            linkColor,
            mentionColor,
        ) {
            buildAnnotatedString {
                if (preferences.showTimestamps) {
                    withStyle(SpanStyle(color = metadataColor, fontSize = timestampSize)) {
                        append(formatChatTimestamp(message.timestampMillis))
                        append("  ")
                    }
                }
                if (avatarImageUrl != null) {
                    appendInlineContent(inlineAvatarId(), authorLabel)
                    append(" ")
                }
                if (message.isAction) append("* ")
                badges.forEachIndexed { index, _ ->
                    appendInlineContent(inlineBadgeId(index), "◆")
                    append(" ")
                }
                val authorStart = length
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = authorColor)) {
                    append(authorLabel)
                }
                val authorEnd = length
                if (authorEnd > authorStart) {
                    addStringAnnotation(
                        tag = AUTHOR_ANNOTATION_TAG,
                        annotation = message.id,
                        start = authorStart,
                        end = authorEnd,
                    )
                }
                append(if (message.isAction) " " else ": ")

                withStyle(
                    SpanStyle(
                        fontStyle = if (message.isAction || presentation.isDeleted) FontStyle.Italic
                        else FontStyle.Normal,
                    ),
                ) {
                    renderSegments.forEachIndexed { index, renderSegment ->
                        val segment = renderSegment.base
                        if (segment.imageUrl != null && segment.kind.isInlineEmote()) {
                            appendInlineContent(inlineSegmentId(index), segment.text.ifBlank { "emote" })
                            return@forEachIndexed
                        }
                        val start = length
                        if (segment.kind == ChatMessageSegmentKind.TEXT) {
                            appendChatText(segment.text, mentionColor)
                        } else {
                            append(segment.text)
                        }
                        val end = length
                        if (end <= start) return@forEachIndexed
                        when (segment.kind) {
                            ChatMessageSegmentKind.LINK -> {
                                addStyle(
                                    SpanStyle(
                                        color = linkColor,
                                        textDecoration = TextDecoration.Underline,
                                    ),
                                    start,
                                    end,
                                )
                                segment.url?.let { url ->
                                    addStringAnnotation(URL_ANNOTATION_TAG, url, start, end)
                                }
                            }
                            ChatMessageSegmentKind.MENTION -> addStyle(
                                SpanStyle(color = mentionColor, fontWeight = FontWeight.SemiBold),
                                start,
                                end,
                            )
                            ChatMessageSegmentKind.TWITCH_EMOTE,
                            ChatMessageSegmentKind.THIRD_PARTY_EMOTE,
                            ChatMessageSegmentKind.GIF -> addStyle(
                                SpanStyle(fontWeight = FontWeight.Medium),
                                start,
                                end,
                            )
                            ChatMessageSegmentKind.CHEERMOTE -> addStyle(
                                SpanStyle(fontWeight = FontWeight.Bold),
                                start,
                                end,
                            )
                            ChatMessageSegmentKind.TEXT,
                            ChatMessageSegmentKind.UNKNOWN -> Unit
                        }
                    }
                }
            }
        }

        val density = LocalDensity.current
        val inlineContent = remember(
            density,
            chat,
            avatarImageUrl,
            authorLabel,
            badges,
            renderSegments,
            emoteScale,
            preferences.animateEmotes,
            message.channelId,
        ) {
            buildMap<String, InlineTextContent> {
                avatarImageUrl?.let { imageUrl ->
                    put(
                        inlineAvatarId(),
                        InlineTextContent(
                            placeholder = Placeholder(
                                width = 1.2.em,
                                height = 1.2.em,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                            ),
                        ) {
                            SharedAvatarIcon(
                                imageUrl = imageUrl,
                                label = authorLabel,
                                modifier = Modifier.fillMaxSize(),
                            )
                        },
                    )
                }
                badges.forEachIndexed { index, badge ->
                    put(
                        inlineBadgeId(index),
                        InlineTextContent(
                            placeholder = Placeholder(
                                width = 1.05.em,
                                height = 1.05.em,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                            ),
                        ) {
                            SharedBadgeIcon(
                                badge = badge,
                                asset = chat.badgeAsset(message.channelId, badge),
                                modifier = Modifier.fillMaxSize(),
                            )
                        },
                    )
                }
                renderSegments.forEachIndexed { index, renderSegment ->
                    if (renderSegment.base.imageUrl == null) return@forEachIndexed
                    if (!renderSegment.base.kind.isInlineEmote()) return@forEachIndexed
                    val isGif = renderSegment.base.kind == ChatMessageSegmentKind.GIF
                    val bttvVisualState = BttvEmoteVisualState(renderSegment.base.bttvModifiers)
                    put(
                        inlineSegmentId(index),
                        InlineTextContent(
                            placeholder = Placeholder(
                                width = if (isGif) with(density) { 144.dp.toSp() } else (1.35f * emoteScale * bttvVisualState.widthMultiplier).em,
                                height = if (isGif) with(density) { 100.dp.toSp() } else (1.35f * emoteScale).em,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                            ),
                        ) {
                            if (isGif) {
                                ChatGif(
                                    url = renderSegment.base.imageUrl,
                                    description = renderSegment.base.text,
                                    animate = preferences.animateEmotes,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else SharedInlineEmoteStack(
                                base = renderSegment.base,
                                overlays = renderSegment.overlays,
                                animationsEnabled = preferences.animateEmotes,
                                modifier = Modifier.fillMaxSize(),
                            )
                        },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showQuickActionStrip) {
                QuickModerationActionStrip(
                    message = message,
                    canBan = canQuickBan,
                    canDelete = canQuickDelete,
                    confirmActions = localUiPreferences.confirmModerationActions,
                    onBan = onQuickBan?.let { callback -> { callback(message) } },
                    onDelete = onQuickDelete?.let { callback -> { callback(message) } },
                )
            }

            BasicText(
                text = text,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = if (presentation.reply == null) rowVerticalPadding else 0.dp, bottom = rowVerticalPadding)
                    .pointerInput(text, onAuthorClick, onMention, onReplyRequest, onMessageLongPress, canReply) {
                        detectTapGestures(
                            onLongPress = { position ->
                                val offset = textLayoutResult?.getOffsetForPosition(position)
                                val onName = offset != null &&
                                    text.getStringAnnotations(AUTHOR_ANNOTATION_TAG, offset, offset).isNotEmpty()
                                when {
                                    onName && onMention != null && message.userLogin.isNotBlank() -> onMention(message)
                                    onMessageLongPress != null -> onMessageLongPress(message)
                                    canReply -> onReplyRequest(message)
                                }
                            },
                            onTap = { position ->
                                val offset = textLayoutResult?.getOffsetForPosition(position)
                                    ?: return@detectTapGestures
                                val link = text.getStringAnnotations(URL_ANNOTATION_TAG, offset, offset).firstOrNull()
                                if (link != null) {
                                    runCatching { uriHandler.openUri(link.item) }
                                    return@detectTapGestures
                                }
                                if (onAuthorClick != null) {
                                    val author = text.getStringAnnotations(AUTHOR_ANNOTATION_TAG, offset, offset)
                                        .firstOrNull()
                                    if (author != null) onAuthorClick(message)
                                }
                            },
                        )
                    },
                style = MaterialTheme.typography.bodyMedium.copy(color = bodyColor),
                inlineContent = inlineContent,
                maxLines = if (preferences.wrapMessageLines) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { textLayoutResult = it },
            )
        }

        when (message.outgoingState) {
            OutgoingMessageState.SENDING -> Text(
                text = stringResource(Res.string.chat_sending),
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = metadataColor,
            )
            OutgoingMessageState.FAILED -> Row(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(
                        Res.string.chat_send_failed,
                        message.outgoingError.orEmpty().ifBlank { "Twitch error" },
                    ),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
                if (onRetryMessage != null) {
                    TextButton(onClick = { onRetryMessage(message) }) {
                        Text(stringResource(Res.string.chat_retry))
                    }
                }
            }
            OutgoingMessageState.NONE,
            OutgoingMessageState.SENT -> Unit
        }

        repeatSummary?.let { summary ->
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = rowVerticalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RepeatCountBadge(summary = summary)
                formatRepeatParticipantSummary(summary)
                    .takeIf(String::isNotBlank)
                    ?.let { participants ->
                        Text(
                            text = participants,
                            style = MaterialTheme.typography.labelSmall,
                            color = metadataColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
            }
        }
    }
}

private fun readableAuthorColor(raw: String?, background: Color, fallback: Color): Color {
    val hex = raw?.removePrefix("#")?.takeIf { it.length == 6 }?.toIntOrNull(16) ?: return fallback
    var color = Color(hex or 0xFF000000.toInt())
    val base = background.luminance()
    val target = if (base > 0.18f) Color.Black else Color.White
    repeat(8) {
        val ink = color.luminance()
        if ((maxOf(ink, base) + 0.05f) / (minOf(ink, base) + 0.05f) >= 4.5f) return color
        color = lerp(color, target, 0.2f)
    }
    return fallback
}

private fun ChatMessage.authorLabel(style: ChatNameStyle): String {
    val displayName = author.displayName.trim().ifBlank { author.login.trim() }
    val login = author.login.trim().ifBlank { displayName }
    return when (style) {
        ChatNameStyle.DISPLAY_NAME -> displayName
        ChatNameStyle.LOGIN -> login
        ChatNameStyle.DISPLAY_AND_LOGIN -> if (displayName.equals(login, ignoreCase = true)) {
            displayName
        } else {
            "$displayName ($login)"
        }
    }
}

private fun ChatMessageSegmentKind.isInlineEmote(): Boolean = when (this) {
    ChatMessageSegmentKind.TWITCH_EMOTE,
    ChatMessageSegmentKind.THIRD_PARTY_EMOTE,
    ChatMessageSegmentKind.GIF,
    ChatMessageSegmentKind.CHEERMOTE -> true
    else -> false
}

private fun inlineAvatarId(): String = "avatar"
private fun inlineBadgeId(index: Int): String = "badge_$index"
private fun inlineSegmentId(index: Int): String = "segment_$index"

@Composable
private fun SharedInlineEmoteStack(
    base: ChatMessageSegment,
    overlays: List<ChatMessageSegment>,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (overlays.isEmpty() && base.bttvModifiers.isEmpty()) {
        SharedInlineEmote(
            imageUrl = requireNotNull(base.imageUrl),
            code = base.text,
            animatedAsset = base.animatedAsset,
            animationsEnabled = animationsEnabled,
            modifier = modifier,
        )
        return
    }
    val baseVisualState = BttvEmoteVisualState(base.bttvModifiers)
    val baseAnimatedEffects = if (animationsEnabled) {
        rememberBttvAnimatedEffects(baseVisualState)
    } else {
        BttvAnimatedEffects(colorFilter = bttvCursedColorFilter(baseVisualState))
    }
    Box(
        modifier = modifier
            .applyBttvStaticEffects(baseVisualState)
            .offset(x = baseAnimatedEffects.shakeOffsetDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        SharedInlineEmote(
            imageUrl = requireNotNull(base.imageUrl),
            code = base.text,
            animatedAsset = base.animatedAsset,
            animationsEnabled = animationsEnabled,
            animatedEffects = baseAnimatedEffects,
            modifier = Modifier.fillMaxSize(),
            showFallback = true,
        )
        overlays.forEach { overlay ->
            val imageUrl = overlay.imageUrl ?: return@forEach
            val overlayVisualState = BttvEmoteVisualState(overlay.bttvModifiers)
            val overlayAnimatedEffects = if (animationsEnabled) {
                rememberBttvAnimatedEffects(overlayVisualState)
            } else {
                BttvAnimatedEffects(colorFilter = bttvCursedColorFilter(overlayVisualState))
            }
            SharedInlineEmote(
                imageUrl = imageUrl,
                code = overlay.text,
                animatedAsset = overlay.animatedAsset,
                animationsEnabled = animationsEnabled,
                animatedEffects = overlayAnimatedEffects,
                modifier = Modifier
                    .fillMaxSize()
                    .applyBttvStaticEffects(overlayVisualState)
                    .offset(x = overlayAnimatedEffects.shakeOffsetDp.dp),
                showFallback = false,
            )
        }
    }
}

@Composable
private fun SharedInlineEmote(
    imageUrl: String,
    code: String,
    animatedAsset: Boolean,
    animationsEnabled: Boolean,
    animatedEffects: BttvAnimatedEffects = BttvAnimatedEffects(),
    modifier: Modifier = Modifier,
    showFallback: Boolean = true,
) {
    if (animatedAsset) {
        Box(modifier, contentAlignment = Alignment.Center) {
            PlatformChatMedia(imageUrl, code, animationsEnabled, animatedEffects.colorFilter) {
                if (showFallback) Text("•", style = MaterialTheme.typography.labelSmall)
            }
        }
        return
    }
    var failed by remember(imageUrl) { mutableStateOf(false) }
    if (failed && showFallback) {
        Text("•", modifier = modifier, style = MaterialTheme.typography.labelSmall)
    } else {
        AsyncImage(
            model = imageUrl,
            contentDescription = code,
            contentScale = ContentScale.Fit,
            colorFilter = animatedEffects.colorFilter,
            modifier = modifier,
            onError = { failed = true },
        )
    }
}

@Composable
private fun SharedAvatarIcon(
    imageUrl: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val painter = rememberAsyncImagePainter(model = imageUrl)
    val state by painter.state.collectAsState()
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (state is AsyncImagePainter.State.Success) {
            Image(
                painter = painter,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = label.firstOrNull()?.uppercase() ?: "•",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun SharedBadgeIcon(
    badge: ChatBadge,
    asset: ChatBadgeAsset?,
    modifier: Modifier = Modifier,
) {
    val imageUrl = asset?.imageUrl2x?.takeIf(String::isNotBlank)
        ?: asset?.imageUrl1x?.takeIf(String::isNotBlank)
        ?: asset?.imageUrl4x?.takeIf(String::isNotBlank)
    val painter = rememberAsyncImagePainter(model = imageUrl)
    val painterState by painter.state.collectAsState()
    val symbol = when (badge.setId) {
        "broadcaster" -> "♛"
        "moderator", "vip" -> "◆"
        "subscriber" -> "★"
        "founder" -> "F"
        "partner" -> "✓"
        "staff" -> "S"
        "admin" -> "A"
        "global_mod" -> "G"
        "premium" -> "P"
        "turbo" -> "⚡"
        "bits" -> "B"
        else -> badge.setId.firstOrNull()?.uppercase() ?: "•"
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (imageUrl != null && painterState is AsyncImagePainter.State.Success) {
            Image(
                painter = painter,
                contentDescription = asset?.title?.takeIf(String::isNotBlank) ?: badge.setId,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = symbol,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}