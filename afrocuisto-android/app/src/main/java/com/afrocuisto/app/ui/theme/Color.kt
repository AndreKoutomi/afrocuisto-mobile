package com.afrocuisto.app.ui.theme

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

// ============================================================================
// Kokot Editorial Gastronomic Palette
// (#1C0113, #6B0103, #A30006, #C21A01, #F03C02)
// ============================================================================

// Brand Crimson, Burgundy & Aubergine Spectrum (Zero Orange)
val AfroAubergine = Color(0xFF1C0113)
private val BurgundyLight = Color(0xFF6B0103)
private val CrimsonLight = Color(0xFFA30006)

/**
 * Set by [AfrocuistoTheme]. #6B0103 disappears on a near-black page, so in dark mode every
 * brand fill uses a brighter shade of the same hue that still carries white text (> 7:1).
 */
internal var brandOnDark by mutableStateOf(false)
val AfroBurgundy: Color get() = if (brandOnDark) Color(0xFF8E161B) else BurgundyLight
val AfroCrimson: Color get() = if (brandOnDark) Color(0xFFB3282D) else CrimsonLight
val AfroCrimsonSoft = Color(0xFFF5D5CE)
val AfroCrimsonContainer = Color(0xFFFCECE8)

// Legacy token aliases mapped to #6B0103 (Primary Dominant) & #A30006 (Crimson Accent)
val AfroOrange: Color get() = AfroBurgundy
val AfroOrangeLight: Color get() = AfroCrimson
val AfroOrangeDark = AfroAubergine
val AfroOrangeContainer = AfroCrimsonContainer
val OnAfroOrange = Color(0xFFFFFFFF)

// Neutral Editorial Surfaces (Light)
val SurfacePureWhite = Color(0xFFFFFFFF)
val BackgroundOffWhite = Color(0xFFFAFAF8)
val CardSurfaceLight = Color(0xFFFFFFFF)
val CardSurfaceVariant = Color(0xFFF5EFEF)

val TextPrimaryDark = Color(0xFF1C0113)
val TextSecondaryGray = Color(0xFF6B5B62)
val TextMutedLight = Color(0xFFA3949B)

val BorderSubtleLight = Color(0xFFEDE4E6)

// M3 Light Theme Tokens
val md_theme_light_primary = BurgundyLight
val md_theme_light_onPrimary = OnAfroOrange
val md_theme_light_primaryContainer = AfroCrimsonContainer
val md_theme_light_onPrimaryContainer = AfroAubergine

val md_theme_light_secondary = AfroAubergine
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFF5EFEF)
val md_theme_light_onSecondaryContainer = Color(0xFF2D1221)

val md_theme_light_tertiary = CrimsonLight
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = AfroCrimsonContainer
val md_theme_light_onTertiaryContainer = BurgundyLight

val md_theme_light_error = Color(0xFFDC2626)
val md_theme_light_onError = Color(0xFFFFFFFF)

val md_theme_light_background = BackgroundOffWhite
val md_theme_light_onBackground = TextPrimaryDark

val md_theme_light_surface = SurfacePureWhite
val md_theme_light_onSurface = TextPrimaryDark
val md_theme_light_surfaceVariant = CardSurfaceVariant
val md_theme_light_onSurfaceVariant = TextSecondaryGray
val md_theme_light_outline = BorderSubtleLight
val md_theme_light_outlineVariant = Color(0xFFF4ECEE)

// M3 Surface Containers (Light)
val md_theme_light_surfaceContainerLowest = Color(0xFFFFFFFF)
val md_theme_light_surfaceContainerLow = Color(0xFFFAFAF8)
val md_theme_light_surfaceContainer = Color(0xFFF5EFEF)
val md_theme_light_surfaceContainerHigh = Color(0xFFEDE4E6)
val md_theme_light_surfaceContainerHighest = Color(0xFFE3D7DA)

