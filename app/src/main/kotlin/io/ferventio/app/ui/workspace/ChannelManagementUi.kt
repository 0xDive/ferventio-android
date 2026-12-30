package io.ferventio.app.ui

import io.ferventio.app.R

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.NotificationsPaused
import androidx.compose.ui.semantics.Role
import io.ferventio.app.domain.ChannelNotificationPreferences
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.ferventio.app.domain.NotificationPreferences
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ferventio.app.domain.searchWithLayoutFallback
import io.ferventio.app.domain.ChannelAttention
import io.ferventio.app.domain.AttentionEntry
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.ChatMessage
import io.ferventio.app.domain.ChatMessageType
import io.ferventio.app.domain.ChatSearchDateRange
import io.ferventio.app.domain.ChatSearchParser
import io.ferventio.app.domain.ChatSearchRequest
import io.ferventio.app.domain.ChatSearchScope
import io.ferventio.app.domain.ChatSplit
import io.ferventio.app.domain.FilteredSplit
import io.ferventio.app.application.FerventioController
import io.ferventio.app.domain.FerventioUiState
import io.ferventio.app.domain.MainSection
import io.ferventio.app.domain.MAX_SPLITS_PER_TAB
import io.ferventio.app.domain.SplitLayout
import io.ferventio.app.domain.WorkspaceTab
import io.ferventio.app.push.PushUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

// A push can add a mention before its live chat row increments the unread count.
internal val ChannelAttention.displayUnreadCount: Int
    get() = maxOf(unreadCount, mentionCount)

internal fun nextUnreadChannel(
    channels: List<ChatChannel>,
    activeId: String?,
    attention: Map<String, ChannelAttention>,
): ChatChannel? {
    val start = channels.indexOfFirst { it.id == activeId }
    var firstUnread: ChatChannel? = null
    for (offset in 1..channels.size) {
        val channel = channels[(start + offset) % channels.size]
        if (channel.id == activeId) continue
        val counts = attention[channel.id] ?: continue
        if (counts.mentionCount > 0) return channel
        if (counts.hasUnread && firstUnread == null) firstUnread = channel
    }
    return firstUnread
}

