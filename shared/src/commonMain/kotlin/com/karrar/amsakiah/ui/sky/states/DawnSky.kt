package com.karrar.amsakiah.ui.sky.states

import com.karrar.amsakiah.ui.sky.SkyPhaseSpec

/** فجر/شفق صباحي — زرقة داكنة مع توهج بنفسجي خفيف. */
object DawnSky {
    val spec = SkyPhaseSpec(
        id = "dawn",
        label = "فجر",
        topArgb = 0xFF0B1026,
        bottomArgb = 0xFF2A2347,
        starVisibility = 0.75f,
        glowArgb = 0xFF7C5CBF,
        glowAlpha = 0.18f
    )
}
