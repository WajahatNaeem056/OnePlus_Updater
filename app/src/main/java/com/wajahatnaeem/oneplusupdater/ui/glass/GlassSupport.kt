package com.wajahatnaeem.oneplusupdater.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/** Dark/light follows the app's own Material scheme (the app has Light, Dark and AMOLED modes). */
@Composable
internal fun isInDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/** Gives the glass bar a Miuix colour scheme built from the app's Material colours. */
@Composable
fun GlassBarTheme(content: @Composable () -> Unit) {
    val m = MaterialTheme.colorScheme
    val base = if (isInDarkTheme()) darkColorScheme() else lightColorScheme()
    val colors = base.copy(
        primary = m.primary,
        onSurface = m.onSurface,
        surface = m.surface,
        // Dark bar: the exact grey of the KernelSU manager bar (the pill is drawn lighter on top of it).
        surfaceContainer = if (isInDarkTheme()) Color(0xFF242424) else m.surfaceContainerHighest,
        background = m.background,
        onBackground = m.onSurface,
    )
    MiuixTheme(colors = colors, content = content)
}
