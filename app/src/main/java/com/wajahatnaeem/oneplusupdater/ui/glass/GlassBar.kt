package com.wajahatnaeem.oneplusupdater.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

@Composable
fun GlassFloatingBar(
    items: List<Pair<ImageVector, String>>,
    selected: Int,
    backdrop: LayerBackdrop,
    onSelect: (Int) -> Unit,
) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 18.dp, end = 18.dp, bottom = 21.dp)) {
        val light = !isInDarkTheme()
        Surface(
            Modifier.fillMaxWidth(),
            shape = CircleShape,
            // Light theme: white floating bar with a soft shadow.
            color = if (light) Color(0xFFFCFCFD) else MaterialTheme.colorScheme.surfaceContainerHighest,
            border = BorderStroke(1.dp, if (light) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
            shadowElevation = if (light) 8.dp else 0.dp,
        ) {
            Row(Modifier.fillMaxWidth().height(50.dp).padding(2.5.dp), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { i, (icon, label) -> GlassBarItem(i == selected, icon, label) { onSelect(i) } }
            }
        }
    }
}

@Composable
private fun RowScope.GlassBarItem(on: Boolean, icon: ImageVector, label: String, onClick: () -> Unit) {
    val w by animateFloatAsState(if (on) 1.47f else 1f, tween(200), label = "w")
    val content = MaterialTheme.colorScheme.onSurface
    val bg by animateColorAsState(if (on) content.copy(alpha = if (isInDarkTheme()) 0.12f else 0.075f) else Color.Transparent, tween(200), label = "bg")
    val fg = content
    val noRipple = remember { MutableInteractionSource() }
    Column(
        Modifier
            .weight(w)
            .fillMaxHeight()
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = noRipple, indication = null, onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
        Text(label, color = fg, fontSize = 10.sp, lineHeight = 13.sp, fontWeight = if (on && !isInDarkTheme()) FontWeight.SemiBold else null, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible)
    }
}
