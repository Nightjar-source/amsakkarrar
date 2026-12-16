package com.karrar.amsakiah.ui.sky.states

import com.karrar.amsakiah.ui.sky.SkyPhaseSpec

/** شفق مسائي — بنفسجي داكن ونجوم تتكاثر. */
object DuskSky {
    val spec = SkyPhaseSpec(
        id = "dusk",
        label = "شفق",
        topArgb = 0xFF0A0E24,
        bottomArgb = 0xFF3A2A5C,
        starVisibility = 0.65f,
        glowArgb = 0xFF9A6BD6,
        glowAlpha = 0.20f
    )
}
