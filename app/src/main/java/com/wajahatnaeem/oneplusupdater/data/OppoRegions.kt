package com.wajahatnaeem.oneplusupdater.data

/**
 * Region table for OPPO phones: the region label, its carrier tag (NV id) and the gateway(s) that serve it.
 * Gateway ids are the same as [OplusServers]: 0 Global (sg host), 1 China, 2 India, 3 Europe.
 * A region that is not listed here is never queried and never guessed.
 *
 * OTA-Pulse serves SG, RU and TH from the eu host while the CLI binary lists the sg host, so those are asked on both (sg first).
 * Documented gateways (read from the OplusUpdater CLI binary): GL, SG, RU, TR, TH -> sg host; EU -> eu; IN -> in; CN -> cn.
 * For every other region no server is documented, so [gateways] lists the candidates (sg, then eu) that are asked in order
 * with the region's own tag, and [documented] is false.
 */
internal object OppoRegions {
    class Info(val label: String, val tag: String, val gateways: List<Int>, val documented: Boolean = true) {
        /** First (or only) gateway. */
        val gateway: Int get() = gateways.first()
    }

    private val SG_THEN_EU = listOf(0, 3)

    private val all = listOf(
        Info("Global", "NVA7", listOf(0)) to "GLO",
        Info("China", "NV97", listOf(1)) to "CN",
        Info("India", "NV1B", listOf(2)) to "IN",
        Info("Europe", "NV44", listOf(3)) to "EU",
        Info("Vietnam", "NV3C", SG_THEN_EU, documented = false) to "VN",
        Info("Turkey", "NV51", listOf(0)) to "TR",
        Info("Russia", "NV37", SG_THEN_EU) to "RU",
        Info("Middle East & Africa", "NVA6", SG_THEN_EU, documented = false) to "MEA",
        Info("Saudi Arabia", "NV83", SG_THEN_EU, documented = false) to "SA",
        Info("Singapore", "NV2C", SG_THEN_EU) to "SG",
        Info("Thailand", "NV39", SG_THEN_EU) to "TH",
        Info("Latin America", "NV9A", SG_THEN_EU, documented = false) to "LATAM",
        Info("Brazil", "NV9E", SG_THEN_EU, documented = false) to "BR",
        Info("Taiwan", "NV1A", SG_THEN_EU, documented = false) to "TW",
        Info("Malaysia", "NV38", SG_THEN_EU, documented = false) to "MY",
        Info("Indonesia", "NV33", SG_THEN_EU, documented = false) to "ID",
        Info("Kazakhstan", "NV5A", SG_THEN_EU, documented = false) to "KZ",
        Info("Oceania", "NVA5", SG_THEN_EU, documented = false) to "OCA",
        Info("Philippines", "NV3D", SG_THEN_EU, documented = false) to "PH",
        Info("Sri Lanka", "NV60", SG_THEN_EU, documented = false) to "LK",
        // Listed on the backup server but no carrier tag is known: never asked on an official gateway, backup only.
        Info("Asia Pacific", "", listOf(0), documented = false) to "APC",
        Info("Egypt", "", listOf(0), documented = false) to "EG",
        Info("Mexico", "", listOf(0), documented = false) to "MX",
    )

    private val byCode = all.associate { (info, code) -> code to info }

    /** Table entry for a region code such as "SG", or null when the code is not in the table. */
    fun of(code: String): Info? = byCode[code.trim().uppercase()]

    /** Region code of a carrier tag as the phone reports it (NV2C or 00101100), or null. Tags shared by two codes give null. */
    fun codeOfTag(raw: String): String? {
        val id = raw.trim()
        val tag = when {
            id.length == 8 && id.all { it == '0' || it == '1' } -> "NV%02X".format(id.toInt(2))
            id.length == 4 && id.startsWith("NV", ignoreCase = true) -> id.uppercase()
            else -> return null
        }
        val hits = all.filter { it.first.tag == tag }
        return hits.singleOrNull()?.second
    }
}
