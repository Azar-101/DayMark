package com.daymark.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DayMarkDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = CharcoalBackground,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldPrimary,
    secondary = AmberAccent,
    onSecondary = CharcoalBackground,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberAccent,
    tertiary = MutedSlate,
    background = CharcoalBackground,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder
)

private val DayMarkLightColorScheme = lightColorScheme(
    primary = EmeraldDim,
    onPrimary = LightSurface,
    primaryContainer = EmeraldPrimary.copy(alpha = 0.14f),
    onPrimaryContainer = EmeraldDim,
    secondary = AmberAccent,
    onSecondary = LightSurface,
    secondaryContainer = AmberAccent.copy(alpha = 0.14f),
    onSecondaryContainer = AmberAccent,
    tertiary = MutedSlate,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightBackground,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder
)

@Composable
fun DayMarkTheme(
    darkTheme: Boolean = true, // Dark-first minimalist aesthetic by default
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DayMarkDarkColorScheme else DayMarkLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DayMarkTypography,
        content = content
    )
}
