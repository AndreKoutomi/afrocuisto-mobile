package com.afrocuisto.app.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// AfroCuisto Editorial Gastronomic Palette
// (#1C0113, #6B0103, #A30006, #C21A01, #F03C02)
// ============================================================================

// Brand Crimson, Burgundy & Aubergine Spectrum (Zero Orange)
val AfroAubergine = Color(0xFF1C0113)
val AfroBurgundy = Color(0xFF6B0103)
val AfroCrimson = Color(0xFFA30006)
val AfroCrimsonSoft = Color(0xFFF5D5CE)
val AfroCrimsonContainer = Color(0xFFFCECE8)

// Legacy token aliases mapped to #6B0103 (Primary Dominant) & #A30006 (Crimson Accent)
val AfroOrange = AfroBurgundy
val AfroOrangeLight = AfroCrimson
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
val md_theme_light_primary = AfroBurgundy
val md_theme_light_onPrimary = OnAfroOrange
val md_theme_light_primaryContainer = AfroCrimsonContainer
val md_theme_light_onPrimaryContainer = AfroAubergine

val md_theme_light_secondary = AfroAubergine
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFF5EFEF)
val md_theme_light_onSecondaryContainer = Color(0xFF2D1221)

val md_theme_light_tertiary = AfroCrimson
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = AfroCrimsonContainer
val md_theme_light_onTertiaryContainer = AfroBurgundy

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

// M3 Dark Theme Tokens (Premium Obsidian Charcoal — high-contrast neutral accent for text & icons)
val AfroDarkAccentOnSurface = Color(0xFFF6F4F5)
val md_theme_dark_primary = AfroDarkAccentOnSurface
val md_theme_dark_onPrimary = Color(0xFF141215)
val md_theme_dark_primaryContainer = Color(0xFF2B272D)
val md_theme_dark_onPrimaryContainer = Color(0xFFF6F4F5)

val md_theme_dark_secondary = Color(0xFFF6F4F5)
val md_theme_dark_onSecondary = Color(0xFF0E0D0F)
val md_theme_dark_secondaryContainer = Color(0xFF232025)
val md_theme_dark_onSecondaryContainer = Color(0xFFF6F4F5)

val md_theme_dark_tertiary = AfroBurgundy
val md_theme_dark_onTertiary = Color(0xFFFFFFFF)
val md_theme_dark_tertiaryContainer = Color(0xFF2A0407)
val md_theme_dark_onTertiaryContainer = AfroCrimsonSoft

val md_theme_dark_error = Color(0xFFF87171)
val md_theme_dark_onError = Color(0xFF7F1D1D)

val md_theme_dark_background = Color(0xFF0E0D0F)
val md_theme_dark_onBackground = Color(0xFFF6F4F5)

val md_theme_dark_surface = Color(0xFF141215)
val md_theme_dark_onSurface = Color(0xFFF6F4F5)
val md_theme_dark_surfaceVariant = Color(0xFF1F1C21)
val md_theme_dark_onSurfaceVariant = Color(0xFF9E979D)
val md_theme_dark_outline = Color(0xFF2C272E)
val md_theme_dark_outlineVariant = Color(0xFF211D23)

val md_theme_dark_surfaceContainerLowest = Color(0xFF09080A)
val md_theme_dark_surfaceContainerLow = Color(0xFF121013)
val md_theme_dark_surfaceContainer = Color(0xFF18161A)
val md_theme_dark_surfaceContainerHigh = Color(0xFF211E23)
val md_theme_dark_surfaceContainerHighest = Color(0xFF2A262D)

// Rating & Semantic Colors
val StarGold = Color(0xFFF59E0B)
val AccentGold = AfroBurgundy
val AccentGreen = Color(0xFF22C55E)
val AccentEmerald = Color(0xFF10B981)
val LikeRed = AfroCrimson

val DifficultyEasy = Color(0xFF10B981)
val DifficultyMedium = AfroBurgundy
val DifficultyHard = AfroCrimson

// Backward-compatible aliases
val SunYellow = AfroBurgundy
val SunYellowDark = AfroAubergine
val SunYellowLight = AfroCrimson
val SunYellowContainer = AfroCrimsonContainer
val OnSunYellow = OnAfroOrange

val PrimaryOrange = AfroBurgundy
val PrimaryOrangeLight = AfroCrimson
val PrimaryOrangeDark = AfroAubergine

val PrimaryLight = AfroBurgundy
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
