package io.ferventio.shared.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class NeutralThemeTest {
    @Test
    fun neutralPalettesKeepAllChromeAchromatic() {
        for (mode in FerventioThemeMode.entries) {
            with(ferventioColorScheme(mode)) {
                listOf(
                    primary, onPrimary, secondary, onSecondary, tertiary, onTertiary,
                    background, onBackground, surface, onSurface, surfaceVariant, onSurfaceVariant,
                    primaryContainer, secondaryContainer, tertiaryContainer, surfaceTint, outline, outlineVariant,
                    surfaceContainerLowest, surfaceContainerLow, surfaceContainer, surfaceContainerHigh,
                    surfaceContainerHighest, error, onError, errorContainer, onErrorContainer, inversePrimary,
                ).forEach { color ->
                    assertEquals(color.red, color.green, mode.name)
                    assertEquals(color.red, color.blue, mode.name)
                }
                if (mode == FerventioThemeMode.AMOLED) assertEquals(Color.Black, background)
            }
        }
    }
}
