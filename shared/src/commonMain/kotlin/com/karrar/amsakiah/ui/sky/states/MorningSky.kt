package com.karrar.amsakiah.ui.sky.states

import com.karrar.amsakiah.ui.sky.SkyPhaseSpec

/** صباح — سماء زرقاء صافية. */
object MorningSky {
    val spec = SkyPhaseSpec(
        id = "morning",
        label = "صباح",
        topArgb = 0xFF0F2A4A,
        bottomArgb = 0xFF4F86B8,
        starVisibility = 0f,
        glowArgb = 0xFFBFE3FF,
        glowAlpha = 0.18f
    )
}
