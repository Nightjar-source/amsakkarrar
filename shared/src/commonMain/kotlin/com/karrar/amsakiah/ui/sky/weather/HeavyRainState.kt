package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** مطر غزير/زخات (WMO 80..82) — نفس دورة القطرات مع مسحة أغمق. */
object HeavyRainState {
    val spec = WeatherStateSpec(
        id = "heavy_rain",
        family = WeatherFamily.HEAVY_RAIN,
        label = "مطر غزير",
        hasClouds = true,
        hasRain = true,
        hasSnow = false,
        intensity = 1f,
        frameIntervalMs = 162,
        tintArgb = 0xFF081320,
        tintAlpha = 0.60f,
        cycleMs = 650
    )
}
