package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** غائم جزئيًا/كليًا (WMO 1..48 عدا الضباب) — غيوم تنجرف بدورة 85 ثانية. */
object CloudyState {
    val spec = WeatherStateSpec(
        id = "cloudy",
        family = WeatherFamily.CLOUDY,
        label = "غائم",
        hasClouds = true,
        hasRain = false,
        hasSnow = false,
        intensity = 0f,
        frameIntervalMs = 21250,
        tintArgb = 0xFF1A2233,
        tintAlpha = 0.35f,
        cycleMs = 85_000
    )
}
