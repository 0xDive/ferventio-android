package io.ferventio.shared.runtime

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import io.ferventio.shared.chat.collectAutoModExpiry
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import io.ferventio.app.domain.ChatHistoryStore
import io.ferventio.shared.auth.AccountMutationStateHolder
import io.ferventio.shared.auth.MobileAuthenticationStateHolder
import io.ferventio.shared.chat.ChatAttentionStateHolder
import io.ferventio.shared.chat.ChatRuntimeStateHolder
import io.ferventio.shared.chat.TwitchChatManagementClient
import io.ferventio.shared.chat.ThirdPartyEmoteCatalogRuntime
import io.ferventio.shared.chat.TwitchChatMessageRuntime
import io.ferventio.shared.chat.TwitchEventSubTransportMaintenanceRuntime
import io.ferventio.shared.chat.TwitchInteractiveRuntime
import io.ferventio.shared.history.RuntimeBoundChatHistoryStore
import io.ferventio.shared.moderation.TwitchModerationRuntime
import io.ferventio.shared.push.ModerationPushPolicy
import io.ferventio.shared.push.PushNavigationInbox
import io.ferventio.shared.push.PushRegistrationStateHolder
import io.ferventio.shared.settings.SharedAppSettingsStateHolder
import io.ferventio.shared.settings.SharedLocalUiPreferencesStateHolder
import io.ferventio.shared.settings.SharedMessageRulesStateHolder
import io.ferventio.shared.settings.SharedSavedFiltersStateHolder
import io.ferventio.shared.user.TwitchUserCardRuntime
import io.ferventio.shared.user.TwitchUserSafetyRuntime
import io.ferventio.shared.workspace.WorkspaceRuntimeStateHolder

class FerventioRuntimeState(
    val lifecycle: AppLifecycleStateHolder,
    val authentication: MobileAuthenticationStateHolder,
    val workspace: WorkspaceRuntimeStateHolder,
    val settings: SharedAppSettingsStateHolder,
    val messageRules: SharedMessageRulesStateHolder,
    val savedFilters: SharedSavedFiltersStateHolder,
    val chat: ChatRuntimeStateHolder,
    val attention: ChatAttentionStateHolder,
    val pushRegistration: PushRegistrationStateHolder,
    val pushNavigation: PushNavigationInbox,
    history: ChatHistoryStore? = null,
    val localUiPreferences: SharedLocalUiPreferencesStateHolder = SharedLocalUiPreferencesStateHolder(),
    val account: AccountMutationStateHolder = AccountMutationStateHolder(),
) {
    val history: ChatHistoryStore? = history?.let { store ->
        if (store is RuntimeBoundChatHistoryStore) store else RuntimeBoundChatHistoryStore(store)
    }

    val moderation: TwitchModerationRuntime by lazy { TwitchModerationRuntime(chat) }
    val chatManagement: TwitchChatManagementClient by lazy { TwitchChatManagementClient() }
    val interactive: TwitchInteractiveRuntime by lazy { TwitchInteractiveRuntime(chat) }
    val chatMessages: TwitchChatMessageRuntime by lazy { TwitchChatMessageRuntime(chat) }
    val eventSubMaintenance: TwitchEventSubTransportMaintenanceRuntime by lazy {
        TwitchEventSubTransportMaintenanceRuntime()
    }
    val thirdPartyEmotes: ThirdPartyEmoteCatalogRuntime by lazy {
        ThirdPartyEmoteCatalogRuntime()
    }
    val userCards: TwitchUserCardRuntime by lazy {
        TwitchUserCardRuntime()
    }
    val userSafety: TwitchUserSafetyRuntime by lazy { TwitchUserSafetyRuntime(chat) }

    constructor(
        history: ChatHistoryStore? = null,
        localUiPreferences: SharedLocalUiPreferencesStateHolder = SharedLocalUiPreferencesStateHolder(),
    ) : this(
        lifecycle = AppLifecycleStateHolder(),
        authentication = MobileAuthenticationStateHolder(),
        workspace = WorkspaceRuntimeStateHolder(),
        settings = SharedAppSettingsStateHolder(),
        messageRules = SharedMessageRulesStateHolder(),
        savedFilters = SharedSavedFiltersStateHolder(),
        chat = ChatRuntimeStateHolder(),
        attention = ChatAttentionStateHolder(),
        pushRegistration = PushRegistrationStateHolder(),
        pushNavigation = PushNavigationInbox(),
        history = history,
        localUiPreferences = localUiPreferences,
    )

    fun acceptsPush(type: String?, destination: String?, channelId: String?): Boolean {
        if (!ModerationPushPolicy.requiresRole(type, destination)) return true
        return ModerationPushPolicy.canReceive(
            channelId,
            authentication.state.authentication?.accessLease?.session?.userId,
            workspace.channelIds,
            workspace.moderatorChannelIds,
        )
    }

    /** Clears durable history and its in-memory presentation without resetting live transport state. */
    suspend fun clearLocalHistory(channelIds: Iterable<String> = workspace.channelIds) {
        val store = history ?: return
        store.clearAll()
        val affectedChannelIds = buildSet {
            channelIds.map(String::trim).filter(String::isNotEmpty).forEach(::add)
            chat.messagesByChannel.keys.forEach(::add)
        }
        affectedChannelIds.forEach(chat::clearChannelMessages)
        attention.clear()
    }
}

val LocalFerventioRuntimeState = staticCompositionLocalOf<FerventioRuntimeState> {
    error("Ferventio runtime state was not provided")
}

@Composable
fun ProvideFerventioRuntimeState(
    runtimeState: FerventioRuntimeState,
    content: @Composable () -> Unit,
) {
    // Keep the hold deadline active even while the EventSub connection is down.
    LaunchedEffect(runtimeState.chat) {
        snapshotFlow { runtimeState.chat.autoModQueue }.collectAutoModExpiry { cutoff ->
            runtimeState.chat.expireStaleAutoModHolds(cutoff)
        }
    }
    CompositionLocalProvider(
        LocalFerventioRuntimeState provides runtimeState,
        content = content,
    )
}