// M3 Dark Theme Tokens: one neutral ramp for the whole app. Depth comes from lighter surfaces:
// background 0F0E10 < card 1A181C < raised 252228 < highest 302C34. Every screen palette points here.
val AfroDarkAccentOnSurface = Color(0xFFF6F4F5)
val md_theme_dark_primary = AfroDarkAccentOnSurface
val md_theme_dark_onPrimary = Color(0xFF1A181C)
val md_theme_dark_primaryContainer = Color(0xFF2D2930)
val md_theme_dark_onPrimaryContainer = Color(0xFFF6F4F5)

val md_theme_dark_secondary = Color(0xFFF6F4F5)
val md_theme_dark_onSecondary = Color(0xFF0F0E10)
val md_theme_dark_secondaryContainer = Color(0xFF252228)
val md_theme_dark_onSecondaryContainer = Color(0xFFF6F4F5)

val md_theme_dark_tertiary = Color(0xFF8E161B)
val md_theme_dark_onTertiary = Color(0xFFFFFFFF)
val md_theme_dark_tertiaryContainer = Color(0xFF2D1416)
val md_theme_dark_onTertiaryContainer = AfroCrimsonSoft

val md_theme_dark_error = Color(0xFFF87171)
val md_theme_dark_onError = Color(0xFF7F1D1D)

val md_theme_dark_background = Color(0xFF0F0E10)
val md_theme_dark_onBackground = Color(0xFFF6F4F5)

val md_theme_dark_surface = Color(0xFF1A181C)
val md_theme_dark_onSurface = Color(0xFFF6F4F5)
val md_theme_dark_surfaceVariant = Color(0xFF252228)
val md_theme_dark_onSurfaceVariant = Color(0xFFA8A1A7)
val md_theme_dark_outline = Color(0xFF322E36)
val md_theme_dark_outlineVariant = Color(0xFF262329)

/** Long-form text, between onSurface and onSurfaceVariant. */
val AfroDarkBody = Color(0xFFD2CCD1)

val md_theme_dark_surfaceContainerLowest = Color(0xFF0B0A0C)
val md_theme_dark_surfaceContainerLow = Color(0xFF151317)
val md_theme_dark_surfaceContainer = Color(0xFF1A181C)
val md_theme_dark_surfaceContainerHigh = Color(0xFF252228)
val md_theme_dark_surfaceContainerHighest = Color(0xFF302C34)

// Rating & Semantic Colors
val StarGold = Color(0xFFF59E0B)
val AccentGold: Color get() = AfroBurgundy
val AccentGreen = Color(0xFF22C55E)
val AccentEmerald = Color(0xFF10B981)
/** Red used as text or icon, hence the lighter dark-mode value. */
val LikeRed: Color get() = if (brandOnDark) Color(0xFFFF7B7B) else CrimsonLight

val DifficultyEasy = Color(0xFF10B981)
val DifficultyMedium: Color get() = AfroBurgundy
val DifficultyHard: Color get() = AfroCrimson

// Backward-compatible aliases
val SunYellow: Color get() = AfroBurgundy
val SunYellowDark = AfroAubergine
val SunYellowLight: Color get() = AfroCrimson
val SunYellowContainer = AfroCrimsonContainer
val OnSunYellow = OnAfroOrange

val PrimaryOrange: Color get() = AfroBurgundy
val PrimaryOrangeLight: Color get() = AfroCrimson
val PrimaryOrangeDark = AfroAubergine

val PrimaryLight: Color get() = AfroBurgundy
val PrimaryDark = AfroAubergine
val PrimaryContainer = AfroCrimsonContainer
val OnPrimaryContainer = AfroAubergine
val PrimarySoft = Color(0x146B0103)
val PrimaryMuted = Color(0x1F6B0103)

val BackgroundLight = md_theme_light_background
val SurfaceLight = md_theme_light_surface
val CardLight = md_theme_light_surfaceContainerLowest
val BorderLight = md_theme_light_outline
val BorderSubtleLightAlt = md_theme_light_outlineVariant

val BackgroundDark = md_theme_dark_background
val SurfaceDark = md_theme_dark_surface
val CardDark = md_theme_dark_surfaceContainer
val CardElevatedDark = md_theme_dark_surfaceContainerHigh
val BorderDark = md_theme_dark_outline

val TextPrimaryLight = md_theme_light_onSurface
val TextSecondaryLight = md_theme_light_onSurfaceVariant
