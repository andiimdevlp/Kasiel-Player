package com.kasiel.player.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Paleta do Kasiel Player.
 *
 * O tema escuro NÃO é preto: é um cinza meia-noite (#171A20) com cartões em #1F242C.
 * O laranja da marca (#FC941C) e o azul dos agudos (#5CB3FF) são os mesmos nos dois temas.
 */
@Immutable
data class KasielColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val surfaceHigh: Color,
    val border: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentPressed: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val bass: Color,
    val mid: Color,
    val treble: Color,
    val trebleSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val scrim: Color,
    val trackLine: Color,
    val playerStage: Color,
)

val LightKasielColors = KasielColors(
    isDark = false,
    background = Color(0xFFF2F3F5),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFF2F3F5),
    surfaceHigh = Color(0xFFFFFFFF),
    border = Color(0xFFE8EAED),
    divider = Color(0xFFEDEFF2),
    textPrimary = Color(0xFF111111),
    textSecondary = Color(0xFF8E8E93),
    textTertiary = Color(0xFFB0B4BB),
    accent = Color(0xFFFC941C),
    accentPressed = Color(0xFFE07F0F),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFFFF3E0),
    bass = Color(0xFFFC941C),
    mid = Color(0xFFFFB574),
    treble = Color(0xFF5CB3FF),
    trebleSoft = Color(0xFFE3F2FD),
    danger = Color(0xFFE5484D),
    dangerSoft = Color(0xFFFFECEC),
    scrim = Color(0xFF000000),
    trackLine = Color(0xFFE8EAED),
    playerStage = Color(0xFF0B0812),
)

/** Cinza meia-noite: nada de #000 no fundo, nem no player. */
val DarkKasielColors = KasielColors(
    isDark = true,
    background = Color(0xFF171A20),
    surface = Color(0xFF1F242C),
    surfaceMuted = Color(0xFF272C34),
    surfaceHigh = Color(0xFF242A33),
    border = Color(0xFF2E3540),
    divider = Color(0xFF262C35),
    textPrimary = Color(0xFFF5F7FA),
    textSecondary = Color(0xFF9BA3B0),
    textTertiary = Color(0xFF6E7683),
    accent = Color(0xFFFC941C),
    accentPressed = Color(0xFFE07F0F),
    onAccent = Color(0xFF14171D),
    accentSoft = Color(0xFF3A2A16),
    bass = Color(0xFFFC941C),
    mid = Color(0xFFFFB574),
    treble = Color(0xFF5CB3FF),
    trebleSoft = Color(0xFF16283A),
    danger = Color(0xFFFF6B6E),
    dangerSoft = Color(0xFF3A2226),
    scrim = Color(0xFF000000),
    trackLine = Color(0xFF333840),
    playerStage = Color(0xFF101319),
)

/** Fundos do "visualizador" (sempre escuros, como no mockup, independente do tema). */
enum class WaveStyle { Bass, Treble, Mix }

val WaveStyle.label: String
    get() = when (this) {
        WaveStyle.Bass -> "Graves"
        WaveStyle.Treble -> "Agudos"
        WaveStyle.Mix -> "Mix"
    }

fun waveColors(style: WaveStyle): List<Color> = when (style) {
    WaveStyle.Bass -> listOf(Color(0xFF3D1E0A), Color(0xFF1F1520), Color(0xFF0B0812))
    WaveStyle.Treble -> listOf(Color(0xFF0A1A3D), Color(0xFF1A1428), Color(0xFF080610))
    WaveStyle.Mix -> listOf(Color(0xFF1F1528), Color(0xFF161222), Color(0xFF08060F))
}

fun waveAccent(style: WaveStyle): Color = when (style) {
    WaveStyle.Bass -> Color(0xFFFC941C)
    WaveStyle.Treble -> Color(0xFF5CB3FF)
    WaveStyle.Mix -> Color(0xFFFFB574)
}
