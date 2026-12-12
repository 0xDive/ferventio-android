package io.ferventio.shared.push

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModerationPushPolicyTest {
    @Test
    fun regularNotificationsAreUnchanged() {
        for (kind in listOf("mention", "reply", "stream_online", "highlight", "selected_user")) {
            assertFalse(ModerationPushPolicy.requiresRole(kind, "mentions"))
        }
        for (kind in listOf("automod_hold", "moderation_action", "ban", "timeout")) {
            assertTrue(ModerationPushPolicy.requiresRole(kind, null))
        }
        assertTrue(ModerationPushPolicy.requiresRole(null, "moderation"))
    }

    @Test
    fun requiresMembershipAndRoleInTheSameChannel() {
        val channels = listOf("a", "b")
        val moderated = setOf("a", "c")
        fun allowed(channel: String?, user: String?) =
            ModerationPushPolicy.canReceive(channel, user, channels, moderated)
        assertTrue(allowed("a", "mod"))
        assertTrue(allowed("b", "b"))
        assertFalse(allowed("a", null))
        assertFalse(allowed("b", "mod"))
        assertFalse(allowed("c", "mod"))
        assertFalse(allowed(null, "mod"))
    }
}