internal fun filterDrawerChannels(
    channels: List<ChatChannel>,
    titles: Map<String, String>,
    query: String,
    favorites: Set<String>? = null,
    liveFirst: Set<String> = emptySet(),
    pinnedFirst: Set<String> = emptySet(),
): List<ChatChannel> {
    val term = query.trim().removePrefix("#").trim()
    val matches = if (term.isEmpty() && favorites == null) channels else searchWithLayoutFallback(term) { text ->
        channels.filter { channel ->
            (favorites == null || channel.id in favorites) &&
                (text.isEmpty() || channel.login.contains(text, ignoreCase = true) ||
                    channel.displayName.contains(text, ignoreCase = true) ||
                    titles[channel.id].orEmpty().contains(text, ignoreCase = true))
        }
    }
    if (pinnedFirst.isEmpty() && liveFirst.isEmpty()) return matches
    return matches.sortedWith(
        compareByDescending<ChatChannel> { it.id in pinnedFirst }.thenByDescending { it.id in liveFirst },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChannelDrawerContent(
    isOpen: Boolean,
    liveCounts: Map<String, Int>,
    canShowLive: Boolean,
    showAvatars: Boolean,
    strings: AppResourceStrings,
    channels: List<ChatChannel>,
    selectedChannelId: String?,
    pinnedChannelIds: List<String>,
    pinnedFirst: Boolean,
    tabTitles: Map<String, String>,
    attention: Map<String, ChannelAttention>,
    drafts: Map<String, String>,
    notifications: NotificationPreferences,
    onDismiss: () -> Unit,
    onAddChannel: () -> Unit,
    onSelectChannel: (String) -> Unit,
    onSelectUnread: (String) -> Unit = onSelectChannel,
    onManageChannel: (String) -> Unit,
    onMoveChannel: (String, Int) -> Unit,
) {
    val pinnedIds = remember(pinnedChannelIds) { pinnedChannelIds.toSet() }

    // Clear a stale query when the list shrinks to one channel, but keep search available.
    val searchScope = channels.size.coerceAtMost(2)
    var showSearch by remember(isOpen, searchScope) { mutableStateOf(false) }
    var query by remember(isOpen, searchScope) { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var preferLive by rememberSaveable { mutableStateOf(false) }
    val mentionTotal = remember(channels, attention) {
        channels.sumOf { (attention[it.id]?.mentionCount ?: 0).coerceAtLeast(0) }
    }
    val unreadChannels = remember(channels, attention) {
        channels.filter { (attention[it.id]?.displayUnreadCount ?: 0) > 0 }
    }
    // Both temporary views span all channels and leave the favorites preference intact.
    var mentionsOnly by remember(isOpen, mentionTotal > 0) { mutableStateOf(false) }
    var unreadOnly by remember(isOpen, unreadChannels.isNotEmpty()) { mutableStateOf(false) }
    val attentionOnly = mentionsOnly || unreadOnly
    val liveFirst = preferLive && canShowLive
    val manualOrder = channels.size > 1 && !showSearch && !favoritesOnly && !attentionOnly && !liveFirst
    val candidates = when {
        mentionsOnly -> remember(unreadChannels, attention) {
            unreadChannels.filter { (attention[it.id]?.mentionCount ?: 0) > 0 }
        }
        unreadOnly -> unreadChannels
        else -> channels
    }
    val favorites = pinnedIds.takeIf { favoritesOnly && !attentionOnly }
    val topIds = if (pinnedFirst) pinnedIds else emptySet()
    val visibleChannels = remember(candidates, tabTitles, query, favorites, liveFirst, liveCounts, topIds) {
        filterDrawerChannels(
            candidates, tabTitles, query,
            favorites = favorites,
            liveFirst = if (liveFirst) liveCounts.keys else emptySet(),
            pinnedFirst = topIds,
        )
    }
    val nextUnread = remember(visibleChannels, selectedChannelId, attention) {
        nextUnreadChannel(visibleChannels, selectedChannelId, attention)
    }
    val listState = rememberLazyListState()
    val topCount = remember(channels, topIds) { channels.count { it.id in topIds } }
    val moveChannel by rememberUpdatedState<(String, Int) -> Unit> { id, target ->
        // The controller stores swipe order. Translate the visible destination back to it.
        val destination = visibleChannels.getOrNull(target)?.id
        val index = channels.indexOfFirst { it.id == destination }
        if (index >= 0) onMoveChannel(id, index)
    }
    val reorder = remember(listState, topCount) {
        DrawerReorder(listState, topCount) { id, index -> moveChannel(id, index) }
    }
    SideEffect { reorder.restoreAnchor(visibleChannels) }
    val edge = with(LocalDensity.current) { 36.dp.toPx() }
    LaunchedEffect(reorder.dragging, edge) {
        if (reorder.dragging != null) reorder.scrollAtEdges(edge)
    }
    LaunchedEffect(query, favoritesOnly, mentionsOnly, unreadOnly, liveFirst, pinnedFirst) {
        listState.scrollToItem(0)
    }
    ModalDrawerSheet(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 340.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            if (showSearch) {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                val closeSearch = {
                    query = ""
                    showSearch = false
                }
                BackHandler(enabled = isOpen, onBack = closeSearch)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).padding(horizontal = 12.dp, vertical = 2.dp),
                    shape = MaterialTheme.shapes.large,
                    leadingIcon = {
                        IconButton(onClick = closeSearch) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, localizedString("Назад"))
                        }
                    },
                    singleLine = true,
                    placeholder = { LocalizedText("Поиск") },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = localizedString("Очистить поиск"))
                            }
                        }
                    },
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LocalizedText(
                        "Каналы",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (channels.isNotEmpty()) {
                        IconButton(onClick = { showSearch = true }) {
                            Icon(Icons.Default.Search, contentDescription = strings.string(R.string.drawer_search))
                        }
                    }
                    IconButton(onClick = onAddChannel) {
                        Icon(Icons.Default.Add, contentDescription = localizedString("Добавить канал"))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = localizedString("Закрыть список каналов"))
                    }
                }
            }
            if (channels.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item {
                        FilterChip(
                            selected = favorites != null,
                            onClick = {
                                favoritesOnly = favorites == null
                                mentionsOnly = false
                                unreadOnly = false
                            },
                            leadingIcon = {
                                Icon(if (favorites != null) Icons.Default.Check else Icons.Default.PushPin, null, Modifier.size(16.dp))
                            },
                            label = { VerbatimText(strings.string(R.string.drawer_favorites)) },
                        )
                    }
                    if (unreadChannels.isNotEmpty()) {
                        item(key = "unread") {
                            FilterChip(
                                selected = unreadOnly,
                                onClick = {
                                    unreadOnly = !unreadOnly
                                    mentionsOnly = false
                                },
                                label = {
                                    VerbatimText(
                                        strings.string(R.string.drawer_new, unreadChannels.size),
                                        modifier = Modifier.clearAndSetSemantics {
                                            contentDescription = strings.string(R.string.drawer_new_count, unreadChannels.size)
                                        },
                                    )
                                },
                            )
                        }
                    }
                    if (mentionTotal > 0) {
                        item(key = "mentions") {
                            FilterChip(
                                selected = mentionsOnly,
                                onClick = {
                                    mentionsOnly = !mentionsOnly
                                    unreadOnly = false
                                },
                                label = {
                                    VerbatimText(
                                        "@${compactCount(mentionTotal)}",
                                        modifier = Modifier.clearAndSetSemantics {
                                            contentDescription = strings.string(R.string.drawer_mentions, mentionTotal)
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                            )
                        }
                    }
                    if (canShowLive && channels.size > 1) {
                        item(key = "live") {
                            FilterChip(
                                selected = liveFirst,
                                onClick = { preferLive = !preferLive },
                                leadingIcon = if (mentionTotal == 0) {
                                    { Icon(if (liveFirst) Icons.Default.Check else Icons.Default.ArrowUpward, null, Modifier.size(16.dp)) }
                                } else null,
                                label = {
                                    val description = strings.string(R.string.drawer_live_first)
                                    if (mentionTotal > 0) {
                                        Icon(Icons.Default.Sensors, description, Modifier.size(20.dp))
                                    } else {
                                        VerbatimText(
                                            strings.string(R.string.drawer_live),
                                            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
            if (nextUnread != null && !showSearch && !attentionOnly) {
                TextButton(
                    onClick = { onSelectUnread(nextUnread.id) },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    VerbatimText(
                        strings.string(R.string.ferventio_next_unread_channel, nextUnread.displayName),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, top = 4.dp, end = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(
                    items = visibleChannels,
                    key = { _, channel -> channel.id },
                    contentType = { _, _ -> "drawer-channel" },
                ) { _, channel ->
                    ChannelSwitchRow(
                        channel = channel,
                        tabTitle = tabTitles[channel.id],
                        selected = channel.id == selectedChannelId,
                        pinned = channel.id in pinnedIds,
                        showAvatar = showAvatars,
                        hasDraft = !drafts[channel.id].isNullOrBlank(),
                        notifications = notifications.channelOverrides[channel.id].takeIf { notifications.enabled && isOpen },
                        attention = attention[channel.id],
                        strings = strings,
                        liveLabel = liveCounts[channel.id]?.let { count ->
                            strings.string(R.string.ferventio_channel_live_viewers, count)
                        },
                        onClick = {
                            if (attentionOnly) onSelectUnread(channel.id) else onSelectChannel(channel.id)
                        },
                        onLongClick = { onManageChannel(channel.id) },
                        reorder = when {
                            !manualOrder -> null
                            channel.id in topIds && topCount == 1 -> null
                            channel.id !in topIds && channels.size - topCount == 1 -> null
                            else -> reorder
                        },
                    )
                }
                if (visibleChannels.isEmpty() && favorites != null && channels.isNotEmpty() &&
                    channels.none { it.id in pinnedIds }
                ) {
                    item {
                        VerbatimText(
                            strings.string(R.string.drawer_pin_hint),
                            modifier = Modifier.padding(8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { favoritesOnly = false }) {
                            VerbatimText(strings.string(R.string.drawer_show_all))
                        }
                    }
                } else if (visibleChannels.isEmpty()) {
                    item {
                        LocalizedText(
                            if (channels.isEmpty()) "Добавленных каналов пока нет" else "Ничего не найдено",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// Use actual row bounds: a live channel or a local title can add lines.
private class DrawerReorder(
    private val list: LazyListState,
    private val topCount: Int,
    private val move: (String, Int) -> Unit,
) {
    var dragging by mutableStateOf<String?>(null)
        private set
    private var center = 0f
    private var index = -1
    private var anchor: Pair<Int, Int>? = null
    private var movedId: String? = null

    // Request the old viewport only after Compose has received the new order.
    // Otherwise the list follows the key of the first row as it moves.
    fun restoreAnchor(channels: List<ChatChannel>) {
        val (first, offset) = anchor ?: return
        if (channels.getOrNull(index)?.id == movedId) {
            list.requestScrollToItem(first, offset)
            anchor = null
        }
    }

    fun start(id: String) {
        val row = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id } ?: return
        center = row.offset + row.size / 2f
        index = row.index
        dragging = id
    }

    fun stop() {
        dragging = null
    }

    fun drag(distance: Float) {
        val id = dragging ?: return
        val layout = list.layoutInfo
        center = (center + distance).coerceIn(0f, layout.viewportEndOffset.toFloat())
        val target = layout.visibleItemsInfo.asSequence()
            .filter { (it.index < topCount) == (index < topCount) }
            .minByOrNull {
                kotlin.math.abs(center - (it.offset + it.size / 2f))
            } ?: return
        if (target.index == index) return
        val first = list.firstVisibleItemIndex
        if (first == index || first == target.index) {
            anchor = first to list.firstVisibleItemScrollOffset
            movedId = id
        }
        index = target.index
        move(id, index)
    }

    suspend fun scrollAtEdges(edge: Float) {
        var last = withFrameNanos { it }
        while (dragging != null) {
            val now = withFrameNanos { it }
            val dt = (now - last).coerceAtMost(50_000_000L) / 1_000_000_000f
            last = now
            drag(0f)
            val bottom = list.layoutInfo.viewportEndOffset
            val speed = when {
                center < edge && index != topCount && list.canScrollBackward -> center - edge
                center > bottom - edge && index != topCount - 1 && list.canScrollForward -> center - bottom + edge
                else -> continue
            }
            list.scrollBy(speed * 8f * dt)
        }
    }
}

@Composable
private fun DrawerCounts(counts: ChannelAttention, strings: AppResourceStrings) {
    val total = counts.displayUnreadCount
    val mentions = counts.mentionCount
    val colors = MaterialTheme.colorScheme
    val description = if (mentions > 0) {
        strings.string(R.string.drawer_unread_mentions, total, mentions)
    } else {
        strings.string(R.string.drawer_unread, total)
    }
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (mentions > 0) {
            Badge(containerColor = colors.primary, contentColor = colors.onPrimary) {
                VerbatimText("@${compactCount(mentions)}", fontWeight = FontWeight.Bold)
            }
        }
        if (total > mentions) {
            Badge(containerColor = colors.surfaceVariant, contentColor = colors.onSurfaceVariant) {
                VerbatimText(compactCount(total))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelSwitchRow(
    channel: ChatChannel,
    tabTitle: String?,
    selected: Boolean,
    pinned: Boolean,
    showAvatar: Boolean,
    hasDraft: Boolean,
    notifications: ChannelNotificationPreferences?,
    attention: ChannelAttention?,
    strings: AppResourceStrings,
    liveLabel: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    reorder: DrawerReorder?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClickLabel = strings.string(R.string.drawer_manage),
                onLongClick = onLongClick,
            ),
        shape = MaterialTheme.shapes.large,
        color = when {
            reorder?.dragging == channel.id -> MaterialTheme.colorScheme.surfaceContainerHighest
            selected -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(start = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showAvatar) {
                AuthorAvatar(channel, Modifier.size(32.dp))
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    VerbatimText(
                        tabTitle?.takeIf(String::isNotBlank) ?: "#${channel.displayName}",
                        modifier = Modifier.weight(1f, fill = false),
                        fontWeight = if (selected || (attention?.displayUnreadCount ?: 0) > 0) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (hasDraft) {
                        Icon(
                            Icons.Default.Edit, strings.string(R.string.drawer_draft),
                            Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val until = activeChannelPause(notifications?.mutedUntilEpochMillis)
                    when {
                        notifications?.enabled == false -> Icon(
                            Icons.Default.NotificationsOff, strings.string(R.string.drawer_muted),
                            Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        until != null -> Icon(
                            Icons.Default.NotificationsPaused, strings.pauseUntilLabel(until),
                            Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (liveLabel != null) {
                    VerbatimText(
                        liveLabel,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!tabTitle.isNullOrBlank()) {
                    LocalizedText(
                        "Twitch: #${verbatimArgument(channel.displayName)}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (attention != null && attention.displayUnreadCount > 0) {
                DrawerCounts(attention, strings)
                Spacer(Modifier.width(6.dp))
            }
            if (pinned) {
                Icon(
                    Icons.Default.PushPin,
                    contentDescription = strings.string(R.string.drawer_pinned),
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
            }
            if (reorder != null) {
                Icon(
                    Icons.Default.DragHandle,
                    contentDescription = localizedString("Изменить порядок канала"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("channel-drag-${channel.login}")
                        .pointerInput(channel.id, reorder) {
                            try {
                                detectVerticalDragGestures(
                                    onDragStart = { reorder.start(channel.id) },
                                    onDragEnd = reorder::stop,
                                    onDragCancel = reorder::stop,
                                    onVerticalDrag = { change, distance ->
                                        change.consume()
                                        reorder.drag(distance)
                                    },
                                )
                            } finally {
                                if (reorder.dragging == channel.id) reorder.stop()
                            }
                        }
                        .padding(12.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChannelActionsSheet(
    channel: ChatChannel,
    tabTitle: String?,
    pinned: Boolean,
    pinnedFirst: Boolean,
    onPinnedFirst: (Boolean) -> Unit,
    strings: AppResourceStrings,
    notifications: NotificationPreferences,
    onNotifications: (NotificationPreferences) -> Unit,
    onMarkRead: (() -> Unit)?,
    onDismiss: () -> Unit,
    onTogglePinned: () -> Unit,
    onRename: () -> Unit,
    appearanceLabel: String,
    onAppearance: () -> Unit,
    onDelete: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            VerbatimText(
                tabTitle?.takeIf(String::isNotBlank) ?: "#${channel.displayName}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            LocalizedText(
                "Twitch-канал #${verbatimArgument(channel.login)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onMarkRead != null) {
                ChannelActionRow(
                    icon = Icons.Default.DoneAll,
                    title = strings.string(R.string.drawer_mark_read),
                    onClick = onMarkRead,
                )
            }
            ChannelNotificationControls(channel.id, notifications, strings, onNotifications)
            HorizontalDivider()
            SettingsSwitchRow(
                title = strings.string(R.string.drawer_pinned_first),
                description = "",
                checked = pinnedFirst,
                onCheckedChange = onPinnedFirst,
            )
            ChannelActionRow(
                icon = Icons.Default.PushPin,
                title = if (pinned) "Открепить канал" else "Закрепить канал",
                onClick = onTogglePinned,
            )
            ChannelActionRow(
                icon = Icons.Default.Tune,
                title = appearanceLabel,
                onClick = onAppearance,
            )
            ChannelActionRow(
                icon = Icons.Default.Edit,
                title = "Изменить локальное название",
                onClick = onRename,
            )
            ChannelActionRow(
                icon = Icons.Default.Delete,
                title = "Удалить канал",
                destructive = true,
                onClick = onDelete,
            )
        }
    }
}

@Composable
internal fun ChannelActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val contentColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            VerbatimText(title, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
internal fun RenameChannelTabDialog(
    channel: ChatChannel,
    currentTitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var title by rememberSaveable(channel.id, currentTitle) { mutableStateOf(currentTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { LocalizedText("Локальное название канала") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(32) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { LocalizedText("Локальное название") },
                    singleLine = true,
                )
                LocalizedText(
                    "Оставь поле пустым, чтобы снова показывать #${verbatimArgument(channel.displayName)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title) }) { LocalizedText("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { LocalizedText("Отмена") }
        },
    )
}

@Composable
internal fun DeleteChannelDialog(
    channel: ChatChannel,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { LocalizedText("Удалить #${verbatimArgument(channel.displayName)}?") },
        text = {
            LocalizedText("Канал исчезнет из открытых чатов. Локальная история останется на устройстве и восстановится при повторном добавлении канала.")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                LocalizedText("Удалить", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { LocalizedText("Отмена") }
        },
    )
}
