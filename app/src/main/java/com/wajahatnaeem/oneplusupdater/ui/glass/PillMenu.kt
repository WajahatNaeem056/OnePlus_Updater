// Dropdown rows with the same draggable glass pill as the floating bottom bar.

package com.wajahatnaeem.oneplusupdater.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import com.wajahatnaeem.oneplusupdater.ui.glass.animation.DampedDragAnimation
import com.wajahatnaeem.oneplusupdater.ui.glass.liquid.InnerShadow
import com.wajahatnaeem.oneplusupdater.ui.glass.liquid.innerShadow
import com.wajahatnaeem.oneplusupdater.ui.glass.liquid.lens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.drawEdgeStroke
import kotlin.math.roundToInt

/**
 * Rows for a DropdownMenu: tap a row or drag the glass pill up/down, release to pick.
 * The pill is as wide as the menu it sits in and as tall as one row.
 */
@Composable
fun PillMenuItems(
    labels: List<String>,
    selectedIndex: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    rowHeight: Dp = 44.dp,
) {
    val pillInsetX = 6.dp
    val pillInsetY = 2.dp
    val count = labels.size
    if (count == 0) return
    val cs = MaterialTheme.colorScheme
    val isInDark = isInDarkTheme()
    val pillShape = remember { CircleShape }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val itemsBackdrop = rememberLayerBackdrop(backgroundColor = cs.surfaceContainerHighest)
    val rowPx = with(density) { rowHeight.toPx() }
    val insetYPx = with(density) { pillInsetY.toPx() }
    val insetXPx = with(density) { pillInsetX.toPx() }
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

    val pillHighlight = rememberGravityRotatedHighlight(iosIndicatorSpecular, extraDegrees = 90f)

    val rows: @Composable (Boolean) -> Unit = { accent ->
        Column(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, label ->
                Box(
                    Modifier.fillMaxWidth().height(rowHeight).padding(horizontal = 18.dp)
                        .then(
                            if (accent) Modifier else Modifier.semantics(mergeDescendants = true) {
                                role = Role.RadioButton
                                selected = i == current
                                onClick { onPickUpdated(i); true }
                            }
                        ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (accent) androidx.compose.ui.graphics.lerp(cs.onSurface, cs.primary, drag.pressProgress) else cs.onSurface,
                    )
                }
            }
        }
    }

    Box(modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp)) {
        // Accent-coloured copy of the rows: the pill refracts this, like the bar's selected tab.
        Box(Modifier.clearAndSetSemantics {}.alpha(0f).layerBackdrop(itemsBackdrop)) { rows(true) }
        Box(
            Modifier
                .onGloballyPositioned { widthPx = it.size.width.toFloat() }
                .then(drag.modifier)
        ) { rows(false) }

        if (widthPx > 0f) {
            Box(
                Modifier
                    .graphicsLayer { translationX = insetXPx
                        translationY = drag.value * rowPx + insetYPx }
                    .drawBackdrop(
                        backdrop = itemsBackdrop,
                        shape = { pillShape },
                        effects = {
                            val progress = drag.pressProgress
                            lens(
                                refractionHeight = 10.dp.toPx() * progress,
                                refractionAmount = 14.dp.toPx() * progress,
                                depthEffect = true,
                                chromaticAberration = 0.5f,
                            )
                        },
                        onDrawFront = { drawEdgeStroke(pillShape, pillHighlight.value, drag.pressProgress) },
                        layerBlock = {
                            scaleX = drag.scaleX
                            scaleY = drag.scaleY
                            val velocity = drag.velocity / 10f
                            scaleY /= 1f - (velocity * 0.75f).fastCoerceIn(-0.06f, 0.06f)
                            scaleX *= 1f - (velocity * 0.25f).fastCoerceIn(-0.03f, 0.03f)
                        },
                        onDrawSurface = {
                            val progress = drag.pressProgress
                            drawRect(
                                color = if (!isInDark) Color.Black.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.1f),
                                alpha = 1f - progress,
                            )
                            drawRect(Color.Black.copy(alpha = 0.03f * progress))
                        },
                    )
                    .innerShadow(shape = pillShape) {
                        InnerShadow(
                            radius = 8.dp * drag.pressProgress,
                            color = Color.Black.copy(alpha = 0.15f),
                            alpha = drag.pressProgress,
                        )
                    }
                    .height(rowHeight - pillInsetY * 2)
                    .width(with(density) { widthPx.toDp() } - pillInsetX * 2)
            )
        }
    }
}
