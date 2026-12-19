package com.wajahatnaeem.oneplusupdater.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp

/** Round back button with its own filled background, so it reads as a button on every Tools sub-page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    FilledTonalIconButton(
        onClick = onClick, modifier = modifier.size(36.dp).border(1.dp, cs.outlineVariant, CircleShape), shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = cs.surfaceContainerHighest, contentColor = cs.onSurface),
    ) { Icon(AppIcons.ArrowBackBold, "Back", Modifier.size(20.dp)) }
}

/** Back button + large title, shared by Flasher Builder, Downloader and Partition Extraction. */
@Composable
fun ToolHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        ToolBackButton(onBack)
        Spacer(Modifier.width(14.dp))   // clear gap between the button and the title
        // Line box trimmed to the letters and centred, so the title sits exactly level with the middle of the round button.
        Text(title, fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.headlineMedium.copy(
                lineHeightStyle = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.Both)))
    }
}
