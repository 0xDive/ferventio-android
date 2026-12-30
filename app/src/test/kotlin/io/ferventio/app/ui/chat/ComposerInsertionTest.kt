package io.ferventio.app.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ComposerInsertionTest {
    @Test
    fun insertsBetweenWordsAndKeepsCursorBeforeSuffix() {
        val value = TextFieldValue("one two", TextRange(3))
        val first = insertComposerEmote(value, "Kappa")
        assertEquals("one Kappa two", first.text)
        assertEquals(TextRange(10), first.selection)
        assertEquals("one Kappa Hey two", insertComposerEmote(first, "Hey").text)
    }

    @Test
    fun replacesReversedSelectionWithoutLosingSurroundingText() {
        val value = TextFieldValue("one old two", TextRange(7, 4))
        assertEquals("one Hey two", insertComposerEmote(value, "Hey").text)
        assertEquals("Hey ", insertComposerEmote(TextFieldValue(), "Hey").text)
    }

    @Test
    fun preservesSuffixWhenTokenDoesNotFitAndAllowsExactLimit() {
        val value = TextFieldValue("x".repeat(496), TextRange(496))
        val full = insertComposerEmote(value, "Hey")
        assertEquals(500, full.text.length)
        assertEquals(TextRange(500), full.selection)
        val middle = full.copy(selection = TextRange(2))
        assertSame(middle, insertComposerEmote(middle, "Hey"))
    }
}
