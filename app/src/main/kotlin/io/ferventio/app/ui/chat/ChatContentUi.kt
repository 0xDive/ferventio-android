package io.ferventio.app.ui

import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import io.ferventio.shared.ui.user.appendUserMentionDraft
import io.ferventio.shared.ui.chat.ModerationSwipeRow
import io.ferventio.shared.settings.DEFAULT_MODERATION_HOLD_MS
import io.ferventio.shared.ui.chat.AutoModSwipeRow
import io.ferventio.shared.ui.chat.ChatJumpButton
import io.ferventio.shared.ui.chat.ChatLiveJump
import io.ferventio.shared.settings.SwipeAction
import io.ferventio.shared.ui.chat.GuestChatButton
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertEmoticon
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ferventio.app.R
import io.ferventio.app.domain.ChannelAttention
import io.ferventio.app.BuildConfig
import io.ferventio.app.domain.AutoModHeldMessage
import io.ferventio.app.domain.AutoModMessageStatus
import io.ferventio.app.domain.ChatAssetResolver
import io.ferventio.app.domain.ChatBadge
import io.ferventio.app.domain.ChatBadgeAsset
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ChatCommandParser
import io.ferventio.app.domain.ChatRepeatCollapseConfig
import io.ferventio.app.domain.ChatRepeatPresentationProjector
import io.ferventio.app.domain.ConfirmedModerationCommand
import io.ferventio.app.domain.ConfirmedModerationCommandParseResult
import io.ferventio.app.domain.ConfirmedModerationCommandParser
import io.ferventio.app.domain.CustomCommandComposerResolution
import io.ferventio.app.domain.CustomCommandComposerResolver
import io.ferventio.app.domain.CustomCommandContext
import io.ferventio.app.domain.CustomCommandReply
import io.ferventio.app.domain.CustomCommandRisk
import io.ferventio.app.domain.CustomCommandRuntimeContext
import io.ferventio.app.domain.CustomCommandUser
import io.ferventio.app.domain.InteractiveChatCapabilities
import io.ferventio.app.domain.InteractiveChatOverlayState
import io.ferventio.app.domain.ParsedChatInput
import io.ferventio.app.domain.PollDraft
import io.ferventio.app.domain.PredictionDraft
import io.ferventio.app.domain.interactiveChatCapabilities
import io.ferventio.app.domain.NukeComposerCommandParseResult
import io.ferventio.app.domain.NukeComposerCommandParser
import io.ferventio.app.domain.NukeExecutionPlan
import io.ferventio.app.domain.NukePreviewConfig
import io.ferventio.app.domain.ComposerAutocomplete
import io.ferventio.shared.ui.chat.PreloadPickerEmotes
import io.ferventio.app.domain.ComposerSuggestion
import io.ferventio.app.domain.ChatFragment
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.ChatMessageTextPreparation
import io.ferventio.app.domain.ChatLinkParser
import io.ferventio.app.domain.ChatMessageType
import io.ferventio.app.domain.HIGHLIGHTS_FILTER_QUERY
import io.ferventio.app.domain.IgnoreDisplayMode
import io.ferventio.app.domain.IgnoreRule
import io.ferventio.app.domain.MessageDecoration
import io.ferventio.app.domain.MessageFilterLanguage
import io.ferventio.app.domain.resolveSplitFilterExpression
import io.ferventio.app.domain.ChatRateLimitState
import io.ferventio.app.domain.CheermoteAsset
import io.ferventio.app.domain.CheermoteResolver
import io.ferventio.app.domain.EmoteCatalogRanking
import io.ferventio.app.domain.EmoteScope
import io.ferventio.app.domain.ChatNoticeTextFormatter
import io.ferventio.app.domain.ChatPresentationPolicy
import io.ferventio.app.domain.AppLanguage
import io.ferventio.app.domain.AppThemeMode
import io.ferventio.app.domain.ChatNameStyle
import io.ferventio.app.domain.MessageDensity
import io.ferventio.app.domain.MentionColors
import io.ferventio.app.domain.SettingsSyncStatus
import io.ferventio.app.domain.OutgoingMessageState
import io.ferventio.app.domain.ReplyThreadResolver
import io.ferventio.app.application.FerventioController
import io.ferventio.app.domain.FerventioUiState
import io.ferventio.app.domain.ScrollRestorationPolicy
import io.ferventio.app.domain.TwitchUser
import io.ferventio.app.domain.ThirdPartyEmoteAsset
import io.ferventio.app.domain.resolve
import io.ferventio.app.domain.usageKey
import io.ferventio.app.domain.ThirdPartyEmoteCatalogResolver
import io.ferventio.app.domain.UserCardUiState
import io.ferventio.app.push.PushCoordinator
import io.ferventio.app.push.PushStatus
import io.ferventio.app.push.PushUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import androidx.core.graphics.toColorInt
import android.widget.Toast


internal fun selectLegacyHeldAutoModMessages(
    queue: List<AutoModHeldMessage>,
    channelId: String,
): List<AutoModHeldMessage> = queue
    .asSequence()
    .filter { message ->
        message.channelId == channelId && message.status == AutoModMessageStatus.HELD
    }
    .sortedBy(AutoModHeldMessage::heldAtMillis)
    .toList()

internal fun selectLegacyChatDecorations(
    messages: List<ChatMessage>,
    decorations: Map<String, MessageDecoration>,
): Map<String, MessageDecoration> {
    if (messages.isEmpty() || decorations.isEmpty()) return EMPTY_MESSAGE_DECORATIONS
    var selected: MutableMap<String, MessageDecoration>? = null
    messages.forEach { message ->
        decorations[message.id]?.let { decoration ->
            val target = selected ?: LinkedHashMap<String, MessageDecoration>().also {
                selected = it
            }
            target[message.id] = decoration
        }
    }
    return selected ?: EMPTY_MESSAGE_DECORATIONS
}

