package io.ferventio.shared.ui.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.buildAnnotatedString
import io.ferventio.app.domain.MentionColors
import io.ferventio.shared.ui.app.segmentColumns
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChatStylesTest {
    @Test
    fun fullWidthRowsStayBalancedAtLargeFontSizes() {
        assertEquals(4, segmentColumns(4, 320, 80))
        assertEquals(2, segmentColumns(4, 319, 80))
        assertEquals(3, segmentColumns(3, 300, 100))
        assertEquals(1, segmentColumns(3, 299, 100))
        assertEquals(1, segmentColumns(4, 120, 140))
    }

    @Test
    fun presetsRemainLegibleOnLightDarkAndBlackBackgrounds() {
        for (background in listOf(Color.White, Color(0xff171822), Color.Black)) {
            for (argb in MentionColors.presets) {
                val ink = chatMentionColor(argb, background).luminance()
                val base = background.luminance()
                assertTrue((maxOf(ink, base) + 0.05f) / (minOf(ink, base) + 0.05f) >= 4.5f)
            }
        }
    }

    @Test
    fun mentionsRespectExistingOffsetsAndSkipMailAddresses() {
        val line = buildAnnotatedString {
            append("Mira: ")
            appendChatText("x@domain.com @Alex @Ben!", Color.Red)
            appendChatText(" @Chris", null)
        }
        assertEquals(listOf("@Alex", "@Ben"), line.spanStyles.map { line.text.substring(it.start, it.end) })
        assertTrue(line.spanStyles.all { it.item.color == Color.Red })
    }
}
