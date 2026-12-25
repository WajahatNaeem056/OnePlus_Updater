package com.wajahatnaeem.oneplusupdater.flasher.ui

import com.wajahatnaeem.oneplusupdater.ui.kit.ColorScheme
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiPresets
import androidx.compose.foundation.isSystemInDarkTheme
import com.wajahatnaeem.oneplusupdater.ui.kit.LocalContentColor
import com.wajahatnaeem.oneplusupdater.ui.kit.AppTheme
import com.wajahatnaeem.oneplusupdater.ui.kit.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Colour tones close to the iOS Settings app. These names are used directly instead of Material's primary/secondary. */
data class IosPalette(
    val bg: Color,
    val card: Color,
    val ink: Color,
    val mute: Color,
    val sep: Color,
    val fill: Color,
    val bar: Color,
    val seg: Color,
    val blue: Color,
    val onBlue: Color,
    val green: Color,
    val red: Color,
)

private val Light = IosPalette(
    bg = CouiPresets.Light.background, card = CouiPresets.Light.card, ink = CouiPresets.Light.onSurface,
    mute = CouiPresets.Light.onSurfaceVariant, sep = CouiPresets.Light.outlineVariant, fill = Color(0x14000000),
    bar = CouiPresets.Light.background, seg = CouiPresets.Light.card,
    blue = CouiColor.Day.BLUE, onBlue = Color.White, green = CouiColor.Day.GREEN, red = CouiColor.Day.RED,
)
private val Dark = IosPalette(
    bg = CouiPresets.Dark.background, card = Color(0xFF1A1A1A), ink = CouiPresets.Dark.onSurface,
    mute = CouiPresets.Dark.onSurfaceVariant, sep = CouiPresets.Dark.outlineVariant, fill = Color(0x1AFFFFFF),
    bar = CouiPresets.Dark.background, seg = Color(0xFF1A1A1A),
    blue = CouiColor.Night.BLUE, onBlue = Color.White, green = CouiColor.Night.GREEN, red = CouiColor.Night.RED,
)

val LocalIosPalette = staticCompositionLocalOf { Light }

/** dark == null: follows the system theme. true/false: the user's in-app Dark Mode switch applies. */
@Composable
fun FlasherTheme(dark: Boolean? = null, content: @Composable () -> Unit) {
    val isDark = dark ?: isSystemInDarkTheme()
    val pal = if (isDark) Dark else Light
    val type = Typography(
        bodyLarge = TextStyle(fontSize = 17.sp, color = pal.ink),
        bodyMedium = TextStyle(fontSize = 15.sp, color = pal.ink),
        bodySmall = TextStyle(fontSize = 13.sp, color = pal.ink),
        labelMedium = TextStyle(fontSize = 13.sp, color = pal.ink),
        titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = pal.ink),
    )
    // Material3's default colour scheme assumes dark text (even in dark mode).
    // Here we map the scheme to the iOS palette and fix the text colour too; otherwise in Dark Mode
    // some text without an explicit light colour (titles, alert text, log) stays black.
    val scheme = ColorScheme(
        primary = pal.blue, onPrimary = pal.onBlue, secondary = pal.blue,
        secondaryContainer = pal.fill, onSecondaryContainer = pal.ink, tertiary = pal.blue,
        background = pal.bg, onBackground = pal.ink, surface = pal.card, onSurface = pal.ink,
        surfaceVariant = pal.card, onSurfaceVariant = pal.ink,
        surfaceContainerLowest = pal.bg, surfaceContainerLow = pal.card, surfaceContainer = pal.card,
        surfaceContainerHigh = pal.card, surfaceContainerHighest = pal.fill,
        primaryContainer = pal.fill, onPrimaryContainer = pal.blue,
        outline = pal.sep, outlineVariant = pal.sep, error = pal.red, onError = Color.White,
    )
    CompositionLocalProvider(LocalIosPalette provides pal) {
        AppTheme(colorScheme = scheme, typography = type) {
            CompositionLocalProvider(LocalContentColor provides pal.ink, content = content)
        }
    }
}
