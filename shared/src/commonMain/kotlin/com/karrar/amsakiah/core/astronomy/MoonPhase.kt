package com.karrar.amsakiah.core.astronomy

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * بيانات طور القمر الفلكي الحقيقي عند لحظة معينة.
 *
 * - [phase]: نسبة الطور الاقتراني 0..1 (0 محاق/ولادة، 0.25 تربيع أول،
 *   0.5 بدر، 0.75 تربيع أخير، ~1 محاق).
 * - [illumination]: نسبة القرص المضاء 0..100.
 * - [ageDays]: عمر القمر بالأيام من آخر اقتران (ولادة) محسوبًا بالبحث العكسي.
 * - [isWaxing]: هل القمر متزايد (بعد الولادة وقبل البدر) أم متناقص.
 * - [elongationDeg]: الزاوية الحقيقية بين الشمس والقمر 0..180 درجة.
 * - [illuminationRatio]: نسبة الإضاءة 0..1 الهندسية المستخدمة في الرسم.
 */
data class MoonDetails(
    /** الطور 0..1 — 0 ولادة هلال، 0.5 بدر، ~1 محاق. */
    val phase: Double,
    /** نسبة إضاءة القمر 0..100 — تُعرض في Qibla/Shrines. */
    val illumination: Int,
    /** الاسم العربي للطور. */
    val phaseName: String,
    val ageDays: Double = 0.0,
    val isWaxing: Boolean = true,
    val elongationDeg: Double = 0.0,
    val illuminationRatio: Float = 0f
)

/**
 * محرك طور القمر الفلكي الحقيقي — لا يعتمد على رقم اليوم الهجري إطلاقًا.
 *
 * يعتمد على نظرية مدارية مبسّطة مع الاضطرابات القمرية الرئيسية (Schlyter/Meeus
 * المبسّطة بدقة ~1–2 دقيقة قوسية في خط الطول) لحساب خط طول الشمس والقمر
 * الإكليبتيكيين ومنهما الزاوية الحقيقية بينهما ونسبة الإضاءة وعمر القمر.
 *
 * تُراجع النتائج مع الوقائع المعروفة: محاق 6 يناير 2000، محاق 29 يناير 2025،
 * محاق 17 فبراير 2026 (ولادة رمضان)، بدر 3 مارس 2026.
 */
object MoonPhase {

    /** طول الشهر الاقتراني بالمتوسط (يوم). */
    const val SYNODIC_MONTH_DAYS: Double = 29.530588853

    private const val DEG = PI / 180.0
    private const val RAD = 180.0 / PI
    private const val UNIX_EPOCH_JD = 2440587.5
    private const val DAY_MILLIS = 86_400_000.0

    fun julianDayFromEpochMillis(epochMillis: Long): Double =
        epochMillis / DAY_MILLIS + UNIX_EPOCH_JD

    fun epochMillisFromJulianDay(julianDay: Double): Long =
        ((julianDay - UNIX_EPOCH_JD) * DAY_MILLIS).toLong()

    private fun norm360(angle: Double): Double {
        val n = angle % 360.0
        return if (n < 0.0) n + 360.0 else n
    }

    private data class LunarState(
        /** فرق خط الطول الإكليبتيكي (قمر − شمس) 0..360 درجة. */
        val longitudeDiffDeg: Double,
        /** الزاوية الحقيقية بين الشمس والقمر 0..180 درجة. */
        val elongationDeg: Double
    )

