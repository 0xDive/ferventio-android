package io.ferventio.shared.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class FerventioThemeMode {
    LIGHT,
    DARK,
    AMOLED,
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB8ABFF),
    onPrimary = Color(0xFF21154D),
    primaryContainer = Color(0xFF3A3066),
    onPrimaryContainer = Color(0xFFEAE5FF),
    secondary = Color(0xFFC9C4F1),
    onSecondary = Color(0xFF292545),
    secondaryContainer = Color(0xFF29273D),
    onSecondaryContainer = Color(0xFFE6E2FF),
    tertiary = Color(0xFF72D9A2),
    onTertiary = Color(0xFF003921),
    tertiaryContainer = Color(0xFF145334),
    onTertiaryContainer = Color(0xFF9DF8C0),
    background = Color(0xFF0E0F16),
    onBackground = Color(0xFFF4F3FC),
    surface = Color(0xFF171822),
    surfaceDim = Color(0xFF101118),
    surfaceBright = Color(0xFF30313F),
    surfaceContainerLowest = Color(0xFF0C0D13),
    surfaceContainerLow = Color(0xFF14151F),
    surfaceContainer = Color(0xFF1B1C28),
    surfaceContainerHigh = Color(0xFF222430),
    surfaceContainerHighest = Color(0xFF2C2E3D),
    surfaceTint = Color(0xFFB8ABFF),
    onSurface = Color(0xFFF4F3FC),
    surfaceVariant = Color(0xFF222430),
    onSurfaceVariant = Color(0xFFB9BBCB),
    outline = Color(0xFF626479),
    outlineVariant = Color(0xFF303242),
    error = Color(0xFFFFB4AB),
)

private val AmoledColors = DarkColors.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF171717),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF080808),
    surfaceContainer = Color(0xFF0D0D0D),
    surfaceContainerHigh = Color(0xFF141414),
    surfaceContainerHighest = Color(0xFF1B1B1B),
    surfaceVariant = Color(0xFF151515),
    outline = Color(0xFF373737),
    outlineVariant = Color(0xFF242424),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5940BF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEAE6FF),
    onPrimaryContainer = Color(0xFF322563),
    secondary = Color(0xFF5940BF),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEAE6FF),
    onSecondaryContainer = Color(0xFF322563),
    tertiary = Color(0xFF14704B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD8F4E5),
    onTertiaryContainer = Color(0xFF0D3D29),
    background = Color(0xFFF4F4FA),
    onBackground = Color(0xFF191925),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF191925),
    surfaceDim = Color(0xFFE5E5EA),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF7F7FA),
    surfaceContainerHigh = Color(0xFFF4F4FA),
    surfaceContainerHighest = Color(0xFFE9E9EE),
    surfaceVariant = Color(0xFFF4F4FA),
    onSurfaceVariant = Color(0xFF595A6E),
    outline = Color(0xFFB8B8BD),
    outlineVariant = Color(0xFFE5E5EA),
    inverseSurface = Color(0xFF2C2C2E),
    inverseOnSurface = Color(0xFFF4F4FA),
    inversePrimary = Color(0xFF75CCF1),
    surfaceTint = Color(0xFF5940BF),
    scrim = Color(0xFF000000),
    error = Color(0xFFD32F2F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE2E0),
    onErrorContainer = Color(0xFF5F1110),
)

private val FerventioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(11.dp),
    medium = RoundedCornerShape(15.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

private val BaseTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Bold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun FerventioTheme(
    themeMode: FerventioThemeMode = FerventioThemeMode.DARK,
    fontScalePercent: Int = 100,
    content: @Composable () -> Unit,
) {
    val scale = fontScalePercent.coerceIn(80, 150) / 100f
    val typography = remember(scale) { BaseTypography.scaled(scale) }
    MaterialTheme(
        colorScheme = ferventioColorScheme(themeMode),
        typography = typography,
        shapes = FerventioShapes,
        content = content,
    )
}

internal fun ferventioColorScheme(themeMode: FerventioThemeMode): ColorScheme = when (themeMode) {
    FerventioThemeMode.LIGHT -> LightColors
    FerventioThemeMode.DARK -> DarkColors
    FerventioThemeMode.AMOLED -> AmoledColors
}

private fun Typography.scaled(scale: Float): Typography = copy(
    displayLarge = displayLarge.scaled(scale),
    displayMedium = displayMedium.scaled(scale),
    displaySmall = displaySmall.scaled(scale),
    headlineLarge = headlineLarge.scaled(scale),
    headlineMedium = headlineMedium.scaled(scale),
    headlineSmall = headlineSmall.scaled(scale),
    titleLarge = titleLarge.scaled(scale),
    titleMedium = titleMedium.scaled(scale),
    titleSmall = titleSmall.scaled(scale),
    bodyLarge = bodyLarge.scaled(scale),
    bodyMedium = bodyMedium.scaled(scale),
    bodySmall = bodySmall.scaled(scale),
    labelLarge = labelLarge.scaled(scale),
    labelMedium = labelMedium.scaled(scale),
    labelSmall = labelSmall.scaled(scale),
)

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = fontSize.scaled(scale),
    lineHeight = lineHeight.scaled(scale),
    letterSpacing = letterSpacing.scaled(scale),
)

private fun TextUnit.scaled(scale: Float): TextUnit =
    if (this != TextUnit.Unspecified) value.times(scale).sp else this
