package com.wajahatnaeem.oneplusupdater.ui

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.math.roundToInt

/** True when the "Glass" style is selected in Settings. */
val LocalGlass = staticCompositionLocalOf { true }

/** Card corner: the Classic value, or Duck Detector's Glass corner (26dp, continuous curvature). */
@Composable
internal fun cardShape(classic: Dp): CornerBasedShape =
    if (LocalGlass.current) ContinuousCornerShape(26.dp) else RoundedCornerShape(classic)

@Composable
internal fun appSwitchColors(): SwitchColors {
    val cs = MaterialTheme.colorScheme
    val off = SwitchDefaults.colors(uncheckedThumbColor = cs.onSurfaceVariant, uncheckedBorderColor = cs.onSurfaceVariant, uncheckedTrackColor = cs.surfaceContainerHighest)
    if (!LocalGlass.current) return off
    return SwitchDefaults.colors(uncheckedThumbColor = cs.onSurfaceVariant, uncheckedBorderColor = cs.onSurfaceVariant, uncheckedTrackColor = cs.surfaceContainerHighest,
        checkedThumbColor = Color.White, checkedTrackColor = cs.primary)
}

/** Glass style in the light theme. */
@Composable
internal fun isGlassLight(): Boolean = LocalGlass.current && MaterialTheme.colorScheme.background.luminance() > 0.5f

/** Text buttons ("Change", "Paste"...) are white (black on light) in Glass. */
@Composable
internal fun appTextButtonColors(): ButtonColors =
    if (LocalGlass.current) ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface) else ButtonDefaults.textButtonColors()

/** Grouped-list colours: plain background, solid cards, one blue accent. */
internal fun glassColorScheme(dark: Boolean, amoled: Boolean = false): ColorScheme {
    val accent = if (dark) Color(0xFF409CFF) else Color(0xFF0066CC)
    // AMOLED = pure black page; Dark = near-black page, a touch lighter than AMOLED.
    val bg = if (dark) (if (amoled) Color.Black else Color(0xFF121214)) else Color(0xFFF2F2F7)
    val card = if (dark) (if (amoled) Color(0xFF1C1C1E) else Color(0xFF1E1E21)) else Color.White
    val inset = if (dark) (if (amoled) Color(0xFF2C2C2E) else Color(0xFF2A2A2D)) else Color(0xFFF2F2F7)
    val selection = if (dark) (if (amoled) Color(0xFF38383A) else Color(0xFF3A3A3E)) else Color(0xFFE5E5EA)
    val ink = if (dark) Color.White else Color.Black
    val mute = if (dark) Color(0xFF98989F) else Color(0xFF6C6C70)
    val line = if (dark) (if (amoled) Color(0xFF38383A) else Color(0xFF2F2F33)) else Color(0xFFD8D8DC)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent, onPrimary = Color.White, primaryContainer = selection, onPrimaryContainer = accent,
        secondary = ink, onSecondary = bg, secondaryContainer = selection, onSecondaryContainer = ink,
        tertiary = accent, onTertiary = Color.White,
        background = bg, onBackground = ink, surface = bg, onSurface = ink,
        surfaceVariant = inset, onSurfaceVariant = mute, surfaceTint = Color.Transparent,
        surfaceContainerLowest = bg, surfaceContainerLow = card, surfaceContainer = card,
        surfaceContainerHigh = card, surfaceContainerHighest = inset,
        outline = line, outlineVariant = line,
        error = if (dark) Color(0xFFFF6961) else Color(0xFFC72C25),
    )
}

// ---------------------------------------------------------------------------------------------
// Backdrop blur: the pages are recorded into a layer, and the bar redraws that layer blurred.
// ---------------------------------------------------------------------------------------------
internal class Backdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
}

@Composable
internal fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

/** RenderEffect blur needs Android 12; older versions get a nearly solid bar. */
private val canBlur = Build.VERSION.SDK_INT >= 31

internal fun Modifier.backdropSource(backdrop: Backdrop): Modifier =
    if (!canBlur) this else this
        .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            backdrop.layer.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop.layer)
        }

// ---------------------------------------------------------------------------------------------
// Floating navigation bar
// ---------------------------------------------------------------------------------------------
private fun outlineIcon(name: String, path: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    ).build()

