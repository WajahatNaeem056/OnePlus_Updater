package com.wajahatnaeem.oneplusupdater.data

import org.junit.Assert.assertEquals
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
        assertNull(OppoRegions.of("APC"))
        assertNull(OppoRegions.of("JP"))
        assertNull(OppoRegions.of("MX"))
    }

    @Test fun phoneCarrierTag_mapsBackToItsRegion() {
        assertEquals("SG", OppoRegions.codeOfTag("00101100")) // NV2C
        assertEquals("EU", OppoRegions.codeOfTag("NV44"))
        assertNull(OppoRegions.codeOfTag(""))
        assertNull(OppoRegions.codeOfTag("00000000"))
    }
}
