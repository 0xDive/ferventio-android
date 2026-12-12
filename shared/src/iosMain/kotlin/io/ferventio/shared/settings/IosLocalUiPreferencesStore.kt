package io.ferventio.shared.settings

import platform.Foundation.NSUserDefaults

class IosLocalUiPreferencesStore(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : SharedLocalUiPreferencesStore {
    override fun load(): SharedLocalUiPreferences = SharedLocalUiPreferences(
        moderationSwipes = ModerationSwipes.decode(defaults.stringForKey(MODERATION_SWIPES_KEY)),
        showQuickBan = defaults.boolForKey(QUICK_BAN_BUTTON_KEY),
        showQuickDelete = defaults.boolForKey(QUICK_DELETE_BUTTON_KEY),
        confirmModerationActions = defaults.objectForKey(CONFIRM_MODERATION_ACTIONS_KEY)
            ?.let { defaults.boolForKey(CONFIRM_MODERATION_ACTIONS_KEY) }
            ?: true,
        draftsByChannel = SharedComposerLocalStateCodec.decodeDrafts(
            defaults.stringForKey(COMPOSER_DRAFTS_BY_CHANNEL_KEY),
        ),
        sentMessageHistoryByChannel = SharedComposerLocalStateCodec.decodeHistory(
            defaults.stringForKey(SENT_MESSAGE_HISTORY_BY_CHANNEL_KEY),
        ),
    )

    override fun save(preferences: SharedLocalUiPreferences) {
        defaults.setObject(preferences.moderationSwipes.encode(), forKey = MODERATION_SWIPES_KEY)
        defaults.setBool(preferences.showQuickBan, forKey = QUICK_BAN_BUTTON_KEY)
        defaults.setBool(preferences.showQuickDelete, forKey = QUICK_DELETE_BUTTON_KEY)
        defaults.setBool(
            preferences.confirmModerationActions,
            forKey = CONFIRM_MODERATION_ACTIONS_KEY,
        )
        defaults.setObject(
            SharedComposerLocalStateCodec.encodeDrafts(preferences.draftsByChannel),
            forKey = COMPOSER_DRAFTS_BY_CHANNEL_KEY,
        )
        defaults.setObject(
            SharedComposerLocalStateCodec.encodeHistory(preferences.sentMessageHistoryByChannel),
            forKey = SENT_MESSAGE_HISTORY_BY_CHANNEL_KEY,
        )
    }
}
