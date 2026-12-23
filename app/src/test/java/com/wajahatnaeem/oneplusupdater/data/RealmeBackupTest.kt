package com.wajahatnaeem.oneplusupdater.data

import com.wajahatnaeem.oneplusupdater.device.DeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class RealmeBackupTest {
    private fun realme(model: String, region: String) = DeviceInfo(
        manufacturer = "realme", model = model, product = model, marketName = "", otaVersion = "", androidRelease = "",
        osVersion = "", fingerprint = "", regionId = 0, brand = "realme", regionLabel = region,
    )

    @Test fun productName_isModelPlusRegionSuffix() {
        assertEquals(setOf("rmx5070in"), RegionGuard.oppoProductNames(realme("RMX5070", "IN")))
        assertEquals(setOf("rmx5070eea"), RegionGuard.oppoProductNames(realme("RMX5070", "EU")))
        assertEquals(setOf("rmx5070"), RegionGuard.oppoProductNames(realme("RMX5070", "CN")))
    }
}
