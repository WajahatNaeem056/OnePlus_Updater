package com.wajahatnaeem.oneplusupdater.data

/**
 * Region table for OPPO phones: the region label, its carrier tag (NV id) and the gateway that serves it.
 * Gateway ids are the same as [OplusServers]: 0 Global, 1 China, 2 India, 3 Europe.
 * A region that is not listed here is never queried and never guessed.
 */
internal object OppoRegions {
    class Info(val label: String, val tag: String, val gateway: Int)

    private val all = listOf(
        Info("Global", "NVA7", 0) to "GLO",
        Info("China", "NV97", 1) to "CN",
        Info("India", "NV1B", 2) to "IN",
        Info("Europe", "NV44", 3) to "EU",
        Info("Vietnam", "NV3C", 3) to "VN",
        Info("Turkey", "NV51", 0) to "TR",
        Info("Russia", "NV37", 3) to "RU",
        Info("Middle East & Africa", "NVA6", 3) to "MEA",
        Info("Saudi Arabia", "NV83", 3) to "SA",
        Info("Singapore", "NV2C", 3) to "SG",
        Info("Thailand", "NV39", 3) to "TH",
        Info("Latin America", "NV9A", 3) to "LATAM",
        Info("Brazil", "NV9E", 0) to "BR",
        Info("Taiwan", "NV1A", 3) to "TW",
        Info("Malaysia", "NV38", 3) to "MY",
        Info("Indonesia", "NV33", 3) to "ID",
        Info("Kazakhstan", "NV5A", 3) to "KZ",
        Info("Oceania", "NVA5", 3) to "OCA",
        Info("Philippines", "NV3D", 3) to "PH",
        Info("Sri Lanka", "NV60", 3) to "LK",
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
