package com.wajahatnaeem.oneplusupdater.ui

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiPresets
import com.itos.coui.icons.CouiIcons

/** Material 3 colours taken from COUI's presets, so existing screens match the COUI controls. */
internal fun couiMaterialScheme(dark: Boolean, amoled: Boolean): ColorScheme {
    val c = if (dark) CouiPresets.Dark else CouiPresets.Light
    val bg = c.background
    val card = c.card.compositeOver(bg)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c.accent, onPrimary = c.onAccent,
        secondary = c.accentOnSurface, secondaryContainer = c.container, onSecondaryContainer = c.onSurface,
        tertiary = c.accent, background = bg, onBackground = c.onSurface, surface = bg, onSurface = c.onSurface,
        onSurfaceVariant = c.onSurfaceVariant, surfaceTint = Color.Transparent,
        surfaceContainerLowest = bg, surfaceContainerLow = card, surfaceContainer = card,
        surfaceContainerHigh = card, surfaceContainerHighest = c.onSurface.copy(alpha = 0.08f).compositeOver(card),
        primaryContainer = c.container, onPrimaryContainer = c.accent,
        outline = c.outlineVariant, outlineVariant = c.outlineVariant,
        error = if (dark) CouiColor.Night.RED else CouiColor.Day.RED, onError = Color.White,
    )
}

@Suppress("UNUSED_PARAMETER")
internal fun cardShape(classic: Dp): CornerBasedShape = RoundedCornerShape(30.dp)

@Composable
internal fun isCouiLight(): Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f

@Composable
internal fun appTextButtonColors(): ButtonColors =
    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)

@Composable
internal fun appButtonColors(): ButtonColors = ButtonDefaults.buttonColors()

private fun filled(name: String, path: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)).build()

internal val HomeIcon by lazy { filled("home", "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z") }
internal val SettingsIcon: ImageVector @Composable get() = CouiIcons.Filled.Setting

@Composable
internal fun isInDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f
