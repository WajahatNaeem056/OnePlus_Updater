@file:OptIn(ExperimentalMaterial3Api::class)

package com.wajahatnaeem.oneplusupdater.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wajahatnaeem.oneplusupdater.download.Aria2Service
import com.wajahatnaeem.oneplusupdater.download.AriaCenter
import com.wajahatnaeem.oneplusupdater.download.AriaRequest
import com.wajahatnaeem.oneplusupdater.download.AriaState

/** Extract tab > Download: fetch any file link with aria2 (multiple connections, resumable). */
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.padding(horizontal = 4.dp)) {
            Text("Downloader", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("OTA file download", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Card(Modifier.fillMaxWidth(), shape = shape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(url, { url = it }, label = { Text("File link") }, singleLine = true, enabled = !running,
                    shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(name, { name = it }, label = { Text("Filename (optional)") }, singleLine = true, enabled = !running,
                    shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Text("aria2", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberPicker("Connections", connections, listOf(1, 4, 8, 16), !running, Modifier.weight(1f)) { connections = it }
                    NumberPicker("Min split MiB", minSplit, listOf(4, 8, 16, 32, 64, 128, 256, 512), !running, Modifier.weight(1f)) { minSplit = it }
                }
                Button(onClick = { start() }, enabled = !running, colors = appButtonColors(),
                    shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(AppIcons.Extract, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Download")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val paused = state is AriaState.Paused
            FilledTonalButton(
                onClick = { if (paused) start() else Aria2Service.send(ctx, Aria2Service.ACTION_PAUSE) },
                enabled = running || paused, modifier = Modifier.weight(1f).height(48.dp),
            ) { Text(if (paused) "Resume" else "Pause") }
            OutlinedButton(
                onClick = { Aria2Service.send(ctx, Aria2Service.ACTION_CANCEL) },
                enabled = running || paused || state is AriaState.Failed, modifier = Modifier.weight(1f).height(48.dp),
            ) { Text("Cancel") }
        }
        when (val s = state) {
            is AriaState.Running -> Progress(s.percent, s.detail)
            is AriaState.Paused -> Progress(s.percent ?: 0, "Paused · ${s.detail.substringBefore(" CN:")}")
            is AriaState.Done -> Text("Saved to ${s.path}", fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
            is AriaState.Failed -> Text(s.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp))
            AriaState.Idle -> {}
        }
    }
}

@Composable
private fun Progress(percent: Int?, detail: String) {
    Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (percent != null) LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
        else LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NumberPicker(label: String, value: Int, options: List<Int>, enabled: Boolean, modifier: Modifier, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(open && enabled, { if (enabled) open = it }, modifier) {
        OutlinedTextField(
            value = value.toString(), onValueChange = {}, readOnly = true, enabled = enabled, singleLine = true,
            label = { Text(label, maxLines = 1) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open && enabled) },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(open && enabled, { open = false }) {
            options.forEach { n -> DropdownMenuItem(text = { Text(n.toString()) }, onClick = { onPick(n); open = false }) }
        }
    }
}
