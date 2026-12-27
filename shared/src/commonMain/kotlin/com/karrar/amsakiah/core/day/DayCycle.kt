package com.karrar.amsakiah.core.day

import com.karrar.amsakiah.core.state.PrayerCalculator
import kotlin.math.roundToInt

/**
 * **المصدر الواحد لدورة اليوم الشرعي** (منطق نقي بلا Compose):
 *
 * - اليوم الشرعي **يبدأ عند الفجر** (أو الإمساك في رمضان) لا عند منتصف الليل ولا عند الشروق.
 * - مسار النهار: `فجر → مغرب` (نسبة 0..1) — لذلك بعد الفجر يبدأ المسار من البداية
 *   ولا يبقى «عالقًا» في نهاية مسار الليل، وعند الشروق **لا توجد أي قفزة** لأن الشروق
 *   مجرد علامة داخل النهار وليس بداية له.
 * - مسار الليل: `مغرب → فجر الغد` (نسبة 0..1).
 * - [sunMix]: 0 = قمر، 1 = شمس، وبينهما مزج سلس خلال فترة انتظار الشروق
 *   (فجر → شروق) وخلال الشفق بعد المغرب (مغرب → مغرب + 40د) — فتتبدّل الأيقونة
 *   تدريجيًا ولا تتبادل الشمس والقمر فجأة.
 */
data class DayCycle(
    /** نسبة التقدّم على مسار الفترة الحالية (نهار: فجر→مغرب، ليل: مغرب→فجر الغد). */
    val progress: Float,
    /** 0 = قمر، 1 = شمس (مزج متصل بينهما). */
    val sunMix: Float,
    /** هل نحن في النهار الشرعي (فجر .. مغرب)؟ */
    val isDaytime: Boolean,
    /** بين الفجر والشروق: اليوم بدأ والمسار بدأ من الصفر بانتظار الشروق. */
    val waitingSunrise: Boolean,
    val startLabel: String,
    val startHour: Double,
    val endLabel: String,
    val endHour: Double,
    val badge: String?
)

/** ساعات عشرية ⇒ ثوانٍ من منتصف الليل. */
fun secondsOf(hour: Double): Int = (hour * 3600.0).roundToInt()

private fun normSecond(sec: Int): Int = ((sec % 86_400) + 86_400) % 86_400