    private fun stateAtJulianDay(julianDay: Double): LunarState {
        // الأيام من 2000 يناير 0.0 (1999-12-31 00:00 UT) — مرجع معادلات شليتر.
        val d = julianDay - 2451543.5

        // ---- الشمس ----
        val w = 282.9404 + 4.70935E-5 * d
        val e = 0.016709 - 1.151E-9 * d
        val meanAnomalySun = norm360(356.0470 + 0.9856002585 * d)
        val eccentricAnomalySun =
            meanAnomalySun + e * RAD * sin(meanAnomalySun * DEG) * (1.0 + e * cos(meanAnomalySun * DEG))
        val xvSun = cos(eccentricAnomalySun * DEG) - e
        val yvSun = sqrt(max(0.0, 1.0 - e * e)) * sin(eccentricAnomalySun * DEG)
        val trueAnomalySun = atan2(yvSun, xvSun) * RAD
        val longitudeSun = norm360(trueAnomalySun + w)

        // ---- القمر (عناصر مدارية مع الاضطرابات الرئيسية) ----
        val node = norm360(125.1228 - 0.0529538083 * d)
        val inclination = 5.1454
        val argumentPerigee = 318.0634 + 0.1643573223 * d
        val semiMajorAxis = 60.2666
        val eccentricityMoon = 0.054900
        val meanAnomalyMoon = norm360(115.3654 + 13.0649929509 * d)
        val eccentricAnomalyMoon =
            meanAnomalyMoon + eccentricityMoon * RAD * sin(meanAnomalyMoon * DEG) *
                (1.0 + eccentricityMoon * cos(meanAnomalyMoon * DEG))
        val xvMoon = semiMajorAxis * (cos(eccentricAnomalyMoon * DEG) - eccentricityMoon)
        val yvMoon = semiMajorAxis * sqrt(1.0 - eccentricityMoon * eccentricityMoon) *
            sin(eccentricAnomalyMoon * DEG)
        val trueAnomalyMoon = atan2(yvMoon, xvMoon) * RAD
        val radiusMoon = sqrt(xvMoon * xvMoon + yvMoon * yvMoon)
        val vw = trueAnomalyMoon + argumentPerigee

        val xh = radiusMoon * (
            cos(node * DEG) * cos(vw * DEG) -
                sin(node * DEG) * sin(vw * DEG) * cos(inclination * DEG)
            )
        val yh = radiusMoon * (
            sin(node * DEG) * cos(vw * DEG) +
                cos(node * DEG) * sin(vw * DEG) * cos(inclination * DEG)
            )
        val zh = radiusMoon * sin(vw * DEG) * sin(inclination * DEG)

        var longitudeMoon = atan2(yh, xh) * RAD
        var latitudeMoon = atan2(zh, sqrt(xh * xh + yh * yh)) * RAD

        // الاضطرابات القمرية الرئيسية (تأثير الشمس + تفلطح المدار)
        val meanLongitudeSun = norm360(meanAnomalySun + w)
        val meanLongitudeMoon = norm360(meanAnomalyMoon + argumentPerigee + node)
        val elongationMean = norm360(meanLongitudeMoon - meanLongitudeSun)
        val argumentLatitude = norm360(meanLongitudeMoon - node)

        longitudeMoon +=
            -1.274 * sin((meanAnomalyMoon - 2.0 * elongationMean) * DEG) +
            0.658 * sin(2.0 * elongationMean * DEG) -
            0.186 * sin(meanAnomalySun * DEG) -
            0.059 * sin((2.0 * meanAnomalyMoon - 2.0 * elongationMean) * DEG) -
            0.057 * sin((meanAnomalyMoon - 2.0 * elongationMean + meanAnomalySun) * DEG) +
            0.053 * sin((meanAnomalyMoon + 2.0 * elongationMean) * DEG) +
            0.046 * sin((2.0 * elongationMean - meanAnomalySun) * DEG) +
            0.041 * sin((meanAnomalyMoon - meanAnomalySun) * DEG) -
            0.035 * sin(elongationMean * DEG) -
            0.031 * sin((meanAnomalyMoon + meanAnomalySun) * DEG) -
            0.015 * sin((2.0 * argumentLatitude - 2.0 * elongationMean) * DEG) +
            0.011 * sin((meanAnomalyMoon - 4.0 * elongationMean) * DEG)

        latitudeMoon +=
            -0.173 * sin((argumentLatitude - 2.0 * elongationMean) * DEG) -
            0.055 * sin((meanAnomalyMoon - argumentLatitude - 2.0 * elongationMean) * DEG) -
            0.046 * sin((meanAnomalyMoon + argumentLatitude - 2.0 * elongationMean) * DEG) +
            0.033 * sin((argumentLatitude + 2.0 * elongationMean) * DEG) +
            0.017 * sin((2.0 * meanAnomalyMoon + argumentLatitude) * DEG)

        val longitudeDiff = norm360(longitudeMoon - longitudeSun)
        val cosElongation =
            (cos(latitudeMoon * DEG) * cos(longitudeDiff * DEG)).coerceIn(-1.0, 1.0)
        val elongation = acos(cosElongation) * RAD
        return LunarState(longitudeDiffDeg = longitudeDiff, elongationDeg = elongation)
    }

    private fun ageDaysAtJulianDay(julianDay: Double, fallbackPhase: Double): Double {
        // عمر القمر = الزمن منذ آخر اقتران (عبور فرق خط الطول من 360° إلى 0°).
        // مسح عكسي بنصف يوم ثم تنصيف 24 خطوة (دقة ثانية تقريبًا).
        val stepDays = 0.5
        var newerJd = julianDay
        var newerDiff = stateAtJulianDay(newerJd).longitudeDiffDeg
        for (i in 1..64) {
            val olderJd = julianDay - i * stepDays
            val olderDiff = stateAtJulianDay(olderJd).longitudeDiffDeg
            if (olderDiff > 300.0 && newerDiff < 60.0) {
                var lo = olderJd
                var hi = newerJd
                repeat(24) {
                    val mid = (lo + hi) / 2.0
                    if (stateAtJulianDay(mid).longitudeDiffDeg > 180.0) lo = mid else hi = mid
                }
                return (julianDay - (lo + hi) / 2.0).coerceAtLeast(0.0)
            }
            newerJd = olderJd
            newerDiff = olderDiff
        }
        return fallbackPhase * SYNODIC_MONTH_DAYS
    }

