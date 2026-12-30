package io.ferventio.shared.ui.chat

import io.ferventio.shared.settings.ModerationSwipes
import io.ferventio.shared.settings.SwipeAction
import io.ferventio.shared.ui.user.appendUserMentionDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModerationSwipeTest {
    @Test
    fun legacySettingsKeepTheirTimingAndCustomDelayRoundTrips() {
        val legacy = "true|delete,ban|60,300"
        val original = ModerationSwipes.decode(legacy)
        assertEquals(160L, original.holdMillis)
        assertEquals(legacy, original.encode())
        for (delay in listOf(160L, 240L, 320L)) {
            val value = original.copy(holdMillis = delay)
            assertEquals(value, ModerationSwipes.decode(value.encode()))
            assertFalse(claimsHorizontalDrag(20f, 0f, delay - 1, autoMod = false, holdMillis = delay))
            assertTrue(claimsHorizontalDrag(20f, 0f, delay, autoMod = false, holdMillis = delay))
        }
        for (invalid in listOf("0", "999", "abc", "160|ban")) {
            assertFalse(ModerationSwipes.decode("$legacy|$invalid").enabled)
        }
    }

    @Test
    fun immediateChatSwipeGoesToPagerAndVerticalDragNeverModerates() {
        assertFalse(claimsHorizontalDrag(20f, 4f, 70, autoMod = false))
        assertTrue(claimsHorizontalDrag(-20f, 4f, 180, autoMod = false))
        assertTrue(claimsHorizontalDrag(20f, 4f, 70, autoMod = true))
        for (autoMod in listOf(true, false)) {
            assertFalse(claimsHorizontalDrag(8f, -24f, 200, autoMod))
            assertFalse(claimsHorizontalDrag(-15f, 14f, 200, autoMod))
        }
    }

    @Test
    fun distanceChangesActionAndMovingBackCancels() {
        val swipes = ModerationSwipes(enabled = true)
        val timeouts = listOf(48f, 80f, 112f, 144f, 176f, 300f).map {
            swipes.right[swipeStep(it, swipes.right.size)!!]
        }
        assertEquals(listOf(1, 10, 60, 300, 600, 600).map { SwipeAction.Timeout(it) }, timeouts)
        assertEquals(SwipeAction.Delete, swipes.left[swipeStep(79f, 2)!!])
        assertEquals(SwipeAction.Ban, swipes.left[swipeStep(80f, 2)!!])
        assertNull(swipeStep(47f, 2))
        assertNull(swipeStep(-60f, 2))
        assertNull(swipeStep(90f, 0))
    }

    @Test
    fun preferencesPreserveIndependentDirectionsAndRejectInvalidData() {
        val custom = ModerationSwipes(true, listOf(SwipeAction.Timeout(15), SwipeAction.Delete), emptyList())
        assertEquals(custom, ModerationSwipes.decode(custom.encode()))
        assertEquals(ModerationSwipes(), ModerationSwipes.decode(null))
        for (invalid in listOf("true|0|ban", "true|1209601|ban", "true|ban,ban|")) {
            assertFalse(ModerationSwipes.decode(invalid).enabled)
        }
    }

    @Test
    fun bothSidesAllowMoreThanFiveEditableStepsAndCanBeCleared() {
        val steps = listOf(4, 8, 15, 16, 23, 42, 90, 120).map { SwipeAction.Timeout(it) }
        val custom = ModerationSwipes(true, steps.reversed(), steps)
        assertEquals(custom, ModerationSwipes.decode(custom.encode()))
        assertEquals(ModerationSwipes(true, emptyList(), emptyList()), ModerationSwipes.decode("true||"))
        assertEquals(steps.indices.toList(), (48..175).map { swipeStep(it.toFloat(), steps.size, 176f) }.distinct())
    }

    @Test
    fun longPressNeverInsertsPartialMentionAtDraftLimit() {
        val draft = "a".repeat(498)
        assertEquals(draft, appendUserMentionDraft(draft, "tester"))
        assertEquals("hello @tester ", appendUserMentionDraft("hello ", "@tester"))
    }
}
