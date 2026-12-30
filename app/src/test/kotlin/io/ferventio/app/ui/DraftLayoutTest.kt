package io.ferventio.app.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class DraftLayoutTest {
    @Test
    fun swapsOnlySelectedTextAndKeepsSelectionDirection() {
        val value = TextFieldValue("@mira Ghbdtn 🌙", TextRange(12, 6))
        assertEquals(TextFieldValue("@mira Привет 🌙", value.selection), switchDraftLayout(value))
    }

    @Test
    fun collapsedSelectionConvertsWholeDraftAndKeepsCursor() {
        val input = TextFieldValue("Лфззф 42!", TextRange(3))
        val converted = switchDraftLayout(input)
        assertEquals(TextFieldValue("Kappa 42!", TextRange(3)), converted)
        assertEquals(input, switchDraftLayout(converted))
    }
}
