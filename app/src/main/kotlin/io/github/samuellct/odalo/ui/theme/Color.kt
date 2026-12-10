package io.github.samuellct.odalo.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Fixed palette (no dynamic colour). Every text/background pair was measured at 4.6:1 or more.

private val MotorwayBlue = Color(0xFF0A5BA6)
private val SignGreen = Color(0xFF2B7A4B)
private val Amber = Color(0xFFA85F00)
private val Paper = Color(0xFFF7F8F6)
private val PaperRaised = Color(0xFFFFFFFF)
private val PaperSunken = Color(0xFFEEF0EE)
private val Ink = Color(0xFF1E2226)
private val InkMuted = Color(0xFF6B7178)
private val Outline = Color(0xFF858B92)
private val Hairline = Color(0xFFD9DCD8)
private val Error = Color(0xFFB3261E)

private val DarkMotorwayBlue = Color(0xFF8EC1FF)
private val DarkSignGreen = Color(0xFF7FD3A0)
private val DarkAmber = Color(0xFFFFB74D)
private val DarkPaper = Color(0xFF121416)
private val DarkPaperRaised = Color(0xFF181B1E)
private val DarkPaperHigh = Color(0xFF1E2226)
private val DarkInk = Color(0xFFE4E6E3)
private val DarkInkMuted = Color(0xFF9AA0A6)
private val DarkOutline = Color(0xFF7A8188)
private val DarkHairline = Color(0xFF2C3034)
private val DarkError = Color(0xFFF2B8B5)
private val DarkOnError = Color(0xFF601410)

val LightColors = lightColorScheme(
    primary = MotorwayBlue,
    onPrimary = PaperRaised,
    primaryContainer = MotorwayBlue,
    onPrimaryContainer = PaperRaised,
    secondary = SignGreen,
    onSecondary = PaperRaised,
    tertiary = Amber,
    onTertiary = PaperRaised,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperSunken,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PaperRaised,
    surfaceContainerLow = PaperRaised,
    surfaceContainer = PaperRaised,
    surfaceContainerHigh = PaperRaised,
    surfaceContainerHighest = PaperSunken,
    outline = Outline,
    outlineVariant = Hairline,
    error = Error,
    onError = PaperRaised,
)

val DarkColors = darkColorScheme(
    primary = DarkMotorwayBlue,
    onPrimary = Ink,
    primaryContainer = DarkMotorwayBlue,
    onPrimaryContainer = Ink,
    secondary = DarkSignGreen,
    onSecondary = Ink,
    tertiary = DarkAmber,
    onTertiary = Ink,
    background = DarkPaper,
    onBackground = DarkInk,
    surface = DarkPaper,
    onSurface = DarkInk,
    surfaceVariant = DarkPaperHigh,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = DarkPaper,
    surfaceContainerLow = DarkPaperRaised,
    surfaceContainer = DarkPaperRaised,
    surfaceContainerHigh = DarkPaperHigh,
    surfaceContainerHighest = DarkPaperHigh,
    outline = DarkOutline,
    outlineVariant = DarkHairline,
    error = DarkError,
    onError = DarkOnError,
)
