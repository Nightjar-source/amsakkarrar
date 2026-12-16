package com.karrar.amsakiah.ui.sky.states

import com.karrar.amsakiah.ui.sky.SkyPhaseSpec

/** شروق — توهج ذهبي/برتقالي عند الأفق. */
object SunriseSky {
    val spec = SkyPhaseSpec(
        id = "sunrise",
        label = "شروق",
        topArgb = 0xFF12203A,
        bottomArgb = 0xFFB46A4A,
        starVisibility = 0.35f,
        glowArgb = 0xFFFFB86B,
        glowAlpha = 0.30f
    )
}
