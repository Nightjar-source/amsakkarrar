package com.karrar.amsakiah.core.time

import kotlin.math.roundToInt

/**
 * حساب فرق التوقيت بين المنطقة المطلوبة وUTC بالمتصفح.
 * ننسّق التاريخ والوقت محليًا في المنطقة ثم نطرح اللحظة المطلقة، فتدعم
 * الدالة التوقيت الصيفي تلقائيًا لكل منطقة IANA (بلا قاعدة بيانات js-joda).
 */
private fun jsZoneOffsetMinutes(epochMs: Double, timeZoneId: String): Double = js(
    """(function (epochMs, timeZoneId) {
        try {
            var date = new Date(Math.floor(epochMs / 1000) * 1000);
            var parts = new Intl.DateTimeFormat('en-US', {
                timeZone: timeZoneId,
                hour12: false,
                year: 'numeric',
                month: '2-digit',
                day: '2-digit',
                hour: '2-digit',
                minute: '2-digit',
                second: '2-digit'
            }).formatToParts(date);
            var map = {};
            for (var i = 0; i < parts.length; i++) {
                map[parts[i].type] = parts[i].value;
            }
            var hour = parseInt(map.hour, 10);
            if (hour === 24) hour = 0;
            var asUtc = Date.UTC(
                parseInt(map.year, 10),
                parseInt(map.month, 10) - 1,
                parseInt(map.day, 10),
                hour,
                parseInt(map.minute, 10),
                parseInt(map.second, 10)
            );
            return (asUtc - date.getTime()) / 60000;
        } catch (e) {
            return NaN;
        }
    })(epochMs, timeZoneId)"""
)

actual fun platformZoneOffsetSeconds(timeZoneId: String, epochMillis: Long): Int? {
    if (timeZoneId.isBlank()) return null
    val minutes = runCatching {
        jsZoneOffsetMinutes(epochMillis.toDouble(), timeZoneId)
    }.getOrNull() ?: return null
    if (minutes.isNaN() || minutes.isInfinite()) return null
    return (minutes * 60.0).roundToInt()
}
