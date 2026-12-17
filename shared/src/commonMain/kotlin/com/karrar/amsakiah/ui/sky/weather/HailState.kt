package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** عاصفة برد (WMO 96, 99) — سحاب كثيف مع حبيبات برد وبرق. */
object HailState {
    val spec = WeatherStateSpec(
        id = "hail",
        family = WeatherFamily.HAIL,
        label = "عاصفة برد",
        hasClouds = true,
        hasRain = true,
        hasSnow = false,
        intensity = 0.85f,
        frameIntervalMs = 500,
        tintArgb = 0xFF172554,
        tintAlpha = 0.42f,
        cycleMs = 2_600
    )
}
