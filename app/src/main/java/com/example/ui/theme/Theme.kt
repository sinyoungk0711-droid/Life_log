package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LifelogDarkColorScheme = darkColorScheme(
    primary = IvoryPrimary,
    onPrimary = DarkInkBackground,
    primaryContainer = DarkElevatedCard,
    onPrimaryContainer = IvoryPrimary,
    secondary = MutedSlateSecondary,
    onSecondary = DarkInkBackground,
    secondaryContainer = DarkStoneSurface,
    onSecondaryContainer = IvoryPrimary,
    tertiary = SageDarkAccent,
    onTertiary = DarkInkBackground,
    tertiaryContainer = SageDarkContainer,
    onTertiaryContainer = SageOnDarkContainer,
    background = DarkInkBackground,
    onBackground = IvoryPrimary,
    surface = DarkInkBackground,
    onSurface = IvoryPrimary,
    surfaceVariant = DarkStoneSurface,
    onSurfaceVariant = MutedSlateSecondary,
    surfaceContainerLow = DarkStoneSurface,
    surfaceContainer = DarkElevatedCard,
    outline = DarkHairlineOutline,
    outlineVariant = DarkHairlineOutline,
    error = DarkEditorialError
)

private val LifelogLightColorScheme = lightColorScheme(
    primary = InkPrimary,
    onPrimary = PaperBackground,
    primaryContainer = StoneSurfaceVariant,
    onPrimaryContainer = InkPrimary,
    secondary = SlateSecondary,
    onSecondary = PaperBackground,
    secondaryContainer = StoneSurfaceVariant,
    onSecondaryContainer = InkPrimary,
    tertiary = SageAccent,
    onTertiary = PureCardSurface,
    tertiaryContainer = SageSoftContainer,
    onTertiaryContainer = SageOnSoftContainer,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperBackground,
    onSurface = InkPrimary,
    surfaceVariant = StoneSurfaceVariant,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLow = StoneSurfaceVariant,
    surfaceContainer = PureCardSurface,
    outline = StrongOutline,
    outlineVariant = HairlineOutline,
    error = EditorialError
)

private val LifelogShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LifelogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LifelogDarkColorScheme else LifelogLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LifelogTypography,
        shapes = LifelogShapes,
        content = content
    )
}
