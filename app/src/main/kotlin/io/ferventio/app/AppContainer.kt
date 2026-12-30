package io.ferventio.app

import android.content.Context
import io.ferventio.app.crash.CrashReporter
import io.ferventio.app.data.ImageCacheManager
import io.ferventio.app.data.SecureTokenStore
import io.ferventio.app.data.SettingsStore
import io.ferventio.app.data.local.ChatHistoryRepository
import io.ferventio.app.data.local.FerventioDatabase
import io.ferventio.app.application.AuthenticatedChatFastStartAttemptTracker
import io.ferventio.app.application.AuthenticatedChatFastStartPolicy
import io.ferventio.app.application.FerventioController
import io.ferventio.app.application.InteractiveChatCoordinator
import io.ferventio.app.domain.ChatChannel
import io.ferventio.app.domain.HighlightRule
import io.ferventio.app.domain.HighlightRuleType
import io.ferventio.app.domain.NotificationPreferences
import io.ferventio.app.emote.EmoteRepository
import io.ferventio.app.network.FerventioBackendClient
import io.ferventio.app.network.NetworkMonitor
import io.ferventio.app.push.PushCoordinator
import io.ferventio.app.push.restrictStreamAlerts
import io.ferventio.app.push.PushRegistrationContext
import io.ferventio.shared.push.PushNotificationPolicy
import io.ferventio.shared.settings.SharedAppPreferences
import io.ferventio.app.twitch.TwitchApiClient
import io.ferventio.app.twitch.TwitchPinnedChatGqlClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val applicationScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CrashReporter.coroutineExceptionHandler("application_scope"),
    )
    private val settingsStore = SettingsStore(context)
    private val tokenStore = SecureTokenStore(context)
    private val twitchApiClient = TwitchApiClient()
    private val twitchPinnedChatGqlClient = TwitchPinnedChatGqlClient()
    private val backendClient = FerventioBackendClient()
    private val emoteRepository = EmoteRepository(twitchApiClient)
    private val imageCacheManager = ImageCacheManager(context)
    private val historyRepository = ChatHistoryRepository(FerventioDatabase.getInstance(context))

    val interactiveChatCoordinator = InteractiveChatCoordinator()

    val pushCoordinator = PushCoordinator(
        context = context,
        scope = applicationScope,
        settingsStore = settingsStore,
    )

    val controller = FerventioController(
        scope = applicationScope,
        settingsStore = settingsStore,
        tokenStore = tokenStore,
        api = twitchApiClient,
        pinnedChatClient = twitchPinnedChatGqlClient,
        backend = backendClient,
        emoteRepository = emoteRepository,
        imageCacheManager = imageCacheManager,
        historyRepository = historyRepository,
        onSessionEnded = pushCoordinator::disableForLogout,
        onReplyReceived = pushCoordinator::showReplyNotification,
        onAutoModHeld = pushCoordinator::showAutoModNotification,
        onHighlightAlert = pushCoordinator::showHighlightAlert,
        onInteractiveChatEvent = interactiveChatCoordinator::ingest,
        onInteractiveChatRefresh = interactiveChatCoordinator::refresh,
        onInteractiveMutationRecover = { auth -> interactiveChatCoordinator.recover(auth) },
        onInteractivePollCreate = { auth, draft ->
            interactiveChatCoordinator.createPoll(auth, draft)
        },
        onInteractivePredictionCreate = { auth, draft ->
            interactiveChatCoordinator.createPrediction(auth, draft)
        },
        onInteractivePollEnd = { auth, pollId, status ->
            interactiveChatCoordinator.endPoll(auth, pollId, status)
        },
        onInteractivePredictionEnd = { auth, predictionId, status, winningOutcomeId ->
            interactiveChatCoordinator.endPrediction(
                auth = auth,
                predictionId = predictionId,
                status = status,
                winningOutcomeId = winningOutcomeId,
            )
        },
    )

    private val pushNotificationPolicy = PushNotificationPolicy()

    private val networkMonitor = NetworkMonitor(
        context = context,
        onAvailable = controller::onNetworkAvailable,
        onLost = controller::onNetworkLost,
    )

    init {
        val registrationContext = {
            val state = controller.state.value
            val channelIds = state.channels.map { it.id }.filter(String::isNotBlank).distinct()
            val notificationPreferences = SharedAppPreferences(
                replyNotificationsEnabled = state.replyNotificationsEnabled,
                autoModNotificationsEnabled = state.moderation.autoModNotificationsEnabled,
                notificationPreferences = state.notificationPreferences,
            )
            // Channel overrides must never turn on an event for unrelated channels.
            val rules = pushNotificationPolicy.enabledRules(notificationPreferences, emptyList())
            val overrides = pushNotificationPolicy.channelRuleOverrides(notificationPreferences, channelIds)
            PushRegistrationContext(
                userId = state.session?.userId,
                userLogin = state.session?.login,
                channelIds = channelIds,
                moderatorChannelIds = state.moderatedChannelIds.filter(String::isNotBlank).distinct(),
                notificationRules = rules,
                notificationChannelRules = if (state.deviceAlerts.favoritesOnly) {
                    restrictStreamAlerts(channelIds, state.pinnedChannelIds.toSet(), rules, overrides)
                } else overrides,
                notificationChannelMutedUntilEpochMillis =
                    pushNotificationPolicy.channelMutedUntilEpochMillis(
                        preferences = notificationPreferences,
                        channelIds = channelIds,
                    ),
                highlightPhrases = state.highlightRules
                    .filter { it.enabled && it.push && it.type in setOf(HighlightRuleType.WORD, HighlightRuleType.USERNAME) }
                    .map { it.pattern.trim() }
                    .filter(String::isNotBlank)
                    .distinct(),
                selectedUserLogins = state.highlightRules
                    .filter { it.enabled && it.push && it.type == HighlightRuleType.USER }
                    .map { it.pattern.trim().removePrefix("@") }
                    .filter(String::isNotBlank)
                    .distinct(),
            )
        }
        pushCoordinator.setRegistrationContextProvider(registrationContext) {
            controller.state.first { !it.isBootstrapping && !it.isChannelsLoading }
        }
        pushCoordinator.setPayloadHandler(controller::ingestPushNotification)
        applicationScope.launch {
            controller.state
                .map { state ->
                    PushRegistrationSyncKey(
                        userId = state.session?.userId,
                        userLogin = state.session?.login,
                        channels = state.channels,
                        streamFavorites = state.pinnedChannelIds.toSet().takeIf { state.deviceAlerts.favoritesOnly },
                        moderatedChannelIds = state.moderatedChannelIds,
                        notificationPreferences = state.notificationPreferences,
                        replyNotificationsEnabled = state.replyNotificationsEnabled,
                        autoModNotificationsEnabled = state.moderation.autoModNotificationsEnabled,
                        highlightRules = state.highlightRules,
                    )
                }
                .distinctUntilChanged()
                .collectLatest {
                    delay(750)
                    pushCoordinator.syncRegistration()
                }
        }
        applicationScope.launch {
            val fastStartAttemptTracker = AuthenticatedChatFastStartAttemptTracker()
            controller.state.collect { state ->
                val candidateKey = AuthenticatedChatFastStartPolicy.candidateKey(
                    isAuthenticated = state.isAuthenticated,
                    isBootstrapping = state.isBootstrapping,
                    isChannelsLoading = state.isChannelsLoading,
                    connectionStatus = state.connectionStatus,
                    userId = state.session?.userId,
                    channels = state.channels,
                )
                val acceptedKey = fastStartAttemptTracker.consumeCandidate(
                    isAuthenticated = state.isAuthenticated,
                    isChannelsLoading = state.isChannelsLoading,
                    candidateKey = candidateKey,
                )
                if (acceptedKey != null) controller.reconnectEventSub()
            }
        }
        networkMonitor.start()
    }

    private data class PushRegistrationSyncKey(
        val userId: String?,
        val userLogin: String?,
        val channels: List<ChatChannel>,
        val streamFavorites: Set<String>?,
        val moderatedChannelIds: Set<String>,
        val notificationPreferences: NotificationPreferences,
        val replyNotificationsEnabled: Boolean,
        val autoModNotificationsEnabled: Boolean,
        val highlightRules: List<HighlightRule>,
    )
}
