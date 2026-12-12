package io.ferventio.app.ui

import io.ferventio.app.domain.EmoteScope
import io.ferventio.app.domain.ThirdPartyEmoteAsset
import io.ferventio.app.domain.usageKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class EmotePickerCatalogTest {
    @Test
    fun usageChangesReuseSectionsAndKeepSearchAndListsInSync() {
        val first = ThirdPartyEmoteAsset("a", "cat", "twitch", "png", false, "", "", "")
        val second = first.copy(id = "b", code = "caterpillar")
        val own = first.copy(id = "c", code = "wave", scope = EmoteScope.CHANNEL, channelId = "here")
        val catalog = EmotePickerCatalog(listOf(own, first, second, first), "here", "Here")
        val initial = EmotePickerIndex(catalog, emptyList(), emptySet())
        val changed = EmotePickerIndex(
            catalog,
            listOf(first.usageKey, "missing", second.usageKey, second.usageKey),
            setOf(second.usageKey),
        )
        val twitch = changed.sections(EmotePickerFilter.TWITCH, "")
        assertSame(initial.sections(EmotePickerFilter.TWITCH, "").last(), twitch.last())
        assertEquals(listOf(own), twitch.first().assets)
        assertEquals(listOf(first, second), twitch.last().assets)
        assertEquals(listOf(first, second), changed.sections(EmotePickerFilter.RECENT, "").single().assets)
        assertEquals(listOf(second, first), changed.sections(EmotePickerFilter.FREQUENT, "").single().assets)
        assertEquals(listOf(second), changed.sections(EmotePickerFilter.FAVORITES, "").single().assets)
        assertEquals(listOf(second, first), changed.sections(EmotePickerFilter.ALL, "ca").single().assets)
    }
}
