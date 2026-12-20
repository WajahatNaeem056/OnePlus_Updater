package com.wajahatnaeem.oneplusupdater.data

import org.junit.Assert.assertEquals
import com.wajahatnaeem.oneplusupdater.device.DeviceInfo
import org.junit.Assert.assertNull
import org.junit.Test

class OppoRegionsTest {
    @Test fun knownRegions_haveTagAndGateway() {
        val sg = OppoRegions.of("sg")!!
        assertEquals("NV2C", sg.tag)
        assertEquals(0, sg.gateway) // SG, RU, TR, TH, GL share the sg host
        assertEquals(0, OppoRegions.of("RU")!!.gateway)
        assertEquals(0, OppoRegions.of("TH")!!.gateway)
        assertEquals(3, OppoRegions.of("EU")!!.gateway)
        assertEquals(1, OppoRegions.of("CN")!!.gateway)
        assertEquals(2, OppoRegions.of("IN")!!.gateway)
    }

    @Test fun undocumentedRegion_asksSgThenEu_withOwnTag() {
        val vn = OppoRegions.of("VN")!!
        assertEquals(listOf(0, 3), vn.gateways)
        assertEquals("NV3C", vn.tag)
        assertEquals(false, vn.documented)
        assertEquals(true, OppoRegions.of("SG")!!.documented)
    }

    @Test fun unknownRegion_isNotGuessed() {
        assertNull(OppoRegions.of("JP"))
        assertEquals("", OppoRegions.of("APC")!!.tag) // listed, but no tag: backup server only, never guessed
    }

    @Test fun phoneCarrierTag_mapsBackToItsRegion() {
        assertEquals("SG", OppoRegions.codeOfTag("00101100")) // NV2C
        assertEquals("EU", OppoRegions.codeOfTag("NV44"))
        assertNull(OppoRegions.codeOfTag(""))
        assertNull(OppoRegions.codeOfTag("00000000"))
    }

    private fun oppo(model: String, region: String, product: String = model) = DeviceInfo(
        manufacturer = "OPPO", model = model, product = product, marketName = "", otaVersion = "", androidRelease = "",
        osVersion = "", fingerprint = "", regionId = 0, brand = "OPPO", regionLabel = region,
    )

    @Test fun backupProductName_isModelPlusRegionSuffix() {
        assertEquals(setOf("cph2781eea"), RegionGuard.oppoProductNames(oppo("CPH2781", "EU")))
        assertEquals(setOf("cph2781id"), RegionGuard.oppoProductNames(oppo("CPH2781", "ID")))
        assertEquals(setOf("cph2781in"), RegionGuard.oppoProductNames(oppo("CPH2781", "in")))
        // phone that already reports a suffixed product name and no region code
        assertEquals(setOf("cph2781ph"), RegionGuard.oppoProductNames(oppo("CPH2781", "", "CPH2781PH")))
        // bare model with no region: never matched, so no region can be mixed up
        assertEquals(emptySet<String>(), RegionGuard.oppoProductNames(oppo("CPH2781", "")))
    }
}