internal fun filterLegacyChatMessages(
    messages: List<ChatMessage>,
    showSystemMessages: Boolean,
    filterExpression: String,
    decorations: Map<String, MessageDecoration>,
    canModerate: Boolean = false,
    matchesCompiled: (ChatMessage) -> Boolean,
): List<ChatMessage> {
    val needsSystemFiltering = !showSystemMessages
    if (filterExpression.isEmpty() && decorations.isEmpty() && !needsSystemFiltering &&
        (canModerate || messages.none { it.type == ChatMessageType.MODERATION })
    ) {
        return messages
    }
    var filtered: MutableList<ChatMessage>? = null
    for (index in messages.indices) {
        val message = messages[index]
        val decoration = decorations[message.id]
        val matchesFilter = when {
            filterExpression.isEmpty() -> true
            filterExpression == HIGHLIGHTS_FILTER_QUERY -> decoration?.filteredSplit == true
            else -> matchesCompiled(message)
        }
        val keep =
            (!needsSystemFiltering || message.type !in SYSTEM_MESSAGE_TYPES) &&
                (canModerate || message.type != ChatMessageType.MODERATION) &&
                matchesFilter &&
                decoration?.ignoreDisplayMode != IgnoreDisplayMode.HIDE
        if (keep) {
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

@Composable
internal fun ChannelChatContent(
    onAuthenticate: () -> Unit,
    state: FerventioUiState,
    channelId: String,
    interactiveChatState: InteractiveChatOverlayState = InteractiveChatOverlayState(),
    onSend: (String, String?) -> Boolean,
    onExecuteNuke: (NukeExecutionPlan) -> Unit = {},
    onExecuteModerationCommand: (ConfirmedModerationCommand) -> Unit = {},
    onCreatePoll: (PollDraft) -> Unit = {},
    onCreatePrediction: (PredictionDraft) -> Unit = {},
    onEndPoll: (String, Boolean) -> Unit = { _, _ -> },
    onLockPrediction: (String) -> Unit = {},
    onCancelPrediction: (String) -> Unit = {},
    onResolvePrediction: (String, String) -> Unit = { _, _ -> },
    onRecoverInteractiveMutation: () -> Unit = {},
    onDraftChange: (String) -> Unit = {},
    onRetryMessage: (ChatMessage) -> Unit = {},
    onDeleteMessage: (ChatMessage) -> Unit = {},
    onQuickBan: (ChatMessage) -> Unit = {},
    onQuickTimeout: (ChatMessage, Int) -> Unit = { _, _ -> },
    onPinMessage: (ChatMessage) -> Unit = {},
    onUnpinMessage: (String, String) -> Unit = { _, _ -> },
    onRefreshPinnedMessage: (String) -> Unit = {},
    onAutoModDecision: (String, Boolean) -> Unit = { _, _ -> },
    onEmotesUsed: (List<ThirdPartyEmoteAsset>) -> Unit = {},
    onToggleFavoriteEmote: (ThirdPartyEmoteAsset) -> Unit = {},
    onOpenUser: (ChatMessage) -> Unit,
    onScrollPositionChanged: (String, String?, Int, Int, Boolean) -> Unit,
    onLoadOlderHistory: () -> Unit = {},
    loadThread: LoadThread? = null,
    onOpenStoredMessage: (ChatMessage) -> Unit = {},
    onUserInteraction: () -> Unit,
    filterQuery: String = "",
    unreadCount: Int = 0,
    navigationTargetMessageId: String? = null,
    onNavigationConsumed: (String) -> Unit = {},
    onReplyTargetChange: (ChatMessage?) -> Unit = {},
    onMarkRead: () -> Unit = {},
    isReadActive: Boolean = true,
    onHorizontalGestureLockChanged: (Boolean) -> Unit = {},
    repeatCollapseEnabled: Boolean? = null,
    composerLeadingContent: @Composable () -> Unit = {},
    instanceKey: String = channelId,
) {
    val resourceStrings = rememberAppResourceStrings(state.appLanguage)
    val openUserProfileByLogin = LocalOpenUserProfileByLogin.current
    val repeatCollapsePreference = rememberChatToggleState()
    val previewPreference = rememberChatToggleState(CHAT_LINK_PREVIEWS)
    val swipePreference = rememberChatToggleState(CHAT_REPLY_SWIPE)
    val quickModerationPreference = rememberQuickModerationPreferenceState()
    val effectiveRepeatCollapseEnabled = repeatCollapseEnabled ?: repeatCollapsePreference.enabled
    val input = state.draftsByChannel[channelId].orEmpty()
    val canWrite = state.isAuthenticated
    val canModerateChannel = channelId in state.moderatedChannelIds
    val channel = remember(state.channels, channelId) {
        state.channels.firstOrNull { it.id == channelId }
    }
    val channelStyle = rememberChannelAppearance(channel?.login ?: channelId)
    val session = state.session
    val quickModerationStrings = remember(resourceStrings) {
        QuickModerationUiStrings(
            banButton = resourceStrings.string(R.string.ferventio_quick_ban_button),
            deleteButton = resourceStrings.string(R.string.ferventio_quick_delete_button),
            banTitle = resourceStrings.string(R.string.ferventio_quick_ban_confirm_title),
            banBody = resourceStrings.string(R.string.ferventio_quick_ban_confirm_body),
            deleteTitle = resourceStrings.string(R.string.ferventio_quick_delete_confirm_title),
            deleteBody = resourceStrings.string(R.string.ferventio_quick_delete_confirm_body),
            cancel = resourceStrings.string(R.string.ferventio_quick_action_cancel),
        )
    }
    val interactiveCapabilities = remember(session, channelId) {
        session?.interactiveChatCapabilities(channelId) ?: InteractiveChatCapabilities()
    }
    val replyTarget = state.replyComposerTargets[channelId]
    val changeReplyTarget by rememberUpdatedState(onReplyTargetChange)
    var replyThreadTarget by remember(instanceKey) { mutableStateOf<ChatMessage?>(null) }
    var messageActionsTarget by remember(instanceKey) { mutableStateOf<ChatMessage?>(null) }
    var highlightedMessageId by remember(instanceKey) { mutableStateOf<String?>(null) }
    var autocompleteIndex by remember(instanceKey) { mutableIntStateOf(0) }
    var historyIndex by remember(instanceKey) { mutableIntStateOf(-1) }
    var historyScratch by remember(instanceKey) { mutableStateOf("") }
    var showEmotePicker by rememberSaveable(instanceKey) { mutableStateOf(false) }
    var emoteDetails by remember(instanceKey) { mutableStateOf<EmoteDisplayInfo?>(null) }
    var pendingNukeConfig by remember(instanceKey) { mutableStateOf<NukePreviewConfig?>(null) }
    var pendingModerationMacro by remember(instanceKey) { mutableStateOf<PendingModerationMacro?>(null) }
    BackHandler(enabled = showEmotePicker) { showEmotePicker = false }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val localContext = LocalContext.current
    @Suppress("DEPRECATION") // LocalClipboard migration requires suspend clipboard writes.
    val clipboardManager = LocalClipboardManager.current
    val latestOnUserInteraction by rememberUpdatedState(onUserInteraction)
    val hideKeyboard: () -> Unit = remember(keyboardController, focusManager) {
        {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
            latestOnUserInteraction()
        }
    }
    val rawMessages = state.messagesByChannel[channelId].orEmpty()
    val historyPaging = state.historyPagingByChannel[channelId]
    val filterExpression = remember(filterQuery, state.savedMessageFilters) {
        resolveSplitFilterExpression(filterQuery, state.savedMessageFilters).trim()
    }
    val compiledSplitFilter = remember(filterExpression) {
        if (filterExpression.isBlank() || filterExpression == HIGHLIGHTS_FILTER_QUERY) null
        else MessageFilterLanguage.compileForSplit(filterExpression)
    }
    val hasActiveIgnoreRules = remember(state.ignoreRules) { state.ignoreRules.any(IgnoreRule::enabled) }
    val needsDecorationFiltering = filterExpression == HIGHLIGHTS_FILTER_QUERY || hasActiveIgnoreRules
    val latestMessageDecorations by rememberUpdatedState(state.messageDecorationsById)
    val channelFilterDecorations by remember(rawMessages) {
        derivedStateOf(structuralEqualityPolicy()) {
            selectLegacyChatDecorations(
                messages = rawMessages,
                decorations = latestMessageDecorations,
            )
        }
    }
    val filteringDecorations = if (needsDecorationFiltering) channelFilterDecorations else EMPTY_MESSAGE_DECORATIONS
    val messages = remember(
        rawMessages,
        canModerateChannel,
        state.showSystemMessages,
        filterExpression,
        compiledSplitFilter,
        needsDecorationFiltering,
        filteringDecorations,
    ) {
        filterLegacyChatMessages(
            messages = rawMessages,
            showSystemMessages = state.showSystemMessages,
            filterExpression = filterExpression,
            decorations = filteringDecorations,
            canModerate = canModerateChannel,
            matchesCompiled = { message -> compiledSplitFilter?.matches(message) == true },
        )
    }
    val repeatPresentation = remember(messages, effectiveRepeatCollapseEnabled) {
        ChatRepeatPresentationProjector.build(
            canonicalMessages = messages,
            config = ChatRepeatCollapseConfig(enabled = effectiveRepeatCollapseEnabled),
        )
    }
    val visibleMessages = repeatPresentation.messages
    val latestAutoModQueue by rememberUpdatedState(state.moderation.autoModQueue)
    val heldAutoModMessages by remember(channelId, canModerateChannel) {
        derivedStateOf(structuralEqualityPolicy()) {
            if (!canModerateChannel) return@derivedStateOf emptyList()
            selectLegacyHeldAutoModMessages(
                queue = latestAutoModQueue,
                channelId = channelId,
            )
        }
    }
    val totalContentCount = visibleMessages.size + heldAutoModMessages.size
    val hasChatContent = totalContentCount > 0
    val lastContentIndex = totalContentCount - 1
    val savedPosition = state.scrollPositionsByChannel[channelId]
    val repeatSavedPosition = remember(savedPosition, repeatPresentation) {
        savedPosition?.copy(
            anchorMessageId = savedPosition.anchorMessageId?.let(repeatPresentation::anchorFor),
        )
    }
    val restoreOldPosition = savedPosition?.isAtBottom == false
    val initialIndex = remember(
        instanceKey,
        hasChatContent,
        repeatSavedPosition?.anchorMessageId,
        repeatSavedPosition?.firstVisibleItemIndex,
        repeatSavedPosition?.firstVisibleItemScrollOffset,
        repeatSavedPosition?.isAtBottom,
    ) {
        when {
            !hasChatContent -> 0
            restoreOldPosition && visibleMessages.isNotEmpty() ->
                ScrollRestorationPolicy.targetIndex(visibleMessages, repeatSavedPosition)
                    ?: repeatSavedPosition!!.firstVisibleItemIndex.coerceIn(0, visibleMessages.lastIndex)
            else -> lastContentIndex
        }
    }
    val initialOffset = remember(
        instanceKey,
        repeatSavedPosition?.firstVisibleItemScrollOffset,
        restoreOldPosition,
    ) {
        if (restoreOldPosition) repeatSavedPosition?.firstVisibleItemScrollOffset?.coerceAtLeast(0) ?: 0 else 0
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialIndex,
        initialFirstVisibleItemScrollOffset = initialOffset,
    )
    val coroutineScope = rememberCoroutineScope()
    val visibleMessageIds by remember(listState) {
        derivedStateOf(structuralEqualityPolicy()) {
            listState.layoutInfo.visibleItemsInfo
                .asSequence()
                .mapNotNull { item -> item.key as? String }
                .filterNot { key -> key.startsWith("automod:") || key == HISTORY_LOADING_KEY }
                .toSet()
        }
    }
    // Reading at the live edge clears the controller counters. Keep the boundary for
    // this visit so the reader can still jump back to what arrived while away.
    var readBoundary by remember(instanceKey, channelId, isReadActive) { mutableStateOf<ChannelAttention?>(null) }
    val pending = state.channelAttention[channelId]?.takeIf { isReadActive && it.displayUnreadCount > 0 }
    val boundary = pending ?: readBoundary
    val firstNew = boundary?.firstUnreadMessageId?.let { repeatPresentation.visibleMessageFor(it)?.id }
    var visited by remember(instanceKey, firstNew) { mutableStateOf(false) }
    val boundaryVisible = firstNew != null && firstNew in visibleMessageIds
    LaunchedEffect(firstNew, boundaryVisible) {
        if (boundaryVisible) visited = true
    }
    val latestLastContentIndex = rememberUpdatedState(lastContentIndex)
    val isViewportAtBottom by remember(listState) {
        derivedStateOf {
            val currentLastContentIndex = latestLastContentIndex.value
            currentLastContentIndex < 0 ||
                (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1) >= currentLastContentIndex
        }
    }
    val latestMessageId = messages.lastOrNull()?.id
    val latestAutoModMessageId = heldAutoModMessages.lastOrNull()?.messageId
    val liveContentKey = remember(latestMessageId, latestAutoModMessageId) {
        "${latestMessageId.orEmpty()}|${latestAutoModMessageId.orEmpty()}"
    }
    var lastObservedLiveContentKey by remember(instanceKey) { mutableStateOf(liveContentKey) }
    val latestVisibleMessages by rememberUpdatedState(visibleMessages)
    val latestAutoScrollEnabled = rememberUpdatedState(state.autoScrollEnabled)
    var initialPositionApplied by remember(instanceKey) {
        mutableStateOf(hasChatContent)
    }
    var followLiveChat by remember(instanceKey) { mutableStateOf(state.autoScrollEnabled && !restoreOldPosition) }
    var liveFollowPausedByUser by remember(instanceKey) { mutableStateOf(restoreOldPosition) }
    var resumeEligibleAfterUserScroll by remember(instanceKey) { mutableStateOf(false) }
    val latestFollowLiveChat by rememberUpdatedState(followLiveChat)
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    val liveFollowPauseThresholdPx = with(LocalDensity.current) { 24.dp.toPx() }
    var accumulatedUpwardDragPx by remember(instanceKey) { mutableStateOf(0f) }
    val pauseLiveFollowingForUserScroll: () -> Unit = {
        resumeEligibleAfterUserScroll = LiveChatFollowPolicy.updateResumeEligibility(
            current = resumeEligibleAfterUserScroll,
            viewportAtBottom = isViewportAtBottom,
        )
        liveFollowPausedByUser = true
        followLiveChat = false
    }
    val latestPauseLiveFollowingForUserScroll = rememberUpdatedState(pauseLiveFollowingForUserScroll)
    LaunchedEffect(isDragged) {
        if (!isDragged) accumulatedUpwardDragPx = 0f
    }
    val userScrollConnection = remember(instanceKey, liveFollowPauseThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    accumulatedUpwardDragPx = LiveChatFollowPolicy.accumulateUpwardDrag(
                        currentPx = accumulatedUpwardDragPx,
                        availableY = available.y,
                    )
                    if (
                        LiveChatFollowPolicy.shouldPauseForUserDrag(
                            accumulatedUpwardDragPx = accumulatedUpwardDragPx,
                            pauseThresholdPx = liveFollowPauseThresholdPx,
                        )
                    ) {
                        latestPauseLiveFollowingForUserScroll.value()
                    }
                }
                return Offset.Zero
            }
        }
    }
    val catalog = state.emoteCatalogByChannel[channelId].orEmpty()
    val prepared = rememberEmotePickerCatalog(channelId, channel?.displayName ?: "Канал", catalog)
    val emoteSearchIndex = prepared.searchIndex
    val emoteUsageRanking = remember(state.recentEmoteKeys) {
        EmoteCatalogRanking.buildUsageRanking(state.recentEmoteKeys)
    }
    val emoteCatalogByProviderAndId = prepared.byProviderAndId
    val composerEmoteIndex = prepared.composerIndex
    val composerRichText = remember(input, composerEmoteIndex, state.showComposerEmoteImages) {
        if (state.showComposerEmoteImages) buildComposerRichText(input, composerEmoteIndex) else null
    }
    val composerVisualTransformation = remember(composerRichText) {
        composerRichText?.let(::ComposerVisualTransformation) ?: VisualTransformation.None
    }
    val profilesById = state.userProfilesById
    val currentUserId = session?.userId
    val needsUserSuggestions = remember(input) {
        ComposerAutocomplete.currentToken(input).startsWith("@")
    }
    val userSuggestionIndex = if (needsUserSuggestions) {
        val autocompleteUserIds = remember(rawMessages) {
            val startIndex = (rawMessages.size - 400).coerceAtLeast(0)
            buildSet {
                for (index in startIndex until rawMessages.size) {
                    rawMessages[index].userId
                        .takeIf(String::isNotBlank)
                        ?.let(::add)
                }
            }
        }
        val latestProfilesById by rememberUpdatedState(state.userProfilesById)
        val relevantProfilesById by remember(autocompleteUserIds) {
            derivedStateOf(structuralEqualityPolicy()) {
                buildMap {
                    autocompleteUserIds.forEach { userId ->
                        latestProfilesById[userId]?.let { profile ->
                            put(userId, profile)
                        }
                    }
                }
            }
        }
        remember(rawMessages, relevantProfilesById, currentUserId) {
            ComposerAutocomplete.buildUserIndex(
                messages = rawMessages,
                profilesById = relevantProfilesById,
                currentUserId = currentUserId,
            )
        }
    } else {
        emptyList()
    }
    val suggestions = remember(
        input,
        userSuggestionIndex,
        emoteSearchIndex,
        emoteUsageRanking,
        state.favoriteEmoteKeys,
    ) {
        ComposerAutocomplete.suggestions(
            input = input,
            messages = emptyList(),
            profilesById = emptyMap(),
            catalog = catalog,
            recentEmoteKeys = state.recentEmoteKeys,
            favoriteEmoteKeys = state.favoriteEmoteKeys,
            currentUserId = currentUserId,
            userIndex = userSuggestionIndex,
            emoteSearchIndex = emoteSearchIndex,
            emoteUsageRanking = emoteUsageRanking,
        )
    }
    LaunchedEffect(showEmotePicker, suggestions.isNotEmpty()) {
        onHorizontalGestureLockChanged(showEmotePicker || suggestions.isNotEmpty())
    }
    DisposableEffect(instanceKey) {
        onDispose { onHorizontalGestureLockChanged(false) }
    }

    val twitchBadgeAssets = state.badgeAssetsByChannel[channelId].orEmpty()
    val globalFfzBadgesByUser = state.frankerFaceZBadgesByUserId
    val channelFfzBadgesByUser = state.frankerFaceZChannelBadgesByChannel[channelId].orEmpty()
    val ffzBadgesByUser = remember(globalFfzBadgesByUser, channelFfzBadgesByUser) {
        (globalFfzBadgesByUser.keys + channelFfzBadgesByUser.keys).associateWith { userId ->
            (globalFfzBadgesByUser[userId].orEmpty() + channelFfzBadgesByUser[userId].orEmpty())
                .distinctBy(ChatBadgeAsset::key)
        }
    }
    val cheermoteAssets = state.cheermoteAssetsByChannel[channelId].orEmpty()
    val messageRenderAssets = remember(twitchBadgeAssets, cheermoteAssets, emoteCatalogByProviderAndId) {
        MessageRenderAssets(
            badgeAssets = twitchBadgeAssets,
            cheermoteAssets = cheermoteAssets,
            emoteCatalogByProviderAndId = emoteCatalogByProviderAndId,
        )
    }
    val ffzBadgeListsByUser = remember(ffzBadgesByUser) {
        ffzBadgesByUser.mapValues { (_, badges) -> ImmutableBadgeAssetList(badges) }
    }
    val sentHistory = state.sentMessageHistoryByChannel[channelId].orEmpty()
    val pinnedCandidate = state.pinnedMessagesByChannel[channelId]
    val pinnedExpiryEpochMillis = remember(pinnedCandidate?.endsAt) {
        pinnedCandidate?.endsAt?.let { endsAt ->
            runCatching { Instant.parse(endsAt).toEpochMilli() }
                .getOrDefault(Long.MIN_VALUE)
        }
    }
    var pinnedExpired by remember(pinnedCandidate?.messageId, pinnedExpiryEpochMillis) {
        mutableStateOf(
            pinnedExpiryEpochMillis?.let { expiry ->
                expiry == Long.MIN_VALUE || expiry <= System.currentTimeMillis()
            } ?: false,
        )
    }
    LaunchedEffect(pinnedCandidate?.messageId, pinnedExpiryEpochMillis) {
        val expiry = pinnedExpiryEpochMillis ?: return@LaunchedEffect
        if (expiry == Long.MIN_VALUE) {
            pinnedExpired = true
            return@LaunchedEffect
        }
        val remainingMillis = expiry - System.currentTimeMillis()
        if (remainingMillis <= 0L) {
            pinnedExpired = true
        } else {
            delay(remainingMillis)
            pinnedExpired = true
        }
    }
    val pinnedMessage = pinnedCandidate?.takeUnless { pinnedExpired }
    val canManagePinnedMessages = state.isAuthenticated && channelId in state.moderatedChannelIds
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(channelId, isReadActive, lifecycle) {
        if (!isReadActive) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                onRefreshPinnedMessage(channelId)
                delay(PINNED_MESSAGE_REFRESH_INTERVAL_MILLIS)
            }
        }
    }
    val suggestionKeys = remember(suggestions) {
        suggestions.map(ComposerSuggestion::key)
    }
    LaunchedEffect(suggestionKeys) {
        autocompleteIndex = autocompleteIndex.coerceIn(0, suggestions.lastIndex.coerceAtLeast(0))
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1_800)
            highlightedMessageId = null
        }
    }

    val latestMessagesForNavigation = rememberUpdatedState(messages)
    val latestRepeatPresentation = rememberUpdatedState(repeatPresentation)
    val navigateToMessage: (String) -> Unit = remember(instanceKey, listState, coroutineScope) {
        { targetId ->
            val canonicalMessages = latestMessagesForNavigation.value
            val presentation = latestRepeatPresentation.value
            val canonicalTarget = canonicalMessages.firstOrNull {
                it.id == targetId || it.serverMessageId == targetId
            }
            val canonicalId = canonicalTarget?.id ?: targetId
            val targetIndex = presentation.visibleIndexFor(canonicalId)
            if (targetIndex != null) {
                val anchorId = presentation.anchorFor(canonicalId)
                liveFollowPausedByUser = true
                followLiveChat = false
                highlightedMessageId = anchorId
                coroutineScope.launch { listState.scrollToItem(targetIndex) }
            }
        }
    }

    val applySuggestion: (ComposerSuggestion) -> Unit = { suggestion ->
        onDraftChange(ComposerAutocomplete.applySuggestion(input, suggestion))
        autocompleteIndex = 0
        historyIndex = -1
    }

    val openNukePreview: (String) -> Boolean = { commandText ->
        when (val parsed = NukeComposerCommandParser.parse(commandText)) {
            NukeComposerCommandParseResult.NotNuke -> false
            is NukeComposerCommandParseResult.Error -> {
                Toast.makeText(localContext, parsed.message, Toast.LENGTH_SHORT).show()
                true
            }
            is NukeComposerCommandParseResult.Success -> {
                if (channelId !in state.moderatedChannelIds) {
                    Toast.makeText(
                        localContext,
                        resourceStrings.string(R.string.ferventio_nuke_requires_moderator),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    pendingNukeConfig = parsed.config
                    hideKeyboard()
                }
                true
            }
        }
    }

    val submitMessage: () -> Unit = submit@{
        val message = input
        if (message.isBlank()) return@submit
        when (val parsed = ChatCommandParser.parse(message)) {
            is ParsedChatInput.UserCard -> {
                openUserProfileByLogin(channelId, parsed.login)
                onDraftChange("")
                changeReplyTarget(null)
                historyIndex = -1
                historyScratch = ""
                autocompleteIndex = 0
                hideKeyboard()
                return@submit
            }
            else -> Unit
        }
        if (openNukePreview(message)) return@submit
        val replyUser = replyTarget?.let { target ->
            CustomCommandUser(
                id = target.userId,
                login = target.userLogin,
                displayName = target.userDisplayName,
            )
        }
        @Suppress("DEPRECATION")
        val clipboardText = clipboardManager.getText()?.text
        val resolution = CustomCommandComposerResolver.resolve(
            input = message,
            commands = state.customCommands,
            context = CustomCommandRuntimeContext(
                base = CustomCommandContext(
                    channelName = channel?.displayName ?: channel?.login.orEmpty(),
                    channelId = channelId,
                    myName = session?.login.orEmpty(),
                    myId = session?.userId.orEmpty(),
                ),
                selectedUser = replyUser,
                reply = replyTarget?.let { target ->
                    replyUser?.let { user ->
                        CustomCommandReply(
                            messageId = target.id,
                            user = user,
                            text = target.text,
                        )
                    }
                },
                clipboardText = clipboardText,
            ),
        )
        val outgoingText = when (resolution) {
            is CustomCommandComposerResolution.PassThrough -> resolution.text
            is CustomCommandComposerResolution.Error -> {
                Toast.makeText(localContext, resolution.message, Toast.LENGTH_SHORT).show()
                return@submit
            }
            is CustomCommandComposerResolution.Planned -> when (resolution.plan.risk) {
                CustomCommandRisk.SAFE_TEXT,
                CustomCommandRisk.CHAT_COMMAND -> resolution.plan.expandedText
                CustomCommandRisk.MODERATION -> {
                    when (
                        val parsed = ConfirmedModerationCommandParser.parse(resolution.plan.expandedText)
                    ) {
                        is ConfirmedModerationCommandParseResult.Success -> {
                            pendingModerationMacro = PendingModerationMacro(
                                command = parsed.command,
                                expandedCommand = resolution.plan.expandedText,
                            )
                        }
                        is ConfirmedModerationCommandParseResult.Error,
                        ConfirmedModerationCommandParseResult.Unsupported -> {
                            Toast.makeText(
                                localContext,
                                resourceStrings.string(R.string.ferventio_moderation_macro_unsupported),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                    return@submit
                }
                CustomCommandRisk.MASS_MODERATION -> {
                    if (!openNukePreview(resolution.plan.expandedText)) {
                        Toast.makeText(
                            localContext,
                            resourceStrings.string(R.string.ferventio_mass_moderation_macro_unsupported),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                    return@submit
                }
            }
        }
        if (onSend(outgoingText, replyTarget?.serverMessageId ?: replyTarget?.id)) {
            onEmotesUsed(EmoteCatalogRanking.usedInText(outgoingText, emoteSearchIndex))
            onDraftChange("")
            changeReplyTarget(null)
            historyIndex = -1
            historyScratch = ""
            autocompleteIndex = 0
        }
    }

    val moveThroughHistory: (Boolean) -> Unit = { older ->
        if (sentHistory.isNotEmpty()) {
            if (historyIndex < 0) historyScratch = input
            historyIndex = if (older) {
                (historyIndex + 1).coerceAtMost(sentHistory.lastIndex)
            } else {
                (historyIndex - 1).coerceAtLeast(-1)
            }
            onDraftChange(if (historyIndex >= 0) sentHistory[historyIndex] else historyScratch)
        }
    }

    LaunchedEffect(isDragged) {
        if (isDragged) {
            pauseLiveFollowingForUserScroll()
            hideKeyboard()
        }
    }

    LaunchedEffect(
        channelId,
        listState,
        historyPaging?.isLoading,
        historyPaging?.endReached,
        rawMessages.firstOrNull()?.id,
    ) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collectLatest { firstVisibleIndex ->
                if (
                    firstVisibleIndex <= HISTORY_PREFETCH_THRESHOLD &&
                    historyPaging?.isLoading != true &&
                    historyPaging?.endReached != true &&
                    rawMessages.isNotEmpty()
                ) {
                    onLoadOlderHistory()
                }
            }
    }

    LaunchedEffect(
        channelId,
        initialPositionApplied,
        hasChatContent,
        state.isHistoryLoading,
        repeatSavedPosition,
        visibleMessages,
    ) {
        if (state.isHistoryLoading || initialPositionApplied || !hasChatContent) return@LaunchedEffect
        val restore = repeatSavedPosition?.isAtBottom == false && visibleMessages.isNotEmpty()
        val targetIndex = if (restore) {
            ScrollRestorationPolicy.targetIndex(visibleMessages, repeatSavedPosition)
                ?: repeatSavedPosition.firstVisibleItemIndex.coerceIn(0, visibleMessages.lastIndex)
        } else {
            lastContentIndex
        }
        val targetOffset = if (restore) repeatSavedPosition.firstVisibleItemScrollOffset.coerceAtLeast(0) else 0
        listState.scrollToItem(targetIndex, targetOffset)
        liveFollowPausedByUser = restore
        followLiveChat = state.autoScrollEnabled && !restore
        withFrameNanos { }
        initialPositionApplied = true
    }

    LaunchedEffect(channelId, listState, initialPositionApplied) {
        if (!initialPositionApplied) return@LaunchedEffect
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collectLatest { scrolling ->
                if (scrolling) {
                    followLiveChat = false
                    return@collectLatest
                }
                delay(SCROLL_POSITION_SAVE_DELAY_MILLIS)
                val index = listState.firstVisibleItemIndex
                val atBottom = isViewportAtBottom
                if (
                    liveFollowPausedByUser &&
                    LiveChatFollowPolicy.shouldResumeAfterUserScroll(
                        autoScrollEnabled = latestAutoScrollEnabled.value,
                        resumeEligibleAfterUserScroll = resumeEligibleAfterUserScroll,
                        viewportAtBottom = atBottom,
                    )
                ) {
                    liveFollowPausedByUser = false
                }
                resumeEligibleAfterUserScroll = false
                followLiveChat = latestAutoScrollEnabled.value && atBottom && !liveFollowPausedByUser
                onScrollPositionChanged(
                    channelId,
                    latestVisibleMessages.getOrNull(index)?.id,
                    index,
                    listState.firstVisibleItemScrollOffset,
                    atBottom,
                )
            }
    }

    LaunchedEffect(channelId, listState, initialPositionApplied) {
        if (!initialPositionApplied) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.viewportEndOffset }
            .distinctUntilChanged()
            .collectLatest {
                if (
                    latestAutoScrollEnabled.value &&
                    latestFollowLiveChat &&
                    !listState.isScrollInProgress &&
                    latestLastContentIndex.value >= 0
                ) {
                    listState.scrollToItem(latestLastContentIndex.value)
                }
            }
    }

    DisposableEffect(channelId, listState) {
        onDispose {
            val index = listState.firstVisibleItemIndex
            val atBottom = latestFollowLiveChat || isViewportAtBottom
            onScrollPositionChanged(
                channelId,
                latestVisibleMessages.getOrNull(index)?.id,
                index,
                listState.firstVisibleItemScrollOffset,
                atBottom,
            )
        }
    }

    navigationTargetMessageId?.takeIf(String::isNotBlank)?.let { targetId ->
        LaunchedEffect(targetId, initialPositionApplied, messages, repeatPresentation) {
            if (!initialPositionApplied) return@LaunchedEffect
            val canonicalTarget = messages.firstOrNull { it.id == targetId || it.serverMessageId == targetId }
            val canonicalId = canonicalTarget?.id ?: targetId
            val targetIndex = repeatPresentation.visibleIndexFor(canonicalId)
            if (targetIndex != null) {
                liveFollowPausedByUser = true
                followLiveChat = false
                highlightedMessageId = repeatPresentation.anchorFor(canonicalId)
                listState.scrollToItem(targetIndex)
            }
            onNavigationConsumed(targetId)
        }
    }

    LaunchedEffect(
        liveContentKey,
        initialPositionApplied,
        followLiveChat,
        state.autoScrollEnabled,
    ) {
        val hasNewContent = liveContentKey != lastObservedLiveContentKey
        lastObservedLiveContentKey = liveContentKey
        if (!initialPositionApplied || !hasChatContent) return@LaunchedEffect
        if (!state.autoScrollEnabled) {
            if (hasNewContent) followLiveChat = false
            return@LaunchedEffect
        }
        if (!followLiveChat) return@LaunchedEffect
        delay(LIVE_FOLLOW_COALESCE_MILLIS)
        if (latestFollowLiveChat && latestLastContentIndex.value >= 0) {
            listState.scrollToItem(latestLastContentIndex.value)
        }
    }

    LaunchedEffect(initialPositionApplied, followLiveChat, unreadCount, isReadActive, navigationTargetMessageId) {
        if (isReadActive && initialPositionApplied && followLiveChat && unreadCount > 0 && navigationTargetMessageId == null) {
            readBoundary = pending
            onMarkRead()
        }
    }

    val latestOnOpenUser = rememberUpdatedState(onOpenUser)
    val latestOnRetryMessage = rememberUpdatedState(onRetryMessage)
    val openUserFromRow: (ChatMessage) -> Unit = remember(hideKeyboard) {
        { message ->
            hideKeyboard()
            latestOnOpenUser.value(message)
        }
    }
    val openEmoteFromRow: (EmoteDisplayInfo) -> Unit = remember(hideKeyboard) {
        { info ->
            hideKeyboard()
            emoteDetails = info
        }
    }
    val openReplyThreadFromRow: (ChatMessage) -> Unit = remember(hideKeyboard) {
        { message ->
            hideKeyboard()
            replyThreadTarget = message
        }
    }
    val retryMessageFromRow: (ChatMessage) -> Unit = remember {
        { message -> latestOnRetryMessage.value(message) }
    }
    val openActionsFromRow: (ChatMessage) -> Unit = remember(hideKeyboard) {
        { message ->
            hideKeyboard()
            messageActionsTarget = message
        }
    }
    var editValue by remember(instanceKey) { mutableStateOf(TextFieldValue()) }
    val composerValue = if (editValue.text == input) editValue else TextFieldValue(input, TextRange(input.length))
    val composerFocus = remember(instanceKey) { FocusRequester() }
    val latestMention by rememberUpdatedState<(ChatMessage) -> Unit> { message ->
        val updated = appendUserMentionDraft(input, message.userLogin)
        if (updated != input) {
            onDraftChange(updated)
            showEmotePicker = false
            historyIndex = -1
            autocompleteIndex = 0
            composerFocus.requestFocus()
            keyboardController?.show()
        }
    }
    val mentionFromRow: (ChatMessage) -> Unit = remember(instanceKey) { { latestMention(it) } }
    val replyFromRow: (ChatMessage) -> Unit = remember(instanceKey, canWrite) {
        { message ->
            if (canWrite) {
                changeReplyTarget(message)
                showEmotePicker = false
                composerFocus.requestFocus()
                keyboardController?.show()
            }
        }
    }
    val swipeReplyLabel = resourceStrings.string(R.string.chat_swipe_reply)

    Column(Modifier.fillMaxSize()) {
        InteractiveChatOverlayStack(
            poll = interactiveChatState.pollsByChannel[channelId],
            prediction = interactiveChatState.predictionsByChannel[channelId],
            mutation = interactiveChatState.mutationsByChannel[channelId],
            strings = InteractiveOverlayUiStrings(
                pollLabel = resourceStrings.string(R.string.ferventio_interactive_poll_label),
                predictionLabel = resourceStrings.string(R.string.ferventio_interactive_prediction_label),
                votesLabel = resourceStrings.string(R.string.ferventio_interactive_votes_label),
                usersLabel = resourceStrings.string(R.string.ferventio_interactive_users_label),
                pointsLabel = resourceStrings.string(R.string.ferventio_interactive_points_label),
                endPoll = resourceStrings.string(R.string.ferventio_interactive_end_poll),
                archivePoll = resourceStrings.string(R.string.ferventio_interactive_archive_poll),
                lockPrediction = resourceStrings.string(R.string.ferventio_interactive_lock_prediction),
                cancelPrediction = resourceStrings.string(R.string.ferventio_interactive_cancel_prediction),
                resolvePrediction = resourceStrings.string(R.string.ferventio_interactive_resolve_prediction),
                working = resourceStrings.string(R.string.ferventio_interactive_working),
                actionFailed = resourceStrings.string(R.string.ferventio_interactive_action_failed),
                authenticationFailed = resourceStrings.string(R.string.ferventio_interactive_error_authentication),
                permissionFailed = resourceStrings.string(R.string.ferventio_interactive_error_permission),
                rateLimited = resourceStrings.string(R.string.ferventio_interactive_error_rate_limited),
                networkFailed = resourceStrings.string(R.string.ferventio_interactive_error_network),
                serverFailed = resourceStrings.string(R.string.ferventio_interactive_error_server),
                conflictFailed = resourceStrings.string(R.string.ferventio_interactive_error_conflict),
                retry = resourceStrings.string(R.string.ferventio_interactive_retry),
                refresh = resourceStrings.string(R.string.ferventio_interactive_refresh),
            ),
            creationStrings = InteractiveCreationUiStrings(
                createPoll = resourceStrings.string(R.string.ferventio_interactive_create_poll),
                createPrediction = resourceStrings.string(R.string.ferventio_interactive_create_prediction),
                title = resourceStrings.string(R.string.ferventio_interactive_title),
                option = resourceStrings.string(R.string.ferventio_interactive_option),
                addOption = resourceStrings.string(R.string.ferventio_interactive_add_option),
                removeOption = resourceStrings.string(R.string.ferventio_interactive_remove_option),
                durationSeconds = resourceStrings.string(R.string.ferventio_interactive_duration_seconds),
                channelPointsVoting = resourceStrings.string(R.string.ferventio_interactive_channel_points_voting),
                pointsPerVote = resourceStrings.string(R.string.ferventio_interactive_points_per_vote),
                create = resourceStrings.string(R.string.ferventio_interactive_create),
                cancel = resourceStrings.string(R.string.ferventio_moderation_cancel),
            ),
            canManagePoll = interactiveCapabilities.canManagePolls,
            canManagePrediction = interactiveCapabilities.canManagePredictions,
            onCreatePoll = onCreatePoll,
            onCreatePrediction = onCreatePrediction,
            onEndPoll = {
                interactiveChatState.pollsByChannel[channelId]?.id?.let { pollId ->
                    onEndPoll(pollId, false)
                }
            },
            onArchivePoll = {
                interactiveChatState.pollsByChannel[channelId]?.id?.let { pollId ->
                    onEndPoll(pollId, true)
                }
            },
            onLockPrediction = {
                interactiveChatState.predictionsByChannel[channelId]?.id?.let(onLockPrediction)
            },
            onCancelPrediction = {
                interactiveChatState.predictionsByChannel[channelId]?.id?.let(onCancelPrediction)
            },
            onResolvePrediction = { outcomeId ->
                interactiveChatState.predictionsByChannel[channelId]?.id?.let { predictionId ->
                    onResolvePrediction(predictionId, outcomeId)
                }
            },
            onRecoverMutation = onRecoverInteractiveMutation,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )

        pinnedMessage?.let { pinned ->
            PinnedMessageBanner(
                pinned = pinned,
                canUnpin = canManagePinnedMessages,
                onOpen = { navigateToMessage(pinned.messageId) },
                onUnpin = { onUnpinMessage(channelId, pinned.messageId) },
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(userScrollConnection)
                    .testTag(CHAT_LIST_TEST_TAG)
                    .semantics {
                        if (BuildConfig.PERFORMANCE_TESTING) {
                            contentDescription = CHAT_LIST_TEST_TAG
                        }
                    }
                    .alpha(if (initialPositionApplied || !hasChatContent) 1f else 0f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp),
            ) {
                items(
                    items = visibleMessages,
                    key = { message -> message.id.ifBlank { message.hashCode().toString() } },
                    contentType = { message -> message.type.name },
                ) { message ->
                    Column {
                        if (message.id == firstNew) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HorizontalDivider(Modifier.weight(1f))
                                VerbatimText(resourceStrings.string(R.string.chat_unread_divider),
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                HorizontalDivider(Modifier.weight(1f))
                            }
                        }
                        val rowDecoration by remember(message.id) {
                            derivedStateOf(structuralEqualityPolicy()) {
                                latestMessageDecorations[message.id] ?: MessageDecoration()
                            }
                        }
                        val allowQuickActions = canModerateChannel && canWrite && !rowDecoration.isIgnored
                        val swipes = quickModerationPreference.swipes
                        ModerationSwipeRow(
                            message = message,
                            ownUserId = currentUserId,
                            canModerate = allowQuickActions,
                            swipes = swipes,
                            confirm = quickModerationPreference.confirmActions,
                            onAction = { action ->
                                when (action) {
                                    SwipeAction.Delete -> onDeleteMessage(message)
                                    SwipeAction.Ban -> onQuickBan(message)
                                    is SwipeAction.Timeout -> onQuickTimeout(message, action.seconds)
                                }
                            },
                        ) {
                            MessageRow(
                                message = message,
                                profile = profilesById[message.userId],
                                hydratedUserColor = state.userColorsById[message.userId],
                                showAvatar = state.showAvatars,
                                showBadges = state.showBadges,
                                showTimestamp = state.showTimestamps,
                                showQuickBanButton = quickModerationPreference.showBan,
                                showQuickDeleteButton = quickModerationPreference.showDelete,
                                canModerate = allowQuickActions,
                                quickModerationStrings = quickModerationStrings,
                                onQuickBan = onQuickBan,
                                confirmQuickActions = quickModerationPreference.confirmActions,
                                onMention = if (canWrite) mentionFromRow else null,
                                onQuickDelete = onDeleteMessage,
                                showDeletedMessageContent = state.showDeletedMessageContent,
                                animateEmotes = state.animateEmotes &&
                                    message.id in visibleMessageIds,
                                emoteScalePercent = channelStyle.emotes ?: state.emoteScalePercent,
                                fontRatio = channelStyle.fontRatio(state),
                                messageDensity = channelStyle.density ?: state.messageDensity,
                                chatNameStyle = state.chatNameStyle,
                                wrapMessageLines = state.wrapMessageLines,
                                mentionColorArgb = channelStyle.mention ?: state.mentionColorArgb,
                                renderAssets = messageRenderAssets,
                                frankerFaceZBadges = ffzBadgeListsByUser[message.userId]
                                    ?: ImmutableBadgeAssetList.Empty,
                                onOpenUser = openUserFromRow,
                                onOpenEmote = openEmoteFromRow,
                                ownUserId = currentUserId,
                                highlighted = highlightedMessageId == message.id,
                                decoration = rowDecoration,
                                onNavigateToMessage = navigateToMessage,
                                onOpenReplyThread = openReplyThreadFromRow,
                                onRetry = retryMessageFromRow,
                                onOpenActions = openActionsFromRow,
                                onReply = replyFromRow,
                                moderationHoldMillis = if (allowQuickActions && swipes.enabled && swipes.right.isNotEmpty())
                                    swipes.holdMillis else DEFAULT_MODERATION_HOLD_MS,
                                swipeLabel = swipeReplyLabel.takeIf { canWrite && swipePreference.enabled },
                                previewStrings = resourceStrings.takeIf { previewPreference.enabled },
                            )
                        }
                        repeatPresentation.summariesByAnchorId[message.id]?.let { summary ->
                            ChatRepeatCountBadge(
                                summary = summary,
                                modifier = Modifier.padding(start = 8.dp, top = 1.dp, bottom = 2.dp),
                            )
                        }
                    }
                }
                items(
                    items = heldAutoModMessages,
                    key = { held -> "automod:${held.messageId}" },
                    contentType = { "automod-held" },
                ) { held ->
                    AutoModSwipeRow(
                        enabled = canModerateChannel && canWrite,
                        onDecision = { onAutoModDecision(held.messageId, it) },
                    ) {
                        AutoModInlineReviewCard(
                            message = held,
                            onApprove = { onAutoModDecision(held.messageId, true) },
                            onDeny = { onAutoModDecision(held.messageId, false) },
                        )
                    }
                }
            }

            if (!hasChatContent && filterQuery.isBlank() && !state.isHistoryLoading && historyPaging?.isLoading != true) {
                VerbatimText(
                    text = resourceStrings.string(R.string.chat_waiting_for_messages),
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (historyPaging?.isLoading == true) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(),
                )
            }
            if (initialPositionApplied && hasChatContent) {
                if (firstNew != null && !visited && !boundaryVisible) {
                    ChatJumpButton(
                        label = resourceStrings.string(R.string.chat_unread_jump, compactCount(boundary.displayUnreadCount)),
                        upwards = (repeatPresentation.visibleIndexFor(firstNew) ?: 0) < listState.firstVisibleItemIndex,
                        onClick = { navigateToMessage(firstNew) },
                        modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 8.dp, vertical = 4.dp),
                        dismissLabel = localizedString("Закрыть"),
                        onDismiss = { visited = true },
                    )
                }
                ChatLiveJump(
                    visible = !followLiveChat && listState.canScrollForward,
                    label = resourceStrings.string(R.string.ferventio_jump_to_live_chat),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    liveFollowPausedByUser = false
                    resumeEligibleAfterUserScroll = false
                    followLiveChat = state.autoScrollEnabled
                    readBoundary = null
                    visited = true
                    coroutineScope.launch {
                        listState.scrollToItem(lastContentIndex)
                        onScrollPositionChanged(
                            channelId, visibleMessages.lastOrNull()?.id, lastContentIndex, 0, true,
                        )
                        if (isReadActive) onMarkRead()
                    }
                }
            }
        }

        replyTarget?.let { target ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        LocalizedText(
                            "Ответ для ${verbatimArgument(target.userDisplayName)}",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        VerbatimText(
                            target.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                        )
                    }
                    IconButton(onClick = { changeReplyTarget(null) }) {
                        Icon(Icons.Default.Close, contentDescription = localizedString("Отменить ответ"))
                    }
                }
            }
        }

        state.rateLimitsByChannel[channelId]?.let { rateLimit ->
            ChatRateLimitBanner(rateLimit)
        }

        if (!canWrite) {
            GuestChatButton(
                label = localizedString("Войди через Twitch, чтобы писать"),
                onAuthenticate = onAuthenticate,
                enabled = !state.isAuthorizing,
            )
            return@Column
        }

        InlineComposerAutocomplete(
            suggestions = suggestions,
            selectedIndex = autocompleteIndex,
            onSelect = applySuggestion,
            onOpenEmoteInfo = { suggestion ->
                hideKeyboard()
                emoteDetails = suggestion.asset.toDisplayInfo()
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            composerLeadingContent()
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = composerValue,
                        onValueChange = { value ->
                            editValue = value
                            if (value.text == input) return@BasicTextField
                            onDraftChange(value.text.take(500))
                            historyIndex = -1
                            autocompleteIndex = 0
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(composerFocus)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) showEmotePicker = false
                            }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when (event.key) {
                                    Key.DirectionDown -> {
                                        if (suggestions.isNotEmpty()) {
                                            autocompleteIndex = (autocompleteIndex + 1).coerceAtMost(suggestions.lastIndex)
                                        } else {
                                            moveThroughHistory(false)
                                        }
                                        true
                                    }
                                    Key.DirectionUp -> {
                                        if (suggestions.isNotEmpty()) {
                                            autocompleteIndex = (autocompleteIndex - 1).coerceAtLeast(0)
                                        } else {
                                            moveThroughHistory(true)
                                        }
                                        true
                                    }
                                    Key.Tab -> suggestions.getOrNull(autocompleteIndex)?.let(applySuggestion) != null
                                    Key.Enter -> when {
                                        suggestions.isNotEmpty() && !event.isShiftPressed -> {
                                            suggestions.getOrNull(autocompleteIndex)?.let(applySuggestion)
                                            true
                                        }
                                        state.sendOnEnter && !event.isShiftPressed -> {
                                            submitMessage()
                                            true
                                        }
                                        else -> false
                                    }
                                    else -> false
                                }
                            },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = if (composerRichText == null) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                Color.Transparent
                            },
                        ),
                        visualTransformation = composerVisualTransformation,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            imeAction = if (state.sendOnEnter) ImeAction.Send else ImeAction.Default,
                        ),
                        keyboardActions = KeyboardActions(onSend = { submitMessage() }),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (input.isEmpty()) {
                                    LocalizedText(
                                        "Сообщение",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    )
                                } else {
                                    composerRichText?.let { richText ->
                                        VerbatimText(
                                            text = richText.annotatedText,
                                            inlineContent = richText.inlineContent,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                            ),
                                            maxLines = 4,
                                        )
                                    }
                                }
                                innerTextField()
                            }
                        },
                    )
                    if (input.any(Char::isLetter)) {
                        val layoutLabel = resourceStrings.string(R.string.draft_layout)
                        IconButton(
                            onClick = {
                                val updated = switchDraftLayout(composerValue)
                                editValue = updated
                                onDraftChange(updated.text)
                                historyIndex = -1
                                autocompleteIndex = 0
                            },
                            modifier = Modifier.height(34.dp).semantics { contentDescription = layoutLabel },
                        ) {
                            VerbatimText("Я⇄A", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    IconButton(
                        onClick = {
                            val opening = !showEmotePicker
                            if (opening) hideKeyboard()
                            showEmotePicker = opening
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.Default.InsertEmoticon,
                            contentDescription = localizedString("Каталог эмоутов"),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            FilledIconButton(
                onClick = submitMessage,
                enabled = input.isNotBlank(),
                modifier = Modifier.size(44.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                ),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = localizedString("Отправить"), modifier = Modifier.size(20.dp))
            }
        }

        if (isReadActive && !showEmotePicker) {
            PreloadPickerEmotes(remember(prepared) { prepared.searchIndex.byUsageKey.values.take(8) }, 46.dp)
        }
        if (showEmotePicker) {
            val pickerIndex = remember(prepared, state.recentEmoteKeys, state.favoriteEmoteKeys) {
                EmotePickerIndex(prepared, state.recentEmoteKeys, state.favoriteEmoteKeys)
            }
            TwitchStyleEmotePickerPanel(
                channelName = channel?.displayName ?: "Канал",
                index = pickerIndex,
                onDismiss = { showEmotePicker = false },
                onSelect = { asset ->
                    val updated = insertComposerEmote(composerValue, asset.code)
                    if (updated != composerValue) {
                        editValue = updated
                        onDraftChange(updated.text)
                        historyIndex = -1
                        autocompleteIndex = 0
                    }
                },
                onOpenInfo = { emoteDetails = it.toDisplayInfo() },
                onToggleFavorite = onToggleFavoriteEmote,
            )
        }
    }

    replyThreadTarget?.let { target ->
        ReplyThreadSheet(
            target = target,
            messages = rawMessages,
            strings = resourceStrings,
            load = if (state.localHistoryEnabled) loadThread else null,
            ignores = state.ignoreRules,
            onDismiss = { replyThreadTarget = null },
            onNavigate = { message ->
                replyThreadTarget = null
                if (rawMessages.any { it.id == message.id }) navigateToMessage(message.id)
                else onOpenStoredMessage(message)
            },
            onReply = if (canWrite) { message ->
                replyThreadTarget = null
                changeReplyTarget(message)
            } else null,
        )
    }
    messageActionsTarget?.let { original ->
        val target = rawMessages.firstOrNull { it.id == original.id }
        if (target == null || (target.isDeleted && !state.showDeletedMessageContent)) {
            LaunchedEffect(original.id) { messageActionsTarget = null }
            return@let
        }
        MessageActionsSheet(
            message = target,
            canModerate = target.channelId in state.moderatedChannelIds && !target.isDeleted,
            canPin = target.channelId in state.moderatedChannelIds &&
                !target.isSystem &&
                !target.isDeleted &&
                target.outgoingState != OutgoingMessageState.SENDING &&
                target.outgoingState != OutgoingMessageState.FAILED,
            isPinned = pinnedMessage?.messageId == (target.serverMessageId ?: target.id),
            onDismiss = { messageActionsTarget = null },
            onReply = {
                messageActionsTarget = null
                changeReplyTarget(target)
            },
            onOpenThread = {
                messageActionsTarget = null
                replyThreadTarget = target
            },
            onNavigateToParent = target.reply?.parentMessageId?.let { parentId ->
                {
                    messageActionsTarget = null
                    navigateToMessage(parentId)
                }
            },
            onCopy = {
                clipboardManager.setText(AnnotatedString(target.text))
                messageActionsTarget = null
            },
            onOpenUser = {
                messageActionsTarget = null
                onOpenUser(target)
            },
            onPin = {
                messageActionsTarget = null
                onPinMessage(target)
            },
            onDelete = {
                messageActionsTarget = null
                onDeleteMessage(target)
            },
        )
    }
    pendingModerationMacro?.let { pending ->
        ModerationMacroConfirmationDialog(
            expandedCommand = pending.expandedCommand,
            strings = ModerationMacroConfirmationStrings(
                title = resourceStrings.string(R.string.ferventio_moderation_macro_confirmation_title),
                description = resourceStrings.string(R.string.ferventio_moderation_macro_confirmation_description),
                execute = resourceStrings.string(R.string.ferventio_moderation_macro_execute),
                cancel = resourceStrings.string(R.string.ferventio_moderation_cancel),
            ),
            onDismiss = { pendingModerationMacro = null },
            onConfirm = {
                pendingModerationMacro = null
                onExecuteModerationCommand(pending.command)
                onDraftChange("")
                changeReplyTarget(null)
                historyIndex = -1
                historyScratch = ""
                autocompleteIndex = 0
            },
        )
    }
    pendingNukeConfig?.let { config ->
        NukePreviewSheet(
            messages = rawMessages,
            initialConfig = config,
            strings = NukePreviewUiStrings(
                title = resourceStrings.string(R.string.ferventio_nuke_preview_title),
                queryLabel = resourceStrings.string(R.string.ferventio_nuke_query_label),
                plainText = resourceStrings.string(R.string.ferventio_nuke_plain_text),
                regex = resourceStrings.string(R.string.ferventio_nuke_regex),
                caseSensitive = resourceStrings.string(R.string.ferventio_nuke_case_sensitive),
                timeWindow = resourceStrings.string(R.string.ferventio_nuke_time_window),
                excludeBroadcaster = resourceStrings.string(R.string.ferventio_nuke_exclude_broadcaster),
                excludeModerators = resourceStrings.string(R.string.ferventio_nuke_exclude_moderators),
                excludeVips = resourceStrings.string(R.string.ferventio_nuke_exclude_vips),
                matchedMessages = resourceStrings.string(R.string.ferventio_nuke_matched_messages),
                matchedUsers = resourceStrings.string(R.string.ferventio_nuke_matched_users),
                excludedMatches = resourceStrings.string(R.string.ferventio_nuke_excluded_matches),
                samples = resourceStrings.string(R.string.ferventio_nuke_samples),
                showAllMatches = resourceStrings.string(R.string.ferventio_nuke_show_all_matches),
                showExamples = resourceStrings.string(R.string.ferventio_nuke_show_examples),
                allMatchedUsers = resourceStrings.string(R.string.ferventio_nuke_all_matched_users),
                noMatches = resourceStrings.string(R.string.ferventio_nuke_no_matches),
                confirm = resourceStrings.string(R.string.ferventio_nuke_confirm),
                cancel = resourceStrings.string(R.string.ferventio_nuke_cancel),
            ),
            onDismiss = { pendingNukeConfig = null },
            onConfirm = { plan ->
                pendingNukeConfig = null
                onExecuteNuke(plan)
                onDraftChange("")
                changeReplyTarget(null)
                historyIndex = -1
                historyScratch = ""
                autocompleteIndex = 0
            },
        )
    }
    emoteDetails?.let { info ->
        val asset = emoteCatalogByProviderAndId[info.provider to info.id]
        val favorite = asset != null && asset.usageKey in state.favoriteEmoteKeys
        EmoteDetailsDialog(
            info = info,
            onDismiss = { emoteDetails = null },
            favoriteLabel = asset?.let {
                resourceStrings.string(if (favorite) R.string.emote_favorite_remove else R.string.emote_favorite_add)
            },
            favorite = favorite,
            onToggleFavorite = { if (asset != null) onToggleFavoriteEmote(asset) },
        )
    }
}