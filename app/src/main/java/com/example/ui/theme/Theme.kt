package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.MonkScenicTheme
import com.example.data.ThemeMode

val LocalMonkScenicTheme = staticCompositionLocalOf { MonkScenicTheme.SADHNA_HILL }

private val SadhnaLightColorScheme = lightColorScheme(
    primary = MonkAccentLight, onPrimary = OnMonkAccentLight,
    primaryContainer = MonkAccentContainerLight, onPrimaryContainer = OnMonkAccentContainerLight,
    secondary = CalmWarmAccentLight, onSecondary = StoneSurfaceLight,
    secondaryContainer = CalmWarmContainerLight, onSecondaryContainer = CharcoalInkLight,
    tertiary = MonkAccentLight, onTertiary = OnMonkAccentLight,
    background = StoneBgLight, onBackground = CharcoalInkLight,
    surface = StoneBgLight, onSurface = CharcoalInkLight,
    surfaceVariant = StoneSurfaceHighLight, onSurfaceVariant = MutedStoneInkLight,
    outline = MutedStoneInkLight, outlineVariant = StoneBorderLight,
    surfaceContainerLowest = StoneSurfaceLight, surfaceContainerLow = StoneSurfaceLight,
    surfaceContainer = StoneSurfaceHighLight, surfaceContainerHigh = StoneSurfaceHighestLight,
    surfaceContainerHighest = StoneSurfaceHighestLight,
    error = MutedErrorLight, onError = StoneSurfaceLight
)

private val SadhnaDarkColorScheme = darkColorScheme(
    primary = MonkAccentDark, onPrimary = OnMonkAccentDark,
    primaryContainer = MonkAccentContainerDark, onPrimaryContainer = OnMonkAccentContainerDark,
    secondary = CalmWarmAccentDark, onSecondary = SlateBgDark,
    secondaryContainer = CalmWarmContainerDark, onSecondaryContainer = WarmStoneInkDark,
    tertiary = MonkAccentDark, onTertiary = OnMonkAccentDark,
    background = SlateBgDark, onBackground = WarmStoneInkDark,
    surface = SlateBgDark, onSurface = WarmStoneInkDark,
    surfaceVariant = SlateSurfaceHighDark, onSurfaceVariant = MutedSlateInkDark,
    outline = MutedSlateInkDark, outlineVariant = SlateBorderDark,
    surfaceContainerLowest = SlateSurfaceDark, surfaceContainerLow = SlateSurfaceDark,
    surfaceContainer = SlateSurfaceHighDark, surfaceContainerHigh = SlateSurfaceHighestDark,
    surfaceContainerHighest = SlateSurfaceHighestDark,
    error = MutedErrorDark, onError = SlateBgDark
)

private val SnowLightColorScheme = lightColorScheme(
    primary = SnowAccentLight, onPrimary = OnSnowAccentLight,
    primaryContainer = SnowAccentContainerLight, onPrimaryContainer = OnSnowAccentContainerLight,
    secondary = SnowSecondaryLight, onSecondary = SnowSurfaceLight,
    secondaryContainer = SnowSecondaryContainerLight, onSecondaryContainer = SnowInkLight,
    tertiary = SnowAccentLight, onTertiary = OnSnowAccentLight,
    background = SnowBgLight, onBackground = SnowInkLight,
    surface = SnowBgLight, onSurface = SnowInkLight,
    surfaceVariant = SnowSurfaceHighLight, onSurfaceVariant = SnowMutedLight,
    outline = SnowMutedLight, outlineVariant = SnowBorderLight,
    surfaceContainerLowest = SnowSurfaceLight, surfaceContainerLow = SnowSurfaceLight,
    surfaceContainer = SnowSurfaceHighLight, surfaceContainerHigh = SnowSurfaceHighestLight,
    surfaceContainerHighest = SnowSurfaceHighestLight,
    error = MutedErrorLight, onError = SnowSurfaceLight
)

private val SnowDarkColorScheme = darkColorScheme(
    primary = SnowAccentDark, onPrimary = OnSnowAccentDark,
    primaryContainer = SnowAccentContainerDark, onPrimaryContainer = OnSnowAccentContainerDark,
    secondary = SnowSecondaryDark, onSecondary = SnowBgDark,
    secondaryContainer = SnowSecondaryContainerDark, onSecondaryContainer = SnowInkDark,
    tertiary = SnowAccentDark, onTertiary = OnSnowAccentDark,
    background = SnowBgDark, onBackground = SnowInkDark,
    surface = SnowBgDark, onSurface = SnowInkDark,
    surfaceVariant = SnowSurfaceHighDark, onSurfaceVariant = SnowMutedDark,
    outline = SnowMutedDark, outlineVariant = SnowBorderDark,
    surfaceContainerLowest = SnowSurfaceDark, surfaceContainerLow = SnowSurfaceDark,
    surfaceContainer = SnowSurfaceHighDark, surfaceContainerHigh = SnowSurfaceHighestDark,
    surfaceContainerHighest = SnowSurfaceHighestDark,
    error = MutedErrorDark, onError = SnowBgDark
)

