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
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }

/**
 * تقريب وقت الصلاة إلى الدقيقة كما يعرضه `formatHourOfDay` تمامًا
 * (مع ترحيل 60→الساعة التالية، و24→الساعة صفر من اليوم التالي) —
 * يُستخدم في اللقطة والمنبهات معًا كي يقع الأذان/الإشعار في نفس اللحظة المعروضة حرفيًا.
 */
internal fun roundedPrayerEpochMs(date: LocalDate, raw: Double, zone: TimeZone): Long {
    val local = ((raw % 24.0) + 24.0) % 24.0
    var h = local.toInt()
    var m = ((local - h) * 60.0).roundToInt()
    var targetDate = date
    if (m >= 60) {
        h += 1
        m = 0
    }
    if (h >= 24) {
        h -= 24
        targetDate = date.plus(DatePeriod(days = 1))
    }
    return LocalDateTime(targetDate.year, targetDate.monthNumber, targetDate.dayOfMonth, h, m)
        .toInstant(zone)
        .toEpochMilliseconds()
}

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
    val skyTimes: Map<String, Double> = emptyMap(),
    /** المدة المتبقية بدقة الملي ثانية (متزامنة مع نهاية الفترة بالضبط). */
    val remainingMillis: Long = remainingSeconds * 1000L,
    /** طوابع الزمن المطلقة (UTC ms) لبداية الفترة الحالية ونهايتها — لمنع أي انحراف بين العدّاد وشريط التقدم. */
    val periodStartEpochMs: Long = 0L,
    val nextTargetEpochMs: Long = 0L
)

object PrayerSnapshotLoader {

    /**
     * لا كاش إطلاقًا: كل طلب يبني اللقطة من ساعة الجهاز لحظيًا —
     * التاريخ/الخلفية/الودجت والإشعارات تتزامن فورًا مع الجهاز.
     */
    fun load(context: Context): PrayerSnapshot = build(SettingsLoader.load(context))

    private fun build(settings: AppSettings): PrayerSnapshot {
        val zone = PrayerCalculator.zoneOf(settings)
        val nowInstant = Clock.System.now()
        val nowMs = nowInstant.toEpochMilliseconds()
        val now = nowInstant.toLocalDateTime(zone)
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

        // نبني جدولًا زمنيًا مطلقًا (UTC ms) للأمس واليوم والغد —
        // يعبر منتصف الليل والتوقيت الصيفي بدقة تامة، بلا أي خطأ في شريط التقدم أو العدّاد.
        data class OccMs(val id: String, val epochMs: Long, val raw: Double)
        val yesterday = today.plus(DatePeriod(days = -1))
        val yesterdayTimes = PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, yesterday), settings)
        val occurrences = ArrayList<OccMs>(prayerIds.size * 3)
        fun appendDay(date: LocalDate, map: Map<String, Double>) {
            prayerIds.forEach { id ->
                val raw = map[id] ?: return@forEach
                occurrences += OccMs(id, roundedPrayerEpochMs(date, raw, zone), raw)
            }
        }
        appendDay(yesterday, yesterdayTimes)
        appendDay(today, times)
        appendDay(tomorrow, tomorrowTimes)
        occurrences.sortBy { it.epochMs }

        // هامش 900ms: إذا بقي أقل من ثانية للصلاة، ننتقل فورًا للتالية حتى لا يقفز Chronometer للسالب.
        val leadCutoffMs = nowMs + 900L
        val foundNext = occurrences.indexOfFirst { it.epochMs > leadCutoffMs }
        val nextIndex = if (foundNext >= 0) foundNext else occurrences.lastIndex.coerceAtLeast(0)
        val nextOcc = occurrences.getOrNull(nextIndex)
            ?: OccMs(prayerIds.firstOrNull() ?: "fajr", nowMs + 60_000L, times[prayerIds.firstOrNull()] ?: 5.0)
        val previousOcc = if (nextIndex > 0) {
            occurrences[nextIndex - 1]
        } else {
            OccMs(nextOcc.id, nextOcc.epochMs - 3_600_000L, nextOcc.raw)
        }
        val afterOcc = occurrences.getOrNull(nextIndex + 1) ?: nextOcc

        val nextId = nextOcc.id
        val afterId = afterOcc.id
        val nextRaw = nextOcc.raw
        val remainingMillis = (nextOcc.epochMs - nowMs).coerceAtLeast(1_000L)
        val remaining = (remainingMillis / 1000L).toInt().coerceAtLeast(1)
        val periodMillis = (nextOcc.epochMs - previousOcc.epochMs).coerceAtLeast(1_000L)
        // التقدّم = ما مضى من الفترة الحالية بالمللي ثانية (0 عند بدايتها ← 100% عند الصلاة القادمة)
        val elapsedMillis = (nowMs - previousOcc.epochMs).coerceIn(0L, periodMillis)
        val periodProgress = (elapsedMillis.toDouble() / periodMillis.toDouble()).toFloat().coerceIn(0f, 1f)

        // حفظ جدول الأوقات القادمة في التخزين المحلي كي تبقى ذاكرة الودجت محدّثة أوفلاين
        runCatching {
            val upcoming = occurrences.filter { it.epochMs >= previousOcc.epochMs }.take(8)
            val cache = upcoming.joinToString(prefix = "[", postfix = "]") {
                "{\"id\":\"${it.id}\",\"t\":${it.epochMs}}"
            }
            com.karrar.amsakiah.core.settings.AppDataStore.writeWidgetStyle("__upcoming_schedule_json", cache)
        }

        val fajr = times["fajr"] ?: 5.0
        val maghrib = times["maghrib"] ?: 18.0
        val dayLength = (maghrib - fajr).coerceAtLeast(0.01)
        val progress = (((nowSeconds / 3600.0) - fajr) / dayLength).toFloat().coerceIn(0f, 1f)

        val entries = ids.map { id ->
            val raw = times[id] ?: 0.0
            val (time, amPm, _) = PrayerCalculator.formatHour(raw)
            PrayerEntry(id, PrayerMeta.label(id), "$time $amPm", id == nextId)
        }

        val (afterH, afterM) = format12(afterOcc.raw)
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
            periodProgress = periodProgress,
            isDaytime = nowSeconds >= (fajr * 3600).roundToInt() &&
                nowSeconds < (maghrib * 3600).roundToInt(),
            periodStartLabel = PrayerMeta.label(previousOcc.id),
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
            skyTimes = times,
            remainingMillis = remainingMillis,
            periodStartEpochMs = previousOcc.epochMs,
            nextTargetEpochMs = nextOcc.epochMs
        )
    }

    fun todayDate(settings: AppSettings): LocalDate = PrayerCalculator.todayDate(settings)

    /** يعيد (الوقت بصيغة 12 ساعة، اللاحقة ص/م) */
    fun format12(rawHour: Double): Pair<String, String> {
        val (time, amPm, _) = PrayerCalculator.formatHour(rawHour)
        return time to amPm
    }
}
