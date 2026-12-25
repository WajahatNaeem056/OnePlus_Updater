package com.wajahatnaeem.oneplusupdater.data

import com.wajahatnaeem.oneplusupdater.device.DeviceInfo
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Oplus OTA protocol /update/v5 on the phone gateways (component-ota-*), the same call the OplusUpdater CLI makes.
 * No certificate step, no patch level, no component list: just a model + a build string + the request mode.
 * With mode "taste" and an old (even made-up) build string the server answers with the newest full package.
 */
class OplusV5Client(private val http: OkHttpClient) {

    /** Blocking: call from Dispatchers.IO. [mode] is the request mode: manual / taste / server_auto / client_auto. */
    fun query(dev: DeviceInfo, otaVersion: String, model: String, mode: String, cos17: Boolean = false): JSONObject {
        val region = OplusV6Client.regionOf(dev.regionId) ?: error("Region ${dev.regionId} not supported on v5")
        val server = OplusServers.byId(dev.regionId) ?: error("No key for region ${dev.regionId}")
        val now = System.currentTimeMillis()
        val session = OplusCrypto.newSession()
        val zeros = "0".repeat(64)

        val payload = JSONObject()
            .put("mode", "0").put("time", now).put("isRooted", "0").put("isLocked", true)
            .put("type", "0").put("deviceId", zeros)
            .put("opex", JSONObject().put("check", true))

        // v5 protected-key version is nanoseconds (now + 24 h), unlike v3 (milliseconds).
        val nanoVersion = ((now + 24L * 3600_000L) * 1_000_000L).toString()

        val req = Request.Builder().url("https://${region.host}/update/v5")
            .post(OplusCrypto.encryptBody(payload.toString(), session).toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("language", region.language)
            .header("androidVersion", if (cos17) "Android 17" else "unknown").header("colorOSVersion", if (cos17) "ColorOS 17.0" else "unknown")
            .header("romVersion", "unknown")
            .header("otaVersion", otaVersion).header("model", model).header("mode", mode)
            .header("nvCarrier", dev.nvId.trim().ifBlank { region.carrier })
            .header("infVersion", "1").header("version", "2").header("deviceId", zeros)
            .header("protectedKey", OplusCrypto.protectedKeyHeader(session, server, now, nanoVersion))
            .build()

        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code} from v5 gateway: ${text.take(120)}")
            val root = runCatching { JSONObject(text) }.getOrElse { error("Non-JSON reply from v5 gateway: ${text.take(120)}") }
            val inner = when (val b = root.opt("body")) {
                is JSONObject -> b
                is String -> runCatching { JSONObject(b) }.getOrNull()
                else -> null
            }
            val cipher = inner?.optString("cipher").orEmpty()
            val iv = inner?.optString("iv").orEmpty()
            // No cipher = status only (responseCode / errMsg); describe() shows it.
            if (cipher.isEmpty() || iv.isEmpty()) return root
            val plain = OplusCrypto.decrypt(cipher, iv, session)
            return JSONObject(plain).also { if (!it.has("responseCode")) it.put("responseCode", root.opt("responseCode")) }
        }
    }
}
