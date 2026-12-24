@file:OptIn(ExperimentalMaterial3Api::class)

package com.wajahatnaeem.oneplusupdater.ui

import com.wajahatnaeem.oneplusupdater.flasher.Str

import com.wajahatnaeem.oneplusupdater.R
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.wajahatnaeem.oneplusupdater.extract.ExtractPaths
import com.wajahatnaeem.oneplusupdater.flasher.ui.FlasherIcons
import com.wajahatnaeem.oneplusupdater.extract.PartitionExtractorWorker

// =================================================================================================
// Tab 3: Partition Extraction
// =================================================================================================
@Composable
fun ExtractTab(evm: ExtractViewModel = viewModel(), onOpenFlasher: () -> Unit = {}) {
    val pill = RoundedCornerShape(20.dp)
    val ctx = LocalContext.current

    LaunchedEffect(evm.message) {
        evm.message?.let { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show(); evm.message = null }
    }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val pickZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            evm.pickLocal(uri)
        }
    }

    // Follow the background job
    val id = evm.workId
    val info by produceState<WorkInfo?>(initialValue = null, id) {
        if (id == null) value = null
        else WorkManager.getInstance(ctx).getWorkInfoByIdFlow(id).collect { value = it }
    }

    var fromLink by remember { mutableStateOf(evm.localUri == null) }
    // 0 = Tools list, 1 = Downloader, 2 = Partition Extraction (opens directly while an extraction is running).
    var page by rememberSaveable { mutableIntStateOf(if (evm.workId != null) 2 else 0) }
    val downloader = page == 1
    BackHandler(enabled = page != 0) { page = 0 }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(if (page == 0) 13.dp else 12.dp),
    ) {
        item {
            if (page != 0) ToolHeader(if (page == 1) stringResource(R.string.downloader) else stringResource(R.string.partition), onBack = { page = 0 })
            else Text(stringResource(R.string.nav_tools), style = MaterialTheme.typography.headlineMedium, fontSize = 30.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        }
        item {
            Text(when (page) {
                1 -> stringResource(R.string.downloader_sub)
                2 -> stringResource(R.string.partition_sub)
                else -> stringResource(R.string.tools_sub)
            }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = if (page == 0) 12.sp else TextUnit.Unspecified, lineHeight = if (page == 0) 17.sp else TextUnit.Unspecified,
                fontWeight = if (page == 0) FontWeight.Medium else null,
                modifier = Modifier.padding(horizontal = 4.dp))
        }

        if (page == 0) {
            item { ToolCard(FlasherIcons.Build, "Flasher Builder", stringResource(R.string.builder_card)) { onOpenFlasher() } }
            item { ToolCard(FlasherIcons.Download, stringResource(R.string.downloader), stringResource(R.string.downloader_card)) { page = 1 } }
            item { ToolCard(AppIcons.Extract, stringResource(R.string.partition), stringResource(R.string.partition_card)) { page = 2 } }
        }

        if (id != null && page == 2) item { StatusCard(evm, info) }

        // ---- source: link or local zip ----
        if (page != 0) item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (page == 2) SourceToggle(if (fromLink) 0 else 1) { fromLink = it == 0 }
                if (downloader) {
                    DownloaderPage()
                } else if (fromLink) {
                    OutlinedTextField(
                        value = evm.url, onValueChange = { evm.url = it },
                        label = { Text(Str.get(R.string.x_ota_link)) }, singleLine = true,
                        shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth(),
                        colors = if (isGlassLight()) OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White)
                            else OutlinedTextFieldDefaults.colors(),
                        trailingIcon = {
                            if (evm.url.isNotEmpty()) {
                                TextButton(colors = appTextButtonColors(), onClick = { evm.url = "" }) { Text(Str.get(R.string.clear)) }
                            } else {
                                val paste = {
                                    val clip = ctx.getSystemService(ClipboardManager::class.java).primaryClip
                                    val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                                    if (text.isNullOrBlank()) Toast.makeText(ctx, Str.get(R.string.clip_empty), Toast.LENGTH_SHORT).show()
                                    else evm.url = text
                                }
                                if (isGlassLight()) IconButton(onClick = paste) { Icon(FlasherIcons.Paste, Str.get(R.string.paste)) }
                                else TextButton(colors = appTextButtonColors(), onClick = paste) { Text(Str.get(R.string.paste)) }
                            }
                        },
                    )
                    Text(Str.get(R.string.x_parts_only), fontSize = 12.sp,
                        lineHeight = 17.sp, letterSpacing = 0.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp))
                    val busy = evm.loadingSource == evm.url.trim() && evm.url.isNotBlank()
                    Button(
                        onClick = { evm.loadFromUrl() }, colors = appButtonColors(), enabled = evm.loadingSource == null,
                        shape = pill, modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        if (busy) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)) }
                        else { Icon(AppIcons.Search, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
                        Text(if (busy) Str.get(R.string.x_reading) else Str.get(R.string.x_load))
                    }
                } else {
                    if (evm.localUri == null) {
                        Text(Str.get(R.string.x_pick_hint), fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton(
                            onClick = { pickZip.launch(arrayOf("application/zip", "application/octet-stream")) },
                            shape = pill, modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) { Icon(AppIcons.Extract, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(Str.get(R.string.x_choose)) }
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(evm.localName.ifBlank { Str.get(R.string.x_selected_zip) }, fontWeight = FontWeight.Medium, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            TextButton(colors = appTextButtonColors(), onClick = { pickZip.launch(arrayOf("application/zip", "application/octet-stream")) }) { Text(Str.get(R.string.x_change)) }
                            TextButton(colors = appTextButtonColors(), onClick = { evm.pickLocal(null) }) { Text(Str.get(R.string.x_remove)) }
                        }
                        val busy = evm.loadingSource == evm.localUri.toString()
                        Button(
                            onClick = { evm.loadFromLocal() }, colors = appButtonColors(), enabled = evm.loadingSource == null,
                            shape = pill, modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            if (busy) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)) }
                            else { Icon(AppIcons.Search, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
                            Text(if (busy) Str.get(R.string.x_scanning) else Str.get(R.string.x_load))
                        }
                    }
                }
            }
        }

        // ---- output folder ----
        if (page != 0) item { OutputCard(if (downloader) null else Str.get(R.string.x_folder)) }
    }

    evm.sheet?.let { s ->
        PartitionPicker(
            sheet = s,
            onDismiss = { evm.closeSheet() },
            onExtract = { names ->
                if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                evm.extract(names)
                Toast.makeText(ctx, Str.get(R.string.x_started), Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun ExtractCard(content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

@Composable
private fun StatusCard(evm: ExtractViewModel, info: WorkInfo?) {
    val state = info?.state
    val finished = state?.isFinished == true
    val progress = info?.progress?.getInt(PartitionExtractorWorker.PROGRESS_KEY, -1)?.takeIf { it >= 0 }
    val current = info?.progress?.getString(PartitionExtractorWorker.CURRENT_PARTITION_KEY)
    val outDir = info?.outputData?.getString(PartitionExtractorWorker.OUTPUT_DIR_KEY)
    val error = info?.outputData?.getString("error")

    ExtractCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(Str.get(R.string.x_extraction), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(
                when (state) {
                    WorkInfo.State.SUCCEEDED -> Str.get(R.string.x_completed)
                    WorkInfo.State.FAILED -> Str.get(R.string.x_failed)
                    WorkInfo.State.CANCELLED -> Str.get(R.string.x_cancelled)
                    else -> if (evm.paused) Str.get(R.string.paused) else Str.get(R.string.x_progress)
                },
                fontWeight = FontWeight.SemiBold, color = when (state) {
                    WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.secondary
                },
            )
        }
        Text(evm.workNames.joinToString(", "), fontFamily = FontFamily.Monospace, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (evm.paused) {
            Text(Str.get(R.string.x_paused_saved), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { evm.resume() }, shape = RoundedCornerShape(20.dp)) { Text(Str.get(R.string.resume)) }
                OutlinedButton(onClick = { evm.cancel(); evm.dismissStatus() }, shape = RoundedCornerShape(20.dp)) { Text(Str.get(R.string.dl_cancel)) }
            }
        } else if (!finished) {
            if (progress != null) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
            else LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(
                (current?.let { "$it · " } ?: "") + (progress?.let { "$it%" } ?: Str.get(R.string.x_starting)),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { evm.pause() }, shape = RoundedCornerShape(20.dp)) { Text(Str.get(R.string.pause)) }
                OutlinedButton(onClick = { evm.cancel() }, shape = RoundedCornerShape(20.dp)) { Text(Str.get(R.string.dl_cancel)) }
            }
        } else {
            if (state == WorkInfo.State.SUCCEEDED && outDir != null) {
                val ctx = LocalContext.current
                Text(Str.get(R.string.x_saved_to, "$outDir"), fontSize = 13.sp)
                FilledTonalButton(onClick = {
                    runCatching { ctx.startActivity(Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }, shape = RoundedCornerShape(20.dp)) { Text(Str.get(R.string.open_dl)) }
            }
            if (state == WorkInfo.State.FAILED && error != null)
                Text(error, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state == WorkInfo.State.FAILED)
                    FilledTonalButton(onClick = { evm.resume() }, shape = RoundedCornerShape(20.dp)) { Text(Str.get(R.string.resume)) }
                FilledTonalButton(onClick = { evm.dismissStatus() }, shape = RoundedCornerShape(20.dp)) { Text(Str.get(R.string.x_dismiss)) }
            }
        }
    }
}

@Composable
private fun OutputCard(note: String?) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(AppIcons.Folder, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.secondary)
        Column {
            Text(Str.get(R.string.x_saved_dl), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (note != null) Text(note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One entry of the Tools list. */
@Composable
private fun ToolCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainer)) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(cs.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant)
            }
            Icon(FlasherIcons.ChevronRight, null, tint = cs.onSurfaceVariant)
        }
    }
}

/** From link / local zip switch. */
@Composable
private fun SourceToggle(selected: Int, onChange: (Int) -> Unit) {
    val track = if (isGlassLight()) Color(0xFFE4E4E9) else MaterialTheme.colorScheme.surfaceContainerHigh
    Surface(shape = RoundedCornerShape(99.dp), color = track) {
        Row(Modifier.fillMaxWidth().padding(3.dp)) {
            listOf(Str.get(R.string.x_from_link), Str.get(R.string.x_local_zip)).forEachIndexed { i, name ->
                SourceOption(name, selected == i) { onChange(i) }
            }
        }
    }
}

@Composable
private fun RowScope.SourceOption(name: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.weight(1f).clip(RoundedCornerShape(99.dp))
            .background(if (!selected) Color.Transparent else if (isGlassLight()) Color.White else cs.secondaryContainer)
            .clickable(onClick = onClick).padding(vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(name, maxLines = 1, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            color = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant)
    }
}

@Composable
private fun PartitionPicker(sheet: PartitionSheet, onDismiss: () -> Unit, onExtract: (List<String>) -> Unit) {
    var selected by remember(sheet) { mutableStateOf(setOf<String>()) }
    var query by remember(sheet) { mutableStateOf("") }
    val shown = remember(sheet, query) {
        sheet.partitions.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(Str.get(R.string.x_select_parts), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(sheet.versionName, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text(Str.get(R.string.x_search_parts)) }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Str.get(R.string.x_selected, selected.size), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                TextButton(colors = appTextButtonColors(), onClick = { selected = selected + shown.map { it.name } }) { Text(Str.get(R.string.x_select_all)) }
                TextButton(colors = appTextButtonColors(), onClick = { selected = emptySet() }) { Text(Str.get(R.string.clear)) }
            }
            LazyColumn(Modifier.height(380.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(shown, key = { it.name }) { p ->
                    val on = p.name in selected
                    val toggle = { selected = if (on) selected - p.name else selected + p.name }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { toggle() }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = on, onCheckedChange = { toggle() })
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                            Text(p.formattedSize, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Button(
                onClick = { onExtract(sheet.partitions.map { it.name }.filter { it in selected }) },
                enabled = selected.isNotEmpty(), shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (selected.isEmpty()) Str.get(R.string.x_extract) else Str.get(R.string.x_extract_n, selected.size)) }
            Spacer(Modifier.height(16.dp))
        }
    }
}
