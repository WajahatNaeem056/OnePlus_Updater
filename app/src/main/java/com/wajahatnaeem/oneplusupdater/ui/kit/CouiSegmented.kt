package com.wajahatnaeem.oneplusupdater.ui.kit

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.segmentbutton.SegmentedControl

/**
 * Full-width segmented control, set up like TextFieldModeSegmentedBar in the COUI-Kit demo:
 * glass material over the page background on Android 14+, plain filled track below that.
 */
@Composable
internal fun AppSegmentedControl(labels: List<String>, selectedIndex: Int, onSelected: (Int) -> Unit) {
    val renderer = if (Build.VERSION.SDK_INT >= 34) {
        remember { runCatching { CouiFloatingRenderer.standalone() }.getOrNull() }
    } else null
    val backdrop = if (renderer != null) rememberCouiBackdrop() else null
    val background = AppTheme.colorScheme.background
    Box(Modifier.fillMaxWidth()) {
        if (backdrop != null) {
            Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(background))
        }
        SegmentedControl(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            labels = labels, selectedIndex = selectedIndex, onSelected = onSelected,
            backdrop = backdrop, dark = background.luminance() <= 0.5f, renderer = renderer,
        )
    }
}
