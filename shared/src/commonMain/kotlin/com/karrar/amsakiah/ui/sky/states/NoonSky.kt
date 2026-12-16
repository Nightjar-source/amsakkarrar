package com.karrar.amsakiah.ui.sky.states

import com.karrar.amsakiah.ui.sky.SkyPhaseSpec

/** ظهيرة — أفتح سماء وأقوى توهج شمسي. */
object NoonSky {
    val spec = SkyPhaseSpec(
        id = "noon",
        label = "ظهيرة",
        topArgb = 0xFF123C6B,
        bottomArgb = 0xFF7FB4DD,
        starVisibility = 0f,
        glowArgb = 0xFFFFF4D6,
        glowAlpha = 0.24f
    )
}
