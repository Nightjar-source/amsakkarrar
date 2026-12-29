package com.karrar.amsakiah.core.day

import com.karrar.amsakiah.core.settings.AppSettings
import com.karrar.amsakiah.core.state.PrayerCalculator
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * **اللقطة الموحّدة لليوم** — كل من: اليوم، القوس، مسار الصلوات، الطور،
 * السماء (الشاشة/الودجت/الإشعار)، أعمال اليوم، يجب أن تقرأ من هذه اللقطة
 * بدل حساب `isNight`/`isDay`/البداية والنهاية كلٌّ بمفرده.
 *
 * تعتمد حرفيًا على نفس أوقات `PrayerSchedule` (نفس طريقة الحساب والمنطقة
 * والتوقيت الصيفي والتعديلات) وعلى [dayCycleAt] لتعريف حدود اليوم.
 */
data class UnifiedDay(
    /** التاريخ الميلادي المحلي للحظة. */
    val localDate: LocalDate,
    /** تاريخ اليوم الشرعي للأعمال: ينتقل عند الفجر لا عند منتصف الليل. */
    val deedsDate: LocalDate,
    /** ثواني اليوم المحلية (0..86399). */
    val nowSeconds: Int,
    /** أوقات النهار الحالي (ساعات عشرية) — نفس مصدر PrayerSchedule. */
    val times: Map<String, Double>,
    /** أوقات الغد (ساعات عشرية). */
    val tomorrowTimes: Map<String, Double>,
    /** دورة اليوم الموحّدة (النسبة، مزج الشمس/القمر، بداية ونهاية المسار). */
    val cycle: DayCycle
) {
    /** هل نحن في الليل الشرعي (مغرب .. فجر)؟ */
    val isReligiousNight: Boolean get() = !cycle.isDaytime

    /** هل السماء ليلية بصريًا (قبل الشروق أو بعد المغرب) — للنجوم والطقس فقط. */
    val isSkyNight: Boolean get() = !cycle.isDaytime || cycle.waitingSunrise
}

object UnifiedDayModel {

    /** يبني اللقطة من أوقات محسوبة مسبقًا (بدون أي حساب فلكي إضافي). */
    fun build(
        nowEpochMs: Long,
        settings: AppSettings,
        times: Map<String, Double>,
        tomorrowTimes: Map<String, Double>,
        nowOverride: Instant? = null
    ): UnifiedDay {
        val instant = nowOverride ?: Instant.fromEpochMilliseconds(nowEpochMs)
        val zone = PrayerCalculator.zoneOf(settings, instant.toEpochMilliseconds())
        val ldt = instant.toLocalDateTime(zone)
        val date = ldt.date
        val nowSeconds = PrayerCalculator.secondsOfDay(ldt)
        val isShia = PrayerCalculator.methodFor(settings.methodCode).isShia
        val cycle = dayCycleAt(
            nowSeconds = nowSeconds,
            todayTimes = times,
            tomorrowTimes = tomorrowTimes,
            isShia = isShia,
            use24Hour = settings.use24Hour
        )
        val fajrSec = dayBounds(times).fajrSec
        val deedsDate = if (nowSeconds < fajrSec) date.plus(DatePeriod(days = -1)) else date
        return UnifiedDay(
            localDate = date,
            deedsDate = deedsDate,
            nowSeconds = nowSeconds,
            times = times,
            tomorrowTimes = tomorrowTimes,
            cycle = cycle
        )
    }

    /** يبني اللقطة محسوبًا أوقاتها من `PrayerCalculator` (نفس مصدر PrayerSchedule). */
    fun snapshot(nowEpochMs: Long, settings: AppSettings, nowOverride: Instant? = null): UnifiedDay {
        val instant = nowOverride ?: Instant.fromEpochMilliseconds(nowEpochMs)
        val zone = PrayerCalculator.zoneOf(settings, instant.toEpochMilliseconds())
        val date = instant.toLocalDateTime(zone).date
        val times = PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, date), settings)
        val tomorrowTimes = PrayerCalculator.adjustedTimes(
            PrayerCalculator.timesFor(settings, date.plus(DatePeriod(days = 1))),
            settings
        )
        return build(nowEpochMs, settings, times, tomorrowTimes, nowOverride)
    }
}
