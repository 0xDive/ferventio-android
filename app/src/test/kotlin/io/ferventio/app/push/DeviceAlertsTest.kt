package io.ferventio.app.push

import io.ferventio.app.domain.DeviceAlerts
import io.ferventio.shared.push.PushNotificationPolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeviceAlertsTest {
    @Test
    fun quietIntervalsIncludeStartAndExcludeEndAcrossMidnight() {
        val alerts = DeviceAlerts(quietEnabled = true)
        assertFalse(DeviceAlerts().isQuietAt(0))
        assertTrue(alerts.isQuietAt(22 * 60))
        assertTrue(alerts.isQuietAt(0))
        assertTrue(alerts.isQuietAt(8 * 60 - 1))
        assertFalse(alerts.isQuietAt(8 * 60))
        assertFalse(alerts.isQuietAt(22 * 60 - 1))
        val daytime = alerts.copy(startMinute = 30, endMinute = 60)
        assertFalse(daytime.isQuietAt(29))
        assertTrue(daytime.isQuietAt(30))
        assertFalse(daytime.isQuietAt(60))
        assertTrue(daytime.copy(endMinute = 30).isQuietAt(1439))
    }

    @Test
    fun favoritesFilterPreservesOtherRulesAndDoesNotMutateOverrides() {
        val original = mapOf("2" to listOf("stream_online"), "3" to listOf("reply"))
        val filtered = restrictStreamAlerts(
            listOf("1", "2", "3", "4"), setOf("3", "4"), listOf("mention", "stream_online"), original,
        )
        assertEquals(listOf("mention"), filtered["1"])
        assertEquals(listOf(PushNotificationPolicy.BACKEND_DISABLED_RULE), filtered["2"])
        assertEquals(listOf("reply"), filtered["3"])
        assertFalse("4" in filtered)
        assertEquals(listOf("stream_online"), original["2"])
        val alerts = DeviceAlerts(favoritesOnly = true)
        assertFalse(alerts.allowsStream(null, emptyList()))
        assertFalse(alerts.allowsStream("1", listOf("4")))
        assertTrue(alerts.allowsStream("4", listOf("4")))
        assertTrue(DeviceAlerts().allowsStream("1", emptyList()))
    }
}
