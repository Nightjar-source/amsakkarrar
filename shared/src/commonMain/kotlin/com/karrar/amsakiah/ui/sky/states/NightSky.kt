package com.karrar.amsakiah.ui.sky.states

import com.karrar.amsakiah.ui.sky.SkyPhaseSpec

/** ليل — أعمق سماء وأوضح نجوم. */
object NightSky {
    val spec = SkyPhaseSpec(
        id = "night",
        label = "ليل",
        topArgb = 0xFF050713,
        bottomArgb = 0xFF0E1730,
        starVisibility = 1f,
        glowArgb = 0xFF1E293B,
        glowAlpha = 0.12f
    )
}
