package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ThemeMode

private val CopyNevisDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = OnSlateSecondaryDark,
    secondaryContainer = SlateContainerDark,
    onSecondaryContainer = OnSlateContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = OnAmberTertiaryDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = ObsidianBackgroundDark,
    onBackground = InkOnObsidianDark,
    surface = ObsidianBackgroundDark,
    onSurface = InkOnObsidianDark,
    surfaceVariant = ObsidianMidDark,
    onSurfaceVariant = InkVariantDark,
    surfaceContainerLowest = ObsidianLowestDark,
    surfaceContainerLow = ObsidianLowDark,
    surfaceContainer = ObsidianMidDark,
    surfaceContainerHigh = ObsidianHighDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
)

private val CopyNevisLightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = OnEmeraldLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = SlateSecondaryLight,
    onSecondary = OnSlateSecondaryLight,
    secondaryContainer = SlateContainerLight,
    onSecondaryContainer = OnSlateContainerLight,
    tertiary = AmberTertiaryLight,
    onTertiary = OnAmberTertiaryLight,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = OnAmberContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = PaperBackgroundLight,
    onBackground = InkOnPaperLight,
    surface = PaperBackgroundLight,
    onSurface = InkOnPaperLight,
    surfaceVariant = PaperMidLight,
    onSurfaceVariant = InkVariantLight,
    surfaceContainerLowest = PaperLowestLight,
    surfaceContainerLow = PaperLowLight,
    surfaceContainer = PaperMidLight,
    surfaceContainerHigh = PaperHighLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
)

private val CopyNevisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun CopyNevisTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) CopyNevisDarkColorScheme else CopyNevisLightColorScheme,
        typography = CopyNevisTypography,
        shapes = CopyNevisShapes,
        content = content,
    )
}
