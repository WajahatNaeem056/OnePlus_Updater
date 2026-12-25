package com.wajahatnaeem.oneplusupdater.download

import com.wajahatnaeem.oneplusupdater.R
import com.wajahatnaeem.oneplusupdater.flasher.Str

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.wajahatnaeem.oneplusupdater.ServiceLocator
import com.wajahatnaeem.oneplusupdater.data.LinkResolver
import com.wajahatnaeem.oneplusupdater.data.LinkStatus
import com.wajahatnaeem.oneplusupdater.ui.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.security.MessageDigest

data class AriaRequest(val url: String, val name: String, val connections: Int, val minSplitMiB: Int)

sealed interface AriaState {
    data object Idle : AriaState
    /** [detail] is aria2's own progress text, e.g. "1.2GiB/6.0GiB(20%)". */
    data class Running(val percent: Int?, val detail: String, val name: String = "") : AriaState
    data class Paused(val percent: Int?, val detail: String, val name: String = "") : AriaState
    data class Done(val path: String, val url: String) : AriaState
    data class Failed(val message: String) : AriaState
}

object AriaCenter {
    private val _state = MutableStateFlow<AriaState>(AriaState.Idle)
    val state: StateFlow<AriaState> = _state
    fun set(s: AriaState) { _state.value = s }

    /** Last used form values, so a download can be continued after the app was closed. */
    fun last(ctx: Context): AriaRequest {
        val p = ctx.getSharedPreferences("aria2", Context.MODE_PRIVATE)
        return AriaRequest(p.getString("url", "")!!, p.getString("name", "")!!, p.getInt("conn", 8), p.getInt("split", 8))
    }

    fun save(ctx: Context, r: AriaRequest) {
        ctx.getSharedPreferences("aria2", Context.MODE_PRIVATE).edit()
            .putString("url", r.url).putString("name", r.name)
            .putInt("conn", r.connections).putInt("split", r.minSplitMiB).apply()
    }
}

