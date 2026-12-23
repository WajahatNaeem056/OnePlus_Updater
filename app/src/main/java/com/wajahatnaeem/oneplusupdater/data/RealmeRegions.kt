package com.wajahatnaeem.oneplusupdater.data

/**
 * Region table for realme phones: label, carrier tag (NV id) and gateway. Only the regions in devices/realme.json;
 * any other region is never queried and never guessed. Gateway ids are those of [OplusServers].
 */
internal object RealmeRegions {
    class Info(val label: String, val tag: String, val gateway: Int)

    private val byCode = mapOf(
        "CN" to Info("China", "NV97", 1),
        "IN" to Info("India", "NV1B", 2),
        "EU" to Info("Europe", "NV44", 3),
    )

    fun of(code: String): Info? = byCode[code.trim().uppercase()]

    /** Region code of a carrier tag as the phone reports it (NV1B or 00011011), or null. */
    fun codeOfTag(raw: String): String? {
        val id = raw.trim()
        val tag = when {
            id.length == 8 && id.all { it == '0' || it == '1' } -> "NV%02X".format(id.toInt(2))
            id.length == 4 && id.startsWith("NV", ignoreCase = true) -> id.uppercase()
            else -> return null
        }
        return byCode.entries.firstOrNull { it.value.tag == tag }?.key
    }
}
