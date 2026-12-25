package com.wajahatnaeem.oneplusupdater.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.theme.CouiTheme

/** Icon action without the Material ripple. */
@Composable
fun IconButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.size(48.dp).clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun Surface(
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface, shadowElevation: Dp = 0.dp, content: @Composable () -> Unit,
) {
    val click = if (onClick == null) Modifier
        else Modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(modifier.shadow(shadowElevation, shape).clip(shape).background(color).then(click), propagateMinConstraints = true) { content() }
    }
}

/** Plain COUI-coloured bar for Android 13, where the floating COUI bar cannot run. */
@Composable
fun PlainNavBar(items: List<CouiNavigationItem>, selectedIndex: Int, onSelection: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).navigationBarsPadding()) {
        items.forEachIndexed { i, item ->
            val tint = if (i == selectedIndex) CouiTheme.colorScheme.controlAccent else MaterialTheme.colorScheme.onSurfaceVariant
            Column(
                Modifier.weight(1f).selectable(selected = i == selectedIndex, interactionSource = null, indication = null,
                    role = Role.Tab, onClick = { onSelection(i) }).padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(item.icon, null, tint = tint)
                Text(item.title, color = tint, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
