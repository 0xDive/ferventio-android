package io.ferventio.app.application

import io.ferventio.app.domain.ModerationPeopleTab
import io.ferventio.app.domain.ModerationUiState
import io.ferventio.app.domain.ModerationUser
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModerationSelectionTest {
    @Test
    fun channelSwitchClearsPreviousPeopleAndIgnoresLateResults() {
        val user = ModerationUser("id", "login", "Name")
        val state = ModerationUiState(
            selectedChannelId = "one",
            chatters = listOf(user),
            moderators = listOf(user),
            vips = listOf(user),
            peopleTab = ModerationPeopleTab.MODERATORS,
        ).selectChannel("two")
        assertTrue(state.chatters.isEmpty() && state.moderators.isEmpty() && state.vips.isEmpty())
        assertFalse(state.acceptsPeopleResult("one", ModerationPeopleTab.MODERATORS))
        assertFalse(state.acceptsPeopleResult("two", ModerationPeopleTab.CHATTERS))
        assertTrue(state.acceptsPeopleResult("two", ModerationPeopleTab.MODERATORS))
    }
}
