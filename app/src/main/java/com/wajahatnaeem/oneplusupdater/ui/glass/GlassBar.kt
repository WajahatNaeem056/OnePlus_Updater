package com.wajahatnaeem.oneplusupdater.ui.glass

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

// KernelSU on the reference phone runs at "Page Scale" 86%, so its whole UI (the bar too) is drawn 14% smaller.
// The bar is scaled the same way here, which keeps every size inside it exactly as KernelSU has it.
private const val PAGE_SCALE = 0.86f

/** The same Miuix glass navigation bar KernelSU uses: glass blur, and the pill can be dragged to change tab. */
@Composable
fun GlassFloatingBar(
    items: List<Pair<ImageVector, String>>,
    selected: Int,
    backdrop: LayerBackdrop,
    onSelect: (Int) -> Unit,
) {
    val system = LocalDensity.current
    val density = remember(system) { Density(system.density * PAGE_SCALE, system.fontScale) }
    // Kept stable between recompositions, as the bar expects.
    val navItems = remember(items) { items.map { (icon, label) -> GlassNavigationItem(icon = icon, label = label) } }
    CompositionLocalProvider(LocalDensity provides density) {
        GlassBarTheme {
            GlassNavigationBar(
                items = navItems,
                selectedIndex = selected,
                onSelect = onSelect,
                backdrop = backdrop.takeIf { isRuntimeShaderSupported() },
                modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 400.dp),
            )
        }
    }
}
