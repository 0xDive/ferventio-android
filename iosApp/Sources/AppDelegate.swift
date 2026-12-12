import FerventioShared
import UIKit
import UserNotifications

@main
@MainActor
final class AppDelegate: UIResponder, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    private let runtimeState = MainViewControllerKt.IosRuntimeState()
    private let settingsBackupRuntime = MainViewControllerKt.IosSettingsBackupRuntimeState()
    private let settingsRevisionHistoryRuntime = MainViewControllerKt.IosSettingsRevisionHistoryRuntimeState()
    private var authenticationRuntimeBridge: MobileAuthenticationRuntimeBridge?
    private var workspaceRuntimeBridge: WorkspaceRuntimeBridge?
    private var pushBackendRegistrationRuntimeBridge: PushBackendRegistrationRuntimeBridge?
    private var authenticatedChatRuntimeBridge: AuthenticatedChatRuntimeBridge?
    private var authenticationLeaseRefreshTask: Task<Void, Never>?
    private var settingsSaveTask: Task<Void, Never>?
    private var isPrimarySceneActive = false
    private lazy var settingsBackupRuntimeBridge = try? SettingsBackupRuntimeBridge.live(
        runtime: settingsBackupRuntime,
        revisionHistoryRuntime: settingsRevisionHistoryRuntime
    )
    private let settingsBackupDocumentBridge = SettingsBackupDocumentBridge()
    private lazy var workspaceLayoutRuntimeBridge = try? WorkspaceLayoutRuntimeBridge.live(
        stateHolder: runtimeState.workspace
    )
    private lazy var networkRecoveryObserver = NetworkRecoveryObserver(
        onReachable: { [weak self] in
            await self?.recoverAfterNetworkAvailable()
        }
    )
    private lazy var pushRuntimeBridge = PushNotificationRuntimeBridge(
        stateHolder: runtimeState.pushRegistration
    )
    private lazy var pushNavigationBridge = PushNotificationNavigationBridge(
        inbox: runtimeState.pushNavigation
    )

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        runtimeState.lifecycle.markInactive()
        authenticatedChatRuntimeBridge = AuthenticatedChatRuntimeBridge(
            stateHolder: runtimeState.chat,
            messageRulesState: runtimeState.messageRules
        )
        IosDiagnosticsActionsKt.SetIosAuthenticatedChatReconnectAction { [weak self] in
            Task { @MainActor [weak self] in
                guard let self, isPrimarySceneActive else { return }
                authenticatedChatRuntimeBridge?.stop()
                synchronizeAuthenticatedChatRuntime()
            }
        }
        Task {
            await pushRuntimeBridge.refreshAuthorizationAndRestoreRemoteRegistration()
        }

        do {
            pushBackendRegistrationRuntimeBridge = try PushBackendRegistrationRuntimeBridge.live(
                stateHolder: runtimeState.pushRegistration,
                workspaceState: runtimeState.workspace,
                settingsState: runtimeState.settings
            )
        } catch {
            runtimeState.pushRegistration.markBackendRegistrationFailed(
                message: String(describing: error)
            )
        }

        do {
            workspaceRuntimeBridge = try WorkspaceRuntimeBridge.live(
                stateHolder: runtimeState.workspace,
                settingsState: runtimeState.settings,
                rulesState: runtimeState.messageRules,
                filtersState: runtimeState.savedFilters
            )
        } catch {
            runtimeState.workspace.markLoadFailed(
                errorMessage: String(describing: error)
            )
        }

        do {
            let authenticationRuntimeBridge = try MobileAuthenticationRuntimeBridge.live(
                stateHolder: runtimeState.authentication
            )
            self.authenticationRuntimeBridge = authenticationRuntimeBridge
            Task { @MainActor [weak self] in
                await authenticationRuntimeBridge.restore()
                await self?.restoreWorkspaceAndSynchronizePush()
                self?.scheduleAuthenticationLeaseRefresh()
            }
        } catch {
            runtimeState.authentication.markFailed(
                errorMessage: String(describing: error)
            )
        }

        networkRecoveryObserver.start()
        return true
    }

    func application(
        _ application: UIApplication,
        configurationForConnecting connectingSceneSession: UISceneSession,
        options: UIScene.ConnectionOptions
    ) -> UISceneConfiguration {
        let configuration = UISceneConfiguration(
            name: "Default Configuration",
            sessionRole: connectingSceneSession.role
        )
        configuration.delegateClass = SceneDelegate.self
        return configuration
    }

    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        pushRuntimeBridge.didRegister(deviceToken: deviceToken)
        Task { @MainActor [weak self] in
            await self?.synchronizePushBackendRegistration()
        }
    }

    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Swift.Error
    ) {
        pushRuntimeBridge.didFailToRegister(error: error)
    }

    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification
    ) async -> UNNotificationPresentationOptions {
        guard let payload = PushNotificationNavigationPayload(
            userInfo: notification.request.content.userInfo
        ) else {
            return [.banner, .list, .sound]
        }
        let enabled = await MainActor.run { [self] in
            guard acceptsPush(payload) else { return false }
            guard let type = payload.type else { return true }
            return PushNotificationPolicy().isEnabled(
                preferences: runtimeState.settings.preferences,
                ruleId: type,
                channelId: payload.channelID,
                nowEpochMillis: Int64(Date().timeIntervalSince1970 * 1_000)
            )
        }
        return enabled ? [.banner, .list, .sound] : []
    }

    private func acceptsPush(_ payload: PushNotificationNavigationPayload) -> Bool {
        runtimeState.acceptsPush(
            type: payload.type, destination: payload.destination, channelId: payload.channelID
        )
    }

    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse
    ) async {
        guard let payload = PushNotificationNavigationPayload(
            userInfo: response.notification.request.content.userInfo
        ) else {
            return
        }
        await MainActor.run {
            // A cold launch resolves navigation once the workspace has loaded.
            if runtimeState.workspace.isReadyForPushRegistration && !acceptsPush(payload) { return }
            pushNavigationBridge.handle(payload)
        }
    }

    func applicationWillTerminate(_ application: UIApplication) {
        cancelAuthenticationLeaseRefresh()
        authenticatedChatRuntimeBridge?.stop()
        networkRecoveryObserver.stop()
    }

    func makeRootViewController() -> UIViewController {
        MainViewControllerKt.MainViewController(
            onAuthenticate: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.authenticationRuntimeBridge?.signIn()
                    await self?.restoreWorkspaceAndSynchronizePush()
                    self?.scheduleAuthenticationLeaseRefresh()
                }
            },
            onSignOut: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.signOutAndCleanup()
                }
            },
            onAuthenticationRequired: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.recoverAuthenticationAfterChatRejection()
                }
            },
            onRequestNotificationPermission: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.requestNotificationPermission()
                }
            },
            onOpenNotificationSettings: { [weak self] in
                Task { @MainActor [weak self] in
                    self?.openNotificationSettings()
                }
            },
            onSaveSettings: { [weak self] preferences in
                self?.enqueueSettingsSave(preferences)
            },
            onExportSettingsBackup: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.exportSettingsBackup()
                }
            },
            onImportSettingsBackup: { [weak self] in
                self?.presentSettingsBackupImport()
            },
            onKeepLocalSettingsBackup: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.keepLocalSettingsBackup()
                }
            },
            onUseServerSettingsBackup: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.useServerSettingsBackup()
                }
            },
            onRefreshSettingsRevisionHistory: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.refreshSettingsRevisionHistory()
                }
            },
            onRestoreSettingsRevision: { [weak self] revision in
                Task { @MainActor [weak self] in
                    await self?.restoreSettingsRevision(revision.int64Value)
                }
            },
            onUpsertHighlightRule: { [weak self] rule in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.upsertHighlightRule(
                        authentication: runtimeState.authentication.state.authentication,
                        rule: rule
                    )
                }
            },
            onDeleteHighlightRule: { [weak self] ruleId in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.deleteHighlightRule(
                        authentication: runtimeState.authentication.state.authentication,
                        ruleId: ruleId
                    )
                }
            },
            onUpsertIgnoreRule: { [weak self] rule in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.upsertIgnoreRule(
                        authentication: runtimeState.authentication.state.authentication,
                        rule: rule
                    )
                }
            },
            onDeleteIgnoreRule: { [weak self] ruleId in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.deleteIgnoreRule(
                        authentication: runtimeState.authentication.state.authentication,
                        ruleId: ruleId
                    )
                }
            },
            onUpsertSavedFilter: { [weak self] filter in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.upsertSavedFilter(
                        authentication: runtimeState.authentication.state.authentication,
                        filter: filter
                    )
                }
            },
            onDeleteSavedFilter: { [weak self] filterId in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.deleteSavedFilter(
                        authentication: runtimeState.authentication.state.authentication,
                        filterId: filterId
                    )
                }
            },
            onImportSavedFilters: { [weak self] raw in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await SavedFiltersTransferRuntimeBridge.importFilters(
                        authentication: runtimeState.authentication.state.authentication,
                        state: runtimeState.savedFilters,
                        raw: raw
                    )
                }
            },
            onAddSavedFilterSplit: { [weak self] filterId in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceLayoutRuntimeBridge?.addSavedFilterSplit(
                        authentication: runtimeState.authentication.state.authentication,
                        filterId: filterId
                    )
                }
            },
            onSelectChannel: { [weak self] channelId in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.persistSelectedChannel(
                        authentication: runtimeState.authentication.state.authentication,
                        channelId: channelId
                    )
                }
            },
            onAddChannel: { [weak self] login in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    let succeeded = await workspaceRuntimeBridge?.addChannel(
                        authentication: runtimeState.authentication.state.authentication,
                        login: login
                    ) ?? false
                    if succeeded {
                        await synchronizeWorkspaceTransportAfterChannelSetChanged()
                    }
                }
            },
            onSetChannelPinned: { [weak self] channelId, pinned in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.setChannelPinned(
                        authentication: runtimeState.authentication.state.authentication,
                        channelId: channelId,
                        pinned: pinned
                    )
                }
            },
            onRenameChannel: { [weak self] channelId, title in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.renameChannel(
                        authentication: runtimeState.authentication.state.authentication,
                        channelId: channelId,
                        title: title
                    )
                }
            },
            onRemoveChannel: { [weak self] channelId in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    let succeeded = await workspaceRuntimeBridge?.removeChannel(
                        authentication: runtimeState.authentication.state.authentication,
                        channelId: channelId
                    ) ?? false
                    if succeeded {
                        runtimeState.chat.retainChannels(channelIds: runtimeState.workspace.channelIds)
                        await synchronizeWorkspaceTransportAfterChannelSetChanged()
                    }
                }
            },
            onMoveChannel: { [weak self] channelId, targetIndex in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceRuntimeBridge?.moveChannel(
                        authentication: runtimeState.authentication.state.authentication,
                        channelId: channelId,
                        targetIndex: targetIndex
                    )
                }
            },
            onSetSplitFilterQuery: { [weak self] splitId, filterQuery in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceLayoutRuntimeBridge?.setSplitFilterQuery(
                        authentication: runtimeState.authentication.state.authentication,
                        splitId: splitId,
                        filterQuery: filterQuery
                    )
                }
            },
            onSetSplitChannel: { [weak self] splitId, channelId in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceLayoutRuntimeBridge?.setSplitChannel(
                        authentication: runtimeState.authentication.state.authentication,
                        splitId: splitId,
                        channelId: channelId
                    )
                }
            },
            onFocusSplit: { [weak self] splitId in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceLayoutRuntimeBridge?.focusSplit(
                        authentication: runtimeState.authentication.state.authentication,
                        splitId: splitId
                    )
                }
            },
            onAddSplit: { [weak self] in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceLayoutRuntimeBridge?.addSplit(
                        authentication: runtimeState.authentication.state.authentication
                    )
                }
            },
            onRemoveSplit: { [weak self] splitId in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceLayoutRuntimeBridge?.removeSplit(
                        authentication: runtimeState.authentication.state.authentication,
                        splitId: splitId
                    )
                }
            },
            onSetPrimaryFraction: { [weak self] fraction in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    _ = await workspaceLayoutRuntimeBridge?.setPrimaryFraction(
                        authentication: runtimeState.authentication.state.authentication,
                        fraction: fraction
                    )
                }
            },
            onReauthorize: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.reauthorizeAndSynchronize()
                }
            },
            onRevokeDevice: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.revokeCurrentDeviceAndCleanup()
                }
            },
            onRevokeAllSessions: { [weak self] in
                Task { @MainActor [weak self] in
                    await self?.revokeAllSessionsAndCleanup()
                }
            }
        )
    }

    func sceneDidBecomeActive() {
        isPrimarySceneActive = true
        runtimeState.lifecycle.markActive()
        Task { @MainActor [weak self] in
            guard let self else { return }
            await pushRuntimeBridge.refreshAuthorizationAndRestoreRemoteRegistration()
            await refreshAuthenticationAndSynchronizeRuntime()
        }
    }

    func sceneWillResignActive() {
        isPrimarySceneActive = false
        cancelAuthenticationLeaseRefresh()
        runtimeState.lifecycle.markInactive()
    }

    func sceneWillEnterForeground() {
        runtimeState.lifecycle.markInactive()
    }

    func sceneDidEnterBackground() {
        isPrimarySceneActive = false
        cancelAuthenticationLeaseRefresh()
        runtimeState.lifecycle.markBackground()
        authenticatedChatRuntimeBridge?.stop()
    }

    func sceneDidDisconnect() {
        isPrimarySceneActive = false
        cancelAuthenticationLeaseRefresh()
        authenticatedChatRuntimeBridge?.stop()
    }

    private func requestNotificationPermission() async {
        do {
            _ = try await pushRuntimeBridge.requestAuthorizationAndRegister()
        } catch {
            await pushRuntimeBridge.refreshAuthorizationStatus()
        }
    }

    private func openNotificationSettings() {
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        UIApplication.shared.open(url)
    }

    private func enqueueSettingsSave(_ preferences: SharedAppPreferences) {
        let previousTask = settingsSaveTask
        let authentication = runtimeState.authentication.state.authentication
        settingsSaveTask = Task { @MainActor [weak self] in
            await previousTask?.value
            guard let self else { return }
            await workspaceRuntimeBridge?.savePreferences(
                authentication: authentication,
                preferences: preferences
            )
            await synchronizePushBackendRegistration()
        }
    }

    private func awaitPendingSettingsSave() async {
        await settingsSaveTask?.value
    }

    private func exportSettingsBackup() async {
        await awaitPendingSettingsSave()
        guard let bridge = settingsBackupRuntimeBridge else {
            settingsBackupRuntime.reportFileFailure(message: "Settings backup runtime is unavailable")
            return
        }
        do {
            let content = try await bridge.exportBackup(
                authentication: runtimeState.authentication.state.authentication
            )
            settingsBackupDocumentBridge.presentExport(
                content: content,
                onExported: { [weak self] in
                    self?.settingsBackupRuntimeBridge?.reportExported()
                },
                onCancelled: { [weak self] in
                    self?.settingsBackupRuntimeBridge?.reportExportCancelled()
                },
                onFailure: { [weak self] message in
                    self?.settingsBackupRuntimeBridge?.reportFileFailure(message)
                }
            )
        } catch {
            bridge.reportFileFailure(String(describing: error))
        }
    }

    private func presentSettingsBackupImport() {
        settingsBackupDocumentBridge.presentImport(
            onImport: { [weak self] payload in
                Task { @MainActor [weak self] in
                    await self?.importSettingsBackup(payload)
                }
            },
            onFailure: { [weak self] message in
                if let bridge = self?.settingsBackupRuntimeBridge {
                    bridge.reportFileFailure(message)
                } else {
                    self?.settingsBackupRuntime.reportFileFailure(message: message)
                }
            }
        )
    }

    private func importSettingsBackup(_ payload: String) async {
        await awaitPendingSettingsSave()
        guard let bridge = settingsBackupRuntimeBridge else {
            settingsBackupRuntime.reportFileFailure(message: "Settings backup runtime is unavailable")
            return
        }
        do {
            if try await bridge.importBackup(
                authentication: runtimeState.authentication.state.authentication,
                payload: payload
            ) {
                runtimeState.chat.retainChannels(channelIds: runtimeState.workspace.channelIds)
                await synchronizeWorkspaceTransportAfterChannelSetChanged()
            }
        } catch {
            bridge.reportFileFailure(String(describing: error))
        }
    }

    private func keepLocalSettingsBackup() async {
        guard let bridge = settingsBackupRuntimeBridge else {
            settingsBackupRuntime.reportFileFailure(message: "Settings backup runtime is unavailable")
            return
        }
        do {
            if try await bridge.keepLocal(
                authentication: runtimeState.authentication.state.authentication
            ) {
                runtimeState.chat.retainChannels(channelIds: runtimeState.workspace.channelIds)
                await synchronizeWorkspaceTransportAfterChannelSetChanged()
            }
        } catch {
            bridge.reportFileFailure(String(describing: error))
        }
    }

    private func useServerSettingsBackup() async {
        guard let bridge = settingsBackupRuntimeBridge else {
            settingsBackupRuntime.reportFileFailure(message: "Settings backup runtime is unavailable")
            return
        }
        do {
            if try await bridge.useServer(
                authentication: runtimeState.authentication.state.authentication
            ) {
                runtimeState.chat.retainChannels(channelIds: runtimeState.workspace.channelIds)
                await synchronizeWorkspaceTransportAfterChannelSetChanged()
            }
        } catch {
            bridge.reportFileFailure(String(describing: error))
        }
    }

    private func refreshSettingsRevisionHistory() async {
        guard let bridge = settingsBackupRuntimeBridge else {
            settingsRevisionHistoryRuntime.reportFailure(
                message: "Settings revision history runtime is unavailable"
            )
            return
        }
        do {
            try await bridge.loadRevisionHistory(
                authentication: runtimeState.authentication.state.authentication
            )
        } catch {
            settingsRevisionHistoryRuntime.reportFailure(message: String(describing: error))
        }
    }

    private func restoreSettingsRevision(_ revision: Int64) async {
        await awaitPendingSettingsSave()
        guard let bridge = settingsBackupRuntimeBridge else {
            settingsRevisionHistoryRuntime.reportFailure(
                message: "Settings revision history runtime is unavailable"
            )
            return
        }
        do {
            let restoredRevision = try await bridge.restoreRevision(
                authentication: runtimeState.authentication.state.authentication,
                revision: revision
            )
            guard restoredRevision > 0 else { return }
            runtimeState.chat.retainChannels(channelIds: runtimeState.workspace.channelIds)
            runtimeState.attention.retainChannels(channelIds: runtimeState.workspace.channelIds)
            await synchronizeWorkspaceTransportAfterChannelSetChanged()
        } catch {
            settingsRevisionHistoryRuntime.reportFailure(message: String(describing: error))
        }
    }

    private func resumePendingSettingsBackupIfNeeded(
        authentication: StoredAuthentication
    ) async {
        guard let bridge = settingsBackupRuntimeBridge else { return }
        do {
            if try await bridge.resumePendingImport(authentication: authentication) {
                runtimeState.chat.retainChannels(channelIds: runtimeState.workspace.channelIds)
            }
        } catch {
            bridge.reportFileFailure(String(describing: error))
        }
    }

    private func signOutAndCleanup() async {
        await awaitPendingSettingsSave()
        guard let authenticationRuntimeBridge else { return }
        guard await authenticationRuntimeBridge.signOut() else { return }
        await cleanupAfterAuthenticatedSessionEnded()
    }

    private func reauthorizeAndSynchronize() async {
        await awaitPendingSettingsSave()
        guard let authenticationRuntimeBridge else {
            runtimeState.account.finishMutation()
            return
        }
        let previousUserId = runtimeState.authentication.state.authentication?.accessLease?.session.userId
        cancelAuthenticationLeaseRefresh()
        do {
            guard try await authenticationRuntimeBridge.reauthorize() else {
                runtimeState.account.finishMutation()
                scheduleAuthenticationLeaseRefresh()
                return
            }
            runtimeState.account.finishMutation()
            let currentUserId = runtimeState.authentication.state.authentication?.accessLease?.session.userId
            if previousUserId != currentUserId {
                authenticatedChatRuntimeBridge?.stop(clearState: true)
                await pushBackendRegistrationRuntimeBridge?.unregister()
                clearAuthenticatedWorkspaceState()
                await restoreWorkspaceAndSynchronizePush()
            } else {
                await synchronizeReadyAuthenticatedRuntime()
            }
            scheduleAuthenticationLeaseRefresh()
        } catch {
            runtimeState.account.failMutation(errorMessage: String(describing: error))
            scheduleAuthenticationLeaseRefresh()
        }
    }

    private func revokeCurrentDeviceAndCleanup() async {
        await awaitPendingSettingsSave()
        guard let authenticationRuntimeBridge else {
            runtimeState.account.finishMutation()
            return
        }
        do {
            guard try await authenticationRuntimeBridge.revokeCurrentDevice() else {
                runtimeState.account.finishMutation()
                return
            }
            runtimeState.account.finishMutation()
            await cleanupAfterAuthenticatedSessionEnded()
        } catch {
            runtimeState.account.failMutation(errorMessage: String(describing: error))
        }
    }

    private func revokeAllSessionsAndCleanup() async {
        await awaitPendingSettingsSave()
        guard let authenticationRuntimeBridge else {
            runtimeState.account.finishMutation()
            return
        }
        do {
            guard try await authenticationRuntimeBridge.revokeAllSessions() else {
                runtimeState.account.finishMutation()
                return
            }
            runtimeState.account.finishMutation()
            await cleanupAfterAuthenticatedSessionEnded()
        } catch {
            runtimeState.account.failMutation(errorMessage: String(describing: error))
        }
    }

    private func cleanupAfterAuthenticatedSessionEnded() async {
        cancelAuthenticationLeaseRefresh()
        authenticatedChatRuntimeBridge?.stop(clearState: true)
        clearAuthenticatedWorkspaceState()
        runtimeState.account.clear()
        await synchronizePushBackendRegistration()
    }

    private func recoverAuthenticationAfterChatRejection() async {
        guard let authenticationRuntimeBridge else { return }
        switch await authenticationRuntimeBridge.refreshAfterAuthenticationRejection() {
        case .deferred:
            return
        case .signedOut:
            cancelAuthenticationLeaseRefresh()
            authenticatedChatRuntimeBridge?.stop(clearState: true)
            clearAuthenticatedWorkspaceState()
            await synchronizePushBackendRegistration()
        case .unavailable:
            authenticatedChatRuntimeBridge?.stop()
            scheduleAuthenticationLeaseRefresh()
        case .ready:
            await synchronizeReadyAuthenticatedRuntime()
            scheduleAuthenticationLeaseRefresh()
        }
    }

    private func recoverAfterNetworkAvailable() async {
        guard isPrimarySceneActive else { return }
        await pushRuntimeBridge.refreshAuthorizationAndRestoreRemoteRegistration()
        await refreshAuthenticationAndSynchronizeRuntime()
    }

    private func refreshAuthenticationAndSynchronizeRuntime() async {
        guard let authenticationRuntimeBridge else { return }
        let disposition: ForegroundAuthenticationRefreshDisposition
        if runtimeState.chat.authenticationRequired {
            disposition = await authenticationRuntimeBridge.refreshAfterAuthenticationRejection()
        } else {
            disposition = await authenticationRuntimeBridge.refreshForForeground()
        }
        switch disposition {
        case .deferred:
            return
        case .signedOut:
            cancelAuthenticationLeaseRefresh()
            authenticatedChatRuntimeBridge?.stop(clearState: true)
            clearAuthenticatedWorkspaceState()
            await synchronizePushBackendRegistration()
        case .unavailable:
            authenticatedChatRuntimeBridge?.stop()
            scheduleAuthenticationLeaseRefresh()
        case .ready:
            await synchronizeReadyAuthenticatedRuntime()
            scheduleAuthenticationLeaseRefresh()
        }
    }

    private func synchronizeReadyAuthenticatedRuntime() async {
        guard isPrimarySceneActive else {
            authenticatedChatRuntimeBridge?.stop()
            return
        }
        if runtimeState.workspace.isReadyForPushRegistration {
            await synchronizePushBackendRegistration()
            synchronizeAuthenticatedChatRuntime()
        } else {
            await restoreWorkspaceAndSynchronizePush()
        }
    }

    private func restoreWorkspaceAndSynchronizePush() async {
        let authentication = runtimeState.authentication.state.authentication
        guard let authentication else {
            cancelAuthenticationLeaseRefresh()
            authenticatedChatRuntimeBridge?.stop(clearState: true)
            clearAuthenticatedWorkspaceState()
            await synchronizePushBackendRegistration()
            return
        }
        guard let workspaceRuntimeBridge else {
            authenticatedChatRuntimeBridge?.stop()
            return
        }
        if await workspaceRuntimeBridge.restore(authentication: authentication) {
            await resumePendingSettingsBackupIfNeeded(authentication: authentication)
            await synchronizePushBackendRegistration()
            synchronizeAuthenticatedChatRuntime()
        } else {
            authenticatedChatRuntimeBridge?.stop()
        }
    }

    private func synchronizeWorkspaceTransportAfterChannelSetChanged() async {
        await synchronizePushBackendRegistration()
        synchronizeAuthenticatedChatRuntime()
    }

    private func clearAuthenticatedWorkspaceState() {
        runtimeState.workspace.clear()
        runtimeState.settings.clear()
        runtimeState.messageRules.clear()
        runtimeState.savedFilters.clear()
        settingsRevisionHistoryRuntime.clear()
        try? settingsBackupRuntime.discardPendingImport()
    }

    private func synchronizePushBackendRegistration() async {
        await pushBackendRegistrationRuntimeBridge?.synchronize(
            authentication: runtimeState.authentication.state.authentication
        )
    }

    private func synchronizeAuthenticatedChatRuntime() {
        authenticatedChatRuntimeBridge?.synchronize(
            authentication: runtimeState.authentication.state.authentication,
            workspaceState: runtimeState.workspace
        )
    }

    private func scheduleAuthenticationLeaseRefresh() {
        cancelAuthenticationLeaseRefresh()
        guard
            isPrimarySceneActive,
            let lease = runtimeState.authentication.state.authentication?.accessLease
        else {
            return
        }

        let nowEpochMillis = Int64(Date().timeIntervalSince1970 * 1_000)
        let untilSafetyWindowMillis =
            lease.leaseExpiresAtEpochMillis - nowEpochMillis - authenticationRefreshLeadTimeMillis
        let delayMillis = untilSafetyWindowMillis > 0
            ? untilSafetyWindowMillis
            : authenticationRefreshRetryDelayMillis
        let delayNanoseconds = UInt64(delayMillis) * 1_000_000

        authenticationLeaseRefreshTask = Task { @MainActor [weak self] in
            do {
                try await Task.sleep(nanoseconds: delayNanoseconds)
            } catch {
                return
            }
            guard let self, !Task.isCancelled, isPrimarySceneActive else { return }
            authenticationLeaseRefreshTask = nil
            await refreshAuthenticationAndSynchronizeRuntime()
        }
    }

    private func cancelAuthenticationLeaseRefresh() {
        authenticationLeaseRefreshTask?.cancel()
        authenticationLeaseRefreshTask = nil
    }

    private let authenticationRefreshLeadTimeMillis: Int64 = 5_000
    private let authenticationRefreshRetryDelayMillis: Int64 = 30_000
}
