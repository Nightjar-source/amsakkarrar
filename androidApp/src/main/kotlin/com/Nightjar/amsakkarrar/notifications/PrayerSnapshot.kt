package com.Nightjar.amsakkarrar.notifications

import android.content.Context
import com.karrar.amsakiah.core.AndroidAppContext
import com.karrar.amsakiah.core.settings.AppSettings
import com.karrar.amsakiah.core.settings.SettingsStorage
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.core.state.PrayerMeta
import com.karrar.amsakiah.core.state.PrayerOccurrence
import com.karrar.amsakiah.core.state.PrayerSchedule
import kotlin.time.Clock
import kotlinx.datetime.DatePeriod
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
    /** الصلاة التي تأتي بعد الصلاة القادمة (من الجدول الموحّد) */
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
    /** طور القمر الفلكي الحقيقي لحظة بناء اللقطة (0..1) — مصدر واحد للودجت والإشعارات. */
    val moonPhase: Double = 0.0,
    val moonIllumination: Int = 0,
    val moonAgeDays: Double = 0.0,
    val moonPhaseName: String = "",
    val moonIsWaxing: Boolean = true,
    val moonPhaseSymbol: String = "",
    /** طوابع الزمن المطلقة (UTC ms) لبداية الفترة الحالية ونهايتها — لمنع أي انحراف بين العدّاد وشريط التقدم. */
    val periodStartEpochMs: Long = 0L,
    val nextTargetEpochMs: Long = 0L
)

object PrayerSnapshotLoader {

    /**
     * هامش الاستباق قبل الوصول للصلاة: آخر ‎2.4 ثانية‎ من العدّ ينتقل «التالية»
     * إلى الصلاة التي تلي الصلاة الحالية. لماذا؟
     * - ودجت/إشعار أندرويد يستخدمان `Chronometer` لا يتوقف عند الصفر (يعرض السالب).
     * - إنذار الودجت يُجدول ‎2 ثانية‎ قبل الموعد (انظر `PRE_SWITCH_LEAD_MS`)
     *   فيُعاد البناء والهدف الجديد معروف مسبقًا — لا ومضة `00:00` ولا سالب ولا
     *   اسم صلاة قديم معلّق. الهامش الزائد ‎400ms‎ يغطي تأخر البناء/الجدولة.
     */
    const val LEAD_CUTOFF_MS: Long = 2_400L

    /**
     * لا كاش إطلاقًا: كل طلب يبني اللقطة من ساعة الجهاز لحظيًا —
     * التاريخ/الخلفية/الودجت والإشعارات تتزامن فورًا مع الجهاز.
     */
    fun load(
        context: Context,
        leadCutoffMs: Long = LEAD_CUTOFF_MS
    ): PrayerSnapshot = build(SettingsLoader.load(context), leadCutoffMs)

