package io.ferventio.app.ui

import io.ferventio.app.twitch.LoadViewerLogs

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TextButton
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
import kotlinx.coroutines.flow.first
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
import io.ferventio.app.BuildConfig
import io.ferventio.app.domain.AutoModHeldMessage
import io.ferventio.app.domain.AutoModMessageStatus
import io.ferventio.app.domain.ChatAssetResolver
import io.ferventio.app.domain.ChatBadge
import io.ferventio.app.domain.ChatBadgeAsset
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ComposerAutocomplete
import io.ferventio.app.domain.ComposerEmoteVisuals
import io.ferventio.app.domain.ComposerSuggestion
import io.ferventio.app.domain.ChatFragment
import io.ferventio.app.R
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
import io.ferventio.app.domain.ConnectionStatus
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
import io.ferventio.app.data.isTwitchUserId
import io.ferventio.shared.ui.chat.chatMentionColor
import io.ferventio.app.domain.UserCardBanState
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


@Composable
internal fun UserCardDragHandle(
    expanded: Boolean,
    onExpand: () -> Unit,
    onPartialExpand: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(expanded) {
                var accumulatedDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDrag += dragAmount
                    },
                    onDragEnd = {
                        when {
                            accumulatedDrag < -24f -> onExpand()
                            accumulatedDrag > 24f -> onPartialExpand()
                        }
                        accumulatedDrag = 0f
                    },
                    onDragCancel = { accumulatedDrag = 0f },
                )
            }
            .clickable {
                if (expanded) onPartialExpand() else onExpand()
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
        ) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UserCardSheet(
    cardState: UserCardUiState,
    accountId: String?,
    channelLogin: String?,
    canReadModLog: Boolean,
    loadLogs: LoadViewerLogs,
    channelMessages: List<ChatMessage>,
    ignoreRules: List<IgnoreRule>,
    loadStored: (suspend (String) -> List<ChatMessage>)?,
    onReplyToMessage: (ChatMessage) -> Unit,
    loadThread: LoadThread? = null,
    loadViewer: (suspend () -> List<ChatMessage>)? = null,
    isAuthenticated: Boolean,
    showTimestamp: Boolean,
    showBadges: Boolean,
    showDeletedMessageContent: Boolean,
    animateEmotes: Boolean,
    emoteScalePercent: Int,
    messageDensity: MessageDensity,
    chatNameStyle: ChatNameStyle,
    wrapMessageLines: Boolean,
    mentionColorArgb: Long,
    badgeAssetsByChannel: Map<String, Map<String, ChatBadgeAsset>>,
    frankerFaceZBadgesByUserId: Map<String, List<ChatBadgeAsset>>,
    frankerFaceZChannelBadgesByChannel: Map<String, Map<String, List<ChatBadgeAsset>>>,
    cheermoteAssetsByChannel: Map<String, Map<String, List<CheermoteAsset>>>,
    emoteCatalogByChannel: Map<String, List<ThirdPartyEmoteAsset>>,
    timeoutPresetsSeconds: List<Int>,
    showBanAction: Boolean,
    moderationActionOrder: List<String>,
    appLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onMention: () -> Unit,
    onTimeout: (String, String, String, Int) -> Unit,
    onBan: (String, String, String) -> Unit,
    onUnban: (String, String, String) -> Unit,
    onWarn: (String, String, String, String) -> Unit,
    onBlock: (String, String, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val sheetScope = rememberCoroutineScope()
    var emoteDetails by remember { mutableStateOf<EmoteDisplayInfo?>(null) }
    var showWarnDialog by rememberSaveable { mutableStateOf(false) }
    var warnReason by rememberSaveable { mutableStateOf("") }
    var pendingDangerAction by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    @Suppress("DEPRECATION") // LocalClipboard migration requires suspend clipboard writes.
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val knownPermanentlyBannedUserIds = LocalKnownPermanentlyBannedUserIds.current
    val userCardStrings = rememberAppStrings(appLanguage)
    val moderationPreferences = rememberQuickModerationPreferenceState()
    val recentListState = androidx.compose.runtime.key(accountId, cardState.data?.channelId, cardState.data?.user?.id) {
        rememberLazyListState()
    }
    val recentListDragged by recentListState.interactionSource.collectIsDraggedAsState()
    val hideKeyboard = {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }
    val cardData = cardState.data
    val resolvedPermanentBan = remember(
        cardData?.user?.id,
        cardData?.localActions,
        knownPermanentlyBannedUserIds,
    ) {
        cardData?.let { data ->
            UserCardBanState.resolve(
                knownPermanentlyBanned = data.user.id in knownPermanentlyBannedUserIds,
                localActions = data.localActions,
            )
        } ?: false
    }
    var permanentBanOverride by remember(
        cardData?.channelId,
        cardData?.user?.id,
        resolvedPermanentBan,
    ) {
        mutableStateOf<Boolean?>(null)
    }
    val isPermanentlyBanned = permanentBanOverride ?: resolvedPermanentBan

    LaunchedEffect(recentListDragged) {
        if (recentListDragged) hideKeyboard()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = {
            UserCardDragHandle(
                expanded = sheetState.currentValue == SheetValue.Expanded,
                onExpand = { sheetScope.launch { sheetState.expand() } },
                onPartialExpand = { sheetScope.launch { sheetState.partialExpand() } },
            )
        },
    ) {
        val data = cardData
        val userCardEmoteCatalogByProviderAndId = remember(data?.channelId, emoteCatalogByChannel) {
            data?.channelId
                ?.let(emoteCatalogByChannel::get)
                .orEmpty()
                .associateBy { asset -> asset.provider to asset.id }
        }
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (cardState.isLoading) CircularProgressIndicator()
                else LocalizedText(cardState.errorMessage ?: "Нет данных")
            }
            return@ModalBottomSheet
        }

        val userCardRenderAssets = remember(
            data.channelId,
            badgeAssetsByChannel,
            cheermoteAssetsByChannel,
            userCardEmoteCatalogByProviderAndId,
        ) {
            MessageRenderAssets(
                badgeAssets = badgeAssetsByChannel[data.channelId].orEmpty(),
                cheermoteAssets = cheermoteAssetsByChannel[data.channelId].orEmpty(),
                emoteCatalogByProviderAndId = userCardEmoteCatalogByProviderAndId,
            )
        }
        val userCardFfzBadgesByUser = remember(
            data.channelId,
            frankerFaceZBadgesByUserId,
            frankerFaceZChannelBadgesByChannel,
        ) {
            val channelBadges = frankerFaceZChannelBadgesByChannel[data.channelId].orEmpty()
            (frankerFaceZBadgesByUserId.keys + channelBadges.keys).associateWith { userId ->
                ImmutableBadgeAssetList(
                    (frankerFaceZBadgesByUserId[userId].orEmpty() + channelBadges[userId].orEmpty())
                        .distinctBy(ChatBadgeAsset::key),
                )
            }
        }

        val notes = LocalViewerNotes.current
        val personal = notes?.get(data.user.id)
        val strings = rememberAppResourceStrings(appLanguage)
        val archive = rememberChatToggleState(VIEWER_PUBLIC_ARCHIVE)
        val logsAvailable = channelLogin != null && isTwitchUserId(data.user.id)
        val history = rememberViewerHistory(
            accountId, data.channelId, data.user.id,
            canReadModLog = logsAvailable && canReadModLog,
            useArchive = logsAvailable && archive.enabled,
            load = loadLogs,
        )
        LaunchedEffect(sheetState) {
            snapshotFlow { sheetState.currentValue }.first { it != SheetValue.Hidden }
            if (sheetState.currentValue == SheetValue.PartiallyExpanded) sheetState.expand()
        }
        val color = personal?.color?.let { chatMentionColor(it, MaterialTheme.colorScheme.surface) }
            ?: twitchUserColor(data.recentMessages.firstOrNull()?.color, data.user.id)
        val roleLabel = when (data.role) {
            io.ferventio.app.domain.ChannelUserRole.BROADCASTER -> "Владелец канала"
            io.ferventio.app.domain.ChannelUserRole.MODERATOR -> "Модератор"
            io.ferventio.app.domain.ChannelUserRole.VIP -> "VIP"
            io.ferventio.app.domain.ChannelUserRole.SUBSCRIBER -> "Подписчик"
            io.ferventio.app.domain.ChannelUserRole.VIEWER -> "Зритель"
        }
        val profileMessageBadges = data.recentMessages.lastOrNull { it.badges.isNotEmpty() }?.badges.orEmpty()
        val profileFfzBadges = (
            frankerFaceZBadgesByUserId[data.user.id].orEmpty() +
                frankerFaceZChannelBadgesByChannel[data.channelId]?.get(data.user.id).orEmpty()
            ).distinctBy(ChatBadgeAsset::key)

        LazyColumn(
            modifier = Modifier.fillMaxWidth().imePadding().testTag("viewer-card-list"),
            userScrollEnabled = !recentListDragged,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 14.dp,
                end = 14.dp,
                bottom = 18.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(key = "profile-header") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(
                        imageUrl = data.user.profileImageUrl,
                        displayName = data.user.displayName,
                        color = color,
                        modifier = Modifier.size(76.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        VerbatimText(
                            personal?.alias?.takeIf { it.isNotBlank() } ?: data.user.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        VerbatimText(
                            "@${data.user.login}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        VerbatimText("ID: ${data.user.id}", style = MaterialTheme.typography.bodySmall)
                        LocalizedText(roleLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        if (showBadges && (profileMessageBadges.isNotEmpty() || profileFfzBadges.isNotEmpty())) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(top = 5.dp),
                            ) {
                                items(profileMessageBadges, key = { "${it.setId}/${it.id}" }) { badge ->
                                    ChatBadgeIcon(
                                        badge = badge,
                                        asset = ChatAssetResolver.badgeAsset(
                                            badge,
                                            badgeAssetsByChannel[data.channelId].orEmpty(),
                                        ),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                items(profileFfzBadges, key = { it.key }) { asset ->
                                    ChatBadgeAssetIcon(asset = asset, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                    if (cardState.isLoading) CircularProgressIndicator(Modifier.size(24.dp))
                }
            }

            if (notes != null && isTwitchUserId(data.user.id)) {
                item(key = "viewer-note") { ViewerNoteAction(data.user, notes, strings) }
            }

            if (data.user.createdAt != null || data.followerInfo.followedAt != null ||
                data.subscriptionStatusHidden || data.subscriberMonths != null || data.isCurrentlySubscribed == true
            ) {
                item(key = "profile-details") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            data.user.createdAt?.let {
                                LocalizedText("Аккаунт создан: ${formatProfileDate(it)}", style = MaterialTheme.typography.bodySmall)
                            }
                            data.followerInfo.followedAt?.let { followedAt ->
                                LocalizedText(
                                    "Фолловит с ${formatProfileDate(followedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            when {
                                data.subscriptionStatusHidden -> LocalizedText(
                                    "Данные подписки скрыты пользователем",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                data.subscriberMonths != null -> {
                                    val months = data.subscriberMonths
                                    val tier = data.subscriberTier
                                    val subscriptionText = when {
                                        data.isCurrentlySubscribed == false && tier != null ->
                                            "Ранее подписывался: $months мес., tier $tier"
                                        data.isCurrentlySubscribed == false -> "Ранее подписывался: $months мес."
                                        tier != null -> "Подписка: $months мес., tier $tier"
                                        else -> "Подписка: $months мес."
                                    }
                                    LocalizedText(subscriptionText, style = MaterialTheme.typography.bodySmall)
                                }
                                data.isCurrentlySubscribed == true -> LocalizedText(
                                    "Активная подписка",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }

            cardState.errorMessage?.let { error ->
                item(key = "profile-error") { LocalizedText(error, color = MaterialTheme.colorScheme.error) }
            }

            item(key = "profile-actions") {
                LocalizedText("Действия", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (history.selectedId == null) item {
                        FilledTonalButton(
                            onClick = onReply,
                            enabled = isAuthenticated && (data.sourceMessageId != null || data.recentMessages.isNotEmpty()),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            LocalizedText("Ответить")
                        }
                    }
                    item {
                        FilledTonalButton(onClick = onMention, enabled = isAuthenticated) {
                            LocalizedText("@")
                            Spacer(Modifier.width(5.dp))
                            LocalizedText("Упомянуть")
                        }
                    }
                    item {
                        OutlinedButton(onClick = { clipboardManager.setText(AnnotatedString(data.user.login)) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            VerbatimText(strings.string(R.string.logs_copy_login))
                        }
                    }
                    item {
                        OutlinedButton(onClick = { uriHandler.openUri("https://www.twitch.tv/${data.user.login}") }) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            LocalizedText("Twitch")
                        }
                    }
                    if (isAuthenticated) {
                        item {
                            OutlinedButton(
                                onClick = {
                                    if (moderationPreferences.confirmActions) pendingDangerAction = "block"
                                    else onBlock(data.channelId, data.user.id, data.user.login)
                                },
                            ) {
                                Icon(Icons.Default.Block, contentDescription = null)
                                Spacer(Modifier.width(5.dp))
                                LocalizedText(userCardStrings.moderationBlock)
                            }
                        }
                    }
                }
            }

            if (ChatPresentationPolicy.shouldShowModeratorActions(isAuthenticated, data.canModerate)) {
                item(key = "moderation-actions") {
                    val allowedIds = remember(timeoutPresetsSeconds, showBanAction, isPermanentlyBanned) {
                        buildList {
                            timeoutPresetsSeconds.distinct().forEach { add("timeout:$it") }
                            add("warn")
                            if (isPermanentlyBanned) add("unban")
                            else if (showBanAction) add("ban")
                        }
                    }
                    val orderedIds = remember(moderationActionOrder, allowedIds) {
                        (moderationActionOrder.filter { it in allowedIds } + allowedIds).distinct()
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            LocalizedText(
                                userCardStrings.moderationTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                items(orderedIds, key = { it }) { actionId ->
                                    when {
                                        actionId.startsWith("timeout:") -> {
                                            val seconds = actionId.substringAfter(':').toIntOrNull()
                                            if (seconds != null) {
                                                FilledTonalButton(
                                                    onClick = { onTimeout(data.channelId, data.user.id, data.user.login, seconds) },
                                                ) {
                                                    Icon(Icons.Default.Timer, contentDescription = null)
                                                    Spacer(Modifier.width(5.dp))
                                                    VerbatimText(formatLocalizedDuration(seconds, userCardStrings))
                                                }
                                            }
                                        }
                                        actionId == "warn" -> OutlinedButton(onClick = { showWarnDialog = true }) {
                                            Icon(Icons.Default.ErrorOutline, contentDescription = null)
                                            Spacer(Modifier.width(5.dp))
                                            LocalizedText(userCardStrings.moderationWarn)
                                        }
                                        actionId == "ban" -> Button(
                                            onClick = {
                                                if (moderationPreferences.confirmActions) pendingDangerAction = "ban"
                                                else {
                                                    onBan(data.channelId, data.user.id, data.user.login)
                                                    permanentBanOverride = true
                                                }
                                            },
                                        ) {
                                            Icon(Icons.Default.Block, contentDescription = null)
                                            Spacer(Modifier.width(5.dp))
                                            LocalizedText(userCardStrings.moderationBan)
                                        }
                                        actionId == "unban" -> OutlinedButton(
                                            onClick = {
                                                if (moderationPreferences.confirmActions) pendingDangerAction = "unban"
                                                else {
                                                    onUnban(data.channelId, data.user.id, data.user.login)
                                                    permanentBanOverride = false
                                                }
                                            },
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null)
                                            Spacer(Modifier.width(5.dp))
                                            LocalizedText(userCardStrings.moderationUnban)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "recent-messages") {
                ViewerHistoryList(
                    history = history,
                    recent = data.recentMessages,
                    chat = ViewerChat(
                        data.channelId, data.user.id, channelMessages, ignoreRules, loadStored, loadThread, loadViewer,
                        reply = if (isAuthenticated) onReplyToMessage else null,
                        copy = { clipboardManager.setText(AnnotatedString(it)) },
                    ),
                    listState = recentListState,
                    strings = strings,
                    showDeleted = showDeletedMessageContent,
                    showTimestamp = showTimestamp,
                ) { entry, select ->
                    val message = entry.message ?: remember(entry, data.user) {
                        ChatMessage(
                            id = entry.row.id, channelId = data.channelId, channelLogin = channelLogin.orEmpty(),
                            author = io.ferventio.app.domain.ChatAuthor(data.user.id, data.user.login, data.user.displayName),
                            text = entry.row.text, timestamp = java.time.Instant.ofEpochMilli(entry.row.time).toString(),
                            timestampMillis = entry.row.time,
                        )
                    }
                    MessageRow(
                        message = message,
                        profile = data.user.takeIf { it.id == message.userId },
                        showAvatar = false,
                        showBadges = showBadges,
                        showTimestamp = showTimestamp,
                        showDeletedMessageContent = showDeletedMessageContent,
                        animateEmotes = animateEmotes,
                        emoteScalePercent = emoteScalePercent,
                        messageDensity = messageDensity,
                        chatNameStyle = chatNameStyle,
                        wrapMessageLines = wrapMessageLines,
                        mentionColorArgb = mentionColorArgb,
                        renderAssets = userCardRenderAssets,
                        frankerFaceZBadges = userCardFfzBadgesByUser[message.userId]
                            ?: ImmutableBadgeAssetList.Empty,
                        onOpenUser = { select?.invoke() },
                        onOpenActions = { select?.invoke() },
                        onOpenReplyThread = {
                            if (select != null) {
                                select()
                                history.threadOpen = true
                            }
                        },
                        onOpenEmote = {
                            hideKeyboard()
                            emoteDetails = it
                        },
                        onReply = { select?.invoke() },
                    )
                }
            }
        }
    }

    pendingDangerAction?.let { action ->
        val data = cardState.data
        if (data != null) {
            val title = when (action) {
                "ban" -> formatLocalizedString(userCardStrings.moderationBanTitleFormat, data.user.login)
                "unban" -> formatLocalizedString(userCardStrings.moderationUnbanTitleFormat, data.user.login)
                else -> formatLocalizedString(userCardStrings.moderationBlockTitleFormat, data.user.login)
            }
            val body = when (action) {
                "ban" -> userCardStrings.moderationBanBody
                "unban" -> userCardStrings.moderationUnbanBody
                else -> userCardStrings.moderationBlockBody
            }
            AlertDialog(
                onDismissRequest = { pendingDangerAction = null },
                title = { LocalizedText(title) },
                text = { LocalizedText(body) },
                confirmButton = {
                    TextButton(onClick = {
                        when (action) {
                            "ban" -> {
                                onBan(data.channelId, data.user.id, data.user.login)
                                permanentBanOverride = true
                            }
                            "unban" -> {
                                onUnban(data.channelId, data.user.id, data.user.login)
                                permanentBanOverride = false
                            }
                            else -> onBlock(data.channelId, data.user.id, data.user.login)
                        }
                        pendingDangerAction = null
                    }) {
                        LocalizedText(userCardStrings.moderationConfirm)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDangerAction = null }) {
                        LocalizedText(userCardStrings.moderationCancel)
                    }
                },
            )
        }
    }

    if (showWarnDialog) {
        val data = cardState.data
        AlertDialog(
            onDismissRequest = {
                showWarnDialog = false
                warnReason = ""
            },
            title = {
                LocalizedText(
                    formatLocalizedString(
                        userCardStrings.moderationWarnTitleFormat,
                        data?.user?.login.orEmpty(),
                    ),
                )
            },
            text = {
                OutlinedTextField(
                    value = warnReason,
                    onValueChange = { warnReason = it.take(500) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { LocalizedText(userCardStrings.moderationReason) },
                    supportingText = { LocalizedText(userCardStrings.moderationWarnSupportingText) },
                    minLines = 2,
                    maxLines = 4,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val current = cardState.data ?: return@TextButton
                        val reason = warnReason.trim()
                        if (reason.isNotEmpty()) {
                            onWarn(current.channelId, current.user.id, current.user.login, reason)
                            showWarnDialog = false
                            warnReason = ""
                        }
                    },
                    enabled = warnReason.isNotBlank(),
                ) { LocalizedText(userCardStrings.moderationWarn) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showWarnDialog = false
                    warnReason = ""
                }) { LocalizedText(userCardStrings.moderationCancel) }
            },
        )
    }

    emoteDetails?.let { info ->
        EmoteDetailsDialog(info = info, onDismiss = { emoteDetails = null })
    }
}
