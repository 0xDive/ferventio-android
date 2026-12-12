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
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF101010),
    primaryContainer = Color(0xFF383838),
    onPrimaryContainer = Color(0xFFF5F5F5),
    secondary = Color(0xFFD6D6D6),
    onSecondary = Color(0xFF141414),
    secondaryContainer = Color(0xFF303030),
    onSecondaryContainer = Color(0xFFF0F0F0),
    tertiary = Color(0xFFC0C0C0),
    onTertiary = Color(0xFF161616),
    tertiaryContainer = Color(0xFF404040),
    onTertiaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF101010),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF181818),
    surfaceDim = Color(0xFF101010),
    surfaceBright = Color(0xFF343434),
    surfaceContainerLowest = Color(0xFF090909),
    surfaceContainerLow = Color(0xFF141414),
    surfaceContainer = Color(0xFF1D1D1D),
    surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF303030),
    surfaceTint = Color(0xFFFFFFFF),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF252525),
    onSurfaceVariant = Color(0xFFC0C0C0),
    outline = Color(0xFF858585),
    outlineVariant = Color(0xFF393939),
    inverseSurface = Color(0xFFEDEDED),
    inverseOnSurface = Color(0xFF171717),
    inversePrimary = Color.Black,
    onError = Color.Black,
    errorContainer = Color(0xFF404040),
    onErrorContainer = Color.White,
    error = Color(0xFFFFFFFF),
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
    primary = Color(0xFF111111),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5E5E5),
    onPrimaryContainer = Color(0xFF181818),
    secondary = Color(0xFF333333),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEAEAEA),
    onSecondaryContainer = Color(0xFF151515),
    tertiary = Color(0xFF454545),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDDDDDD),
    onTertiaryContainer = Color(0xFF101010),
    background = Color(0xFFF6F6F6),
    onBackground = Color(0xFF181818),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181818),
    surfaceDim = Color(0xFFE3E3E3),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF1F1F1),
    surfaceContainerHigh = Color(0xFFEAEAEA),
    surfaceContainerHighest = Color(0xFFE3E3E3),
    surfaceVariant = Color(0xFFEFEFEF),
    onSurfaceVariant = Color(0xFF535353),
    outline = Color(0xFF767676),
    outlineVariant = Color(0xFFD6D6D6),
    inverseSurface = Color(0xFF292929),
    inverseOnSurface = Color(0xFFF6F6F6),
    inversePrimary = Color(0xFFFFFFFF),
    surfaceTint = Color(0xFF111111),
    scrim = Color(0xFF000000),
    error = Color(0xFF151515),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFE0E0E0),
    onErrorContainer = Color(0xFF111111),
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
