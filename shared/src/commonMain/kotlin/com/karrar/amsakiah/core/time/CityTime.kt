package com.karrar.amsakiah.core.time

import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.FixedOffsetTimeZone
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime

/**
 * إزاحة المنطقة الزمنية (بالثواني عن UTC) عند لحظة مطلقة محددة.
 *
 * تُستخدم على المنصات التي لا تتوفر فيها قاعدة IANA الكاملة (Web/WasmJS)
 * حيث يفشل `TimeZone.of("Asia/Baghdad")`، فتُحسب الإزاحة من `Intl.DateTimeFormat`
 * في المتصفح. تعيد `null` إن كان الحساب غير متاح.
 */
expect fun platformZoneOffsetSeconds(timeZoneId: String, epochMillis: Long): Int?

/** هل النص يصلح كمعرّف منطقة زمنية (IANA أو UTC/GMT)؟ */
fun isValidTimeZoneId(timeZoneId: String): Boolean {
    val id = timeZoneId.trim()
    if (id.isEmpty()) return false
    if (runCatching { TimeZone.of(id) }.isSuccess) return true
    if (id.equals("UTC", ignoreCase = true) || id.equals("GMT", ignoreCase = true)) return true
    if (id.startsWith("UTC+") || id.startsWith("UTC-") ||
        id.startsWith("GMT+") || id.startsWith("GMT-")
    ) return true
    return id.matches(Regex("^[A-Za-z][A-Za-z0-9_+\\-]*(/[A-Za-z0-9_+\\-]+)+$"))
}

/** تقدير إزاحة احتياطي من خط طول المدينة (ساعة لكل 15°). */
private fun approximateOffsetSeconds(longitude: Double): Int {
    if (!longitude.isFinite()) return 0
    val hours = (longitude / 15.0).roundToInt().coerceIn(-12, 14)
    return hours * 3600
}

/**
 * إزاحة منطقة المدينة عن UTC عند لحظة محددة بلا أي رجوع إلى توقيت الجهاز:
 * 1) قاعدة IANA إن توفرت،
 * 2) ثم جسر المتصفح (Web)،
 * 3) ثم تقدير خط طول المدينة كحل أخير حتمي.
 */
fun cityOffsetSeconds(timeZoneId: String, epochMillis: Long, fallbackLongitude: Double): Int {
    val zone = runCatching { TimeZone.of(timeZoneId) }.getOrNull()
    if (zone != null) {
        runCatching {
            zone.offsetAt(Instant.fromEpochMilliseconds(epochMillis)).totalSeconds
        }.getOrNull()?.let { return it }
    }
    runCatching { platformZoneOffsetSeconds(timeZoneId, epochMillis) }
        .getOrNull()
        ?.let { return it }
    return approximateOffsetSeconds(fallbackLongitude)
}

/**
 * يبني `TimeZone` صالحًا دائمًا للمدينة المختارة:
 * المنطقة IANA الحقيقية إن توفرت، وإلا منطقة ثابتة الإزاحة مضبوطة على إزاحة
 * المدينة عند [epochMillis] — لا `TimeZone.currentSystemDefault()` أبدًا.
 */
fun cityTimeZone(
    timeZoneId: String,
    epochMillis: Long = Clock.System.now().toEpochMilliseconds(),
    fallbackLongitude: Double = 0.0
): TimeZone {
    runCatching { TimeZone.of(timeZoneId) }.getOrNull()?.let { return it }
    val seconds = cityOffsetSeconds(timeZoneId, epochMillis, fallbackLongitude)
    return runCatching { FixedOffsetTimeZone(UtcOffset(seconds = seconds)) }
        .getOrElse { TimeZone.UTC }
}

/** توقيت محلي للمدينة عند لحظة [epochMillis]. */
fun cityLocalDateTime(
    timeZoneId: String,
    epochMillis: Long = Clock.System.now().toEpochMilliseconds(),
    fallbackLongitude: Double = 0.0
) = Instant.fromEpochMilliseconds(epochMillis)
    .toLocalDateTime(cityTimeZone(timeZoneId, epochMillis, fallbackLongitude))
