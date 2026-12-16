package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** مطر (WMO 58..67) — قطرات متزامنة مع الودجت بدورة 650ms. */
object RainState {
    val spec = WeatherStateSpec(
        id = "rain",
        family = WeatherFamily.RAIN,
        label = "مطر",
        hasClouds = true,
        hasRain = true,
        hasSnow = false,
        intensity = 0.7f,
        frameIntervalMs = 162,
        tintArgb = 0xFF0B1A2E,
        tintAlpha = 0.55f,
        cycleMs = 650
    )
}