private val glassItems by lazy {
    listOf(
        "My phone" to outlineIcon("phone", "M9.5 2.5h5a2.5 2.5 0 0 1 2.5 2.5v14a2.5 2.5 0 0 1-2.5 2.5h-5a2.5 2.5 0 0 1-2.5-2.5V5a2.5 2.5 0 0 1 2.5-2.5z M11 18.5h2"),
        "Devices" to outlineIcon("devices", "M5 4h8a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z M15 9h4.5a1.5 1.5 0 0 1 1.5 1.5v8a1.5 1.5 0 0 1-1.5 1.5H15"),
        "Tools" to outlineIcon("extract", "M12 3v11 M8 10l4 4 4-4 M4 17v3h16v-3"),
        "Flasher" to outlineIcon("flasher", "M14.5 5a4.5 4.5 0 0 0-4.3 6L4 17.2V20h2.8l6.2-6.2A4.5 4.5 0 0 0 19 9l-3 3-3.5-.5L12 8l3-3z"),
        "Settings" to outlineIcon("settings", "M12 8.8a3.2 3.2 0 1 0 0 6.4 3.2 3.2 0 0 0 0-6.4z M12 2.5v3 M12 18.5v3 M2.5 12h3 M18.5 12h3 M5.3 5.3l2.1 2.1 M16.6 16.6l2.1 2.1 M18.7 5.3l-2.1 2.1 M7.4 16.6l-2.1 2.1"),
    )
}

// ---------------------------------------------------------------------------------------------
// Floating glass navigation bar: a port of Miuix GlassNavigationBar (compose-miuix-ui, Apache-2.0),
// the bar KernelSU shows in its Miuix style. Sizes, springs and drag maths follow the original.
// ---------------------------------------------------------------------------------------------
private val NavHeight = 54.dp
private val NavIconSize = 25.dp
private val NavPadV = 6.dp
private val NavIndicatorPadV = 3.dp
private val NavContentPadH = 8.dp
private val NavOverhang = 5.dp
private const val NavPressedAlpha = 0.6f

/** Miuix folmeSpring: damping ratio and response time (seconds) turned into a spring. */
private fun <T> folme(damping: Float, response: Float): SpringSpec<T> {
    val w = (2.0 * Math.PI / response).toFloat()
    return spring(dampingRatio = damping, stiffness = w * w)
}

private fun navEdgeSpring(leading: Boolean): SpringSpec<Float> = if (leading) folme(0.7f, 0.4f) else folme(0.75f, 0.5f)
private val NavContentEase = CubicBezierEasing(0.33f, 0f, 0.67f, 1f)

/** Spring shared by KernelSU's pager for tab taps and snapping. */
internal val PagerNavSpring: SpringSpec<Float> = spring(
    stiffness = 322.2f, dampingRatio = 32.31f / (2f * sqrt(322.2f)), visibilityThreshold = 0.5f,
)

private class NavDragTarget(val left: Float, val right: Float, val following: Boolean, val movingRight: Boolean) {
    val leftSpring: SpringSpec<Float> get() = if (following) folme(1f, 0.15f) else navEdgeSpring(!movingRight)
    val rightSpring: SpringSpec<Float> get() = if (following) folme(1f, 0.15f) else navEdgeSpring(movingRight)
}

private fun navDragTarget(left: Float, width: Float, minLeft: Float, maxRight: Float, delta: Float, changedItem: Boolean): NavDragTarget {
    val start = left.coerceIn(minLeft, (maxRight - width).coerceAtLeast(minLeft))
    val end = start + width
    val trail = if (changedItem) 0f else (abs(delta) * 4f).coerceAtMost(60f)
    return NavDragTarget(
        left = if (delta > 0f && end < maxRight) start - trail else start,
        right = if (delta < 0f && start > minLeft) end + trail else end,
        following = !changedItem, movingRight = delta > 0f,
    )
}

/** Limits the drawn edges to the outermost items without stopping the springs underneath. */
private fun navIndicatorBounds(left: Float, right: Float, containerWidth: Float, inset: Float, endInset: Float): Offset {
    val min = inset.coerceIn(0f, containerWidth.coerceAtLeast(0f) / 2f)
    val max = (containerWidth - endInset.coerceAtLeast(0f)).coerceAtLeast(min)
    val start = left.coerceIn(min, max)
    return Offset(start, right.coerceIn(start, max))
}

/**
 * The indicator follows the finger while dragging and settles from its own position and velocity on
 * release; [onSelect] is called once, with the tab under the finger when it lifts.
 */
