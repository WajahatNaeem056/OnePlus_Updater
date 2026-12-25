package com.wajahatnaeem.oneplusupdater.ui.kit

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import com.itos.coui.segmentbutton.SegmentedControl

/** Full-width segmented control with a plain filled track (no glass material). */
@Composable
internal fun AppSegmentedControl(labels: List<String>, selectedIndex: Int, onSelected: (Int) -> Unit) {
    SegmentedControl(
        modifier = Modifier.fillMaxWidth(), labels = labels,
        selectedIndex = selectedIndex, onSelected = onSelected,
        dark = AppTheme.colorScheme.background.luminance() <= 0.5f,
    )
}
