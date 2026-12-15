package com.Nightjar.amsakkarrar.notifications

import android.content.Context
import com.karrar.amsakiah.core.AndroidAppContext
import com.karrar.amsakiah.core.settings.AppSettings
import com.karrar.amsakiah.core.settings.SettingsStorage
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.core.state.PrayerMeta
import kotlin.time.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }

object SettingsLoader {

    fun load(context: Context): AppSettings {
        AndroidAppContext.init(context)
        return runCatching {
            SettingsStorage.read()?.let { json.decodeFromString<AppSettings>(it) }
        }.getOrNull() ?: AppSettings()
    }
}

data class PrayerEntry(val id: String, val label: String, val time: String, val isNext: Boolean)

data class PrayerSnapshot(
    val settings: AppSettings,
    val city: String,
    val hijriDay: Int,
    val hijriMonth: String,
    val hijriYear: Int,
    val hijriText: String,
    val gregorianText: String,
    val clock: String,
    val entries: List<PrayerEntry>,
    val nextLabel: String,
    val nextTime: String,
    val remainingSeconds: Int,
    val remainingHours: Int,
    val remainingMinutes: Int,
    val remainingSecondsPart: Int,
    val dayProgress: Float,
    val periodProgress: Float,
    val isDaytime: Boolean,
    /** بداية ونهاية الفترة الحالية (لشريط التقدم) */
    val periodStartLabel: String,
    val periodEndLabel: String,
    val fajrText: String,
    val maghribText: String,
    /** الصلاة التي تأتي بعد الصلاة القادمة (تستخدم في إشعار الأذان) */
    val afterLabel: String,
    val afterTime: String,
    /**
     * لحظة إنشاء اللقطة على `SystemClock.elapsedRealtime()`.
     *
     * لماذا؟ اللقطة تُخزَّن في كاش 10 ثوانٍ، و`Chronometer` في الودجت
     * يُضبط على أساس `remainingSeconds` المحسوبة وقت البناء. بدون طرح الفارق
     * يتأخر العدّاد حتى 10 ثوانٍ عن الحقيقة؛ نطرح الفارق فيبقى مطابقًا للإشعار
     * الحي ولساعة الجهاز.
     */
    val generatedAtElapsed: Long = 0L,
    /** الثواني داخل اليوم المحلي (timezone المدينة) — لتلوين القوس الديناميكي. */
    val nowSeconds: Int = 0,
    /** ملخص حالة الطقس للعرض في الودجت الرئيسي (مثلاً: 25° • غائم جزئياً). */
    val weatherText: String = "",
    /** رمز حالة الطقس لمزامنة تأثيرات الخلفية الحية في الودجت مع شاشة اليوم. */
    val weatherCode: Int? = null,
    /** ساعة الشروق والمغرب لرسم قوس الشمس والقمر في ويدجت المسار. */
    val sunriseHour: Double = 6.0,
    val sunsetHour: Double = 18.0,
    /**
     * أوقات الصلاة الفلكية لليوم الحالي (ثوانٍ داخل اليوم) — نفس خريطة `times`
     * التي بُنيت منها الودجت والإشعارات من قاعدة التطبيق الأصلية، وتُمرَّر إلى
     * [com.karrar.amsakiah.ui.theme.SkyTheme.getDynamicSkyColors] ليتطابق تدرّج
     * الودجت والإشعارات حرفيًا مع شاشة «اليوم» (وقوع الشروق/الغروب الحقيقي).
     */
    val skyTimes: Map<String, Double> = emptyMap()
)

object PrayerSnapshotLoader {

    /**
     * لا كاش إطلاقًا: كل طلب يبني اللقطة من ساعة الجهاز لحظيًا —
     * التاريخ/الخلفية/الودجت والإشعارات تتزامن فورًا مع الجهاز.
     */
    fun load(context: Context): PrayerSnapshot = build(SettingsLoader.load(context))

