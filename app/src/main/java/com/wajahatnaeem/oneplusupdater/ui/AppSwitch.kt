package com.wajahatnaeem.oneplusupdater.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** ColorOS style switch: solid track, no outline, white thumb of one size. Pass null when the row handles the tap. */
@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    val off = if (cs.background.luminance() > 0.5f) Color(0xFFD1D1D6) else Color(0xFF545456)
    val track by animateColorAsState(if (checked) cs.primary else off, label = "switchTrack")
    val x by animateDpAsState(if (checked) 23.dp else 3.dp, label = "switchThumb")
    val toggle = if (onCheckedChange == null) Modifier else Modifier.minimumInteractiveComponentSize()
        .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    Box(modifier.then(toggle).alpha(if (enabled) 1f else 0.5f).size(44.dp, 24.dp).background(track, CircleShape),
        contentAlignment = Alignment.CenterStart) {
        Box(Modifier.offset(x = x).size(18.dp).background(Color.White, CircleShape))
    }
}
