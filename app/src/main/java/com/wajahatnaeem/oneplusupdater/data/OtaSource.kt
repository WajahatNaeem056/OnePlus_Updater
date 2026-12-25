package com.wajahatnaeem.oneplusupdater.data

import com.wajahatnaeem.oneplusupdater.device.DeviceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

interface OtaSource {
    val type: SourceType
    suspend fun fetch(dev: DeviceInfo, fullOnly: Boolean): SourceOutcome
}

/** Asks the first group of sources together and keeps the newest package; later groups only run when the earlier ones found nothing. */
class SourceChain(private val groups: List<List<OtaSource>>, private val links: LinkResolver) {
    /** [only] limits the check to one source, used to refresh a link from the same server that gave the package. */
    suspend fun check(dev: DeviceInfo, fullOnly: Boolean, only: SourceType? = null): CheckResult {
        val support = dev.otaSupport
        if (!support.supported) return CheckResult.Failed(listOf(support.message)) // no OTA source for this device: nothing is sent
        val notes = mutableListOf<String>()
        var sawNoUpdate = false
        for (group in groups) {
            val active = group.filter { only == null || it.type == only }
            val took = java.util.concurrent.ConcurrentHashMap<SourceType, Long>()
            suspend fun ask(s: OtaSource): Pair<OtaSource, SourceOutcome> {
                val t0 = System.nanoTime()
                // A stalled server only loses its own answer; the others still count.
                return s to (withTimeoutOrNull(SOURCE_TIMEOUT_MS) {
                    runCatching { s.fetch(dev, fullOnly) }
                        .getOrElse { SourceOutcome.Error("${it.javaClass.simpleName}: ${it.message}") }
                } ?: SourceOutcome.Error("timed out")).also { took[s.type] = (System.nanoTime() - t0) / 1_000_000 }
            }
            // Own Job, so an early answer can be returned without waiting for requests still running.
            val scope = CoroutineScope(currentCoroutineContext() + Job())
            val outs = try {
                val results = Channel<Pair<OtaSource, SourceOutcome>>(Channel.UNLIMITED)
                active.forEach { s -> scope.launch { results.send(ask(s)) } }
                val got = mutableListOf<Pair<OtaSource, SourceOutcome>>()
                var deadline = 0L
                // All sources run together. Once one has a usable package, the others get a short grace window to say
                // whether they hold something newer, so the newest version wins and a slow server never holds the result back.
                while (got.size < active.size) {
                    val r = if (deadline == 0L) results.receive()
                    else withTimeoutOrNull((deadline - System.nanoTime()) / 1_000_000) { results.receive() } ?: break
                    got += r
                    val ok = (r.second as? SourceOutcome.Found)?.pkg?.let { RegionGuard.verify(dev, it) !is RegionGuard.Verdict.Mismatch } == true
                    if (ok && deadline == 0L) deadline = System.nanoTime() + GRACE_MS * 1_000_000
                }
                active.filter { s -> got.none { it.first === s } }.forEach { notes += "${it.type.label}: no answer within ${GRACE_MS / 1000} s, skipped" }
                got.toList()
            } finally {
                scope.cancel()
            }
            var best: OtaPackage? = null
            val found = mutableListOf<OtaPackage>()
            for ((s, _) in outs) { notes += "${s.type.label}: took ${took[s.type] ?: 0} ms" }
            for ((s, out) in outs) when (out) {
                is SourceOutcome.Found -> when (val v = RegionGuard.verify(dev, out.pkg)) {
                    is RegionGuard.Verdict.Mismatch -> {
                        // The source answered, but with a package for another model/region build: never show it.
                        sawNoUpdate = true
                        notes += "${s.type.label}: rejected a package for ${v.found}, this device is ${v.expected}"
                    }
                    else -> {
                        notes += "${s.type.label}: found ${out.pkg.version}"
                        if (v is RegionGuard.Verdict.Unverifiable) notes += "${s.type.label}: package model couldn't be verified"
                        found += out.pkg
                        val b = best
                        // Newest version wins. Same version from several servers: the better-ranked source wins (OnePlus before backup),
                        // whichever answered first. Answers arrive in speed order, so arrival order must not decide a tie.
                        val newer = b != null && isNewerVersion(out.pkg.cmpVersion(), b.cmpVersion())
                        val sameButOfficial = b != null && !newer && !isNewerVersion(b.cmpVersion(), out.pkg.cmpVersion()) &&
                            out.pkg.source.rank() < b.source.rank()
                        if (b == null || newer || sameButOfficial) best = out.pkg
                    }
                }
                is SourceOutcome.NoUpdate -> { sawNoUpdate = true; notes += "${s.type.label}: ${out.message}" }
                is SourceOutcome.Error -> notes += "${s.type.label}: ${out.message}"
            }
            best?.let { b ->
                val same = found.filter { it !== b && !isNewerVersion(it.cmpVersion(), b.cmpVersion()) && !isNewerVersion(b.cmpVersion(), it.cmpVersion()) }
                val merged = b.copy(
                    changelog = b.changelog ?: same.firstNotNullOfOrNull { it.changelog },
                    securityPatch = b.securityPatch ?: same.firstNotNullOfOrNull { it.securityPatch },
                )
                return CheckResult.Found(withRealName(merged), notes)
            }
        }
        return if (sawNoUpdate) CheckResult.NoPackage(notes) else CheckResult.Failed(notes)
    }

    private suspend fun withRealName(pkg: OtaPackage): OtaPackage {
        if (!pkg.url.contains("/downloadCheck", ignoreCase = true)) return pkg
        val name = links.fileName(pkg.url) ?: return pkg
        return pkg.copy(fileName = name)
    }
}

/** Lower = preferred when two sources report the same version. */
private fun SourceType.rank() = when (this) {
    SourceType.OPLUS_DIRECT, SourceType.OPPO_DIRECT, SourceType.REALME_DIRECT -> 0
    SourceType.OPLUS_EARLY, SourceType.OPPO_EARLY, SourceType.REALME_EARLY -> 1
    SourceType.OXYGEN_UPDATER, SourceType.OPPO_BACKUP, SourceType.REALME_BACKUP -> 2
    else -> 3
}

private fun OtaPackage.cmpVersion() = version.takeIf { it.any(Char::isDigit) } ?: otaVersion.orEmpty()

private const val GRACE_MS = 15_000L // after the first usable package, how long the other sources may still answer with a newer one (= the 15 s per-request cap, so every request in flight has answered or timed out)
private const val SOURCE_TIMEOUT_MS = 70_000L // above the worst case of the per-request limits (ServiceLocator.apiHttp)
