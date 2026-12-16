package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** ثلج (WMO 71..77، 85/86) — حبيبات بدورة 5500ms (إطار كل 1375ms في الودجت). */
object SnowState {
    val spec = WeatherStateSpec(
        id = "snow",
        family = WeatherFamily.SNOW,
        label = "ثلج",
        hasClouds = true,
        hasRain = false,
        hasSnow = true,
        intensity = 0.8f,
        frameIntervalMs = 1375,
        tintArgb = 0xFF16243A,
        tintAlpha = 0.45f,
        cycleMs = 5_500
    )
}