private val SeaLightColorScheme = lightColorScheme(
    primary = SeaAccentLight, onPrimary = OnSeaAccentLight,
    primaryContainer = SeaAccentContainerLight, onPrimaryContainer = OnSeaAccentContainerLight,
    secondary = SeaSecondaryLight, onSecondary = SeaSurfaceLight,
    secondaryContainer = SeaSecondaryContainerLight, onSecondaryContainer = SeaInkLight,
    tertiary = SeaAccentLight, onTertiary = OnSeaAccentLight,
    background = SeaBgLight, onBackground = SeaInkLight,
    surface = SeaBgLight, onSurface = SeaInkLight,
    surfaceVariant = SeaSurfaceHighLight, onSurfaceVariant = SeaMutedLight,
    outline = SeaMutedLight, outlineVariant = SeaBorderLight,
    surfaceContainerLowest = SeaSurfaceLight, surfaceContainerLow = SeaSurfaceLight,
    surfaceContainer = SeaSurfaceHighLight, surfaceContainerHigh = SeaSurfaceHighestLight,
    surfaceContainerHighest = SeaSurfaceHighestLight,
    error = MutedErrorLight, onError = SeaSurfaceLight
)

private val SeaDarkColorScheme = darkColorScheme(
    primary = SeaAccentDark, onPrimary = OnSeaAccentDark,
    primaryContainer = SeaAccentContainerDark, onPrimaryContainer = OnSeaAccentContainerDark,
    secondary = SeaSecondaryDark, onSecondary = SeaBgDark,
    secondaryContainer = SeaSecondaryContainerDark, onSecondaryContainer = SeaInkDark,
    tertiary = SeaAccentDark, onTertiary = OnSeaAccentDark,
    background = SeaBgDark, onBackground = SeaInkDark,
    surface = SeaBgDark, onSurface = SeaInkDark,
    surfaceVariant = SeaSurfaceHighDark, onSurfaceVariant = SeaMutedDark,
    outline = SeaMutedDark, outlineVariant = SeaBorderDark,
    surfaceContainerLowest = SeaSurfaceDark, surfaceContainerLow = SeaSurfaceDark,
    surfaceContainer = SeaSurfaceHighDark, surfaceContainerHigh = SeaSurfaceHighestDark,
    surfaceContainerHighest = SeaSurfaceHighestDark,
    error = MutedErrorDark, onError = SeaBgDark
)

private val BlossomLightColorScheme = lightColorScheme(
    primary = BlossomAccentLight, onPrimary = OnBlossomAccentLight,
    primaryContainer = BlossomAccentContainerLight, onPrimaryContainer = OnBlossomAccentContainerLight,
    secondary = BlossomSecondaryLight, onSecondary = BlossomSurfaceLight,
    secondaryContainer = BlossomSecondaryContainerLight, onSecondaryContainer = BlossomInkLight,
    tertiary = BlossomAccentLight, onTertiary = OnBlossomAccentLight,
    background = BlossomBgLight, onBackground = BlossomInkLight,
    surface = BlossomBgLight, onSurface = BlossomInkLight,
    surfaceVariant = BlossomSurfaceHighLight, onSurfaceVariant = BlossomMutedLight,
    outline = BlossomMutedLight, outlineVariant = BlossomBorderLight,
    surfaceContainerLowest = BlossomSurfaceLight, surfaceContainerLow = BlossomSurfaceLight,
    surfaceContainer = BlossomSurfaceHighLight, surfaceContainerHigh = BlossomSurfaceHighestLight,
    surfaceContainerHighest = BlossomSurfaceHighestLight,
    error = MutedErrorLight, onError = BlossomSurfaceLight
)

private val BlossomDarkColorScheme = darkColorScheme(
    primary = BlossomAccentDark, onPrimary = OnBlossomAccentDark,
    primaryContainer = BlossomAccentContainerDark, onPrimaryContainer = OnBlossomAccentContainerDark,
    secondary = BlossomSecondaryDark, onSecondary = BlossomBgDark,
    secondaryContainer = BlossomSecondaryContainerDark, onSecondaryContainer = BlossomInkDark,
    tertiary = BlossomAccentDark, onTertiary = OnBlossomAccentDark,
    background = BlossomBgDark, onBackground = BlossomInkDark,
    surface = BlossomBgDark, onSurface = BlossomInkDark,
    surfaceVariant = BlossomSurfaceHighDark, onSurfaceVariant = BlossomMutedDark,
    outline = BlossomMutedDark, outlineVariant = BlossomBorderDark,
    surfaceContainerLowest = BlossomSurfaceDark, surfaceContainerLow = BlossomSurfaceDark,
    surfaceContainer = BlossomSurfaceHighDark, surfaceContainerHigh = BlossomSurfaceHighestDark,
    surfaceContainerHighest = BlossomSurfaceHighestDark,
    error = MutedErrorDark, onError = BlossomBgDark
)

private fun resolveColorScheme(scenicTheme: MonkScenicTheme, darkTheme: Boolean): ColorScheme = when (scenicTheme) {
    MonkScenicTheme.SADHNA_HILL -> if (darkTheme) SadhnaDarkColorScheme else SadhnaLightColorScheme
    MonkScenicTheme.SNOW_MOUNTAIN -> if (darkTheme) SnowDarkColorScheme else SnowLightColorScheme
    MonkScenicTheme.SEA_VIEW -> if (darkTheme) SeaDarkColorScheme else SeaLightColorScheme
    MonkScenicTheme.KOREAN_BLOSSOM -> if (darkTheme) BlossomDarkColorScheme else BlossomLightColorScheme
}

@Composable
fun MonkTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    scenicTheme: MonkScenicTheme = MonkScenicTheme.SADHNA_HILL,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = resolveColorScheme(scenicTheme, darkTheme)

    CompositionLocalProvider(LocalMonkScenicTheme provides scenicTheme) {
        MaterialTheme(
            colorScheme = colors,
            typography = MonkTypography,
            shapes = MonkShapes,
            content = content
        )
    }
}
