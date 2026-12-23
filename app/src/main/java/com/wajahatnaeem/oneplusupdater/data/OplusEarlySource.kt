package com.wajahatnaeem.oneplusupdater.data

import com.wajahatnaeem.oneplusupdater.device.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Early Access: asks the OnePlus server (v6) on the "taste" channel for the device's model.
 * The newest OS generation is usually only served there, and only to a request that names a real current build
 * (with that build's patch level). So the phone's own build and the newest real builds from Daniel's catalog are
 * asked one by one, and the newest full package wins. Works for any model/region, nothing device specific.
 */
class OplusEarlySource(
    private val v6: OplusV6Client,
    private val v5: OplusV5Client,
    private val parser: OplusClient,
    private val daniel: DanielCatalog,
) : OtaSource {
    override val type = SourceType.OPLUS_EARLY

    private class Probe(val json: JSONObject?, val pkg: OtaPackage?, val err: String?)

    /** One question to the server: "my phone is on [otaVersion] with patch [patch], what is newer?" */
    private class Ask(val label: String, val otaVersion: String, val patch: String, val base: Boolean = false, val v5: Boolean = false)

    override suspend fun fetch(dev: DeviceInfo, fullOnly: Boolean): SourceOutcome = withContext(Dispatchers.IO) {
        if (OplusV6Client.regionOf(dev.regionId) == null) {
            return@withContext SourceOutcome.Error("Early Access: region ${dev.regionId} not supported")
        }
        val model = RegionGuard.baseModel(dev.model)
        if (model.isBlank()) return@withContext SourceOutcome.Error("Early Access: unknown model")

        // OPPO's server only knows the regional product name (CPH2695EEA); the bare model gets 2004. The build string keeps the bare model.
        val reqModel = if (dev.regionLabel.isNotBlank()) dev.product.ifBlank { dev.model } else model
        val asks = buildAsks(dev, model)

        // Only a catalog device ("Other" tab) has a chosen Android generation. The phone's own Build.VERSION.RELEASE
        // is its CURRENT generation, so filtering by it would hide the next major release.
        val wanted = if (dev.probe) dev.androidRelease.toIntOrNull() else null
        val v6probes = coroutineScope {
            val gate = Semaphore(3)
            asks.map { ask ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        try {
                            val json = retry500 {
                                if (ask.v5) {
                                val server = OplusServers.v5ById(dev.regionId) ?: error("no v5 gateway for region ${dev.regionId}")
                                parser.query(dev.copy(reqMode = "taste"), server, ask.otaVersion)
                                } else v6.query(dev, ask.otaVersion, reqModel, "taste", ask.patch, regionCarrier = ask.base)
                            }
                            Probe(json, parser.parse(json, type), null)
                        } catch (e: Exception) {
                            Probe(null, null, e.message ?: e.javaClass.simpleName)
                        }
                    }
                }
            }.awaitAll()
        }

        // v5 (what the OplusUpdater CLI does): taste mode + an old made-up build needs no patch level and returns the newest full zip.
        val v5asks = letterCandidates(dev).map { l -> "${model}_11.$l.${if (dev.regionLabel.isNotBlank()) OPPO_V5_TAIL else "00_0001_000000000001"}" }
        val v5probes = coroutineScope {
            val gate = Semaphore(4)
            v5asks.map { ota ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        try {
                            val json = retry500 { v5.query(dev, ota, reqModel, "taste") }
                            Probe(json, parser.parse(json, type), null)
                        } catch (e: Exception) {
                            Probe(null, null, e.message ?: e.javaClass.simpleName)
                        }
                    }
                }
            }.awaitAll()
        }
        var probes = v6probes + v5probes

        fun pick(list: List<Probe>, orNewer: Boolean = false) = list
            .filter { it.pkg != null && (!fullOnly || it.pkg.isFull) }
            .filter { p -> wanted == null || androidOf(p.pkg!!.version).let { it == null || it == wanted || (orNewer && it > wanted) } }
            .reduceOrNull { x, y -> if (isNewerVersion(y.pkg!!.version, x.pkg!!.version)) y else x }

        var best = pick(probes)
        // Second pass, only when the normal asks found nothing: ask as ColorOS 17 in every request mode.
        if (best == null) {
            val extra = cos17Probes(dev, model, reqModel, v5asks)
            best = pick(extra, orNewer = true) // catalog devices still list the old generation
            probes = probes + extra.filter { it.pkg != null }
        }
        if (best != null) {
            parser.lastRawJson = best.json.toString()
            return@withContext SourceOutcome.Found(best.pkg!!)
        }
        val answered = probes.any { it.err == null }
        // "{}" for the newest asked build just means "nothing newer than this"; the log shows each ask.
        val perAsk = (asks.map { it.label } + v5asks.map { "v5 " + it.substringAfter("_11.").substringBefore('.') })
            .zip(probes).joinToString("; ") { (label, p) ->
                "$label: " + (p.json?.let(parser::describe) ?: p.err ?: "no answer")
            }
        val raw = probes.firstNotNullOfOrNull { it.json }?.toString()?.take(400)
        val msg = if (raw == null) perAsk else "$perAsk | raw: $raw"
        if (answered) SourceOutcome.NoUpdate("Early Access: $msg") else SourceOutcome.Error("Early Access: $msg")
    }

    private suspend fun cos17Probes(dev: DeviceInfo, model: String, reqModel: String, v5asks: List<String>): List<Probe> = coroutineScope {
        // Other modes can also return stable builds: keep those only if newer than every catalog generation.
        val known = daniel.releases(model).getOrNull().orEmpty().mapNotNull { androidOf(it.version) }.maxOrNull() ?: 16
        val gate = Semaphore(4)
        listOf("taste", "manual", "server_auto", "client_auto").flatMap { mode -> v5asks.map { mode to it } }
            .map { (mode, ota) ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        try {
                            val json = retry500 { v5.query(dev, ota, reqModel, mode, cos17 = true) }
                            val pkg = parser.parse(json, type)
                                ?.takeIf { mode == "taste" || (androidOf(it.version) ?: 0) > known }
                            Probe(json, pkg, null)
                        } catch (e: Exception) {
                            Probe(null, null, e.message ?: e.javaClass.simpleName)
                        }
                    }
                }
            }.awaitAll()
    }

    /** The server sometimes answers 500 (it failed to read the request) at random: ask again. */
    private fun retry500(ask: () -> JSONObject): JSONObject {
        var json = ask()
        repeat(2) { if (json.optInt("responseCode") == 500) json = ask() }
        return json
    }

    /**
     * The server only answers "what is newer than the build I am on", and it only knows real builds.
     * So we ask from the phone's own build (if it has one) and from the newest real builds of this model/region
     * in Daniel's catalog, each with that build's own patch level. Nothing here is specific to one model.
     */
    private suspend fun buildAsks(dev: DeviceInfo, model: String): List<Ask> {
        val out = LinkedHashMap<String, Ask>()
        // Dummy oldest build + region carrier: the server then answers with the newest full package.
        val base = "${model}_11.H.00_0001_000000000001"
        val oppo = dev.regionLabel.isNotBlank()
        // OPPO catalog devices have no patch level of their own and Daniel has no OPPO builds, so a blank patch is
        // always rejected (304). Ask with a few recent patch levels instead.
        val patches = if (oppo && dev.securityPatch.isBlank()) fallbackPatches() else listOf(dev.securityPatch)
        patches.forEachIndexed { i, p ->
            if (i == 0 && !oppo) out[base] = Ask("base", base, p, base = true)
            else out["$base|$p"] = Ask("base $p", base, p, base = true)
        }
        // Same dummy build on the /update/v5 gateway (what Daniel's updater tool uses, reqmode=taste).
        val v5base = if (oppo) "${model}_11.H.$OPPO_V5_TAIL" else base
        out["v5:$v5base"] = Ask("base-v5", v5base, "", base = true, v5 = true)
        if (dev.otaVersion.isNotBlank() && dev.otaVersion.startsWith(model, ignoreCase = true)) {
            out[dev.otaVersion] = Ask("own", dev.otaVersion, if (oppo) dev.securityPatch.ifBlank { patches.first() } else dev.securityPatch)
        }
        // One model number can be sold in several regions: never ask from another region's build.
        // (forRegion would fall back to the whole list when no label matches, so the mixed case is cut here.)
        val all = daniel.releases(model).getOrNull().orEmpty()
        val mixed = all.mapNotNull { it.region?.uppercase() }.distinct().size > 1
        val mine = when {
            dev.regionLabel.isNotBlank() -> all.forRegion(dev.regionId, dev.regionLabel) // OPPO: its own region code
            mixed -> all.forRegion(dev.regionId).filter { it.region.equals(regionLabel(dev.regionId), ignoreCase = true) }
            else -> all
        }
        mine
            .filter { !it.otaVersion.isNullOrBlank() && it.otaVersion.startsWith(model, ignoreCase = true) }
            .take(RECENT_BUILDS) // the catalog is sorted newest first
            .forEach { r ->
                val ota = r.otaVersion!!
                if (ota !in out) out[ota] = Ask(r.version.substringAfter('_'), ota, r.securityPatch.orEmpty())
            }
        return out.values.toList()
    }

    /** Build letters to ask as: the phone's own, those of this model's real builds, then the common ones. */
    private suspend fun letterCandidates(dev: DeviceInfo): List<String> {
        val rx = Regex("_11[._]([A-Z])\\.", RegexOption.IGNORE_CASE)
        val out = LinkedHashSet<String>()
        listOf(dev.otaVersion, dev.displayVersion).forEach { t -> rx.find(t)?.groupValues?.get(1)?.uppercase()?.let(out::add) }
        val model = RegionGuard.baseModel(dev.model)
        daniel.releases(model).getOrNull().orEmpty()
            .forEach { r -> r.otaVersion?.let { t -> rx.find(t)?.groupValues?.get(1)?.uppercase()?.let(out::add) } }
        listOf("A", "C", "F", "H", "J").forEach(out::add)
        return out.take(7)
    }

    /** Recent real-looking patch levels (5th of a month, newest first) for a device that has none. */
    private fun fallbackPatches(): List<String> {
        val now = java.time.LocalDate.now()
        return listOf(1L, 3L, 6L).map { now.minusMonths(it).withDayOfMonth(5).toString() }
    }

    private fun regionLabel(regionId: Int) = when (regionId) { 1 -> "CN"; 2 -> "IN"; 3 -> "EU"; else -> "GLO" }

    private fun androidOf(version: String) =
        Regex("_(\\d+)\\.").find(version)?.groupValues?.get(1)?.toIntOrNull()

    private companion object {
        const val RECENT_BUILDS = 5
        /** Build-string tail the OplusUpdater CLI pads a short build (PJX110_11.C) with. */
        const val OPPO_V5_TAIL = "01_0001_100001010000"
    }
}
