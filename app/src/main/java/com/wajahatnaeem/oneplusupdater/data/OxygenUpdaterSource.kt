package com.wajahatnaeem.oneplusupdater.data

import com.wajahatnaeem.oneplusupdater.device.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fallback: community API (v2.10).
 *   GET devices/{filter}
 *   GET updateMethods/{deviceId}
 *   GET mostRecentUpdateData/{deviceId}/{updateMethodId}
 * UpdateData fields: id, version_number, ota_version_number, changelog, description, download_url,
 *   download_size, filename, md5sum, information, update_information_available, system_is_up_to_date.
 * NOTE: device/method JSON field names are matched defensively; verify on a real device.
 */
class OxygenUpdaterSource(private val http: OkHttpClient, private val oppo: Boolean = false, private val realme: Boolean = false) : OtaSource {
    override val type = when { realme -> SourceType.REALME_BACKUP; oppo -> SourceType.OPPO_BACKUP; else -> SourceType.OXYGEN_UPDATER }
    private val base = "https://oxygenupdater.com/api/v2.10/"

    private fun get(path: String, vararg q: Pair<String, String>): String {
        val url = base.toHttpUrl().newBuilder().addPathSegments(path).apply { q.forEach { addQueryParameter(it.first, it.second) } }.build()
        val req = Request.Builder().url(url).header("User-Agent", "Oxygen_updater_7.1.0").build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) error("HTTP ${r.code} on $path")
            return r.body?.string().orEmpty()
        }
    }

    /** Every string value anywhere inside the object (to match model / product names). */
    private fun strings(o: Any?, out: MutableList<String> = mutableListOf()): List<String> {
        when (o) {
            is JSONObject -> o.keys().forEach { strings(o.opt(it), out) }
            is JSONArray -> for (i in 0 until o.length()) strings(o.opt(i), out)
            is String -> out += o
        }
        return out
    }

    override suspend fun fetch(dev: DeviceInfo, fullOnly: Boolean): SourceOutcome = withContext(Dispatchers.IO) {
        // OnePlus mode serves OnePlus only; OPPO mode (oppo = true) serves OPPO only. Other brands never reach it.
        if (oppo && !dev.isOppo) return@withContext SourceOutcome.NoUpdate("OPPO backup is only used for OPPO devices")
        if (realme && !dev.isRealme) return@withContext SourceOutcome.NoUpdate("realme backup is only used for realme devices")
        if (realme && RealmeRegions.of(dev.regionLabel) == null)
            return@withContext SourceOutcome.NoUpdate("Region unknown for ${dev.model}: not guessed, nothing was asked")
        if (!oppo && !realme && !dev.isOnePlus) return@withContext SourceOutcome.NoUpdate("Backup server is only used for OnePlus devices")
        val devices = JSONArray(get("devices/enabled"))
        // Model numbers only (never the marketing name, every region shares it), region-specific product name first,
        // and an ambiguous match is refused instead of taking whichever device is listed first.
        // realme product names follow the same model + region suffix form as OPPO, so they get the same exact match.
        val m = if (oppo || realme) RegionGuard.matchOppoOxygenDevice(devices, dev) else RegionGuard.matchOxygenDevice(devices, dev)
        if (oppo && dev.probe && dev.regionLabel.equals("GLO", true))
            return@withContext SourceOutcome.NoUpdate("Region unknown for ${dev.model}: not guessed, nothing was asked")
        val deviceId = when (m) {
            is RegionGuard.OxygenMatch.Found -> m.id
            is RegionGuard.OxygenMatch.None ->
                return@withContext SourceOutcome.NoUpdate("Device not found on the backup server (${dev.product.ifBlank { dev.model }})")
            is RegionGuard.OxygenMatch.Ambiguous ->
                return@withContext SourceOutcome.NoUpdate("Backup server lists ${m.names.joinToString(" / ")} for ${dev.product.ifBlank { dev.model }}; region can't be told apart, not guessing")
        }
        latest(dev, deviceId, fullOnly)
    }

    /** Newest update of one Oxygen device (blocking). */
    private fun latest(dev: DeviceInfo, deviceId: Long, fullOnly: Boolean): SourceOutcome {
        val methods = JSONArray(get("updateMethods/$deviceId", "language" to "en"))
        var methodId = -1L
        var fallbackId = -1L
        for (i in 0 until methods.length()) {
            val m = methods.optJSONObject(i) ?: continue
            if (fallbackId < 0) fallbackId = m.optLong("id", -1L)
            val name = strings(m).joinToString(" ").lowercase()
            val isFull = "full" in name && "incremental" !in name
            if (isFull) { methodId = m.optLong("id", -1L); break }
        }
        if (methodId < 0) {
            if (fullOnly) return SourceOutcome.NoUpdate("Backup server has no full update method for this device")
            methodId = fallbackId
        }

        val u = JSONObject(get("mostRecentUpdateData/$deviceId/$methodId"))
        val url = u.optString("download_url")
        if (url.isBlank()) return SourceOutcome.NoUpdate("Backup server returned no download URL")
        // Region lock: a China device only takes a CN build, any other device never takes one. The tag sits in the
        // build name itself, e.g. PJZ110_17.0.2.300(CN01) vs CPH2649_16.0.10.600(EX01).
        val cnTag = Regex("\\(CN\\d*\\)")
        val isCnBuild = cnTag.containsMatchIn(u.optString("version_number")) || cnTag.containsMatchIn(u.optString("ota_version_number"))
        if (dev.regionId == 1 && !isCnBuild)
            return SourceOutcome.NoUpdate("Backup server's build is not tagged CN, refused for a China device")
        if (dev.regionId != 1 && isCnBuild)
            return SourceOutcome.NoUpdate("Backup server returned a CN build for a non-China device, refused")
        val size = u.optLong("download_size", 0L)
        return SourceOutcome.Found(
            OtaPackage(
                version = u.optString("version_number", "unknown"),
                otaVersion = u.optString("ota_version_number").ifBlank { null },
                url = url, sizeBytes = size, md5 = u.optString("md5sum").ifBlank { null },
                fileName = u.optString("filename").ifBlank { url.substringBefore('?').substringAfterLast('/') },
                changelog = u.optString("changelog").ifBlank { null },
                isFull = true, source = type,
            ),
        )
    }
}