    private fun build(settings: AppSettings): PrayerSnapshot {
        val zone = PrayerCalculator.zoneOf(settings)
        val now = Clock.System.now().toLocalDateTime(zone)
        val today = now.date
        val hijri = PrayerCalculator.hijriFor(settings, today)
        val times = PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, today), settings)
        val tomorrow = today.plus(DatePeriod(days = 1))
        val tomorrowTimes = PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, tomorrow), settings)

        val nowSeconds = PrayerCalculator.secondsOfDay(now)
        val ids = PrayerCalculator.visibleIds(settings, today)
        // العدّاد والإشعار الحي يدوران حول الأوقات التي اختارها المستخدم فقط
        val liveIds = PrayerCalculator.liveIds(settings, today)
        val prayerIds = liveIds.ifEmpty {
            PrayerCalculator.visibleIds(settings, today)
        }.ifEmpty {
            listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        }

        fun toRoundedSeconds(raw: Double): Int {
            val h = raw.toInt()
            val m = ((raw - h) * 60).roundToInt().coerceIn(0, 59)
            return (h * 60 + m) * 60
        }

        val nextIndex = prayerIds.indexOfFirst { toRoundedSeconds(times[it] ?: 0.0) > nowSeconds }
            .let { if (it < 0) 0 else it }
        val nextId = prayerIds.getOrElse(nextIndex) { "fajr" }
        val afterId = prayerIds.getOrElse((nextIndex + 1) % prayerIds.size.coerceAtLeast(1)) { nextId }

        val nextRaw = times[nextId] ?: 0.0
        val nextSeconds = toRoundedSeconds(nextRaw)
        val remaining = if (nextSeconds >= nowSeconds) {
            nextSeconds - nowSeconds
        } else {
            (86400 - nowSeconds) + toRoundedSeconds(tomorrowTimes[nextId] ?: nextRaw)
        }

        // طول الفترة الحالية (من الصلاة السابقة إلى القادمة) لحساب شريط التقدم
        val previousId = prayerIds.getOrElse((nextIndex - 1 + prayerIds.size) % prayerIds.size.coerceAtLeast(1)) { nextId }
        val previousRaw = times[previousId] ?: 0.0
        val previousSeconds = toRoundedSeconds(previousRaw)
        val periodSeconds = if (nextSeconds > nowSeconds) {
            (nextSeconds - previousSeconds).coerceAtLeast(1)
        } else {
            ((86400 - previousSeconds) + nextSeconds).coerceAtLeast(1)
        }
        val elapsed = (periodSeconds - remaining).coerceIn(0, periodSeconds)

        val fajr = times["fajr"] ?: 5.0
        val maghrib = times["maghrib"] ?: 18.0
        val dayLength = (maghrib - fajr).coerceAtLeast(0.01)
        val progress = (((nowSeconds / 3600.0) - fajr) / dayLength).toFloat().coerceIn(0f, 1f)

        val entries = ids.map { id ->
            val raw = times[id] ?: 0.0
            val (time, amPm, _) = PrayerCalculator.formatHour(raw)
            PrayerEntry(id, PrayerMeta.label(id), "$time $amPm", id == nextId)
        }

        val (afterH, afterM) = format12(times[afterId] ?: 0.0)
        val (nextH, nextAmPm) = format12(nextRaw)

        return PrayerSnapshot(
            settings = settings,
            city = settings.cityName,
            hijriDay = hijri.day,
            hijriMonth = hijri.monthName,
            hijriYear = hijri.year,
            hijriText = PrayerCalculator.hijriText(hijri),
            gregorianText = PrayerCalculator.formattedGregorian(today),
            clock = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}",
            entries = entries,
            nextLabel = PrayerMeta.label(nextId),
            nextTime = "$nextH $nextAmPm",
            remainingSeconds = remaining,
            remainingHours = remaining / 3600,
            remainingMinutes = (remaining % 3600) / 60,
            remainingSecondsPart = remaining % 60,
            dayProgress = progress,
            periodProgress = (elapsed.toFloat() / periodSeconds.toFloat()).coerceIn(0f, 1f),
            isDaytime = nowSeconds >= (fajr * 3600).roundToInt() &&
                nowSeconds < (maghrib * 3600).roundToInt(),
            periodStartLabel = PrayerMeta.label(previousId),
            periodEndLabel = PrayerMeta.label(nextId),
            fajrText = PrayerCalculator.formatHour(fajr).first,
            maghribText = PrayerCalculator.formatHour(maghrib).first,
            afterLabel = PrayerMeta.label(afterId),
            afterTime = "$afterH $afterM",
            generatedAtElapsed = android.os.SystemClock.elapsedRealtime(),
            nowSeconds = nowSeconds,
            weatherText = runCatching {
                com.karrar.amsakiah.core.settings.AppDataStore.readWeatherSummary()
            }.getOrDefault(""),
            weatherCode = runCatching {
                com.karrar.amsakiah.core.settings.AppDataStore.readWeatherCode()
            }.getOrNull(),
            sunriseHour = times["sunrise"] ?: 6.0,
            sunsetHour = times["sunset"] ?: maghrib,
            skyTimes = times
        )
    }

    fun todayDate(settings: AppSettings): LocalDate = PrayerCalculator.todayDate(settings)

    /** يعيد (الوقت بصيغة 12 ساعة، اللاحقة ص/م) */
    fun format12(rawHour: Double): Pair<String, String> {
        val (time, amPm, _) = PrayerCalculator.formatHour(rawHour)
        return time to amPm
    }
}
