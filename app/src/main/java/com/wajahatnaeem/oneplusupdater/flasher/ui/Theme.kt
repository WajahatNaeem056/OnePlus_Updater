package com.wajahatnaeem.oneplusupdater.flasher.ui

import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiPresets
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
    val scheme = if (isDark) {
        darkColorScheme(
            background = pal.bg, onBackground = pal.ink, surface = pal.card, onSurface = pal.ink,
            surfaceVariant = pal.card, onSurfaceVariant = pal.ink, primary = pal.blue, onPrimary = pal.onBlue,
            secondaryContainer = pal.fill, onSecondaryContainer = pal.ink, primaryContainer = pal.fill, onPrimaryContainer = pal.blue, error = pal.red, onError = Color.White,
            outline = pal.sep, outlineVariant = pal.sep,
        )
    } else {
        lightColorScheme(
            background = pal.bg, onBackground = pal.ink, surface = pal.card, onSurface = pal.ink,
            surfaceVariant = pal.card, onSurfaceVariant = pal.ink, primary = pal.blue, onPrimary = pal.onBlue,
            secondaryContainer = pal.fill, onSecondaryContainer = pal.ink, primaryContainer = pal.fill, onPrimaryContainer = pal.blue, error = pal.red, onError = Color.White,
            outline = pal.sep, outlineVariant = pal.sep,
        )
    }
    CompositionLocalProvider(LocalIosPalette provides pal) {
        MaterialTheme(colorScheme = scheme, typography = type) {
            CompositionLocalProvider(LocalContentColor provides pal.ink, content = content)
        }
    }
}
