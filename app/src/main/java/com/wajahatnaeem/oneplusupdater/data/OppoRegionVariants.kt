package com.wajahatnaeem.oneplusupdater.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File

/**
 * OPPO phones are sold per region (CPH2695EEA = EU, CPH2695IN, CPH2695MY...), there is no "Global" build.
 * A catalog device listed as GLO is split into the real regions that the backup server lists for its model number,
 * so each one is asked on its own gateway with its own tag. Regions without a carrier tag are left out. Without
 * the list (offline, no cache) the device stays as GLO and is asked on every region instead.
 */
internal object OppoRegionVariants {
    private const val URL = "https://oxygenupdater.com/api/v2.10/devices/enabled"

    fun enrich(devices: List<CatalogDevice>, http: OkHttpClient, cache: File): List<CatalogDevice> {
        val products = load(http, cache)
        return if (products.isEmpty()) devices else devices.map { expand(it, products) }
    }

    internal fun expand(d: CatalogDevice, products: Set<String>): CatalogDevice {
        val extra = mutableListOf<CatalogVariant>()
        for (v in d.variants) {
            if (!v.region.equals("GLO", true)) continue
            val model = v.productModel.uppercase()
            for (p in products) {
                if (p.length <= model.length || !p.startsWith(model)) continue
                val code = regionOf(p.removePrefix(model)) ?: continue
                extra += CatalogVariant(
                    region = code, productModel = v.productModel, productName = p,
                    letter = v.letter, reqMode = v.reqMode, brand = v.brand,
                )
            }
        }
        if (extra.isEmpty()) return d
        val keep = d.variants.filter { !it.region.equals("GLO", true) }
        return CatalogDevice(d.name, d.android, (keep + extra).distinctBy { it.region.uppercase() })
    }

    private fun regionOf(suffix: String): String? {
        val code = if (suffix == "EEA") "EU" else suffix
        return code.takeIf { c -> c.all { it.isLetter() } && c != "CN" && c != "GLO" && OppoRegions.of(c) != null }
    }

    private fun load(http: OkHttpClient, cache: File): Set<String> {
        val fresh = runCatching {
            val req = Request.Builder().url(URL).header("User-Agent", "Oxygen_updater_7.1.0").build()
            http.newCall(req).execute().use { r ->
                if (!r.isSuccessful) error("HTTP ${r.code}")
                r.body!!.string()
            }
        }.mapCatching { text ->
            val arr = JSONArray(text)
            val out = sortedSetOf<String>()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.optString("product_names").orEmpty().split(',')
                    .map { it.trim().uppercase() }.filter { it.isNotEmpty() }.forEach { out += it }
            }
            cache.writeText(out.joinToString("\n"))
            out.toSet()
        }.getOrNull()
        return fresh ?: runCatching { cache.readLines().filter { it.isNotBlank() }.toSet() }.getOrDefault(emptySet())
    }
}
