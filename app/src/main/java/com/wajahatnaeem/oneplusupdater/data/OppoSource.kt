package com.wajahatnaeem.oneplusupdater.data

import com.wajahatnaeem.oneplusupdater.device.DeviceInfo

/**
 * OPPO sources. They only decide WHICH gateway(s) an OPPO build is asked on (from [OppoRegions]) and label the
 * answer as OPPO; the protocol itself (v3 / v5 / v6 requests) is the shared Oplus client code.
 * A region with a documented gateway is asked on that one only. A region without one is asked on its candidate
 * gateways in order, always with its own carrier tag, and the first real package wins (RegionGuard still checks the model).
 * OnePlus devices never reach these classes: [com.wajahatnaeem.oneplusupdater.ServiceLocator.chainFor] routes them elsewhere.
 */
private suspend fun askGateways(dev: DeviceInfo, type: SourceType, ask: suspend (DeviceInfo) -> SourceOutcome): SourceOutcome {
    // OPPO has no "Global" build. A catalog device whose real region is unknown (still GLO) is never asked:
    // a guess could return another region's update.
    if (dev.probe && dev.regionLabel.equals("GLO", true))
        return SourceOutcome.NoUpdate("Region unknown for ${dev.model}: not guessed, nothing was asked")
    return askRegion(dev, type, ask)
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
