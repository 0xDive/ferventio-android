package io.ferventio.shared.chat

import io.ferventio.app.domain.twitch.twitchChannelLogin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TwitchChannelInputTest {
    @Test
    fun acceptsNamesAndSharedChannelUrls() {
        for (input in listOf(" TwitchDev ", "#TwitchDev", "twitch.tv/twitchdev", "https://www.twitch.tv/TwitchDev/?ref=share")) {
            assertEquals("twitchdev", twitchChannelLogin(input))
        }
        for (input in listOf("", "a".repeat(26), "two words", "twitch.tv/name/clip/id", "https://example.com/twitchdev")) {
            assertNull(twitchChannelLogin(input))
        }
    }
}