    /** تفاصيل القمر الحقيقية عند يوم يولياني معيّن. */
    fun detailsAtJulianDay(julianDay: Double): MoonDetails {
        val state = stateAtJulianDay(julianDay)
        val diff = state.longitudeDiffDeg
        val elongation = state.elongationDeg
        val isWaxing = diff < 180.0
        val phase = if (isWaxing) elongation / 360.0 else 1.0 - elongation / 360.0
        val k = ((1.0 - cos(elongation * DEG)) / 2.0).coerceIn(0.0, 1.0)
        val illumination = (k * 100.0).roundToInt().coerceIn(0, 100)
        val ageDays = ageDaysAtJulianDay(julianDay, phase)
        return MoonDetails(
            phase = phase,
            illumination = illumination,
            phaseName = phaseNameFor(phase),
            ageDays = ageDays,
            isWaxing = isWaxing,
            elongationDeg = elongation,
            illuminationRatio = k.toFloat()
        )
    }

    /** تفاصيل القمر الحقيقية عند طابع زمني (مللي ثانية UTC). */
    fun detailsAt(epochMillis: Long): MoonDetails =
        detailsAtJulianDay(julianDayFromEpochMillis(epochMillis))

    private fun phaseNameFor(phase: Double): String = when {
        phase < 0.02 || phase >= 0.98 -> "محاق"
        phase < 0.22 -> "هلال متزايد"
        phase < 0.28 -> "تربيع أول"
        phase < 0.48 -> "أحدب متزايد"
        phase <= 0.52 -> "بدر التمام (الأيام البيض)"
        phase < 0.72 -> "أحدب متناقص"
        phase <= 0.78 -> "تربيع أخير"
        else -> "هلال متناقص"
    }
}

/** اختصار استدعاء طور القمر الحقيقي عند طابع زمني (مللي ثانية UTC). */
fun moonDetailsAt(epochMillis: Long): MoonDetails = MoonPhase.detailsAt(epochMillis)

/** اختصار استدعاء طور القمر الحقيقي عند يوم يولياني. */
fun moonDetailsAtJulianDay(julianDay: Double): MoonDetails = MoonPhase.detailsAtJulianDay(julianDay)

/** رمز الطور (إيموجي) المشتق من الطور الحقيقي. */
fun moonPhaseSymbol(phase: Double): String {
    val p = phase - floor(phase)
    return when {
        p < 0.02 || p >= 0.98 -> "🌑"
        p < 0.23 -> "🌒"
        p < 0.27 -> "🌓"
        p < 0.48 -> "🌔"
        p < 0.52 -> "🌕"
        p < 0.73 -> "🌖"
        p < 0.77 -> "🌗"
        else -> "🌘"
    }
}

/**
 * الهندسة المستخدمة لرسم القمر بالكانفس — مطابقة لمبدأ `RealisticMoonPhaseSVG`
 * لكن مشتقة من الطور الفلكي الحقيقي (0..1) لا من اليوم الهجري:
 *
 * - `isWaxing` هل الطور في الجزء الأول (قبل البدر) أم الأخير.
 * - `illuminationRatio` نسبة الإضاءة الفيزيائية `k = (1 - cos(2πp)) / 2`.
 * - `rx` نصف قطر منحنى الحد (Terminator): `|1 - 2k| * r = |cos(2πp)| * r`.
 */
data class MoonGeometry(
    val phase: Double,
    val isWaxing: Boolean,
    val rx: Float,
    val illuminationRatio: Float,
    /** true ⇒ لا يُرسم السطح المضاء (محاق/ولادة صفرية). */
    val isNewMoon: Boolean,
    /** true ⇒ يُرسم السطح المضاء كاملًا (بدر التمام). */
    val isFullMoon: Boolean
)

fun moonGeometry(phase: Double, radiusUnits: Float = 1f): MoonGeometry {
    val p = ((phase % 1.0) + 1.0) % 1.0
    val isWaxing = p < 0.5
    val k = ((1.0 - cos(p * 2.0 * PI)) / 2.0).toFloat().coerceIn(0f, 1f)
    val rx = abs(1f - 2f * k) * radiusUnits
    return MoonGeometry(
        phase = p,
        isWaxing = isWaxing,
        rx = rx,
        illuminationRatio = k,
        isNewMoon = k <= 0.003f,
        isFullMoon = k >= 0.997f
    )
}
