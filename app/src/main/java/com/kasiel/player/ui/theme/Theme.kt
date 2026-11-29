package com.kasiel.player.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalKasielColors = staticCompositionLocalOf { LightKasielColors }

object KasielTheme {
    val colors: KasielColors
        @Composable get() = LocalKasielColors.current
}

private val LightScheme = lightColorScheme(
    primary = LightKasielColors.accent,
    onPrimary = LightKasielColors.onAccent,
    primaryContainer = LightKasielColors.accentSoft,
    onPrimaryContainer = LightKasielColors.textPrimary,
    secondary = LightKasielColors.treble,
    onSecondary = LightKasielColors.textPrimary,
    background = LightKasielColors.background,
    onBackground = LightKasielColors.textPrimary,
    surface = LightKasielColors.surface,
    onSurface = LightKasielColors.textPrimary,
    surfaceVariant = LightKasielColors.surfaceMuted,
    onSurfaceVariant = LightKasielColors.textSecondary,
    outline = LightKasielColors.border,
    error = LightKasielColors.danger,
    onError = LightKasielColors.onAccent,
)

private val DarkScheme = darkColorScheme(
    primary = DarkKasielColors.accent,
    onPrimary = DarkKasielColors.onAccent,
    primaryContainer = DarkKasielColors.accentSoft,
    onPrimaryContainer = DarkKasielColors.textPrimary,
    secondary = DarkKasielColors.treble,
    onSecondary = DarkKasielColors.onAccent,
    background = DarkKasielColors.background,
    onBackground = DarkKasielColors.textPrimary,
    surface = DarkKasielColors.surface,
    onSurface = DarkKasielColors.textPrimary,
    surfaceVariant = DarkKasielColors.surfaceMuted,
    onSurfaceVariant = DarkKasielColors.textSecondary,
    outline = DarkKasielColors.border,
    error = DarkKasielColors.danger,
    onError = DarkKasielColors.onAccent,
)

private val KasielShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * @param darkTheme escolhido pelo usuário (Claro/Escuro/Sistema).
 */
@Composable
fun KasielTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkKasielColors else LightKasielColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            window.decorView.setBackgroundColor(colors.background.toArgb())
        }
    }
    CompositionLocalProvider(LocalKasielColors provides colors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = KasielTypography,
            shapes = KasielShapes,
            content = content,
        )
    }
}

/** Tokens de espaçamento e raios usados nas telas. */
object KasielDimens {
    val screenPadding = 20.dp
    val gap = 8.dp
    val gapLarge = 16.dp
    val cardRadius = 12.dp
    val artRadius = 20.dp
    val rowArtSize = 48.dp
    val miniPlayerHeight = 62.dp
}
