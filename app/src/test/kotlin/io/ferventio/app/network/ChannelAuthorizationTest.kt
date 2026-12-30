package io.ferventio.app.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ChannelAuthorizationTest {
    @Test
    fun onlyExplicitOptInUsesFollowLink() {
        val response = Json.parseToJsonElement(
            """{"authorizationUrl":"https://example.org/basic","followAuthorizationUrl":"https://example.org/follows"}""",
        ).jsonObject
        assertEquals("https://example.org/basic", response.selectAuthorizationUrl(false))
        assertEquals("https://example.org/follows", response.selectAuthorizationUrl(true))
    }

    @Test
    fun oldServerKeepsNormalLoginWithoutLoopingThroughInsufficientConsent() {
        val legacy = Json.parseToJsonElement("""{"authorizationUrl":"https://example.org/basic"}""").jsonObject
        assertEquals("https://example.org/basic", legacy.selectAuthorizationUrl(false))
        assertFailsWith<IllegalStateException> { legacy.selectAuthorizationUrl(true) }
    }
}
