package io.ferventio.shared.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import io.ferventio.app.domain.HighlightRule
import io.ferventio.app.domain.IgnoreRule
import io.ferventio.app.domain.SavedMessageFilter
import io.ferventio.shared.auth.MobileAuthenticationState
import io.ferventio.shared.auth.MobileAuthenticationStatus
import io.ferventio.shared.push.PushAuthorizationStatus
import io.ferventio.shared.runtime.LocalFerventioRuntimeState
import io.ferventio.shared.settings.SharedAppPreferences
import io.ferventio.shared.ui.moderation.FerventioModeratedChatScreen
import io.ferventio.shared.workspace.WorkspaceRuntimeStateHolder

@Composable
fun FerventioAuthenticationRoot(
    state: MobileAuthenticationState,
    workspace: WorkspaceRuntimeStateHolder,
    onAuthenticate: () -> Unit,
    onSignOut: () -> Unit = {},
    pushAuthorizationStatus: PushAuthorizationStatus = PushAuthorizationStatus.UNKNOWN,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onSaveSettings: (SharedAppPreferences) -> Unit = {},
    onSaveAnonymousHistoryPreferences: (SharedAppPreferences) -> Unit = {},
    onUpsertHighlightRule: (HighlightRule) -> Unit = {},
    onDeleteHighlightRule: (String) -> Unit = {},
    onUpsertIgnoreRule: (IgnoreRule) -> Unit = {},
    onDeleteIgnoreRule: (String) -> Unit = {},
    onUpsertSavedFilter: (SavedMessageFilter) -> Unit = {},
    onDeleteSavedFilter: (String) -> Unit = {},
    onImportSavedFilters: (String) -> Unit = {},
    onAddSavedFilterSplit: (String) -> Unit = {},
    onSelectChannel: (String) -> Unit = {},
    onAddChannel: (String) -> Unit = {},
    onSetChannelPinned: (String, Boolean) -> Unit = { _, _ -> },
    onRenameChannel: (String, String?) -> Unit = { _, _ -> },
    onRemoveChannel: (String) -> Unit = {},
    onMoveChannel: (String, Int) -> Unit = { _, _ -> },
    onSetSplitFilterQuery: (String, String) -> Unit = { _, _ -> },
    onSetSplitChannel: (String, String) -> Unit = { _, _ -> },
    onFocusSplit: (String) -> Unit = {},
    onAddSplit: () -> Unit = {},
    onRemoveSplit: (String) -> Unit = {},
    onSetPrimaryFraction: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val runtime = LocalFerventioRuntimeState.current
    LaunchedEffect(state.status) {
        if (state.status != MobileAuthenticationStatus.SIGNED_IN) {
            runtime.account.clear()
        }
    }

    when (state.status) {
        MobileAuthenticationStatus.RESTORING,
        MobileAuthenticationStatus.AUTHORIZING,
        -> FerventioStartupScreen(modifier = modifier)

        MobileAuthenticationStatus.SIGNED_OUT,
        MobileAuthenticationStatus.FAILED,
        -> FerventioAnonymousWorkspaceShell(
            state = workspace,
            onAuthenticate = onAuthenticate,
            notificationAuthorizationStatus = pushAuthorizationStatus,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onSelectChannel = onSelectChannel,
            onAddChannel = onAddChannel,
            onSetChannelPinned = onSetChannelPinned,
            onRenameChannel = onRenameChannel,
            onRemoveChannel = onRemoveChannel,
            onMoveChannel = onMoveChannel,
            onSaveHistoryPreferences = onSaveAnonymousHistoryPreferences,
            onUpsertHighlightRule = onUpsertHighlightRule,
            onDeleteHighlightRule = onDeleteHighlightRule,
            onUpsertIgnoreRule = onUpsertIgnoreRule,
            onDeleteIgnoreRule = onDeleteIgnoreRule,
            onUpsertSavedFilter = onUpsertSavedFilter,
            onDeleteSavedFilter = onDeleteSavedFilter,
            onImportSavedFilters = onImportSavedFilters,
            onSetSplitFilterQuery = onSetSplitFilterQuery,
            onSetSplitChannel = onSetSplitChannel,
            onFocusSplit = onFocusSplit,
            onAddSplit = onAddSplit,
            onRemoveSplit = onRemoveSplit,
            onSetPrimaryFraction = onSetPrimaryFraction,
            modifier = modifier,
        ) { channel, filterQuery, contentModifier ->
            key(channel.id) {
                FerventioModeratedChatScreen(
                    channel = channel,
                    moderatorChannelIds = emptySet(),
                    onAuthenticate = onAuthenticate,
                    filterQuery = filterQuery,
                    modifier = contentModifier,
                )
            }
        }

        MobileAuthenticationStatus.SIGNED_IN -> {
            val authenticatedUserId = state.authentication?.accessLease?.session?.userId.orEmpty()
            key(authenticatedUserId) {
                FerventioWorkspaceShell(
                    state = workspace,
                    login = state.authentication?.accessLease?.session?.login,
                    onSignOut = onSignOut,
                    notificationAuthorizationStatus = pushAuthorizationStatus,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    onSaveSettings = onSaveSettings,
                    onUpsertHighlightRule = onUpsertHighlightRule,
                    onDeleteHighlightRule = onDeleteHighlightRule,
                    onUpsertIgnoreRule = onUpsertIgnoreRule,
                    onDeleteIgnoreRule = onDeleteIgnoreRule,
                    onUpsertSavedFilter = onUpsertSavedFilter,
                    onDeleteSavedFilter = onDeleteSavedFilter,
                    onImportSavedFilters = onImportSavedFilters,
                    onAddSavedFilterSplit = onAddSavedFilterSplit,
                    onSelectChannel = onSelectChannel,
                    onAddChannel = onAddChannel,
                    onSetChannelPinned = onSetChannelPinned,
                    onRenameChannel = onRenameChannel,
                    onRemoveChannel = onRemoveChannel,
                    onMoveChannel = onMoveChannel,
                    onSetSplitFilterQuery = onSetSplitFilterQuery,
                    onSetSplitChannel = onSetSplitChannel,
                    onFocusSplit = onFocusSplit,
                    onAddSplit = onAddSplit,
                    onRemoveSplit = onRemoveSplit,
                    onSetPrimaryFraction = onSetPrimaryFraction,
                    modifier = modifier,
                ) { channel, filterQuery, contentModifier ->
                    key(channel.id) {
                        FerventioModeratedChatScreen(
                            channel = channel,
                            moderatorChannelIds = workspace.moderatorChannelIds,
                            filterQuery = filterQuery,
                            modifier = contentModifier,
                        )
                    }
                }
            }
        }
    }
}
