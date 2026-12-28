package com.delata.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class DelataMotionPrefs(
    val reduceAnimations: Boolean = false,
    val disableParticles: Boolean = false
)

val LocalDelataMotion = staticCompositionLocalOf { DelataMotionPrefs() }

private val DelataLightScheme = lightColorScheme(
    primary = DelataColors.PrimaryRed,
    onPrimary = Color.White,
    primaryContainer = DelataColors.SoftRed,
    onPrimaryContainer = DelataColors.DeepRed,
    secondary = DelataColors.Purple,
    onSecondary = Color.White,
    secondaryContainer = DelataColors.PurpleSoft,
    onSecondaryContainer = DelataColors.PurpleDark,
    tertiary = DelataColors.Yellow,
    onTertiary = DelataColors.InkBlack,
    tertiaryContainer = DelataColors.YellowSoft,
    onTertiaryContainer = DelataColors.InkBlack,
    background = DelataColors.PaperWhite,
    onBackground = DelataColors.InkBlack,
    surface = DelataColors.CardWhite,
    onSurface = DelataColors.InkBlack,
    surfaceVariant = DelataColors.SoftGray,
    onSurfaceVariant = DelataColors.InkMuted,
    outline = DelataColors.BorderGray,
    error = DelataColors.Error,
    onError = Color.White
)

private val DelataDarkScheme = darkColorScheme(
    primary = DelataColors.PrimaryRed,
    onPrimary = Color.White,
    primaryContainer = DelataColors.DeepRed,
    onPrimaryContainer = Color.White,
    secondary = DelataColors.Purple,
    onSecondary = Color.White,
    tertiary = DelataColors.Yellow,
    onTertiary = DelataColors.InkBlack,
    background = DelataColors.SuspenseBg,
    onBackground = DelataColors.PaperWhite,
    surface = DelataColors.SuspenseSurface,
    onSurface = DelataColors.PaperWhite,
    surfaceVariant = DelataColors.SuspenseBorder,
    onSurfaceVariant = Color(0xFFC6BDD1),
    outline = DelataColors.SuspenseBorder,
    error = DelataColors.PrimaryRed,
    onError = Color.White
)

@Composable
fun DelataTheme(
    darkTheme: Boolean = false,
    reduceAnimations: Boolean = false,
    disableParticles: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) DelataDarkScheme else DelataLightScheme
    CompositionLocalProvider(
        LocalDelataMotion provides DelataMotionPrefs(
            reduceAnimations = reduceAnimations,
            disableParticles = disableParticles
        )
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = DelataTypography,
            shapes = DelataShapes.MaterialShapes,
            content = content
        )
    }
}

@Composable
fun DELATATheme(content: @Composable () -> Unit) = DelataTheme(content = content)
