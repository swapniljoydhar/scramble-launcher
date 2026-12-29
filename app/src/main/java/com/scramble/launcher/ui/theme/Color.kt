package com.scramble.launcher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Calm Bento palette.
 *
 * One accent (terracotta, from the original Scramble identity) used rarely — anchors,
 * primary actions, selection. Neutrals are a cool stone/ink ramp, deliberately not cream:
 * the home screen is translucent glass over the user's wallpaper, so the palette only ever
 * shows in sheets, menus and text. Warmth comes from the accent, never from the base.
 */

// --- Accent -------------------------------------------------------------
val Terracotta = Color(0xFFB13E27)        // light mode; 5.9:1 on white
val TerracottaDark = Color(0xFFF2A48D)    // dark mode; readable on ink
val TerracottaDeep = Color(0xFF8E3220)    // pressed/strong states, XML theme

// --- Neutral ramp: light (stone) -----------------------------------------
private val StoneBackground = Color(0xFFF3F2F0)
private val StoneSurface = Color(0xFFFBFAF9)
private val StoneContainerLow = Color(0xFFEDECE9)
private val StoneContainerHighest = Color(0xFFE0DFDC)
private val Ink = Color(0xFF1B1D1F)
private val InkVariant = Color(0xFF54585C)

// --- Neutral ramp: dark (ink) ---------------------------------------------
private val InkBackground = Color(0xFF131517)
private val InkSurface = Color(0xFF1A1D20)
private val InkContainerLow = Color(0xFF212428)
private val InkContainerHighest = Color(0xFF2C3034)
private val Paper = Color(0xFFEDEEEF)
private val PaperVariant = Color(0xFFA6ABB0)

// --- Muted eucalyptus secondary (harmonizes with terracotta, stays quiet) -
private val Eucalyptus = Color(0xFF5E7B74)
private val EucalyptusContainer = Color(0xFFDCE7E3)
private val OnEucalyptusContainer = Color(0xFF1A332D)
private val EucalyptusDark = Color(0xFF9DBDB4)
private val EucalyptusContainerDark = Color(0xFF2F4A43)
private val OnEucalyptusContainerDark = Color(0xFFDCE9E4)

val ScrambleLightColors: ColorScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF8DED6),
    onPrimaryContainer = Color(0xFF45180D),
    secondary = Eucalyptus,
    onSecondary = Color.White,
    secondaryContainer = EucalyptusContainer,
    onSecondaryContainer = OnEucalyptusContainer,
    background = StoneBackground,
    onBackground = Ink,
    surface = StoneSurface,
    onSurface = Ink,
    surfaceContainerLow = StoneContainerLow,
    surfaceContainerHighest = StoneContainerHighest,
    onSurfaceVariant = InkVariant,
    outline = Color(0xFF909498),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

val ScrambleDarkColors: ColorScheme = darkColorScheme(
    primary = TerracottaDark,
    onPrimary = Color(0xFF4A1508),
    primaryContainer = Color(0xFF6E2B18),
    onPrimaryContainer = Color(0xFFFFDBD0),
    secondary = EucalyptusDark,
    onSecondary = Color(0xFF1A332D),
    secondaryContainer = EucalyptusContainerDark,
    onSecondaryContainer = OnEucalyptusContainerDark,
    background = InkBackground,
    onBackground = Paper,
    surface = InkSurface,
    onSurface = Paper,
    surfaceContainerLow = InkContainerLow,
    surfaceContainerHighest = InkContainerHighest,
    onSurfaceVariant = PaperVariant,
    outline = Color(0xFF777C81),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

/**
 * Frosted-glass tokens for surfaces floating over the wallpaper. The glass supplies its own
 * contrast — theme-tinted fill plus a hairline — so labels never depend on wallpaper brightness
 * and no hardcoded white or black shadow is ever needed.
 */
data class GlassTokens(
    val fill: Color,
    val fillPressed: Color,
    val hairline: Color,
    val sheenTop: Color,
    val sheenBottom: Color
)

val GlassLight = GlassTokens(
    fill = Color.White.copy(alpha = 0.62f),
    fillPressed = Color.White.copy(alpha = 0.48f),
    hairline = Color.White.copy(alpha = 0.55f),
    sheenTop = Color.White.copy(alpha = 0.16f),
    sheenBottom = Color.White.copy(alpha = 0.02f)
)

val GlassDark = GlassTokens(
    fill = Color(0xFF1A1D20).copy(alpha = 0.58f),
    fillPressed = Color(0xFF1A1D20).copy(alpha = 0.44f),
    hairline = Color.White.copy(alpha = 0.12f),
    sheenTop = Color.White.copy(alpha = 0.07f),
    sheenBottom = Color.White.copy(alpha = 0.01f)
)

val LocalScrambleGlass = staticCompositionLocalOf { GlassDark }
