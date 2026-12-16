package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** رذاذ (WMO 51..57) — مطر خفيف بنفس دورة القطرات (650ms). */
object DrizzleState {
    val spec = WeatherStateSpec(
        id = "drizzle",
        family = WeatherFamily.DRIZZLE,
        label = "رذاذ",
        hasClouds = true,
        hasRain = true,
        hasSnow = false,
        intensity = 0.35f,
        frameIntervalMs = 162,
        tintArgb = 0xFF0B1A2E,
        tintAlpha = 0.45f,
        cycleMs = 650
    )
}
