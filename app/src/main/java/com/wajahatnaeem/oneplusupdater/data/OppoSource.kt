package com.wajahatnaeem.oneplusupdater.data

import com.wajahatnaeem.oneplusupdater.device.DeviceInfo
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * OPPO sources. They only decide WHICH gateway(s) an OPPO build is asked on (from [OppoRegions]) and label the
 * answer as OPPO; the protocol itself (v3 / v5 / v6 requests) is the shared Oplus client code.
 * A region with a documented gateway is asked on that one only. A region without one is asked on its candidate
 * gateways in order, always with its own carrier tag, and the first real package wins (RegionGuard still checks the model).
 * OnePlus devices never reach these classes: [com.wajahatnaeem.oneplusupdater.ServiceLocator.chainFor] routes them elsewhere.
 *
 * OPPO has no "Global" region: every OPPO build belongs to a real region (SG, MY, ID, TH...). NVA7 is OnePlus's Global tag,
 * so a catalog device listed as GLO is asked once per real OPPO region (own tag + gateway) and the newest package wins.
 */
private val GLO_REGIONS = listOf("SG", "MY", "ID", "TH", "PH", "VN", "TR", "RU", "MEA", "SA", "LATAM", "BR", "TW", "KZ", "OCA", "LK")

private fun regionDevice(dev: DeviceInfo, code: String): DeviceInfo? {
    val info = OppoRegions.of(code) ?: return null
    val nv = info.tag.removePrefix("NV").toIntOrNull(16)?.let { Integer.toBinaryString(it).padStart(8, '0') }.orEmpty()
    val product = RegionGuard.baseModel(dev.model) + if (code == "EU") "EEA" else code
    return dev.copy(regionLabel = code, nvId = nv, product = product, otaVersion = dev.otaVersion.replace("NVA7", info.tag))
}

private suspend fun askGateways(dev: DeviceInfo, type: SourceType, ask: suspend (DeviceInfo) -> SourceOutcome): SourceOutcome {
    if (!(dev.probe && dev.regionLabel.equals("GLO", true))) return askRegion(dev, type, ask)
    val gate = Semaphore(2)
    val outs = coroutineScope {
        GLO_REGIONS.mapNotNull { c -> regionDevice(dev, c)?.let { c to it } }
            .map { (c, d) -> async { gate.withPermit { c to askRegion(d, type, ask) } } }.awaitAll()
    }
    val found = outs.mapNotNull { (c, o) -> (o as? SourceOutcome.Found)?.let { c to it } }
    if (found.isNotEmpty()) return found.reduce { x, y -> if (isNewerVersion(y.second.pkg.version, x.second.pkg.version)) y else x }.second
    val detail = outs.joinToString("; ") { (c, o) ->
        "$c: " + when (o) { is SourceOutcome.NoUpdate -> o.message; is SourceOutcome.Error -> o.message; else -> "" }.take(70)
    }
    return if (outs.any { it.second is SourceOutcome.NoUpdate }) SourceOutcome.NoUpdate(detail) else SourceOutcome.Error(detail)
}

private suspend fun askRegion(dev: DeviceInfo, type: SourceType, ask: suspend (DeviceInfo) -> SourceOutcome): SourceOutcome {
    if (OppoRegions.of(dev.regionLabel)?.tag?.isBlank() == true)
        return SourceOutcome.NoUpdate("${dev.regionLabel}: no official carrier tag known, backup server only")
    val gateways = OppoRegions.of(dev.regionLabel)?.gateways ?: listOf(dev.regionId)
    var noUpdate: String? = null
    val errors = mutableListOf<String>()
    for (g in gateways) {
        val name = OplusServers.byId(g)?.name ?: "gateway $g"
        when (val out = ask(dev.copy(regionId = g))) {
            is SourceOutcome.Found -> return SourceOutcome.Found(out.pkg.copy(source = type))
            is SourceOutcome.NoUpdate -> noUpdate = listOfNotNull(noUpdate, "$name: ${out.message}").joinToString("; ")
            is SourceOutcome.Error -> errors += "$name: ${out.message}"
        }
    }
    val detail = (listOfNotNull(noUpdate) + errors).joinToString("; ")
    return if (noUpdate != null) SourceOutcome.NoUpdate(detail) else SourceOutcome.Error(detail)
}

/** OPPO: the region's gateway(s), plain (non-early) request. */
class OppoServerSource(client: OplusClient) : OtaSource {
    private val inner = OplusDirectSource(client)
    override val type = SourceType.OPPO_DIRECT
    override suspend fun fetch(dev: DeviceInfo, fullOnly: Boolean): SourceOutcome =
        askGateways(dev, type) { inner.fetch(it, fullOnly) }
}

/** OPPO: the region's gateway(s), Early Access (taste) channel. */
class OppoEarlySource(v6: OplusV6Client, v5: OplusV5Client, parser: OplusClient, daniel: DanielCatalog) : OtaSource {
    private val inner = OplusEarlySource(v6, v5, parser, daniel)
    override val type = SourceType.OPPO_EARLY
    override suspend fun fetch(dev: DeviceInfo, fullOnly: Boolean): SourceOutcome =
        askGateways(dev, type) { inner.fetch(it, fullOnly) }
}
