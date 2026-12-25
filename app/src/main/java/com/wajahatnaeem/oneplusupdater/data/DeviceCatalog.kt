package com.wajahatnaeem.oneplusupdater.data

import com.wajahatnaeem.oneplusupdater.device.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One region build of a device (e.g. 13R / EU / CPH2645EEA). */
data class CatalogVariant(val region: String, val productModel: String, val productName: String?, val letter: String, val reqMode: String = "manual",
    /** Another device entry in the list claims this same model/product, so its region can't be trusted: never queried. */
    val conflict: Boolean = false,
    /** "OnePlus" (default) or "OPPO". OPPO builds use [OppoRegions]; OnePlus keeps its own region rules below. */
    val brand: String = "OnePlus",
) {
    val isOnePlusBrand: Boolean get() = brand.equals("OnePlus", true)
    val isRealmeBrand: Boolean get() = brand.equals("Realme", true)
    val isChina: Boolean get() = region.equals("CN", true) || region.startsWith("Genshin", true)
    val regionId: Int get() = if (isRealmeBrand) (RealmeRegions.of(region)?.gateway ?: -1) else if (!isOnePlusBrand) (OppoRegions.of(region)?.gateway ?: -1) else if (isChina) 1 else when (region.uppercase()) { "IN" -> 2; "EU" -> 3; else -> 0 }
    /** OPPO only: the region code the old-builds catalog uses for this build. Blank for OnePlus. */
    val regionLabel: String get() = if (isOnePlusBrand) "" else region.uppercase()
    /** Short tag shown in the list, e.g. "EU", "IN", "GLO", "CN". */
    val code: String get() = if (region.startsWith("Genshin", true)) "CN Genshin" else region.uppercase()
    /** Model number shown under the name, e.g. CPH2645EEA. */
    val modelShown: String get() = productName ?: productModel
    val label: String get() = if (isRealmeBrand) (RealmeRegions.of(region)?.label ?: region) else if (!isOnePlusBrand) (OppoRegions.of(region)?.label ?: region) else when (region.uppercase()) { "GLO" -> "Global"; "EU" -> "EU"; "IN" -> "India"; "CN" -> "China"; else -> region }

    /** Region tag used in the build string. */
    val nvTag: String get() = when {
        isRealmeBrand -> RealmeRegions.of(region)?.tag.orEmpty()
        !isOnePlusBrand -> OppoRegions.of(region)?.tag.orEmpty()
        region.startsWith("Genshin", true) -> "NV97"
        else -> when (region.uppercase()) { "GLO" -> "NVA7"; "CN" -> "NV97"; "IN" -> "NV1B"; "EU" -> "NV44"; else -> "" }
    }

    /** Same tag as the phones report it in ro.build.oplus_nv_id (8 binary digits, e.g. NV1B -> 00011011). */
    val nvId: String get() = nvTag.removePrefix("NV").toIntOrNull(16)?.let { Integer.toBinaryString(it).padStart(8, '0') }.orEmpty()

    /** An "old" build for catalog devices, so the server answers with the newest. */
    val otaVersion: String get() = "$productModel${nvTag}_11.$letter.01_0001_100001010000"

    fun toDeviceInfo(marketName: String, generation: String = "") = DeviceInfo(
        manufacturer = brand, model = productModel, product = productName ?: productModel,
        marketName = marketName, otaVersion = otaVersion,
        androidRelease = Regex("\\d+").find(generation)?.value.orEmpty(), osVersion = "",
        fingerprint = "", regionId = regionId, reqMode = reqMode, nvId = nvId, probe = true,
        regionLabel = regionLabel,
    )
}

data class CatalogDevice(val name: String, val android: String, val variants: List<CatalogVariant>) {
    val brand: String get() = variants.firstOrNull()?.brand ?: "OnePlus"
}

/**
 * Device list = devices/oneplus.json from this app's own repo, fetched at runtime and cached; a copy ships inside the app as the last fallback.
 * North America (NA) is not supported: NA units use different model numbers than Global, so they are never served as Global.
 */
