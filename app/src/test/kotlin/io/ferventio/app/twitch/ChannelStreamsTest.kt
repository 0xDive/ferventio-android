package io.ferventio.app.twitch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChannelStreamsTest {
    @Test
    fun matchesStreamsByBroadcasterAndPreservesLargeViewerCounts() {
        val result = parseChannelStreams(
            """{"data":[
                {"id":"s2","user_id":"2","viewer_count":23456,"title":"Test"},
                {"id":"other","user_id":"3","viewer_count":42},
                {"id":"s1","user_id":"1","viewer_count":0}
            ]}""",
            setOf("1", "2", "4"),
        )
        assertEquals(setOf("1", "2"), result.keys)
        assertEquals(23456, result.getValue("2").viewerCount)
        assertEquals("Test", result.getValue("2").title)
        assertEquals(0, result.getValue("1").viewerCount)
    }

    @Test
    fun emptyResponseRemovesAllLiveLabels() {
        assertTrue(parseChannelStreams("""{"data":[]}""", setOf("1")).isEmpty())
    }

    @Test
    fun followedStreamPagePreservesCursorAndPreview() {
        val page = parseFollowedStreams(
            """{"data":[{"id":"s","user_id":"7","user_login":"seven","user_name":"Seven",
                "title":"Live test","viewer_count":0,"thumbnail_url":"https://example.test/a-{width}x{height}.jpg"}],
                "pagination":{"cursor":"more"}}""",
        )
        assertEquals("more", page.cursor)
        assertEquals("seven", page.channels.single().login)
        assertEquals("https://example.test/a-480x270.jpg", page.streams.getValue("7").thumbnailUrl)
    }
}
