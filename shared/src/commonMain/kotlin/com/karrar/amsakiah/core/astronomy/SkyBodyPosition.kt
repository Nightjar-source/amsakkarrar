package com.karrar.amsakiah.core.astronomy

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * موضع جرم سماوي بالنسبة إلى الراصد:
 * - [altitudeDeg]: الارتفاع عن الأفق بالدرجات (سالب تحت الأفق).
 * - [azimuthDeg]: السمت بالدرجات من الشمال باتجاه عقارب الساعة (0=شمال، 90=شرق، 180=جنوب، 270=غرب).
 */
data class SkyBodyPosition(
    val altitudeDeg: Double,
    val azimuthDeg: Double
) {
    /** هل الجرم فوق الأفق (أو في هالة الشفق قريبًا منه)؟ */
    val isUp: Boolean get() = altitudeDeg > -0.833
}

/** أوقات شروق وغروب القمر المحلية (بالساعة العشرية 0..24) — null إذا لم يحدث في ذلك اليوم. */
data class MoonRiseSet(
    val moonriseHour: Double?,
    val moonsetHour: Double?
)

/**
 * حساب موضع الشمس والقمر الحقيقيين للراصد (بدقة NOAA/خوارزميات فلكية مبسّطة)
 * — يُستخدم في البوصلة والقوس حتى يتحرك كلٌّ منهما في سمته الحقيقي حسب الزمان والمكان.
 */
object SkyBodyCalculator {

    private const val DEG = PI / 180.0
    private const val RAD = 180.0 / PI

    /** تحويل الطابع الزمني (ملي ثانية UTC) إلى اليوم اليولياني. */
    fun julianDay(epochMillis: Long): Double =
        epochMillis / 86_400_000.0 + 2_440_587.5

    /** موضع الشمس (NOAA Solar Calculator) للراصد عند لحظة [epochMillis]. */
    fun sunPosition(epochMillis: Long, latitudeDeg: Double, longitudeDeg: Double): SkyBodyPosition {
        val jd = julianDay(epochMillis)
        val solar = AstronomicalEngine.calculateSolarPosition(jd)
        val declination = solar.declination * DEG
        val utcHours = ((epochMillis % 86_400_000L) + 86_400_000L) % 86_400_000L / 3_600_000.0
        // الزمن الشمسي الحقيقي بالدقائق (خط الطول شرقًا موجب)
        val trueSolarTimeMin = utcHours * 60.0 + solar.equationOfTime * 60.0 + 4.0 * longitudeDeg
        val hourAngleDeg = trueSolarTimeMin / 4.0 - 180.0
        return horizontalPosition(latitudeDeg * DEG, declination, hourAngleDeg * DEG)
    }

    /** موضع القمر التقريبي (نظرية مدارية مبسّطة بدقة ~0.5°) عند لحظة [epochMillis]. */
    fun moonPosition(epochMillis: Long, latitudeDeg: Double, longitudeDeg: Double): SkyBodyPosition {
        val jd = julianDay(epochMillis)
        val d = jd - 2_451_545.0

        val meanLongitude = normalize(218.316 + 13.176396 * d)
        val meanAnomaly = normalize(134.963 + 13.064993 * d)
        val meanArgumentLatitude = normalize(93.272 + 13.229350 * d)

        // خط الطول والعرض السماويان (إكليبتيكيان)
        val eclipticLon = normalize(meanLongitude + 6.289 * sin(meanAnomaly * DEG)) * DEG
        val eclipticLat = 5.128 * sin(meanArgumentLatitude * DEG) * DEG

        // التحويل إلى الإحداثيات الاستوائية
        val obliquity = 23.439 * DEG
        val x = cos(eclipticLat) * cos(eclipticLon)
        val y = cos(eclipticLat) * sin(eclipticLon) * cos(obliquity) - sin(eclipticLat) * sin(obliquity)
        val z = cos(eclipticLat) * sin(eclipticLon) * sin(obliquity) + sin(eclipticLat) * cos(obliquity)
        val rightAscension = atan2(y, x) * RAD // درجات
        val declination = asin(z.coerceIn(-1.0, 1.0))

        // Greenwich Mean Sidereal Time ثم الزمن النجمي المحلي
        val gmst = normalize(280.46061837 + 360.98564736629 * d)
        val localSiderealTime = normalize(gmst + longitudeDeg)
        val hourAngle = normalize(localSiderealTime - rightAscension)

        return horizontalPosition(latitudeDeg * DEG, declination, hourAngle * DEG)
    }

