package com.karrar.amsakiah.core.network

import com.karrar.amsakiah.core.astronomy.AstronomicalEngine
import com.karrar.amsakiah.core.astronomy.PrayerTimes
import com.karrar.amsakiah.core.settings.AppSettings
import com.karrar.amsakiah.core.state.PrayerCalculator
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * مزامنة مواقيت الصلاة أونلاين عبر `api.aladhan.com` مطابقةً لدالة
 * `fetchOnlinePrayerTimes` في ملف الكفيل (`amsak3d.tsx`).
 *
 * - تعمل عند اختيار المستخدم «مزامنة أونلاين (API)» فقط.
 * - تخزّن النتيجة في الذاكرة لتبقى قراءة `PrayerCalculator.timesFor` فورية 0ms.
 * - عند انقطاع الشبكة يعود المحرك تلقائيًا للحساب الفلكي أوفلاين بلا تعطّل.
 */
object OnlinePrayerTimes {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val cache = LinkedHashMap<String, PrayerTimes>()
    private val shiaMethods = setOf("alkafeel", "leufa", "tehran", "london_shia")

    private val apiMethodMap = mapOf(
        "ummalqura" to 4,
        "mwl" to 3,
        "egypt" to 5,
        "isna" to 2,
        "karachi" to 1,
        "tehran" to 7,
        "leufa" to 0,
        "alkafeel" to 0,
        "london_shia" to 0,
        "france_12" to 12,
        "european_council" to 3
    )

    private fun cacheKey(settings: AppSettings, date: LocalDate): String =
        "${date.year}-${date.monthNumber}-${date.dayOfMonth}|${settings.latitude}|${settings.longitude}|${settings.methodCode}|${settings.asrMethod}"

    fun cachedOrNull(settings: AppSettings, date: LocalDate): PrayerTimes? {
        if (settings.dataSource != "api") return null
        return cache[cacheKey(settings, date)]
    }

    suspend fun syncFor(settings: AppSettings, date: LocalDate): Boolean {
        val apiMethod = apiMethodMap[settings.methodCode] ?: 0
        val school = if (settings.asrMethod.equals("hanafi", ignoreCase = true)) 1 else 0
        val dd = date.dayOfMonth.toString().padStart(2, '0')
        val mm = date.monthNumber.toString().padStart(2, '0')
        val url = "https://api.aladhan.com/v1/timings/$dd-$mm-${date.year}" +
            "?latitude=${settings.latitude}&longitude=${settings.longitude}&method=$apiMethod&school=$school"

        val body = httpGetText(url, timeoutMillis = 9_000) ?: return false
        return runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            val timings = root["data"]?.jsonObject?.get("timings")?.jsonObject ?: return false

            val localEngine = AstronomicalEngine.calculatePrayerTimes(
                year = date.year,
                month = date.monthNumber,
                day = date.dayOfMonth,
                lat = settings.latitude,
                lon = settings.longitude,
                tzOffset = PrayerCalculator.offsetHours(settings, date),
                method = PrayerCalculator.methodFor(settings.methodCode),
                highLatRule = PrayerCalculator.highLatFor(settings.highLatRule),
                asrMethod = settings.asrMethod
            )

            // مطابقة قاعدة ملف الكفيل: المعيار الشيعي أو خطوط العرض العليا يحتفظ بحساب المحرك الدقيق
            val resolved = if (settings.methodCode in shiaMethods || localEngine.isHighLatAnomaly) {
                localEngine
            } else {
                localEngine.copy(
                    imsak = parseHour(timings["Imsak"]?.jsonPrimitive?.content) ?: localEngine.imsak,
                    fajr = parseHour(timings["Fajr"]?.jsonPrimitive?.content) ?: localEngine.fajr,
                    sunrise = parseHour(timings["Sunrise"]?.jsonPrimitive?.content) ?: localEngine.sunrise,
                    dhuhr = parseHour(timings["Dhuhr"]?.jsonPrimitive?.content) ?: localEngine.dhuhr,
                    asr = parseHour(timings["Asr"]?.jsonPrimitive?.content) ?: localEngine.asr,
                    sunset = parseHour(timings["Sunset"]?.jsonPrimitive?.content) ?: localEngine.sunset,
                    maghrib = parseHour(timings["Maghrib"]?.jsonPrimitive?.content) ?: localEngine.maghrib,
                    isha = parseHour(timings["Isha"]?.jsonPrimitive?.content) ?: localEngine.isha
                )
            }
            if (cache.size >= 32) {
                cache.keys.firstOrNull()?.let { cache.remove(it) }
            }
            cache[cacheKey(settings, date)] = resolved
            true
        }.getOrDefault(false)
    }

    private fun parseHour(raw: String?): Double? {
        val clean = raw?.substringBefore(' ')?.trim() ?: return null
        val parts = clean.split(':')
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return ((h + m / 60.0) % 24.0 + 24.0) % 24.0
    }
}
