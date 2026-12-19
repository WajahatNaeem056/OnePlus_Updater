// Dropdown rows with a flat draggable pill (no glass effect), like the phone app's menu.

package com.wajahatnaeem.oneplusupdater.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.wajahatnaeem.oneplusupdater.ui.glass.animation.DampedDragAnimation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Rows for a DropdownMenu: tap a row or drag the flat pill up/down, release to pick.
 * The pill sits inside the menu with a small gap on every side; text under it turns blue while pressed.
 */
@Composable
fun PillMenuItems(
    labels: List<String>,
    selectedIndex: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    rowHeight: Dp = 44.dp,
    edgePadding: Dp = 6.dp,
    insetX: Dp = 6.dp,
    insetY: Dp = 2.dp,
    textPadding: Dp = 18.dp,
) {
    val count = labels.size
    if (count == 0) return
    val cs = MaterialTheme.colorScheme
    val isInDark = isInDarkTheme()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val rowPx = with(density) { rowHeight.toPx() }
    val insetXPx = with(density) { insetX.toPx() }
    val insetYPx = with(density) { insetY.toPx() }
    var widthPx by remember { mutableFloatStateOf(0f) }
    var current by remember { mutableIntStateOf(selectedIndex) }
    val onPickUpdated by rememberUpdatedState(onPick)
    val lastIndex = (count - 1).toFloat()

    val drag = remember(scope, count, rowPx) {
        DampedDragAnimation(
            animationScope = scope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..lastIndex,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.03f,
            canDrag = { it.y in 0f..(rowPx * count) },
            onDragStarted = { pos ->
                updateValue((pos.y / rowPx).toInt().coerceIn(0, count - 1).toFloat())
            },
            onDragStopped = {
                val target = targetValue.roundToInt().coerceIn(0, count - 1)
                current = target
                updateValue(target.toFloat())
                scope.launch { delay(180); onPickUpdated(target) }
            },
            onDragCancelled = { updateValue(current.toFloat()) },
            onDrag = { _, amount ->
                if (amount.y != 0f) {
                    updateValue((targetValue + amount.y / rowPx).coerceIn(0f, lastIndex))
                }
            },
        )
    }

    Box(modifier.fillMaxWidth().padding(horizontal = edgePadding)) {
        Box(
            Modifier
                .onGloballyPositioned { widthPx = it.size.width.toFloat() }
                .then(drag.modifier)
        ) {
            Column(Modifier.fillMaxWidth()) {
                labels.forEachIndexed { i, label ->
                    // Blue only for the row under the pill, and only while it is pressed.
                    val k = (1f - abs(drag.value - i)).coerceIn(0f, 1f) * drag.pressProgress
                    Box(
                        Modifier.fillMaxWidth().height(rowHeight).padding(horizontal = textPadding)
                            .semantics(mergeDescendants = true) {
                                role = Role.RadioButton
                                selected = i == current
                                onClick { onPickUpdated(i); true }
                            },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = lerp(cs.onSurface, cs.primary, k))
                    }
                }
            }
        }

        if (widthPx > 0f) {
            Box(
                Modifier
                    .graphicsLayer {
                        translationX = insetXPx
                        translationY = drag.value * rowPx + insetYPx
                        scaleX = drag.scaleX
                        scaleY = drag.scaleY
                    }
                    .drawBehind {
                        val base = if (isInDark) Color.White else Color.Black
                        drawRoundRect(
                            color = base.copy(alpha = (if (isInDark) 0.12f else 0.08f) + 0.03f * drag.pressProgress),
                            cornerRadius = CornerRadius(size.height / 2f),
                        )
                    }
                    .height(rowHeight - insetY * 2)
                    .width(with(density) { widthPx.toDp() } - insetX * 2)
            )
        }
    }
}

/**
 * The one dropdown look used everywhere in the app (same as the Home "Update version" menu):
 * 158dp wide, 26dp corners, 40dp rows, flat pill filling each row. Anchor it inside a Box under the value.
 */
@Composable
fun PillDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    labels: List<String>,
    selectedIndex: Int,
    onPick: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    DropdownMenu(
        expanded = expanded, onDismissRequest = onDismiss,
        modifier = Modifier.width(158.dp), offset = DpOffset(0.dp, 8.dp),
        shape = RoundedCornerShape(26.dp), containerColor = cs.surfaceContainerHighest,
        border = BorderStroke(1.dp, cs.outline), shadowElevation = 12.dp,
    ) {
        PillMenuItems(
            labels = labels, selectedIndex = selectedIndex, onPick = onPick,
            rowHeight = 40.dp, edgePadding = 7.dp, insetX = 0.dp, insetY = 0.dp, textPadding = 14.dp,
        )
    }
}