    /**
     * حساب وقتَي شروق وغروب القمر لليوم المحلي الذي يبدأ عند [dayStartEpochMillis]
     * باستخدام مسح بفاصل 10 دقائق ثم تنصيف ثنائي (بدقة ~ثانية داخل نموذج المدار المبسّط).
     */
    fun moonRiseSet(
        dayStartEpochMillis: Long,
        latitudeDeg: Double,
        longitudeDeg: Double
    ): MoonRiseSet {
        // الارتفاع الظاهري لحافة القمر العليا عند الأفق (انكسار جوي − اختلاف منظر أفقي تقريبي)
        val horizonDeg = 0.125
        val stepMs = 600_000L // 10 دقائق
        val dayMs = 86_400_000L
        var riseHour: Double? = null
        var setHour: Double? = null

        var prevMs = dayStartEpochMillis
        var prevAlt = moonPosition(prevMs, latitudeDeg, longitudeDeg).altitudeDeg - horizonDeg
        var ms = dayStartEpochMillis + stepMs
        while (ms <= dayStartEpochMillis + dayMs) {
            val alt = moonPosition(ms, latitudeDeg, longitudeDeg).altitudeDeg - horizonDeg
            if (riseHour == null && prevAlt < 0.0 && alt >= 0.0) {
                var lo = prevMs
                var hi = ms
                repeat(12) {
                    val mid = (lo + hi) / 2L
                    val midAlt = moonPosition(mid, latitudeDeg, longitudeDeg).altitudeDeg - horizonDeg
                    if (midAlt >= 0.0) hi = mid else lo = mid
                }
                riseHour = (((lo + hi) / 2L) - dayStartEpochMillis) / 3_600_000.0
            } else if (setHour == null && prevAlt >= 0.0 && alt < 0.0) {
                var lo = prevMs
                var hi = ms
                repeat(12) {
                    val mid = (lo + hi) / 2L
                    val midAlt = moonPosition(mid, latitudeDeg, longitudeDeg).altitudeDeg - horizonDeg
                    if (midAlt < 0.0) hi = mid else lo = mid
                }
                setHour = (((lo + hi) / 2L) - dayStartEpochMillis) / 3_600_000.0
            }
            if (riseHour != null && setHour != null) break
            prevMs = ms
            prevAlt = alt
            ms += stepMs
        }
        return MoonRiseSet(moonriseHour = riseHour, moonsetHour = setHour)
    }

    private fun horizontalPosition(latRad: Double, decRad: Double, hourAngleRad: Double): SkyBodyPosition {
        val sinAlt = sin(latRad) * sin(decRad) + cos(latRad) * cos(decRad) * cos(hourAngleRad)
        val altitude = asin(sinAlt.coerceIn(-1.0, 1.0))
        // السمت من الشمال نحو الشرق
        val y = -sin(hourAngleRad) * cos(decRad)
        val x = sin(decRad) * cos(latRad) - cos(decRad) * sin(latRad) * cos(hourAngleRad)
        var azimuth = atan2(y, x) * RAD
        azimuth = (azimuth + 360.0) % 360.0
        return SkyBodyPosition(
            altitudeDeg = altitude * RAD,
            azimuthDeg = azimuth
        )
    }

    private fun normalize(angleDeg: Double): Double {
        val n = angleDeg % 360.0
        return if (n < 0) n + 360.0 else n
    }
}
