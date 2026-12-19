package com.wajahatnaeem.oneplusupdater.ui.glass

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.blur.LayerBackdrop

// Sizes follow KernelSU's bar (Miuix GlassNavigationBar) as it looks on the reference phone, where the
// manager runs at "Page Scale" 86%: every KernelSU dp/sp value below is multiplied by this.
private const val S = 0.86f
private val BarHeight = (54 * S).dp          // KernelSU: 54dp
private val IconSize = (25 * S).dp           // 25dp
private val LabelSize = (11 * S).sp          // 11sp
private val LabelLine = (13 * S).sp
private val SideMargin = (24 * S).dp         // bar margin from the screen edges
private val MaxWidth = (400 * S).dp          // bar never gets wider than this
private val ContentPadH = (8 * S).dp         // inset of the first / last destination
private val Overhang = (5 * S).dp            // how far the pill reaches past its slot, each side
private val PillPadV = (3 * S).dp            // gap above / below the pill
private val ItemPadV = (6 * S).dp            // space above / below each icon + label

@Composable
fun GlassFloatingBar(
    items: List<Pair<ImageVector, String>>,
    selected: Int,
    backdrop: LayerBackdrop,
    onSelect: (Int) -> Unit,
) {
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = SideMargin, end = SideMargin, bottom = 21.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val light = !isInDarkTheme()
        Surface(
            Modifier.widthIn(max = MaxWidth).fillMaxWidth(),
            shape = CircleShape,
            // Light theme: white floating bar with a soft shadow.
            color = if (light) Color(0xFFFCFCFD) else MaterialTheme.colorScheme.surfaceContainerHighest,
            border = BorderStroke(1.dp, if (light) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
            shadowElevation = if (light) 8.dp else 0.dp,
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = BarHeight)) {
                // Equal slots; the pill is one slot wide plus the overhang on both sides, and slides between them.
                val slot = (maxWidth - ContentPadH * 2) / items.size
                val pillX by animateDpAsState(
                    ContentPadH - Overhang + slot * selected.coerceIn(0, items.lastIndex),
                    spring(dampingRatio = 0.75f, stiffness = 420f), label = "pill",
                )
                val content = MaterialTheme.colorScheme.onSurface
                Box(Modifier.matchParentSize().padding(vertical = PillPadV)) {
                    Box(
                        Modifier.offset(x = pillX).width(slot + Overhang * 2).fillMaxHeight().clip(CircleShape)
                            .background(content.copy(alpha = if (isInDarkTheme()) 0.12f else 0.075f)),
                    )
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = ContentPadH), verticalAlignment = Alignment.CenterVertically) {
                    items.forEachIndexed { i, (icon, label) -> GlassBarItem(i == selected, icon, label) { onSelect(i) } }
                }
            }
        }
    }
}

@Composable
private fun RowScope.GlassBarItem(on: Boolean, icon: ImageVector, label: String, onClick: () -> Unit) {
    val fg = MaterialTheme.colorScheme.onSurface
    val noRipple = remember { MutableInteractionSource() }
    Box(
        Modifier
            .weight(1f)
            .heightIn(min = BarHeight)
            .clip(CircleShape)
            .clickable(interactionSource = noRipple, indication = null, onClick = onClick)
            .padding(horizontal = Overhang, vertical = ItemPadV),
        contentAlignment = Alignment.Center,
    ) {
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(IconSize))
            Text(
                label, color = fg, fontSize = LabelSize, lineHeight = LabelLine,
                fontWeight = if (on && !isInDarkTheme()) FontWeight.SemiBold else null,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
            )
        }
    }
}
