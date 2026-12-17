package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** غائم جزئياً (WMO 1..2) — سحاب خفيف مع شمس/قمر يظهر خلفه. */
object PartlyCloudyState {
    val spec = WeatherStateSpec(
        id = "partly_cloudy",
        family = WeatherFamily.PARTLY_CLOUDY,
        label = "غائم جزئياً",
        hasClouds = true,
        hasRain = false,
        hasSnow = false,
        intensity = 0.25f,
        frameIntervalMs = 21250,
        tintArgb = 0xFF1E293B,
        tintAlpha = 0.22f,
        cycleMs = 85_000
    )
}
