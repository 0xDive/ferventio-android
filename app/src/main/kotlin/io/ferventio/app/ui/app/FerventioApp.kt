package io.ferventio.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ferventio.app.application.FerventioController
import io.ferventio.app.application.InteractiveChatCoordinator
import io.ferventio.app.push.PushCoordinator
import io.ferventio.app.twitch.FOLLOWED_CHANNELS_SCOPE
import kotlinx.coroutines.flow.first

@Composable
fun FerventioApp(
    controller: FerventioController,
    interactiveChatCoordinator: InteractiveChatCoordinator,
    pushCoordinator: PushCoordinator,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onExportCrashReports: () -> Unit,
    onClearCrashReports: () -> Unit,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val interactiveChatState by interactiveChatCoordinator.state.collectAsStateWithLifecycle()
    val pushState by pushCoordinator.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    var showAddChannel by rememberSaveable { mutableStateOf(false) }
    var awaitingFollows by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(awaitingFollows) {
        if (!awaitingFollows) return@LaunchedEffect
        val restored = controller.state.first { !it.isAuthorizing && !it.isBootstrapping }
        awaitingFollows = false
        showAddChannel = restored.session?.scopes?.contains(FOLLOWED_CHANNELS_SCOPE) == true
    }
    val openUserProfileByLogin = remember(controller) {
        { channelId: String, login: String ->
            controller.openUserCardByLogin(channelId, login)
        }
    }
    val sendTestPush = remember(pushCoordinator) {
        { pushCoordinator.sendTest() }
    }
    val reconnectPush = remember(pushCoordinator) {
        { pushCoordinator.reconnect() }
    }
    val knownPermanentlyBannedUserIds = remember(state.moderation.bannedUsers) {
        state.moderation.bannedUsers
            .asSequence()
            .filter { user -> user.isPermanent }
            .map { user -> user.id }
            .toSet()
    }

    LaunchedEffect(state.pendingExternalUri) {
        val uri = state.pendingExternalUri ?: return@LaunchedEffect
        runCatching { uriHandler.openUri(uri) }
            .onFailure { controller.reportAuthorizationBrowserError(it.message) }
        controller.consumePendingExternalUri()
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            controller.clearError()
        }
    }
    LaunchedEffect(pushState.errorMessage) {
        pushState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            pushCoordinator.clearError()
        }
    }

    CompositionLocalProvider(
        LocalViewerNotes provides rememberViewerNotes(state.session?.userId),
        LocalBookmarks provides rememberBookmarks(controller.bookmarks, state.session?.userId, snackbarHostState, state.appLanguage),
        LocalOpenUserProfileByLogin provides openUserProfileByLogin,
        LocalKnownPermanentlyBannedUserIds provides knownPermanentlyBannedUserIds,
    ) {
        ProvideAppResourceStrings(state.appLanguage) {
            FerventioTheme(
                themeMode = state.themeMode,
                fontScalePercent = state.fontScalePercent,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true },
                ) {
                    val screens = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                    when {
                        state.isBootstrapping -> LoadingScreen(state.isChannelsLoading)
                        showAddChannel -> FollowingScreen(
                            appLanguage = state.appLanguage,
                            session = state.session,
                            openChannels = state.channels,
                            showAvatars = state.showAvatars,
                            authorizing = state.isAuthorizing,
                            onAuthorize = {
                                showAddChannel = false
                                awaitingFollows = true
                                controller.authorizeChannelSuggestions()
                            },
                            loadPage = controller::loadChannelSuggestions,
                            onDismiss = { showAddChannel = false },
                            onAdd = { login ->
                                controller.addChannel(login)
                                showAddChannel = false
                            },
                        )
                        else -> screens.SaveableStateProvider("workspace") {
                            AuthenticatedShell(
                                onAddChannel = { showAddChannel = true },
                                state = state,
                                interactiveChatState = interactiveChatState,
                                controller = controller,
                                snackbarHostState = snackbarHostState,
                                pushState = pushState,
                                onTestPush = sendTestPush,
                                onReconnectPush = reconnectPush,
                                onExportSettings = onExportSettings,
                                onImportSettings = onImportSettings,
                                onExportCrashReports = onExportCrashReports,
                                onClearCrashReports = onClearCrashReports,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingScreen(isChannelsLoading: Boolean) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FerventioMark()
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            LocalizedText(if (isChannelsLoading) "Восстанавливаем каналы и историю…" else "Проверяем Twitch-сессию…")
        }
    }
}
