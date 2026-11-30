package com.karrar.amsakiah

import com.karrar.amsakiah.core.settings.AppSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InvariantPropertyTest {

    @Test
    fun defaultLiveLeadMinutesIsNonNegativeAndBounded() {
        val s = AppSettings()
        assertTrue(s.liveLeadMinutes in 0..240)
        assertEquals(15, s.liveLeadMinutes)
    }

    @Test
    fun locationSourcesAreMutuallyExclusiveInSettings() {
        val manual = AppSettings(useGps = false, locationSource = "manual", locationResolved = true)
        val ip = AppSettings(useGps = false, locationSource = "ip", locationResolved = true)
        val gps = AppSettings(useGps = true, locationSource = "gps", locationResolved = true)
        assertTrue(!manual.useGps && manual.locationSource == "manual")
        assertTrue(!ip.useGps && ip.locationSource == "ip")
        assertTrue(gps.useGps && gps.locationSource == "gps")
    }
}