/** Smoothstep: انتقال ناعم من 0 إلى 1 (مشتقة صفرية عند الطرفين). */
private fun smooth(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/**
 * دورة اليوم عند [nowSeconds] اعتمادًا على أوقات اليوم والغد (نفس أوقات `PrayerSchedule`).
 */
fun dayCycleAt(
    nowSeconds: Int,
    todayTimes: Map<String, Double>,
    tomorrowTimes: Map<String, Double> = emptyMap(),
    isShia: Boolean = true,
    use24Hour: Boolean = false
): DayCycle {
    val fajr = todayTimes["fajr"] ?: 5.0
    val sunrise = todayTimes["sunrise"] ?: 6.5
    val maghrib = todayTimes["maghrib"] ?: todayTimes["sunset"] ?: 18.25
    val sunset = todayTimes["sunset"] ?: maghrib
    val tomorrowFajr = tomorrowTimes["fajr"] ?: fajr

    val now = normSecond(nowSeconds)
    val fajrSec = normSecond(secondsOf(fajr))
    val sunriseSec = normSecond(secondsOf(sunrise))
    val maghribSec = normSecond(secondsOf(maghrib))
    val sunsetSec = normSecond(secondsOf(sunset))
    val tomorrowFajrSec = normSecond(secondsOf(tomorrowFajr))

    fun timeText(hour: Double): String = PrayerCalculator.formatHour(hour, use24Hour).first

    val dayLen = ((maghribSec - fajrSec + 86_400) % 86_400).coerceAtLeast(1)
    val sunriseSpan = ((sunriseSec - fajrSec + 86_400) % 86_400).coerceAtLeast(1)

    return when {
        // ---- الليل: من المغرب إلى فجر الغد (أو من فجر اليوم لما قبل الفجر) ----
        now >= maghribSec || now < fajrSec -> {
            val isAfterMaghrib = now >= maghribSec
            val endFajrSec = if (isAfterMaghrib) tomorrowFajrSec else fajrSec
            val span = if (isAfterMaghrib) {
                (86_400 - maghribSec) + tomorrowFajrSec
            } else {
                (86_400 - maghribSec) + fajrSec
            }.coerceAtLeast(1)
            val elapsed = if (isAfterMaghrib) now - maghribSec else now + (86_400 - maghribSec)
            // الشفق بعد المغرب: الشمس تخبو تدريجيًا خلال 40 دقيقة ثم يبقى القمر.
            val duskSpan = 40 * 60
            val sinceMaghrib = if (isAfterMaghrib) now - maghribSec else Int.MAX_VALUE
            val sunMix = if (isAfterMaghrib && sinceMaghrib < duskSpan) {
                1f - smooth(sinceMaghrib / duskSpan.toFloat())
            } else 0f
            DayCycle(
                progress = (elapsed.toFloat() / span.toFloat()).coerceIn(0f, 1f),
                sunMix = sunMix,
                isDaytime = false,
                waitingSunrise = false,
                startLabel = "المغرب",
                startHour = maghrib,
                endLabel = "الفجر",
                endHour = if (isAfterMaghrib) tomorrowFajr else fajr,
                badge = null
            )
        }

        // ---- فجر .. شروق: اليوم الجديد بدأ من الصفر، والقمر يبهت والشمس تشرق تدريجيًا ----
        now < sunriseSec -> {
            val elapsed = ((now - fajrSec + 86_400) % 86_400).toFloat()
            val sunriseElapsed = ((now - fajrSec + 86_400) % 86_400).coerceAtMost(sunriseSpan)
            DayCycle(
                progress = (elapsed / dayLen.toFloat()).coerceIn(0f, 1f),
                sunMix = smooth(sunriseElapsed / sunriseSpan.toFloat()),
                isDaytime = true,
                waitingSunrise = true,
                startLabel = "الفجر",
                startHour = fajr,
                endLabel = "المغرب",
                endHour = maghrib,
                badge = "حلّ الفجر (${timeText(fajr)}) • بانتظار الشروق"
            )
        }

        // ---- شروق .. مغرب: نهار واحد متصل (فجر → مغرب) بلا قفزة عند الشروق ----
        else -> {
            val elapsed = ((now - fajrSec + 86_400) % 86_400).toFloat()
            val rednessWindow = now >= sunsetSec && sunsetSec < maghribSec - 60
            DayCycle(
                progress = (elapsed / dayLen.toFloat()).coerceIn(0f, 1f),
                sunMix = 1f,
                isDaytime = true,
                waitingSunrise = false,
                startLabel = "الفجر",
                startHour = fajr,
                endLabel = "المغرب",
                endHour = maghrib,
                badge = if (rednessWindow) {
                    "تم الغروب (${timeText(sunset)}) • ذهاب الحمرة المشرقية للمغرب"
                } else null
            )
        }
    }
}

/** حدود اليوم المشتقّة من الأوقات (للاستخدام في السماء/الأعمال/الودجت). */
data class DayBounds(
    val fajrSec: Int,
    val sunriseSec: Int,
    val maghribSec: Int,
    val sunsetSec: Int
)

fun dayBounds(times: Map<String, Double>): DayBounds = DayBounds(
    fajrSec = normSecond(secondsOf(times["fajr"] ?: 5.0)),
    sunriseSec = normSecond(secondsOf(times["sunrise"] ?: 6.5)),
    maghribSec = normSecond(secondsOf(times["maghrib"] ?: times["sunset"] ?: 18.25)),
    sunsetSec = normSecond(secondsOf(times["sunset"] ?: times["maghrib"] ?: 18.25))
)

/** هل نحن في الإطار الزمني لليوم الشرعي الجديد (بعد الفجر)؟ */
fun isAfterReligiousDayStart(nowSeconds: Int, times: Map<String, Double>): Boolean =
    normSecond(nowSeconds) >= dayBounds(times).fajrSec

/** ليلة شرعية (بعد المغرب) — بمعزل عن منتصف الليل. */
fun isReligiousNight(nowSeconds: Int, times: Map<String, Double>): Boolean {
    val b = dayBounds(times)
    val now = normSecond(nowSeconds)
    return now >= b.maghribSec || now < b.fajrSec
}
