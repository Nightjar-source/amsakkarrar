package com.karrar.amsakiah.ui.sky.states

import com.karrar.amsakiah.ui.sky.SkyPhaseSpec

/** غروب — أحمر/برتقالي عند الأفق ونجوم خافتة تبدأ. */
object SunsetSky {
    val spec = SkyPhaseSpec(
        id = "sunset",
        label = "غروب",
        topArgb = 0xFF1B1838,
        bottomArgb = 0xFFC2563E,
        starVisibility = 0.30f,
        glowArgb = 0xFFFF8A5B,
        glowAlpha = 0.32f
    )
}
