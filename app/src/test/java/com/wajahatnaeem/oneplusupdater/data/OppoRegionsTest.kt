package com.wajahatnaeem.oneplusupdater.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OppoRegionsTest {
    @Test fun knownRegions_haveTagAndGateway() {
        val sg = OppoRegions.of("sg")!!
        assertEquals("NV2C", sg.tag)
        assertEquals(3, sg.gateway)
        assertEquals(1, OppoRegions.of("CN")!!.gateway)
        assertEquals(2, OppoRegions.of("IN")!!.gateway)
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
