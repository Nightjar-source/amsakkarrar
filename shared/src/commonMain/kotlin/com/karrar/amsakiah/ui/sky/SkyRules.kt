package com.karrar.amsakiah.ui.sky

import com.karrar.amsakiah.ui.sky.states.AfternoonSky
import com.karrar.amsakiah.ui.sky.states.DawnSky
import com.karrar.amsakiah.ui.sky.states.DuskSky
import com.karrar.amsakiah.ui.sky.states.MorningSky
import com.karrar.amsakiah.ui.sky.states.NightSky
import com.karrar.amsakiah.ui.sky.states.NoonSky
import com.karrar.amsakiah.ui.sky.states.SunriseSky
import com.karrar.amsakiah.ui.sky.states.SunsetSky

/**
 * قاعدة قواعد السماء: تحوّل الثواني المحلية (أو أوقات الشروق/المغرب الحقيقية)
 * إلى [SkyPhaseSpec] واحدة يتشاركها التطبيق والسبلاش والودجت.
 */
object SkyRules {
    /**
     * @param nowSeconds ثواني اليوم المحلية (0..86399)
     * @param sunriseSec وقت الشروق بالثواني (اختياري — افتراضي 6:00)
     * @param sunsetSec وقت الغروب بالثواني (اختياري — افتراضي 18:00)
     */
    fun phaseFor(
        nowSeconds: Int,
        sunriseSec: Int = 6 * 3600,
        sunsetSec: Int = 18 * 3600
    ): SkyPhaseSpec {
        val s = ((nowSeconds % 86_400) + 86_400) % 86_400
        val rise = sunriseSec.coerceIn(0, 86_399)
        val set = sunsetSec.coerceIn(rise + 1, 86_399)
        val dawnStart = (rise - 3600).coerceAtLeast(0)
        val duskEnd = (set + 5400).coerceAtMost(86_399)
        return when {
            s < dawnStart -> NightSky.spec
            s < rise -> DawnSky.spec
            s < rise + 3600 -> SunriseSky.spec
            s < 11 * 3600 -> MorningSky.spec
            s < 15 * 3600 -> NoonSky.spec
            s < set - 3600 -> AfternoonSky.spec
            s < set -> SunsetSky.spec
            s < duskEnd -> DuskSky.spec
            else -> NightSky.spec
        }
    }

    /** هل الوقت ليل حسب مرحلة السماء (نجوم ظاهرة)؟ */
    fun isNight(nowSeconds: Int, sunriseSec: Int = 6 * 3600, sunsetSec: Int = 18 * 3600): Boolean {
        val p = phaseFor(nowSeconds, sunriseSec, sunsetSec)
        return p.id == "night" || p.id == "dawn" || p.id == "dusk"
    }
}
