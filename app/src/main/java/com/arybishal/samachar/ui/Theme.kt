package com.arybishal.samachar.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.arybishal.samachar.R

// Exact prototype tokens — see DESIGN.md. Do not drift.
object SamacharColors {
    val Blue = Color(0xFF0B2C5F)
    val Blue2 = Color(0xFF14479C)
    val Red = Color(0xFFC8102E)
    val Ink = Color(0xFF16233A)
    val Muted = Color(0xFF55677F) // v2.0.5 contrast AA step
    val Line = Color(0xFFE3E9F2)
    val Soft = Color(0xFFEEF3FA)
    val Card = Color(0xFFFFFFFF)
    val Green = Color(0xFF0E7A4F)
    val BadgeSoft = Color(0xFFFDE8EC)
    val Stars = Color(0xFFE8A100)
    val SwitchOff = Color(0xFFC9D5E6)
    val DashedBorder = Color(0xFFB9CBE4)
    // dark — true black per user 2026-12-22 (no bluish tint)
    val DarkBg = Color(0xFF000000)
    val DarkCard = Color(0xFF0A0A0A)
    val DarkInk = Color(0xFFF2F2F2)
    val DarkMuted = Color(0xFFA3A3A3)
    val DarkLine = Color(0xFF262626)
    val DarkSoft = Color(0xFF171717)
    val DarkAccent = Color(0xFF7FB0F5)
    val DarkHeroCard = Color(0xFF111111)
}

data class Palette(
    val dark: Boolean,
    val bg: Color, val card: Color, val ink: Color, val muted: Color,
    val line: Color, val soft: Color, val blue: Color, val blue2: Color,
    val red: Color, val green: Color, val heroCard: Color,
)

fun palette(dark: Boolean): Palette = if (!dark) Palette(
    dark = false, bg = SamacharColors.Card, card = SamacharColors.Card, ink = SamacharColors.Ink,
    muted = SamacharColors.Muted, line = SamacharColors.Line, soft = SamacharColors.Soft,
    blue = SamacharColors.Blue, blue2 = SamacharColors.Blue2, red = SamacharColors.Red,
    green = SamacharColors.Green, heroCard = SamacharColors.Blue,
) else Palette(
    dark = true, bg = SamacharColors.DarkBg, card = SamacharColors.DarkCard, ink = SamacharColors.DarkInk,
    muted = SamacharColors.DarkMuted, line = SamacharColors.DarkLine, soft = SamacharColors.DarkSoft,
    blue = SamacharColors.DarkAccent, blue2 = SamacharColors.DarkAccent, red = SamacharColors.Red,
    green = SamacharColors.Green, heroCard = SamacharColors.DarkHeroCard,
)

val LocalPalette = staticCompositionLocalOf { palette(false) }

/** Reader font size (sp) chosen in Settings / reader A-/A+. Applied live. */
val LocalFontScale = staticCompositionLocalOf { 17.5f }

val Mukta = FontFamily(
    Font(R.font.mukta_regular, FontWeight.Normal),
    Font(R.font.mukta_medium, FontWeight.Medium),
    Font(R.font.mukta_semibold, FontWeight.SemiBold),
    Font(R.font.mukta_bold, FontWeight.Bold),
    Font(R.font.mukta_extrabold, FontWeight.ExtraBold),
)

val SerifDevanagari = FontFamily(
    Font(R.font.noto_serif_devanagari_semibold, FontWeight.SemiBold),
    Font(R.font.noto_serif_devanagari_bold, FontWeight.Bold),
    Font(R.font.noto_serif_devanagari_extrabold, FontWeight.ExtraBold),
)

@Composable
fun SamacharTheme(dark: Boolean, fontScale: Float = 17.5f, glass: GlassConfig = GlassConfig(), content: @Composable () -> Unit) {
    val p = palette(dark)
    // Liquid Glass: dialogs/sheets/menus are separate windows -> DialogAlpha
    // tint via color scheme (kit rule), never backdrop recording.
    val dialogTint = p.glassSurfaceColor().copy(alpha = GlassTokens.DialogAlpha)
    val scheme = if (dark) darkColorScheme(
        primary = SamacharColors.DarkAccent, background = p.bg, surface = dialogTint,
        surfaceContainer = dialogTint, surfaceContainerHigh = dialogTint,
        surfaceVariant = p.soft, onBackground = p.ink, onSurface = p.ink, outline = p.line,
    ) else lightColorScheme(
        primary = SamacharColors.Blue, background = p.bg, surface = dialogTint,
        surfaceContainer = dialogTint, surfaceContainerHigh = dialogTint,
        surfaceVariant = p.soft, onBackground = p.ink, onSurface = p.ink, outline = p.line,
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalPalette provides p, LocalFontScale provides fontScale, LocalGlassConfig provides glass) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
