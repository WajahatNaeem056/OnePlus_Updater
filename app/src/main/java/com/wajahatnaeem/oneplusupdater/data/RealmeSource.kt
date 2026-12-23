package com.wajahatnaeem.oneplusupdater.data

import com.wajahatnaeem.oneplusupdater.device.DeviceInfo

/**
 * realme sources. Each region is asked on its own gateway only (from [RealmeRegions]) and the answer is labelled
 * as realme. The request/encryption code is the shared Oplus client code.
 */
private suspend fun askRealme(dev: DeviceInfo, type: SourceType, ask: suspend (DeviceInfo) -> SourceOutcome): SourceOutcome {
    val region = RealmeRegions.of(dev.regionLabel)
        ?: return SourceOutcome.NoUpdate("Region unknown for ${dev.model}: not guessed, nothing was asked")
    return when (val out = ask(dev.copy(regionId = region.gateway))) {
        is SourceOutcome.Found -> SourceOutcome.Found(out.pkg.copy(source = type))
        else -> out
    }
}

/** realme: the region's gateway, plain (non-early) request. */
class RealmeServerSource(client: OplusClient) : OtaSource {
    private val inner = OplusDirectSource(client)
    override val type = SourceType.REALME_DIRECT
    override suspend fun fetch(dev: DeviceInfo, fullOnly: Boolean): SourceOutcome =
        askRealme(dev, type) { inner.fetch(it, fullOnly) }
}

/** realme: the region's gateway, Early Access (taste) channel. */
class RealmeEarlySource(v6: OplusV6Client, v5: OplusV5Client, parser: OplusClient, daniel: DanielCatalog) : OtaSource {
    private val inner = OplusEarlySource(v6, v5, parser, daniel)
    override val type = SourceType.REALME_EARLY
    override suspend fun fetch(dev: DeviceInfo, fullOnly: Boolean): SourceOutcome =
        askRealme(dev, type) { inner.fetch(it, fullOnly) }
}
