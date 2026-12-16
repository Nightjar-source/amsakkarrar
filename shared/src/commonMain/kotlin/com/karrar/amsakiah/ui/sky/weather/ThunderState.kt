package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** عاصفة رعدية (WMO 95+) — مطر غزير ومسحة داكنة. */
object ThunderState {
    val spec = WeatherStateSpec(
        id = "thunder",
        family = WeatherFamily.THUNDER,
        label = "عاصفة رعدية",
        hasClouds = true,
        hasRain = true,
        hasSnow = false,
        intensity = 1f,
        frameIntervalMs = 162,
        tintArgb = 0xFF070F1C,
        tintAlpha = 0.65f,
        cycleMs = 650
    )
}
