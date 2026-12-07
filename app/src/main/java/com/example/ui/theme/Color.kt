package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Simple Calm Dark Palette (Plain Neutral Charcoal + Soft Steel Blue)
val DarkBackground = Color(0xFF121316)
val DarkSurface = Color(0xFF1A1C20)
val DarkSurfaceVariant = Color(0xFF23262C)
val DarkPrimary = Color(0xFF7DA6E8)
val DarkOnPrimary = Color(0xFF0E1B30)
val DarkPrimaryContainer = Color(0xFF223047)
val DarkOnPrimaryContainer = Color(0xFFD6E4FA)
val DarkSecondary = Color(0xFF9EA7B3)
val DarkOnSecondary = Color(0xFF1A1D22)
val DarkSecondaryContainer = Color(0xFF282C33)
val DarkOnSecondaryContainer = Color(0xFFE2E6EC)
val DarkTertiary = Color(0xFF6EC49C)
val DarkOnTertiary = Color(0xFF0B291C)
val DarkTertiaryContainer = Color(0xFF1B3328)
val DarkOnTertiaryContainer = Color(0xFFC8EBD9)
val DarkOnBackground = Color(0xFFF2F4F7)
val DarkOnSurface = Color(0xFFF2F4F7)
val DarkOnSurfaceVariant = Color(0xFF9CA3AF)
val DarkOutline = Color(0xFF343840)
val DarkError = Color(0xFFE57373)
val DarkOnError = Color(0xFF3B0D0D)
val DarkErrorContainer = Color(0xFF471F21)
val DarkOnErrorContainer = Color(0xFFFCDADA)

// Simple Calm Light Palette (Plain Soft Off-White + Clean Classic Blue)
val LightBackground = Color(0xFFF6F7F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECEFF4)
val LightPrimary = Color(0xFF2F5FA7)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDDE8F8)
val LightOnPrimaryContainer = Color(0xFF112A52)
val LightSecondary = Color(0xFF5A6473)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE5E9F0)
val LightOnSecondaryContainer = Color(0xFF1E242D)
val LightTertiary = Color(0xFF2F855A)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFD8F0E3)
val LightOnTertiaryContainer = Color(0xFF113825)
val LightOnBackground = Color(0xFF14171C)
val LightOnSurface = Color(0xFF14171C)
val LightOnSurfaceVariant = Color(0xFF5C6470)
val LightOutline = Color(0xFFCBD2DC)
val LightError = Color(0xFFC53030)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFDE8E8)
val LightOnErrorContainer = Color(0xFF63171B)

// Subtle Password Strength Tokens
val StrengthVeryWeakColor = Color(0xFFD9534F)
val StrengthWeakColor = Color(0xFFE07A3F)
val StrengthFairColor = Color(0xFFD69E2E)
val StrengthStrongColor = Color(0xFF38A169)
val StrengthExcellentColor = Color(0xFF2F855A)

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val backdropColor: Color,
    val cardFillStart: Color,
    val cardFillEnd: Color,
    val cardFillElevatedStart: Color,
    val cardFillElevatedEnd: Color,
    val borderHighlight: Color,
    val borderSubtle: Color,
    val navBarFill: Color,
    val navIndicatorFill: Color,
    val digitHighlight: Color,
    val symbolHighlight: Color,
    val favoriteGold: Color
)

val DarkGlassTokens = GlassTokens(
    isDark = true,
    backdropColor = DarkBackground,
    cardFillStart = Color.White.copy(alpha = 0.07f),
    cardFillEnd = Color.White.copy(alpha = 0.04f),
    cardFillElevatedStart = Color(0xFF202329).copy(alpha = 0.92f),
    cardFillElevatedEnd = Color(0xFF1A1C21).copy(alpha = 0.94f),
    borderHighlight = Color.White.copy(alpha = 0.14f),
    borderSubtle = Color.White.copy(alpha = 0.07f),
    navBarFill = Color(0xFF1B1D22).copy(alpha = 0.92f),
    navIndicatorFill = Color(0xFF7DA6E8).copy(alpha = 0.16f),
    digitHighlight = Color(0xFF7DA6E8),
    symbolHighlight = Color(0xFFA7B3C7),
    favoriteGold = Color(0xFFE0B453)
)

val LightGlassTokens = GlassTokens(
    isDark = false,
    backdropColor = LightBackground,
    cardFillStart = Color.White.copy(alpha = 0.88f),
    cardFillEnd = Color.White.copy(alpha = 0.72f),
    cardFillElevatedStart = Color.White.copy(alpha = 0.96f),
    cardFillElevatedEnd = Color(0xFFF9FAFB).copy(alpha = 0.94f),
    borderHighlight = Color(0xFF14171C).copy(alpha = 0.10f),
    borderSubtle = Color(0xFF14171C).copy(alpha = 0.06f),
    navBarFill = Color.White.copy(alpha = 0.90f),
    navIndicatorFill = Color(0xFF2F5FA7).copy(alpha = 0.12f),
    digitHighlight = Color(0xFF2F5FA7),
    symbolHighlight = Color(0xFF5A6473),
    favoriteGold = Color(0xFFC28B21)
)

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }
