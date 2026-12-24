package com.wajahatnaeem.oneplusupdater.ui

import com.wajahatnaeem.oneplusupdater.R
import com.wajahatnaeem.oneplusupdater.flasher.Str

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.wajahatnaeem.oneplusupdater.extract.PartitionExtractorWorker
import com.wajahatnaeem.oneplusupdater.extract.engine.OtaExtractor
import com.wajahatnaeem.oneplusupdater.extract.payload.PartitionInfo
import kotlinx.coroutines.launch
import java.util.UUID

/** What the partition picker sheet shows. */
data class PartitionSheet(val source: String, val versionName: String, val partitions: List<PartitionInfo>)

class ExtractViewModel(private val app: Application) : AndroidViewModel(app) {
    private val extractor = OtaExtractor(app)
    private val work = WorkManager.getInstance(app)

    var url by mutableStateOf("")
    var localUri by mutableStateOf<Uri?>(null)
        private set
    var localName by mutableStateOf("")
        private set

    /** The source (link or uri) whose partitions are being read right now. */
    var loadingSource by mutableStateOf<String?>(null)
        private set
    var sheet by mutableStateOf<PartitionSheet?>(null)
        private set

    var workId by mutableStateOf<UUID?>(null)
        private set
    var workNames by mutableStateOf<List<String>>(emptyList())
        private set
    var message by mutableStateOf<String?>(null)

    fun pickLocal(uri: Uri?) {
        localUri = uri
        localName = uri?.let { displayName(it) }.orEmpty()
    }

    fun loadFromUrl() {
        val link = url.trim()
        if (link.isBlank()) { message = Str.get(R.string.x_paste_first); return }
        load(link, guessName(link))
    }

    fun loadFromLocal() {
        val uri = localUri ?: run { message = Str.get(R.string.x_zip_first); return }
        load(uri.toString(), localName.removeSuffix(".zip").ifBlank { "Local OTA" })
    }

    private fun load(source: String, versionName: String) {
        if (loadingSource != null) return
        loadingSource = source
        viewModelScope.launch {
            try {
                val session = extractor.open(source)
                val list = extractor.listPartitions(session)
                // Links often end in a random hash, so prefer the real build id from the zip when there is one.
                val nice = if (source.startsWith("http", ignoreCase = true))
                    session.metadataMap.otaId.takeIf { it.isNotBlank() } ?: versionName
                else versionName
                sheet = PartitionSheet(source, nice, list)
            } catch (e: Exception) {
                message = Str.get(R.string.x_read_fail, "${e.message ?: ""}")
            } finally {
                loadingSource = null
            }
        }
    }

    fun closeSheet() { sheet = null }

    private val prefs = app.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
    private var lastSource = ""
    private var lastVersion = ""

    /** True after Pause: the worker is stopped but its saved progress is kept so Resume continues from there. */
    var paused by mutableStateOf(false)
        private set

    private fun enqueue(source: String, version: String, names: List<String>) {
        val request = OneTimeWorkRequestBuilder<PartitionExtractorWorker>()
            .setInputData(workDataOf(
                PartitionExtractorWorker.KEY_SOURCE to source,
                PartitionExtractorWorker.KEY_VERSION_NAME to version,
                PartitionExtractorWorker.KEY_PARTITION_NAMES to names.toTypedArray(),
            ))
            .build()
        work.enqueue(request)
        workId = request.id
        workNames = names
    }

    fun extract(names: List<String>) {
        val s = sheet ?: return
        if (names.isEmpty()) return
        // A fresh start must not pick up saved progress of an older, different OTA.
        names.forEach { extractor.clearExtractionState(it) }
        applyPaused(false)
        lastSource = s.source; lastVersion = s.versionName
        enqueue(s.source, s.versionName, names)
        sheet = null
    }

    private fun applyPaused(on: Boolean) {
        paused = on
        prefs.edit().putBoolean("extract_paused", on).apply()
    }

    fun pause() { applyPaused(true); workId?.let { work.cancelWorkById(it) } }

    fun resume() {
        if (lastSource.isBlank() || workNames.isEmpty()) return
        applyPaused(false)
        enqueue(lastSource, lastVersion, workNames)
    }

    fun cancel() {
        applyPaused(false)
        workId?.let { work.cancelWorkById(it) }
        workNames.forEach { extractor.clearExtractionState(it) }
    }

    fun dismissStatus() {
        applyPaused(false)
        workNames.forEach { extractor.clearExtractionState(it) }
        workId = null; workNames = emptyList()
    }

    private fun guessName(link: String): String {
        val file = link.substringBefore("?").substringAfterLast("/")
        return file.removeSuffix(".zip").ifBlank { "Full OTA" }
    }

    private fun displayName(uri: Uri): String {
        var name = ""
        if (uri.scheme == "content") {
            runCatching {
                app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (i >= 0) name = c.getString(i) ?: ""
                    }
                }
            }
        }
        return name.ifBlank { uri.path?.substringAfterLast("/") ?: "OTA.zip" }
    }
}
