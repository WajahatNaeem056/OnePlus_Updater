package com.wajahatnaeem.oneplusupdater.ui.kit

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.segmentbutton.SegmentedControl

/**
 * Full-width segmented control. Dark themes on Android 14+ get the COUI glass material
 * (thin rim on the page colour); light theme and Android 13 keep the plain filled track.
 * Place it directly on the page, not inside a card: the glass samples the page colour.
 */
@Composable
internal fun AppSegmentedControl(labels: List<String>, selectedIndex: Int, onSelected: (Int) -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() <= 0.5f
    if (dark && Build.VERSION.SDK_INT >= 34) {
        GlassSegmentedControl(labels, selectedIndex, onSelected)
    } else {
        SegmentedControl(
            modifier = Modifier.fillMaxWidth(), labels = labels,
            selectedIndex = selectedIndex, onSelected = onSelected, dark = dark,
        )
    }
}

@RequiresApi(34)
@Composable
private fun GlassSegmentedControl(labels: List<String>, selectedIndex: Int, onSelected: (Int) -> Unit) {
    val backdrop = rememberCouiBackdrop()
    val renderer = remember { runCatching { CouiFloatingRenderer.standalone() }.getOrNull() }
    Box(Modifier.fillMaxWidth()) {
        // The blur source must be a sibling of the control, never its parent.
        Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(MaterialTheme.colorScheme.background))
        SegmentedControl(
            modifier = Modifier.fillMaxWidth(), labels = labels,
            selectedIndex = selectedIndex, onSelected = onSelected,
            // Falls back to the filled track if the device cannot create the renderer.
            backdrop = if (renderer != null) backdrop else null,
            renderer = renderer, dark = true,
        )
    }
}