    private fun build(settings: AppSettings, leadCutoffMs: Long): PrayerSnapshot {
        val zone = PrayerCalculator.zoneOf(settings)
        val nowInstant = Clock.System.now()
        val nowMs = nowInstant.toEpochMilliseconds()
        val now = nowInstant.toLocalDateTime(zone)
        val today = now.date
        val hijri = PrayerCalculator.hijriFor(settings, today)
        val times = PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, today), settings)
        val nowSeconds = PrayerCalculator.secondsOfDay(now)
        val ids = PrayerCalculator.visibleIds(settings, today)
        // العدّاد والإشعار الحي يدوران حول الأوقات التي اختارها المستخدم فقط
        val liveIds = PrayerCalculator.liveIds(settings, today)
        // «العدّاد الحي» لا يدور إلا حول صلوات فعلية (تُستبعد الشروق/الغروب/الإسفار
        // من كل مسارات «الصلاة القادمة» حتى عند تفريغ اختيار الإشعار الحي).
        val prayerIds = liveIds.ifEmpty {
            ids
        }.filter {
            PrayerSchedule.isPrayer(it)
        }.ifEmpty {
            listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        }.toSet()

        // **المصدر الواحد** (`PrayerSchedule`): جدول مطلق للأمس واليوم والغد وبعده،
        // بنفس تقريب الدقيقة المعروض — يعبر منتصف الليل والتوقيت الصيفي بدقة تامة.
        val yesterday = today.plus(DatePeriod(days = -1))
        val dayAfterTomorrow = today.plus(DatePeriod(days = 2))
        val occurrences = PrayerSchedule
            .occurrences(settings, yesterday, dayAfterTomorrow)
            .filter { it.id in prayerIds }

        // هامش الاستباق (افتراضيًا 2.4 ثانية): إذا بقي أقل منه للصلاة ننتقل للتالية
        // حتى يعرف الودجت/الإشعار الصلاة القادمة قبل الصفر ولا يقفز Chronometer للسالب.
        val foundNext = occurrences.indexOfFirst { it.epochMs > nowMs + leadCutoffMs }
        val nextIndex = if (foundNext >= 0) foundNext else occurrences.lastIndex.coerceAtLeast(0)
        val fallbackId = prayerIds.firstOrNull() ?: "fajr"
        val nextOcc = occurrences.getOrNull(nextIndex) ?: PrayerOccurrence(
            id = fallbackId,
            label = PrayerMeta.label(fallbackId),
            epochMs = nowMs + 60_000L,
            rawHour = times[fallbackId] ?: 5.0,
            date = today,
            isPrayer = PrayerSchedule.isPrayer(fallbackId)
        )
        val previousOcc = if (nextIndex > 0) {
            occurrences[nextIndex - 1]
        } else {
            nextOcc.copy(epochMs = nextOcc.epochMs - 3_600_000L)
        }
        val afterOcc = occurrences.getOrNull(nextIndex + 1) ?: nextOcc

        val nextId = nextOcc.id
        val afterId = afterOcc.id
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
        // المصدر الموحّد لدورة اليوم (فجر → مغرب نهارًا، مغرب → فجر الغد ليلًا) —
        // نفس ما يستخدمه القوس والمسار والشاشة فيبقى الودجت والإشعار متطابقين حرفيًا.
        val tomorrowTimes = PrayerCalculator.adjustedTimes(
            PrayerCalculator.timesFor(settings, today.plus(DatePeriod(days = 1))),
            settings
        )
        val dayCycle = com.karrar.amsakiah.core.day.dayCycleAt(
            nowSeconds = nowSeconds,
            todayTimes = times,
            tomorrowTimes = tomorrowTimes,
            isShia = PrayerCalculator.methodFor(settings.methodCode).isShia,
            use24Hour = settings.use24Hour
        )
        val progress = dayCycle.progress

        val entries = ids.map { id ->
            val raw = times[id] ?: 0.0
            val (time, amPm, _) = PrayerCalculator.formatHour(raw)
            PrayerEntry(id, PrayerMeta.label(id), "$time $amPm", id == nextId)
        }

        // الوقت المعروض يُشتق من نفس الطابع المطلق الذي يقع عنده الأذان — تطابق حرفي.
        val nextTime = PrayerSchedule.timeText(nextOcc.epochMs, zone)
        val afterTime = PrayerSchedule.timeText(afterOcc.epochMs, zone)

        // طور القمر الفلكي الحقيقي (خطا طول الشمس والقمر) — لا تقدير من اليوم الهجري
        val moonDetails = runCatching {
            com.karrar.amsakiah.core.astronomy.MoonPhase.detailsAt(nowMs)
        }.getOrNull()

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
            nextTime = nextTime,
            remainingSeconds = remaining,
            remainingHours = remaining / 3600,
            remainingMinutes = (remaining % 3600) / 60,
            remainingSecondsPart = remaining % 60,
            dayProgress = progress,
            periodProgress = periodProgress,
            isDaytime = dayCycle.isDaytime,
            periodStartLabel = PrayerMeta.label(previousOcc.id),
            periodEndLabel = PrayerMeta.label(nextId),
            fajrText = PrayerCalculator.formatHour(fajr).first,
            maghribText = PrayerCalculator.formatHour(maghrib).first,
            afterLabel = PrayerMeta.label(afterId),
            afterTime = afterTime,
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
            moonPhase = moonDetails?.phase ?: 0.5,
            moonIllumination = moonDetails?.illumination ?: 100,
            moonAgeDays = moonDetails?.ageDays ?: 14.7,
            moonPhaseName = moonDetails?.phaseName ?: "بدر التمام",
            moonIsWaxing = moonDetails?.isWaxing ?: false,
            moonPhaseSymbol = moonDetails?.let {
                com.karrar.amsakiah.core.astronomy.moonPhaseSymbol(it.phase)
            } ?: "🌕",
            periodStartEpochMs = previousOcc.epochMs,
            nextTargetEpochMs = nextOcc.epochMs
        )
    }

    fun todayDate(settings: AppSettings) = PrayerCalculator.todayDate(settings)

    /** يعيد (الوقت بصيغة 12 ساعة، اللاحقة ص/م) — من الطابع المطلق الموحد. */
    fun formatEpoch12(epochMs: Long, settings: AppSettings): Pair<String, String> {
        val (time, amPm, _) = PrayerSchedule.formatEpoch(epochMs, PrayerCalculator.zoneOf(settings))
        return time to amPm
    }
}