/** Runs the bundled aria2c in the foreground, so a download survives screen-off and app switching. */
class Aria2Service : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var worker: Job? = null
    @Volatile private var process: java.lang.Process? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, Str.get(R.string.downloader), NotificationManager.IMPORTANCE_LOW))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(AriaCenter.last(this))
            ACTION_PAUSE -> stop(delete = false)
            ACTION_CANCEL -> stop(delete = true)
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun start(req: AriaRequest) {
        startForeground(NOTIF_ID, notification(Str.get(R.string.x_starting), null), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (worker?.isActive == true) return
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "OnePlusUpdater:aria2").apply { acquire(6 * 60 * 60 * 1000L) }
        AriaCenter.set(AriaState.Running(null, Str.get(R.string.x_starting)))
        worker = scope.launch {
            try {
                download(req)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                AriaCenter.set(AriaState.Failed(e.message ?: Str.get(R.string.x_dl_fail)))
            }
            finish()
        }
    }

    private suspend fun download(req: AriaRequest) {
        val dir = folder(this, req).also { it.mkdirs() }
        // Written after aria2 finishes, so a failed save to Downloads can be retried without downloading again.
        val complete = File(dir, COMPLETE)
        if (!complete.exists()) {
            if (dir.listFiles().orEmpty().none { it.name.endsWith(".aria2") }) {
                // A file without its .aria2 control file cannot be resumed safely (it may have gaps).
                dir.listFiles()?.forEach { it.delete() }
            }
            fetch(req, dir)
            if (worker?.isActive != true) return // paused or cancelled by the user
            complete.createNewFile()
        }

        val file = dir.listFiles()?.filter { it.isFile && it.name != COMPLETE && !it.name.endsWith(".aria2") }
            ?.maxByOrNull { it.length() } ?: run { complete.delete(); error(Str.get(R.string.x_no_file)) }
        if (isWebPage(file)) {
            dir.deleteRecursively()
            error(Str.get(R.string.x_web_page))
        }
        AriaCenter.set(AriaState.Running(100, Str.get(R.string.x_saving)))
        val mime = if (file.extension.equals("zip", true)) "application/zip" else "application/octet-stream"
        val saved = DownloadStore(this).exportToDownloads(file, mime)
        dir.deleteRecursively()
        // Forget the finished link. Paused and failed downloads keep it so they can be continued.
        AriaCenter.save(this, req.copy(url = "", name = ""))
        AriaCenter.set(AriaState.Done(saved, req.url))
    }

    private suspend fun fetch(req: AriaRequest, dir: File) {
        var link = driveDirectLink(req.url) ?: req.url
        var out = req.name
        if (req.url.contains("drive.google.com/drive/", ignoreCase = true)) {
            error(Str.get(R.string.x_folder_link))
        }
        if (req.url.contains("/downloadCheck", ignoreCase = true)) {
            // The OnePlus link-check address needs special headers. Resolve it to the real CDN link first.
            when (val s = LinkResolver(ServiceLocator.http).resolve(req.url)) {
                is LinkStatus.Live -> link = s.finalUrl
                is LinkStatus.Dead -> error(Str.get(R.string.x_dead, s.code))
                is LinkStatus.Unknown -> error(Str.get(R.string.x_check_why, "${s.reason}"))
                else -> error(Str.get(R.string.x_check))
            }
            if (out.isBlank()) {
                val last = link.substringBefore('?').substringAfterLast('/').ifBlank { "ota" }
                out = if ('.' in last) last else "$last.zip"
            }
        }
        val cmd = mutableListOf(
            File(applicationInfo.nativeLibraryDir, "libaria2c.so").absolutePath,
            "--dir=${dir.absolutePath}",
            "--continue=true",
            "--async-dns=false", // Android has no resolv.conf, use the system resolver
            "--max-connection-per-server=${req.connections}",
            "--split=${req.connections}",
            "--min-split-size=${req.minSplitMiB}M",
            "--file-allocation=none",
            "--auto-file-renaming=false",
            "--auto-save-interval=1",
            "--max-tries=0",
            "--retry-wait=5",
            "--summary-interval=1",
            "--console-log-level=notice",
            "--enable-color=false",
            "--show-console-readout=false",
            "--ca-certificate=${caBundle().absolutePath}",
            "--content-disposition-default-utf8=true", // keep non-English file names from the server readable
        )
        if (out.isNotBlank()) cmd += "--out=$out"

        // Some servers answer 403 to one client and accept another, so try each identity before giving up.
        for ((i, headers) in identities().withIndex()) {
            val (code, log) = runAria(cmd + headers + "--" + link)
            if (worker?.isActive != true) return // paused or cancelled by the user
            if (code == 0) return
            val refused = code == 22 && log.any { "status=403" in it }
            if (refused && i < identities().lastIndex) continue
            if (refused) error(Str.get(R.string.x_403))
            error(Str.get(R.string.x_aria, code) + "\n" + log.joinToString("\n"))
        }
    }

    /** A Google Drive share link of a single file opens a viewer page. Turn it into the file's download address. */
    private fun driveDirectLink(url: String): String? {
        val id = DRIVE_FILE.find(url)?.groupValues?.get(1) ?: return null
        val key = RESOURCE_KEY.find(url)?.let { "&resourcekey=${it.groupValues[1]}" }.orEmpty()
        return "https://drive.usercontent.google.com/download?id=$id&export=download&confirm=t$key"
    }

    private fun isWebPage(file: File): Boolean {
        val head = ByteArray(512)
        val n = file.inputStream().use { it.read(head) }
        if (n <= 0) return false
        val text = String(head, 0, n, Charsets.ISO_8859_1).trimStart()
        return text.startsWith("<!doctype html", ignoreCase = true) || text.startsWith("<html", ignoreCase = true)
    }

    /** The same request headers the rest of the app already uses. */
    private fun identities(): List<List<String>> = listOf(
        listOf("--user-agent=" + (System.getProperty("http.agent") ?: "Dalvik/2.1.0 (Linux; U; Android 15)")),
        listOf("--user-agent=okhttp/3.12.12", "--header=userId: oplus-ota|16002018"),
        listOf("--user-agent=Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/130.0 Mobile Safari/537.36"),
    )

    /** Runs aria2c once, publishing progress. Returns its exit code and last messages. */
    private fun runAria(cmd: List<String>): Pair<Int, List<String>> {
        val p = ProcessBuilder(cmd).redirectErrorStream(true).start()
        process = p
        val log = ArrayDeque<String>() // last messages from aria2, shown if it fails
        val dir = cmd.firstOrNull { it.startsWith("--dir=") }?.removePrefix("--dir=")
        p.inputStream.bufferedReader().forEachLine { line ->
            val m = PROGRESS.find(line)
            if (m != null) {
                val percent = m.groups[2]?.value?.toIntOrNull()
                val detail = m.groupValues[1] + m.groupValues[3]
                if (worker?.isActive == true) {
                    val fname = dir?.let { d -> File(d).listFiles()?.firstOrNull { f -> f.isFile && f.name != COMPLETE && !f.name.endsWith(".aria2") }?.name }.orEmpty()
                    AriaCenter.set(AriaState.Running(percent, detail, fname))
                    notify(notification(detail, percent))
                }
            } else if (listOf("[NOTICE]", "[WARN]", "[ERROR]", "Exception", "errorCode=").any { it in line }) {
                log.addLast(line.substringAfter("] ").trim().take(160))
                if (log.size > 6) log.removeFirst()
            }
        }
        return p.waitFor() to log.toList()
    }

    /** Android has no single CA file that aria2 can read, so build one from the system certificates. */
    private fun caBundle(): File {
        val out = File(filesDir, "aria2-cacerts.pem")
        val certs = listOf("/apex/com.android.conscrypt/cacerts", "/system/etc/security/cacerts")
            .map(::File).firstNotNullOfOrNull { it.listFiles()?.takeIf { f -> f.isNotEmpty() } }
            ?: error(Str.get(R.string.x_certs))
        out.outputStream().use { o -> certs.forEach { c -> c.inputStream().use { it.copyTo(o) }; o.write('\n'.code) } }
        return out
    }

    private fun stop(delete: Boolean) {
        val job = worker
        val last = AriaCenter.state.value
        worker = null
        job?.cancel()
        process?.destroy()
        scope.launch {
            job?.cancelAndJoin()
            if (worker != null) return@launch // a new download was started meanwhile
            val req = AriaCenter.last(this@Aria2Service)
            if (delete) {
                folder(this@Aria2Service, req).deleteRecursively()
                AriaCenter.set(AriaState.Idle)
            } else if (last is AriaState.Running && AriaCenter.state.value is AriaState.Running) {
                AriaCenter.set(AriaState.Paused(last.percent, last.detail, last.name))
            }
            finish()
        }
    }

    private fun finish() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Android limits how long a data-sync service may run. */
    override fun onTimeout(startId: Int, fgsType: Int) = stop(delete = false)

    override fun onDestroy() {
        process?.destroy()
        scope.cancel()
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    private fun notify(n: Notification) = getSystemService(NotificationManager::class.java).notify(NOTIF_ID, n)

    private fun notification(text: String, percent: Int?): Notification =
        NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(Str.get(R.string.z_downloading))
            .setContentText(text)
            .setProgress(100, percent ?: 0, percent == null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(this, 20, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE),
            )
            .addAction(0, Str.get(R.string.pause), action(ACTION_PAUSE, 21))
            .addAction(0, Str.get(R.string.dl_cancel), action(ACTION_CANCEL, 22))
            .build()

    private fun action(act: String, code: Int) = PendingIntent.getService(
        this, code, Intent(this, Aria2Service::class.java).setAction(act), PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        private const val CHANNEL = "aria2"
        private const val NOTIF_ID = 4201
        private const val COMPLETE = ".complete"
        private val DRIVE_FILE = Regex("""drive\.google\.com/(?:file/(?:u/\d+/)?d/|(?:u/\d+/)?(?:open|uc)\?(?:[^#]*&)?id=)([\w-]{20,})""")
        private val RESOURCE_KEY = Regex("""[?&]resourcekey=([\w-]+)""")
        const val ACTION_START = "start"
        const val ACTION_PAUSE = "pause"
        const val ACTION_CANCEL = "cancel"

        /** "[#2089b0 400.0KiB/33.2MiB(1%) CN:1 DL:115.7KiB ETA:4m51s]" */
        private val PROGRESS = Regex("""^\[#\w+ (\S+?/\S+?(?:\((\d+)%\))?)( CN:[^\]]*)]""")

        /** One folder per download (by file name, else by link): pressing Download again continues it. */
        private fun folder(ctx: Context, req: AriaRequest): File {
            val key = MessageDigest.getInstance("SHA-1").digest(req.name.ifBlank { req.url }.toByteArray())
                .joinToString("") { "%02x".format(it) }
            return File(ctx.getExternalFilesDir("aria2") ?: File(ctx.filesDir, "aria2"), key)
        }

        /** True while [req] is running or paused, or has partial files that Download can continue. */
        fun unfinished(ctx: Context, req: AriaRequest): Boolean {
            val state = AriaCenter.state.value
            if (state is AriaState.Running || state is AriaState.Paused) return true
            return req.url.isNotBlank() && folder(ctx, req).listFiles().orEmpty()
                .any { it.name.endsWith(".aria2") || it.name == COMPLETE }
        }

        fun send(ctx: Context, action: String) {
            val i = Intent(ctx, Aria2Service::class.java).setAction(action)
            if (action == ACTION_START) ctx.startForegroundService(i) else ctx.startService(i)
        }
    }
}
