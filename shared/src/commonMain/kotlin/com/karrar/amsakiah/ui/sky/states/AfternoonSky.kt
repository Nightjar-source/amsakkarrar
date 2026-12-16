package com.karrar.amsakiah.ui.sky.states

import com.karrar.amsakiah.ui.sky.SkyPhaseSpec

/** عصر — دفء خفيف يميل نحو البرتقالي. */
object AfternoonSky {
    val spec = SkyPhaseSpec(
        id = "afternoon",
        label = "عصر",
        topArgb = 0xFF1A3A5C,
        bottomArgb = 0xFFD39A6A,
        starVisibility = 0f,
        glowArgb = 0xFFFFC98A,
        glowAlpha = 0.22f
    )
}
