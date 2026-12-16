package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** ضباب (WMO 45/48) — غيوم منخفضة كثيفة بلا هطول. */
object FogState {
    val spec = WeatherStateSpec(
        id = "fog",
        family = WeatherFamily.FOG,
        label = "ضباب",
        hasClouds = true,
        hasRain = false,
        hasSnow = false,
        intensity = 0f,
        frameIntervalMs = 21250,
        tintArgb = 0xFF1C2530,
        tintAlpha = 0.40f,
        cycleMs = 85_000
    )
}
