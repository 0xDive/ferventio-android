package io.ferventio.app.ui

import androidx.activity.compose.BackHandler
import io.ferventio.shared.ui.app.WorkspaceWelcome
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import android.content.Context
import io.ferventio.app.data.FERVENTIO_SETTINGS_FILE_NAME
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ferventio.app.R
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
import io.ferventio.app.domain.InteractiveChatOverlayState
import io.ferventio.app.domain.MainSection
import io.ferventio.app.domain.MAX_SPLITS_PER_TAB
import io.ferventio.app.domain.SplitLayout
import io.ferventio.app.domain.WorkspaceTab
import io.ferventio.app.push.PushUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuthenticatedShell(
    onAddChannel: () -> Unit,
    state: FerventioUiState,
    interactiveChatState: InteractiveChatOverlayState,
    controller: FerventioController,
    snackbarHostState: SnackbarHostState,
    pushState: PushUiState,
    onTestPush: () -> Unit,
    onReconnectPush: () -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onExportCrashReports: () -> Unit,
    onClearCrashReports: () -> Unit,
) {
    var section by rememberSaveable { mutableStateOf(MainSection.CHATS) }
    var settingsStart by rememberSaveable { mutableStateOf(SettingsPage.ROOT) }
    var requestedSearchChannelId by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hideKeyboard = {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }
    val navigate: (MainSection) -> Unit = { destination ->
        hideKeyboard()
        if (destination == MainSection.SETTINGS) settingsStart = SettingsPage.ROOT
        section = if (destination == MainSection.MODERATION) MainSection.CHATS else destination
    }

    BackHandler(enabled = section != MainSection.CHATS) {
        navigate(MainSection.CHATS)
    }

    LaunchedEffect(state.isAuthenticated) {
        if (!state.isAuthenticated && section == MainSection.MODERATION) section = MainSection.CHATS
    }
    LaunchedEffect(state.messageNavigationTargets) {
        if (state.messageNavigationTargets.isNotEmpty()) {
            hideKeyboard()
            section = MainSection.CHATS
        }
    }
    LaunchedEffect(state.requestedMainSection) {
        state.requestedMainSection?.let { requested ->
            navigate(requested)
            controller.consumeRequestedMainSection()
        }
    }

    Box(Modifier.fillMaxSize()) {
        when (section) {
            MainSection.CHATS,
            MainSection.MODERATION -> ChatsWorkspaceScreen(
                onAddChannel = onAddChannel,
                state = state,
                interactiveChatState = interactiveChatState,
                controller = controller,
                snackbarHostState = snackbarHostState,
                onOpenMentions = { navigate(MainSection.MENTIONS) },
                onOpenBookmarks = { navigate(MainSection.BOOKMARKS) },
                onOpenSearch = { channelId ->
                    requestedSearchChannelId = channelId
                    navigate(MainSection.SEARCH)
                },
                onOpenSettings = { navigate(MainSection.SETTINGS) },
                onQuickModeration = {
                    navigate(MainSection.SETTINGS)
                    settingsStart = SettingsPage.QUICK_MODERATION
                },
            )

            MainSection.MENTIONS -> MentionsScreen(
                state = state,
                controller = controller,
                snackbarHostState = snackbarHostState,
                onBack = { navigate(MainSection.CHATS) },
                onOpenEntry = { entry ->
                    controller.openAttentionEntry(entry)
                    navigate(MainSection.CHATS)
                },
            )

            MainSection.BOOKMARKS -> BookmarkScreen(
                state = state,
                snackbarHostState = snackbarHostState,
                onBack = { navigate(MainSection.CHATS) },
                onOpen = controller::openBookmark,
            )

            MainSection.SEARCH -> SearchScreen(
                state = state,
                controller = controller,
                initialChannelId = requestedSearchChannelId,
                snackbarHostState = snackbarHostState,
                onBack = { navigate(MainSection.CHATS) },
                onOpenMessage = controller::openSearchResult,
            )

            MainSection.SETTINGS -> SettingsScreen(
                initialPage = settingsStart,
                state = state,
                controller = controller,
                snackbarHostState = snackbarHostState,
                pushState = pushState,
                onTestPush = onTestPush,
                onReconnectPush = onReconnectPush,
                onExportSettings = onExportSettings,
                onImportSettings = onImportSettings,
                onExportCrashReports = onExportCrashReports,
                onClearCrashReports = onClearCrashReports,
                onBack = { navigate(MainSection.CHATS) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatsWorkspaceScreen(
    onAddChannel: () -> Unit,
    state: FerventioUiState,
    interactiveChatState: InteractiveChatOverlayState,
    controller: FerventioController,
    snackbarHostState: SnackbarHostState,
    onOpenMentions: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSearch: (String?) -> Unit,
    onOpenSettings: () -> Unit,
    onQuickModeration: () -> Unit,
) {
    val appContext = LocalContext.current.applicationContext
    val drawerPrefs = remember(appContext) {
        appContext.getSharedPreferences(FERVENTIO_SETTINGS_FILE_NAME, Context.MODE_PRIVATE)
    }
    var pinnedFirst by remember(drawerPrefs) { mutableStateOf(drawerPrefs.getBoolean("drawer_pinned_first", true)) }
    var streamChannelId by rememberSaveable { mutableStateOf<String?>(null) }
    var channelActionsLogin by rememberSaveable { mutableStateOf<String?>(null) }
    var appearanceChannelId by rememberSaveable { mutableStateOf<String?>(null) }
    var renameChannelId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteChannelId by rememberSaveable { mutableStateOf<String?>(null) }
    var showChatModes by rememberSaveable { mutableStateOf(false) }
    var showChatUsers by rememberSaveable { mutableStateOf(false) }
    var showActionSearch by rememberSaveable { mutableStateOf(false) }
    var showMainMenu by rememberSaveable { mutableStateOf(false) }
    val workspaceStrings = rememberAppResourceStrings(state.appLanguage)
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerIds = remember(state.channels) { state.channels.map { it.id }.toSet() }
    val viewer = state.session?.userId
    var liveCounts by remember(viewer, drawerIds) { mutableStateOf(emptyMap<String, Int>()) }
    var nextCheck by remember(viewer, drawerIds) { mutableStateOf(0L) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, drawerState.isOpen, viewer, drawerIds) {
        if (!drawerState.isOpen || viewer == null || drawerIds.isEmpty()) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val wait = nextCheck - SystemClock.elapsedRealtime()
                if (wait > 0) delay(wait)
                liveCounts = try {
                    controller.liveViewerCounts(drawerIds)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptyMap()
                }
                nextCheck = SystemClock.elapsedRealtime() + 60_000L
            }
        }
    }
    val drawerScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hideKeyboard = {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }
    val openChannelDrawer: () -> Unit = {
        hideKeyboard()
        drawerScope.launch { drawerState.open() }
    }
    val activeTab = state.workspaceLayout.activeTab
    val activeChannelId = remember(activeTab, state.selectedChannelId) {
        val activeSplitId = activeTab?.activeSplitId
        activeTab
            ?.splits
            ?.firstOrNull { split -> split.id == activeSplitId }
            ?.channelId
            ?: state.selectedChannelId
    }
    val activeChannel = remember(state.channels, activeChannelId) {
        state.channels.firstOrNull { channel -> channel.id == activeChannelId }
    }
    val selectedTitle = remember(activeChannel, state.channelTabTitles) {
        activeChannel?.let { channel ->
            state.channelTabTitles[channel.id]?.takeIf(String::isNotBlank) ?: channel.displayName
        } ?: "Чаты"
    }
    val selectedAttention = remember(activeChannelId, state.channelAttention) {
        activeChannelId?.let(state.channelAttention::get)
    }

    val nextUnread = remember(state.channels, activeChannelId, state.channelAttention) {
        nextUnreadChannel(state.channels, activeChannelId, state.channelAttention)
    }
    val switchChannel: (String) -> Unit = { channelId ->
        hideKeyboard()
        val openSplit = activeTab?.splits?.firstOrNull { it.channelId == channelId }
        val splitId = activeTab?.activeSplitId
        when {
            openSplit != null && activeTab.splits.size > 1 -> controller.focusChatSplit(openSplit.id)
            splitId != null && activeTab.splits.size > 1 -> controller.setChatSplitChannel(splitId, channelId)
            else -> controller.selectChannel(channelId)
        }
    }

    val jumpToUnread: (String) -> Unit = { id ->
        switchChannel(id)
        state.channelAttention[id]?.firstUnreadMessageId?.let { controller.requestMessageNavigation(id, it) }
    }

    BackHandler(enabled = drawerState.isOpen) {
        drawerScope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            ChannelDrawerContent(
                isOpen = drawerState.isOpen,
                liveCounts = liveCounts,
                canShowLive = viewer != null,
                showAvatars = state.showAvatars,
                strings = workspaceStrings,
                channels = remember(state.channels, state.showAvatars, state.userProfilesById) {
                    if (!state.showAvatars) state.channels else state.channels.map { channel ->
                        val cached = state.userProfilesById[channel.id]?.profileImageUrl
                        if (channel.profileImageUrl.isNullOrBlank() && !cached.isNullOrBlank()) {
                            channel.copy(profileImageUrl = cached)
                        } else channel
                    }
                },
                selectedChannelId = activeChannelId,
                pinnedChannelIds = state.pinnedChannelIds,
                pinnedFirst = pinnedFirst,
                tabTitles = state.channelTabTitles,
                attention = state.channelAttention,
                drafts = state.draftsByChannel,
                notifications = state.notificationPreferences,
                onDismiss = { drawerScope.launch { drawerState.close() } },
                onAddChannel = {
                    drawerScope.launch { drawerState.close() }
                    onAddChannel()
                },
                onSelectChannel = { channelId ->
                    switchChannel(channelId)
                    drawerScope.launch { drawerState.close() }
                },
                onSelectUnread = { channelId ->
                    jumpToUnread(channelId)
                    drawerScope.launch { drawerState.close() }
                },
                onManageChannel = { channelId ->
                    hideKeyboard()
                    channelActionsLogin = state.channels.firstOrNull { it.id == channelId }?.login
                },
                onMoveChannel = controller::moveChannel,
            )
        },
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState, Modifier.navigationBarsPadding()) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .heightIn(min = 56.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = openChannelDrawer,
                            modifier = Modifier.size(44.dp),
                        ) {
                            BadgedBox(badge = {
                                if (nextUnread != null && (state.channelAttention[nextUnread.id]?.mentionCount ?: 0) > 0) {
                                    Badge(
                                        modifier = Modifier.clearAndSetSemantics {
                                            contentDescription = workspaceStrings.string(R.string.drawer_mention_alert)
                                        },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ) { VerbatimText("@") }
                                }
                            }) {
                                Icon(Icons.Default.Menu, contentDescription = localizedString("Каналы"))
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("channel-title")
                                .combinedClickable(
                                    onClickLabel = if (activeChannel != null) workspaceStrings.string(R.string.stream_details) else null,
                                    onClick = {
                                        hideKeyboard()
                                        if (activeChannel == null) openChannelDrawer() else streamChannelId = activeChannel.id
                                    },
                                    onLongClick = {
                                        hideKeyboard()
                                        channelActionsLogin = activeChannel?.login
                                    },
                                ),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VerbatimText(
                                    text = if (activeChannel == null) "Ferventio" else "#$selectedTitle",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if ((selectedAttention?.mentionCount ?: 0) > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Badge { VerbatimText(compactCount(selectedAttention?.mentionCount ?: 0)) }
                                } else if ((selectedAttention?.unreadCount ?: 0) > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Badge { VerbatimText(compactCount(selectedAttention?.unreadCount ?: 0)) }
                                }
                            }
                            if (activeChannel != null) Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    modifier = Modifier.size(6.dp),
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = when (state.connectionStatus) {
                                        io.ferventio.app.domain.ConnectionStatus.CONNECTED -> MaterialTheme.colorScheme.tertiary
                                        io.ferventio.app.domain.ConnectionStatus.FAILED -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                ) {}
                                Spacer(Modifier.width(5.dp))
                                LocalizedText(
                                    text = when (state.connectionStatus) {
                                        io.ferventio.app.domain.ConnectionStatus.CONNECTED -> "чат подключён"
                                        io.ferventio.app.domain.ConnectionStatus.CONNECTING,
                                        io.ferventio.app.domain.ConnectionStatus.WAITING_WELCOME,
                                        io.ferventio.app.domain.ConnectionStatus.CREATING_SUBSCRIPTIONS -> "подключение…"
                                        io.ferventio.app.domain.ConnectionStatus.RECONNECTING -> "переподключение…"
                                        io.ferventio.app.domain.ConnectionStatus.FAILED -> "ошибка соединения"
                                        io.ferventio.app.domain.ConnectionStatus.DISCONNECTED -> "не подключено"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                        val canModerateSelected = activeChannelId
                            ?.let(state.moderatedChannelIds::contains) == true
                        if (activeChannel == null) {
                            IconButton(onClick = onOpenSettings) {
                                Icon(Icons.Default.Settings, contentDescription = localizedString("Настройки"))
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    hideKeyboard()
                                    onOpenSearch(activeChannelId)
                                },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = workspaceStrings.string(R.string.ferventio_workspace_search_chat),
                                )
                            }
                            IconButton(
                                onClick = {
                                    hideKeyboard()
                                    showChatUsers = true
                                },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(Icons.Default.People, contentDescription = localizedString("Пользователи чата"))
                            }
                        }
                        if (canModerateSelected) {
                            IconButton(
                                onClick = {
                                    hideKeyboard()
                                    controller.selectModerationChannel(activeChannelId)
                                    showChatModes = true
                                },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = localizedString("Режимы чата"))
                            }
                        }
                        Box {
                            IconButton(
                                onClick = {
                                    hideKeyboard()
                                    showMainMenu = true
                                },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = localizedString("Меню"))
                            }
                            DropdownMenu(
                                expanded = showMainMenu,
                                onDismissRequest = { showMainMenu = false },
                            ) {
                                if (state.session != null) {
                                    DropdownMenuItem(
                                        text = { VerbatimText(workspaceStrings.string(R.string.following_title)) },
                                        onClick = {
                                            showMainMenu = false
                                            onAddChannel()
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            LocalizedText("Упоминания")
                                            if (state.mentionUnreadCount > 0) {
                                                Spacer(Modifier.width(8.dp))
                                                Badge { VerbatimText(compactCount(state.mentionUnreadCount)) }
                                            }
                                        }
                                    },
                                    onClick = {
                                        showMainMenu = false
                                        onOpenMentions()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { VerbatimText(workspaceStrings.string(R.string.bookmark_title)) },
                                    onClick = {
                                        showMainMenu = false
                                        onOpenBookmarks()
                                    },
                                )
                                if (canModerateSelected) DropdownMenuItem(
                                    text = { VerbatimText(workspaceStrings.string(R.string.quick_mod_title)) },
                                    onClick = {
                                        showMainMenu = false
                                        onQuickModeration()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { LocalizedText(workspaceStrings.string(R.string.ferventio_workspace_actions)) },
                                    onClick = {
                                        showMainMenu = false
                                        showActionSearch = true
                                    },
                                )
                                if (activeChannel != null) {
                                    DropdownMenuItem(
                                        text = { LocalizedText("Настройки") },
                                        onClick = {
                                            showMainMenu = false
                                            onOpenSettings()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                val needsLogin = state.reauthorizationRequired && state.session == null
                var reminderHidden by rememberSaveable(needsLogin) { mutableStateOf(false) }
                if (state.channels.isEmpty()) {
                    WorkspaceWelcome(
                        title = workspaceStrings.string(R.string.workspace_welcome),
                        summary = workspaceStrings.string(
                            if (needsLogin) R.string.workspace_session_expired
                            else if (state.session == null) R.string.workspace_guest_summary
                            else R.string.workspace_account_summary,
                        ),
                        addLabel = localizedString("Добавить канал"),
                        signInLabel = workspaceStrings.string(R.string.workspace_sign_in),
                        onAdd = onAddChannel,
                        onAuthenticate = if (state.session == null && !state.isAuthorizing) {
                            { controller.startServerAuthorization() }
                        } else null,
                        busy = state.isChannelsLoading || state.isAuthorizing,
                    )
                } else {
                    if (needsLogin && !reminderHidden) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                VerbatimText(
                                    workspaceStrings.string(R.string.workspace_session_expired),
                                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                TextButton(
                                    enabled = !state.isAuthorizing,
                                    onClick = { controller.startServerAuthorization() },
                                ) {
                                    VerbatimText(workspaceStrings.string(R.string.workspace_sign_in_again))
                                }
                                IconButton(onClick = { reminderHidden = true }) {
                                    Icon(Icons.Default.Close, contentDescription = localizedString("Закрыть"))
                                }
                            }
                        }
                    }
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val useWideLayout =
                            (maxWidth >= 600.dp || maxWidth > maxHeight) && (activeTab?.splits?.size ?: 0) > 1
                        if (useWideLayout) {
                            WideSplitLayout(
                                state = state,
                                interactiveChatState = interactiveChatState,
                                controller = controller,
                                tab = activeTab ?: WorkspaceTab.default(state.selectedChannelId),
                                hideKeyboard = hideKeyboard,
                            )
                        } else {
                            PhoneChannelPager(
                                state = state,
                                interactiveChatState = interactiveChatState,
                                controller = controller,
                                hideKeyboard = hideKeyboard,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showActionSearch) {
        val currentTab = state.workspaceLayout.activeTab
        GlobalActionSearchSheet(
            state = state,
            activeChannelId = activeChannelId,
            onDismiss = { showActionSearch = false },
            onAction = { action ->
                when {
                    action.id == "navigation:settings" -> onOpenSettings()
                    action.id == "navigation:add-channel" -> onAddChannel()
                    action.id == "navigation:reconnect" -> controller.reconnectEventSub()
                    action.id.startsWith("channel:") -> {
                        val channelId = action.id.substringAfter("channel:")
                        val currentActiveSplitId = currentTab?.activeSplitId
                        if (currentActiveSplitId != null && (currentTab.splits.size > 1)) {
                            controller.setChatSplitChannel(currentActiveSplitId, channelId)
                        } else {
                            controller.selectChannel(channelId)
                        }
                    }
                    action.id.startsWith("command:") -> {
                        activeChannelId?.let { channelId ->
                            controller.updateDraft(
                                channelId,
                                "/${action.id.substringAfter("command:")} ",
                            )
                        }
                    }
                }
            },
        )
    }

    if (state.userCard.isLoading || state.userCard.data != null || state.userCard.errorMessage != null) {
        val profile = state.userCard.data
        val live = state.messagesByChannel[profile?.channelId]
        val card = remember(state.userCard, live) {
            if (profile == null || live.isNullOrEmpty()) state.userCard else {
                val recent = (profile.recentMessages + live.filter { it.userId == profile.user.id })
                    .associateBy { it.id }.values.toList().takeLast(50)
                state.userCard.copy(data = profile.copy(recentMessages = recent))
            }
        }
        UserCardSheet(
            cardState = card,
            channelMessages = live.orEmpty(),
            ignoreRules = state.ignoreRules,
            loadStored = if (state.localHistoryEnabled) { id ->
                controller.loadSearchContext(id).getOrDefault(emptyList())
            } else null,
            loadThread = if (state.localHistoryEnabled) controller::storedThread else null,
            loadViewer = if (state.localHistoryEnabled) controller::storedViewerMessages else null,
            onReplyToMessage = controller::replyToViewerMessage,
            accountId = viewer,
            channelLogin = state.channels.firstOrNull { it.id == state.userCard.data?.channelId }?.login,
            canReadModLog = viewer != null && (state.userCard.data?.channelId == viewer ||
                state.userCard.data?.channelId in state.moderatedChannelIds),
            loadLogs = { source, cursor -> controller.viewerLogs(checkNotNull(state.userCard.data), source, cursor) },
            isAuthenticated = state.isAuthenticated,
            showTimestamp = state.showTimestamps,
            showBadges = state.showBadges,
            showDeletedMessageContent = state.showDeletedMessageContent,
            animateEmotes = state.animateEmotes,
            emoteScalePercent = state.emoteScalePercent,
            messageDensity = state.messageDensity,
            chatNameStyle = state.chatNameStyle,
            wrapMessageLines = state.wrapMessageLines,
            mentionColorArgb = state.mentionColorArgb,
            badgeAssetsByChannel = state.badgeAssetsByChannel,
            frankerFaceZBadgesByUserId = state.frankerFaceZBadgesByUserId,
            frankerFaceZChannelBadgesByChannel = state.frankerFaceZChannelBadgesByChannel,
            cheermoteAssetsByChannel = state.cheermoteAssetsByChannel,
            emoteCatalogByChannel = state.emoteCatalogByChannel,
            timeoutPresetsSeconds = state.userCardTimeoutPresetsSeconds,
            showBanAction = state.userCardShowBanAction,
            moderationActionOrder = state.userCardModerationActionOrder,
            appLanguage = state.appLanguage,
            onDismiss = controller::closeUserCard,
            onReply = controller::replyFromUserCard,
            onMention = controller::mentionFromUserCard,
            onTimeout = controller::timeoutUser,
            onBan = controller::banUser,
            onUnban = controller::unbanUser,
            onWarn = controller::warnUser,
            onBlock = controller::blockUser,
        )
    }

    if (showChatModes) {
        activeChannelId?.let { channelId ->
            ChatModesBottomSheet(
                channelId = channelId,
                state = state.moderation,
                controller = controller,
                onDismiss = { showChatModes = false },
            )
        }
    }

    if (showChatUsers) {
        activeChannelId?.let { channelId ->
            ChatUsersBottomSheet(
                channelId = channelId,
                state = state.moderation,
                canModerate = channelId in state.moderatedChannelIds,
                isOwner = state.session?.userId == channelId,
                controller = controller,
                onDismiss = { showChatUsers = false },
            )
        }
    }

    streamChannelId?.let { id -> state.channels.firstOrNull { it.id == id } }?.let { channel ->
        StreamDetailsSheet(
            channel = channel,
            strings = workspaceStrings,
            accountId = viewer,
            load = { controller.channelStream(channel.id) },
            onSignIn = {
                streamChannelId = null
                controller.startServerAuthorization()
            },
            onDismiss = { streamChannelId = null },
        )
    }

    channelActionsLogin
        ?.let { login -> state.channels.firstOrNull { it.login == login } }
        ?.let { channel ->
            ChannelActionsSheet(
                channel = channel,
                tabTitle = state.channelTabTitles[channel.id],
                pinned = channel.id in state.pinnedChannelIds,
                pinnedFirst = pinnedFirst,
                onPinnedFirst = {
                    pinnedFirst = it
                    drawerPrefs.edit().putBoolean("drawer_pinned_first", it).apply()
                },
                strings = workspaceStrings,
                notifications = state.notificationPreferences,
                onNotifications = controller::setNotificationPreferences,
                onMarkRead = if ((state.channelAttention[channel.id]?.displayUnreadCount ?: 0) > 0) {
                    {
                        controller.markChannelReadFromMenu(channel.id)
                        channelActionsLogin = null
                    }
                } else null,
                onDismiss = { channelActionsLogin = null },
                onTogglePinned = {
                    controller.togglePinnedChannel(channel.id)
                    channelActionsLogin = null
                },
                appearanceLabel = workspaceStrings.string(R.string.channel_style),
                onAppearance = {
                    drawerScope.launch { drawerState.close() }
                    channelActionsLogin = null
                    appearanceChannelId = channel.id
                },
                onRename = {
                    channelActionsLogin = null
                    renameChannelId = channel.id
                },
                onDelete = {
                    channelActionsLogin = null
                    deleteChannelId = channel.id
                },
            )
        }

    appearanceChannelId
        ?.let { id -> state.channels.firstOrNull { it.id == id } }
        ?.let { channel -> ChannelAppearanceSheet(channel, state) { appearanceChannelId = null } }

    renameChannelId
        ?.let { id -> state.channels.firstOrNull { it.id == id } }
        ?.let { channel ->
            RenameChannelTabDialog(
                channel = channel,
                currentTitle = state.channelTabTitles[channel.id].orEmpty(),
                onDismiss = { renameChannelId = null },
                onSave = { title ->
                    controller.renameChannelTab(channel.id, title)
                    renameChannelId = null
                },
            )
        }

    deleteChannelId
        ?.let { id -> state.channels.firstOrNull { it.id == id } }
        ?.let { channel ->
            DeleteChannelDialog(
                channel = channel,
                onDismiss = { deleteChannelId = null },
                onConfirm = {
                    controller.removeChannel(channel.id)
                    deleteChannelId = null
                },
            )
        }
}