@Composable
internal fun GlassNavBar(selected: Int, backdrop: Backdrop, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.background.luminance() < 0.5f
    val density = LocalDensity.current
    val count = glassItems.size
    val index = selected.coerceIn(0, count - 1)
    val contentStart = with(density) { NavContentPadH.toPx() }
    val contentInset = contentStart
    val overhang = with(density) { NavOverhang.toPx() }
    val labelSize = with(density) { (if (fontScale >= 1.6f) 16.dp else 11.dp).toSp() }

    var barWidth by remember { mutableIntStateOf(0) }
    var pressedIndex by remember { mutableIntStateOf(-1) }
    var dragging by remember { mutableStateOf(false) }
    var settleGeneration by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val left = remember { Animatable(0f) }
    val right = remember { Animatable(0f) }
    val select by rememberUpdatedState(onSelect)

    fun animateIndicator(
        newLeft: Float, newRight: Float,
        leftSpring: SpringSpec<Float> = navEdgeSpring(newLeft <= left.value),
        rightSpring: SpringSpec<Float> = navEdgeSpring(newLeft > left.value),
    ) {
        if (left.targetValue == newLeft && right.targetValue == newRight) return
        scope.launch { left.animateTo(newLeft, leftSpring) }
        scope.launch { right.animateTo(newRight, rightSpring) }
    }

    // Settles on the selected tab once its size is known (also when the pager changes the tab).
    LaunchedEffect(index, settleGeneration, count, contentStart, overhang) {
        snapshotFlow { barWidth }.collectLatest { w ->
            if (dragging) return@collectLatest
            if (w <= contentStart + contentInset) return@collectLatest
            val slot = ((w - contentStart - contentInset) / count).coerceAtLeast(0f)
            val targetLeft = contentStart - overhang + index * slot
            val targetRight = contentStart + overhang + (index + 1) * slot
            if (right.value <= left.value) { left.snapTo(targetLeft); right.snapTo(targetRight) } else animateIndicator(targetLeft, targetRight)
        }
    }

    val shape = RoundedCornerShape(percent = 50)
    var barOrigin by remember { mutableStateOf(Offset.Zero) }
    val blur = rememberGraphicsLayer()
    // Miuix "puredThinGlass": 20dp blur and three colour layers. No refraction on a bar (shading = false).
    // Compose has no PlusDarker blend, so that thin first layer is drawn as plain black at the same alpha.
    val glass = if (!canBlur) Modifier.background(cs.surfaceContainer) else Modifier
        .onGloballyPositioned { barOrigin = it.positionInRoot() }
        .drawWithCache {
            blur.renderEffect = BlurEffect(20.dp.toPx(), 20.dp.toPx(), TileMode.Clamp)
            onDrawBehind {
                val shift = backdrop.origin - barOrigin
                blur.record {
                    drawRect(cs.background)
                    translate(shift.x, shift.y) { drawLayer(backdrop.layer) }
                }
                drawLayer(blur)
                if (dark) {
                    drawRect(Color(0x1A000000))
                    drawRect(Color(0x66565656), blendMode = BlendMode.Luminosity)
                    drawRect(Color(0x993F3F3F), blendMode = BlendMode.Overlay)
                } else {
                    drawRect(Color(0x05000000))
                    drawRect(Color(0x99FFFFFF), blendMode = BlendMode.Softlight)
                    drawRect(Color(0x66FFFFFF), blendMode = BlendMode.Hardlight)
                }
            }
        }
    // Rim light of GlassEdgeStrokes.MiddleDark / MiddleLight (0.8dp), as a plain gradient.
    val rim = if (dark) Brush.verticalGradient(listOf(Color.White.copy(0.40f), Color.White.copy(0.10f), Color.White.copy(0.20f)))
        else Brush.verticalGradient(listOf(Color.White.copy(0.50f), Color.White.copy(0.10f), Color.White.copy(0.30f)))

    val chipPressed = pressedIndex >= 0
    val indicatorTint = if (dark) Color.White else Color.Black
    val restFill = indicatorTint.copy(alpha = if (dark) 0.12f else 0.06f)
    val pressedFill = indicatorTint.copy(alpha = if (dark) 0.26f else 0.16f)
    val fill by animateColorAsState(if (chipPressed) pressedFill else restFill, if (chipPressed) folme(1f, 0.2f) else folme(0.95f, 0.35f), label = "navFill")
    val indicatorHeightPx = with(density) { (NavHeight - NavIndicatorPadV * 2).toPx() }
    val pressScale = max((indicatorHeightPx - 10f * density.density) / indicatorHeightPx, 0.9f)
    val scale by animateFloatAsState(if (chipPressed) pressScale else 1f, if (chipPressed) folme(0.99f, 0.15f) else folme(0.99f, 0.3f), label = "navScale")

    Box(modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 12.dp).widthIn(max = 400.dp).fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = NavHeight)
                .shadow(12.dp, shape, clip = false, ambientColor = Color.Black.copy(0.5f), spotColor = Color.Black.copy(0.5f))
                .clip(shape).then(glass).border(0.8.dp, rim, shape)
                .onSizeChanged { barWidth = it.width }
                .pointerInput(count, contentStart, overhang) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val width0 = size.width.toFloat()
                        if (width0 <= contentStart + contentInset) return@awaitEachGesture
                        // Hit regions stay frozen until release; only the indicator previews the selection.
                        val slotW = (width0 - contentStart - contentInset) / count
                        fun indexAt(x: Float): Int = ((x - contentStart) / slotW).toInt().coerceIn(0, count - 1)
                        val minLeft = contentStart - overhang
                        val downX = down.position.x
                        var selectionX = downX
                        var current = indexAt(downX)
                        pressedIndex = current
                        dragging = true
                        val pressedLeft = minLeft + current * slotW
                        animateIndicator(pressedLeft, pressedLeft + slotW + overhang * 2f)
                        var grabOffset = Float.NaN
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                if (!change.pressed) {
                                    if (change.changedToUp()) {
                                        selectionX += change.position.x - change.previousPosition.x
                                        select(indexAt(selectionX))
                                        change.consume()
                                    }
                                    break
                                }
                                val width = size.width.toFloat()
                                val chipW = ((width - contentStart - contentInset) / count).coerceAtLeast(0f) + overhang * 2f
                                val travelStart = contentStart - contentInset
                                val maxLeft = (width - chipW).coerceAtLeast(travelStart)
                                val x = change.position.x
                                val delta = change.position.x - change.previousPosition.x
                                selectionX += delta
                                if (grabOffset.isNaN()) {
                                    if (abs(selectionX - downX) < viewConfiguration.touchSlop) {
                                        pressedIndex = indexAt(selectionX)
                                        continue
                                    }
                                    // Keep the press anchor, not the unfinished animation's lag.
                                    grabOffset = downX - pressedLeft
                                }
                                val chipLeft = (x - grabOffset).coerceIn(travelStart, maxLeft)
                                val next = indexAt(selectionX)
                                val target = navDragTarget(chipLeft, chipW, travelStart, width, delta, next != current)
                                animateIndicator(target.left, target.right, target.leftSpring, target.rightSpring)
                                current = next
                                pressedIndex = next
                                change.consume()
                            }
                        } finally {
                            pressedIndex = -1
                            dragging = false
                            settleGeneration++
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.matchParentSize().padding(vertical = NavIndicatorPadV)
                    .layout { measurable, constraints ->
                        // Both edges are clamped on every frame, so the other edge's spring still rebounds.
                        val bounds = if (right.value <= left.value && constraints.maxWidth > contentStart + contentInset) {
                            val slot = ((constraints.maxWidth - contentStart - contentInset) / count).coerceAtLeast(0f)
                            navIndicatorBounds(contentStart - overhang + index * slot, contentStart + overhang + (index + 1) * slot,
                                constraints.maxWidth.toFloat(), contentStart - overhang, contentInset - overhang)
                        } else {
                            navIndicatorBounds(left.value, right.value, constraints.maxWidth.toFloat(), contentStart - overhang, contentInset - overhang)
                        }
                        val start = bounds.x.roundToInt()
                        val w = (bounds.y.roundToInt() - start).coerceAtLeast(0)
                        val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
                        layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(IntOffset(start, 0)) }
                    }
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(CircleShape)
                    .drawBehind { drawRect(fill) },
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = NavContentPadH), verticalAlignment = Alignment.CenterVertically) {
                glassItems.forEachIndexed { position, (label, icon) ->
                    val on = position == index
                    val tint by animateColorAsState(cs.onBackground, tween(150, easing = NavContentEase), label = "navTint")
                    val pressAlpha by animateFloatAsState(if (pressedIndex == position) NavPressedAlpha else 1f, tween(150, easing = NavContentEase), label = "navPress")
                    Box(
                        Modifier.weight(1f).heightIn(min = NavHeight)
                            .graphicsLayer { alpha = pressAlpha }
                            .padding(horizontal = NavOverhang, vertical = NavPadV)
                            .semantics(mergeDescendants = true) {
                                role = Role.Tab
                                this.selected = on
                                contentDescription = label
                                onClick { select(position); true }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(NavIconSize))
                            Text(label, color = tint, fontSize = labelSize, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun appButtonColors(): ButtonColors {
    val fill = Color(0xFF0091FF)
    val ink = Color.White
    return ButtonColors(
        containerColor = fill, contentColor = ink,
        disabledContainerColor = fill.copy(alpha = 0.5f), disabledContentColor = ink.copy(alpha = 0.5f),
    )
}