class DeviceCatalog(
    private val http: OkHttpClient,
    private val url: String = "https://raw.githubusercontent.com/WajahatNaeem056/OnePlus_Updater/main/devices/oneplus.json",
    private val brand: String = "OnePlus",
) {

    suspend fun load(cache: File, bundled: () -> String): Result<List<CatalogDevice>> = withContext(Dispatchers.IO) {
        runCatching {
            val remote = runCatching {
                http.newCall(Request.Builder().url(url).build()).execute().use { r ->
                    if (!r.isSuccessful) error("HTTP ${r.code}")
                    r.body!!.string()
                }
            }.mapCatching { text -> parse(text).also { cache.writeText(text) } }
            val list = remote.getOrNull() ?: runCatching { parse(cache.readText()) }.getOrNull() ?: parse(bundled())
            if (!brand.equals("OPPO", true)) list else OppoRegionVariants.enrich(list, http, File(cache.parentFile, "oppo_products.txt"))
        }
    }

    /**
     * The catalog merges a global phone and its China twin into one name ("OnePlus 13R/Ace 5").
     * Split them: non-China builds go to the first name, China builds to the second.
     */
    private fun split(name: String, android: String, variants: List<CatalogVariant>): List<CatalogDevice> {
        val parts = name.split("/").map { it.trim() }.filter { it.isNotEmpty() }
        if (!brand.equals("OnePlus", true)) return if (variants.isEmpty()) emptyList() else listOf(CatalogDevice(name, android, variants))
        if (parts.size != 2) return if (variants.isEmpty()) emptyList() else listOf(CatalogDevice(name, android, variants))
        val first = parts[0]
        val second = if (parts[1].startsWith("OnePlus", ignoreCase = true)) parts[1] else "OnePlus ${parts[1]}"
        val (cn, other) = variants.partition { it.isChina }
        return listOfNotNull(
            other.takeIf { it.isNotEmpty() }?.let { CatalogDevice(first, android, it) },
            cn.takeIf { it.isNotEmpty() }?.let { CatalogDevice(second, android, it) },
        )
    }

    private fun identity(model: String, productName: String) = "${model.trim()}|${productName.trim()}".uppercase()

    fun parse(text: String): List<CatalogDevice> {
        val arr = JSONArray(text)
        // A model/product identity can belong to exactly one device entry. If two entries claim it the list can't say
        // which is right, so those variants are flagged and refused instead of being served under the wrong device/region.
        val owners = mutableMapOf<String, MutableSet<Int>>()
        for (i in 0 until arr.length()) {
            val vs = arr.optJSONObject(i)?.optJSONArray("variants") ?: continue
            for (j in 0 until vs.length()) {
                val o = vs.optJSONObject(j) ?: continue
                val model = o.optString("productModel")
                if (model.isBlank()) continue
                owners.getOrPut(identity(model, o.optString("productName"))) { mutableSetOf() } += i
            }
        }
        // OPPO also sells one model number under several names; the picked entry carries its own region.
        // Realme sells one model number under several names, each listed on its own. That is only ambiguous when
        // those entries disagree on the region.
        fun regionsOf(entry: Int, key: String): Set<String> {
            val vs = arr.getJSONObject(entry).getJSONArray("variants")
            return (0 until vs.length()).mapNotNull { vs.optJSONObject(it) }
                .filter { identity(it.optString("productModel"), it.optString("productName")) == key }
                .map { it.optString("displayName", "GLO").uppercase() }.toSet()
        }
        val conflicts = owners.filter { (key, entries) ->
            entries.size > 1 && !brand.equals("OPPO", true) && !(brand.equals("Realme", true) && entries.map { regionsOf(it, key) }.toSet().size == 1)
        }.keys
        val out = mutableListOf<CatalogDevice>()
        for (i in 0 until arr.length()) {
            val d = arr.optJSONObject(i) ?: continue
            val variants = mutableListOf<CatalogVariant>()
            val seen = mutableSetOf<String>()
            fun add(o: JSONObject) {
                val model = o.optString("productModel")
                if (model.isBlank()) return
                val region = o.optString("displayName", "GLO")
                // OPPO: a region that is not in the region table has no carrier tag, so it is left out instead of guessed.
                if (brand.equals("OPPO", true) && OppoRegions.of(region) == null) return
                if (brand.equals("Realme", true) && RealmeRegions.of(region) == null) return
                if (!seen.add("$region|$model|${o.optString("productName")}")) return
                variants += CatalogVariant(
                    region = region, productModel = model,
                    productName = o.optString("productName").ifBlank { null },
                    letter = "A",
                    reqMode = o.optString("reqMode").ifBlank { "manual" },
                    conflict = identity(model, o.optString("productName")) in conflicts,
                    brand = brand,
                )
            }
            d.optJSONArray("variants")?.let { v -> for (j in 0 until v.length()) v.optJSONObject(j)?.let(::add) }
            out += split(d.optString("name"), "", variants)
        }
        return out
    }
}
