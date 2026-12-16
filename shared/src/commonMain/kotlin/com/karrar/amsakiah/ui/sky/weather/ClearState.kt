package com.karrar.amsakiah.ui.sky.weather

import com.karrar.amsakiah.ui.sky.WeatherFamily
import com.karrar.amsakiah.ui.sky.WeatherStateSpec

/** صحو (WMO 0) — بلا طبقة طقس متحركة. */
object ClearState {
    val spec = WeatherStateSpec(
        id = "clear",
        family = WeatherFamily.CLEAR,
        label = "صحو",
        hasClouds = false,
        hasRain = false,
        hasSnow = false,
        intensity = 0f,
        frameIntervalMs = 0,
        tintArgb = 0x00000000,
        tintAlpha = 0f,
        cycleMs = 0
    )
}
