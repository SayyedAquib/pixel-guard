package com.pixelguard.applock.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = PixelPrimaryDark,
    onPrimary = PixelOnPrimaryDark,
    primaryContainer = PixelPrimaryContainerDark,
    onPrimaryContainer = PixelOnPrimaryContainerDark,
    secondary = PixelSecondaryDark,
    onSecondary = PixelOnSecondaryDark,
    secondaryContainer = PixelSecondaryContainerDark,
    onSecondaryContainer = PixelOnSecondaryContainerDark,
    tertiary = PixelTertiaryDark,
    onTertiary = PixelOnTertiaryDark,
    tertiaryContainer = PixelTertiaryContainerDark,
    onTertiaryContainer = PixelOnTertiaryContainerDark,
    error = PixelErrorDark,
    onError = PixelOnErrorDark,
    errorContainer = PixelErrorContainerDark,
    onErrorContainer = PixelOnErrorContainerDark,
    background = PixelBackgroundDark,
    onBackground = PixelOnSurfaceDark,
    surface = PixelSurfaceDark,
    onSurface = PixelOnSurfaceDark,
    surfaceVariant = PixelSurfaceVariantDark,
    onSurfaceVariant = PixelOnSurfaceVariantDark,
    surfaceTint = PixelPrimaryDark,
    inverseSurface = PixelInverseSurfaceDark,
    inverseOnSurface = PixelInverseOnSurfaceDark,
    inversePrimary = PixelInversePrimaryDark,
    outline = PixelOutlineDark,
    outlineVariant = PixelOutlineVariantDark,
    scrim = PixelScrimDark,
    surfaceBright = PixelSurfaceBrightDark,
    surfaceDim = PixelSurfaceDimDark,
    surfaceContainerLowest = PixelSurfaceContainerLowest,
    surfaceContainerLow = PixelSurfaceContainerLow,
    surfaceContainer = PixelSurfaceContainer,
    surfaceContainerHigh = PixelSurfaceContainerHigh,
    surfaceContainerHighest = PixelSurfaceContainerHighest
)

private val LightColorScheme = lightColorScheme(
    primary = PixelPrimaryLight,
    onPrimary = PixelOnPrimaryLight,
    primaryContainer = PixelPrimaryContainerLight,
    onPrimaryContainer = PixelOnPrimaryContainerLight,
    secondary = PixelSecondaryLight,
    onSecondary = PixelOnSecondaryLight,
    secondaryContainer = PixelSecondaryContainerLight,
    onSecondaryContainer = PixelOnSecondaryContainerLight,
    tertiary = PixelTertiaryLight,
    onTertiary = PixelOnTertiaryLight,
    tertiaryContainer = PixelTertiaryContainerLight,
    onTertiaryContainer = PixelOnTertiaryContainerLight,
    error = PixelErrorLight,
    onError = PixelOnErrorLight,
    errorContainer = PixelErrorContainerLight,
    onErrorContainer = PixelOnErrorContainerLight,
    background = PixelBackgroundLight,
    onBackground = PixelOnSurfaceLight,
    surface = PixelSurfaceLight,
    onSurface = PixelOnSurfaceLight,
    surfaceVariant = PixelSurfaceVariantLight,
    onSurfaceVariant = PixelOnSurfaceVariantLight,
    surfaceTint = PixelPrimaryLight,
    inverseSurface = PixelInverseSurfaceLight,
    inverseOnSurface = PixelInverseOnSurfaceLight,
    inversePrimary = PixelInversePrimaryLight,
    outline = PixelOutlineLight,
    outlineVariant = PixelOutlineVariantLight,
    scrim = PixelScrimLight,
    surfaceBright = PixelSurfaceBrightLight,
    surfaceDim = PixelSurfaceDimLight,
    surfaceContainerLowest = PixelSurfaceContainerLowestLight,
    surfaceContainerLow = PixelSurfaceContainerLowLight,
    surfaceContainer = PixelSurfaceContainerLight,
    surfaceContainerHigh = PixelSurfaceContainerHighLight,
    surfaceContainerHighest = PixelSurfaceContainerHighestLight
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PixelAppLockTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val motionScheme = if (animationsEnabled) {
        MotionScheme.expressive()
    } else {
        MotionScheme.standard()
    }

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalRippleThemeConfiguration provides RippleDefaults.InsetFocusRingThemeConfiguration
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = PixelGuardShapes,
            typography = Typography,
            content = content
        )
    }
}
