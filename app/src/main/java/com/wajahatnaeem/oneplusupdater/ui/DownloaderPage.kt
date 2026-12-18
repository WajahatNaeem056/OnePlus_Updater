package com.wajahatnaeem.oneplusupdater.ui

import android.Manifest
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wajahatnaeem.oneplusupdater.download.Aria2Service
import com.wajahatnaeem.oneplusupdater.download.AriaCenter
import com.wajahatnaeem.oneplusupdater.download.AriaRequest
import com.wajahatnaeem.oneplusupdater.download.AriaState
import com.wajahatnaeem.oneplusupdater.flasher.ui.FlasherIcons

/** Extract tab > Downloader: fetch any file link with aria2 (multiple connections, resumable). */
@Composable
fun DownloaderPage() {
    val ctx = LocalContext.current
    val last = remember { AriaCenter.last(ctx) }
    var url by rememberSaveable { mutableStateOf(last.url) }
    var name by rememberSaveable { mutableStateOf(last.name) }
    var connections by rememberSaveable { mutableIntStateOf(last.connections) }
    var minSplit by rememberSaveable { mutableIntStateOf(last.minSplitMiB) }
    val state by AriaCenter.state.collectAsState()
    val running = state is AriaState.Running
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun start() {
        val link = url.trim()
        val file = name.trim()
        if (!link.startsWith("http://", true) && !link.startsWith("https://", true)) {
            Toast.makeText(ctx, "Enter a valid http(s) link", Toast.LENGTH_SHORT).show(); return
        }
        if (file.contains('/') || file == "." || file == "..") {
            Toast.makeText(ctx, "Filename cannot contain /", Toast.LENGTH_SHORT).show(); return
        }
        notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        AriaCenter.save(ctx, AriaRequest(link, file, connections, minSplit))
        Aria2Service.send(ctx, Aria2Service.ACTION_START)
    }

    val shape = RoundedCornerShape(22.dp)
    val fieldColors = if (isGlassLight()) OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White)
        else OutlinedTextFieldDefaults.colors()
    val paused = state is AriaState.Paused
    val busy = running || paused

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(url, { url = it }, label = { Text("File link") }, singleLine = true, enabled = !running,
            shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                TextButton(colors = appTextButtonColors(), enabled = !running, onClick = {
                    if (url.isNotEmpty()) url = "" else {
                        val clip = ctx.getSystemService(ClipboardManager::class.java).primaryClip
                        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                        if (text.isNullOrBlank()) Toast.makeText(ctx, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                        else url = text
                    }
                }) { Text(if (url.isNotEmpty()) "Clear" else "Paste") }
            })
        OutlinedTextField(name, { name = it }, label = { Text("Filename (optional)") }, singleLine = true, enabled = !running,
            shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())

        Card(Modifier.fillMaxWidth(), shape = shape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            NumberRow("Connections", connections, "", listOf(1, 4, 8, 16), !running) { connections = it }
            HorizontalDivider(Modifier.padding(horizontal = 18.dp))
            NumberRow("Min split size", minSplit, " MiB", listOf(4, 8, 16, 32, 64, 128, 256, 512), !running) { minSplit = it }
        }

        if (busy) {
            val s = state
            val percent = if (s is AriaState.Running) s.percent else (s as? AriaState.Paused)?.percent
            val detail = if (s is AriaState.Running) s.detail else (s as? AriaState.Paused)?.detail?.substringBefore(" CN:").orEmpty()
            val fileName = ((s as? AriaState.Running)?.name ?: (s as? AriaState.Paused)?.name).orEmpty().ifBlank { name.trim() }
            val total = detail.substringBefore(" ").let { if ('/' in it) it.substringAfter('/').substringBefore('(') else "" }
            Card(Modifier.fillMaxWidth(), shape = shape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (fileName.isNotBlank() || total.isNotBlank()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center) {
                                Icon(AppIcons.Extract, null, Modifier.size(26.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(fileName.ifBlank { "File" }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                                if (total.isNotBlank()) Text(total, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (paused) "Paused" else "Downloading", fontWeight = FontWeight.SemiBold)
                        if (percent != null) Text("$percent%", fontWeight = FontWeight.SemiBold)
                    }
                    Progress(if (paused) percent ?: 0 else percent, detail)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { if (paused) start() else Aria2Service.send(ctx, Aria2Service.ACTION_PAUSE) },
                            colors = appButtonColors(), modifier = Modifier.weight(1f).height(46.dp)) {
                            Text(if (paused) "Resume" else "Pause")
                        }
                        OutlinedButton(onClick = { Aria2Service.send(ctx, Aria2Service.ACTION_CANCEL) },
                            modifier = Modifier.weight(1f).height(46.dp)) { Text("Cancel") }
                    }
                }
            }
        } else {
            Button(onClick = { start() }, colors = appButtonColors(),
                shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Icon(FlasherIcons.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Download")
            }
        }
        when (val s = state) {
            is AriaState.Done -> Text("Saved to ${s.path}", fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
            is AriaState.Failed -> SelectionContainer {
                Text(s.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 4.dp))
            }
            else -> {}
        }
    }
}

@Composable
private fun Progress(percent: Int?, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (percent != null) LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
        else LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NumberRow(label: String, value: Int, unit: String, options: List<Int>, enabled: Boolean, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled) { open = true }.padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        // Same rounded menu as the other pickers in the app: opens on the right, under the value.
        Box {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$value$unit", color = cs.onSurfaceVariant)
                Icon(if (open) AppIcons.ExpandLess else AppIcons.ExpandMore, null, Modifier.size(22.dp), tint = cs.onSurfaceVariant)
            }
            DropdownMenu(
                expanded = open && enabled, onDismissRequest = { open = false },
                modifier = Modifier.width(168.dp), offset = DpOffset(0.dp, 8.dp),
                shape = RoundedCornerShape(24.dp), containerColor = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant), shadowElevation = 12.dp,
            ) {
                options.forEach { n ->
                    val on = n == value
                    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (on) cs.secondaryContainer else Color.Transparent)
                        .selectable(selected = on, role = Role.RadioButton) { open = false; onPick(n) }
                        .heightIn(min = 38.dp).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("$n$unit", style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (on) cs.onSecondaryContainer else cs.onSurface, modifier = Modifier.weight(1f))
                        if (on) Icon(AppIcons.CheckCircle, null, Modifier.size(18.dp), tint = cs.secondary)
                    }
                }
            }
        }
    }
}
