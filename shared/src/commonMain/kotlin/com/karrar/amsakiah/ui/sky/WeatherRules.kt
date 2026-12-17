package com.karrar.amsakiah.ui.sky

import com.karrar.amsakiah.ui.sky.weather.ClearState
import com.karrar.amsakiah.ui.sky.weather.CloudyState
import com.karrar.amsakiah.ui.sky.weather.DrizzleState
import com.karrar.amsakiah.ui.sky.weather.FogState
import com.karrar.amsakiah.ui.sky.weather.HailState
import com.karrar.amsakiah.ui.sky.weather.HeavyRainState
import com.karrar.amsakiah.ui.sky.weather.PartlyCloudyState
import com.karrar.amsakiah.ui.sky.weather.RainState
import com.karrar.amsakiah.ui.sky.weather.SnowState
import com.karrar.amsakiah.ui.sky.weather.ThunderState

/**
 * قاعدة قواعد الطقس الوحيدة: رمز WMO ⇒ [WeatherStateSpec].
 *
 * تُستخدم في Compose (WeatherEffects/Splash) وفي أندرويد (ArcBackground/الودجت)
 * وفي الإشعارات، فتظهر الحالة نفسها بالسرعة والاتجاه والمسحة نفسها في كل مكان.
 */
object WeatherRules {
    fun specFor(code: Int?): WeatherStateSpec {
        if (code == null || code < 0) return ClearState.spec
        return when (code) {
            0 -> ClearState.spec
            1, 2 -> PartlyCloudyState.spec
            3 -> CloudyState.spec
            45, 48 -> FogState.spec
            in 4..44 -> CloudyState.spec
            in 51..57 -> DrizzleState.spec
            in 58..67 -> RainState.spec
            in 71..77, 85, 86 -> SnowState.spec
            in 80..82 -> HeavyRainState.spec
            in 83..84 -> RainState.spec
            in 87..90 -> SnowState.spec
            in 91..94 -> HeavyRainState.spec
            95 -> ThunderState.spec
            96, 99 -> HailState.spec
            else -> if (code >= 95) ThunderState.spec else ClearState.spec
        }
    }

    /** مسحة السبلاش/الطبقات على شكل ARGB بلا ألفا مضروبة. */
    fun tintColor(code: Int?): Long = specFor(code).tintArgb

    fun tintAlpha(code: Int?): Float = specFor(code).tintAlpha

    /** فاصل تبديل إطارات الطقس في الودجت (ms) — مصدر واحد يطابق سرعة شاشة القوس. */
    fun widgetFrameIntervalMs(code: Int?): Long {
        val spec = specFor(code)
        return if (spec.isActive) spec.frameIntervalMs.toLong().coerceAtLeast(1L) else 650L
    }
}
