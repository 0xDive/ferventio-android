package io.ferventio.app.application

import io.ferventio.app.domain.ModerationPeopleTab
import io.ferventio.app.domain.ModerationUiState

internal fun ModerationUiState.selectChannel(channelId: String): ModerationUiState {
    if (channelId == selectedChannelId) return this
    return copy(
        selectedChannelId = channelId,
        isLoading = false,
        isRefreshingPeople = false,
        chatSettings = null,
        chatters = emptyList(),
        chattersAreComplete = false,
        peopleNotice = null,
        moderators = emptyList(),
        vips = emptyList(),
        bannedUsers = emptyList(),
        errorMessage = null,
    )
}

internal fun ModerationUiState.acceptsPeopleResult(channelId: String, tab: ModerationPeopleTab): Boolean =
    selectedChannelId == channelId && peopleTab == tab
