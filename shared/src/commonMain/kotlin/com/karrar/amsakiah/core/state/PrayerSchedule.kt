package com.karrar.amsakiah.core.state

import com.karrar.amsakiah.core.settings.AppSettings
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

/** حدث زمني موحّد في جدول الصلوات (طابع زمني مطلق بدقة الدقيقة المعروضة). */
data class PrayerOccurrence(
    val id: String,
    val label: String,
    val epochMs: Long,
    val rawHour: Double,
    val date: LocalDate,
    /** هل هو موعد صلاة فعلي (يُستبعد الشروق/الغروب/الإسفار من «الصلاة القادمة»). */
    val isPrayer: Boolean
)

/**
 * **المصدر الواحد للحقيقة** لكل مواعيد الصلوات في التطبيق (شاشة اليوم، التقويم،
 * الإشعار الحي، بطاقة الأذان، الودجت، المنبهات، AppFunctions):
 *
 * 1. **تقريب واحد** إلى الدقيقة يطابق `formatHourOfDay` المعروض للمستخدم حرفيًا
 *    (مع ترحيل 60→الساعة التالية و24→منتصف اليوم التالي).
 * 2. **جدول واحد** بطوابع زمنية مطلقة (UTC ms) للأيام المطلوبة — يعبر منتصف الليل
 *    والتوقيت الصيفي بدقة تامة.
 * 3. **استعلامات واحدة** لـ«التالي/السابق» فلا تختلف «الصلاة القادمة» بين شاشة
 *    وأخرى ولا تتكرر الحسابات المتفرقة.
 */
object PrayerSchedule {

    /** معرّفات ليست صلوات فعلية (الشروق/الغروب/الإسفار) */
    private val NON_PRAYER_IDS = setOf("sunrise", "sunset", "isfar")

    fun isPrayer(id: String): Boolean = id !in NON_PRAYER_IDS

    /**
     * تقريب وقت الصلاة إلى الدقيقة كما يعرضه `formatHourOfDay` تمامًا:
     * 60 دقيقة → الساعة التالية، و24 → الساعة صفر من اليوم التالي.
     */
    fun roundedEpochMs(date: LocalDate, rawHour: Double, zone: TimeZone): Long {
        val local = ((rawHour % 24.0) + 24.0) % 24.0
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

    /** تنسيق لحظة مطلقة إلى (12/24، ص/م، 24) بنفس نمط `formatHourOfDay`. */
    fun formatEpoch(epochMs: Long, zone: TimeZone, use24Hour: Boolean = false): Triple<String, String, String> {
        val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(zone)
        val h = dt.hour
        val mStr = dt.minute.toString().padStart(2, '0')
        val h24Str = h.toString().padStart(2, '0')
        return if (use24Hour) {
            Triple("$h24Str:$mStr", "", "$h24Str:$mStr")
        } else {
            val ap = if (h >= 12) "مساءً" else "صباحاً"
            val h12 = if (h % 12 == 0) 12 else h % 12
            Triple("$h12:$mStr", ap, "$h24Str:$mStr")
        }
    }

    /** الوقت بصيغة التطبيق الموحّدة "5:30 صباحاً". */
    fun timeText(epochMs: Long, zone: TimeZone, use24Hour: Boolean = false): String {
        val (t, ap, _) = formatEpoch(epochMs, zone, use24Hour)
        return if (ap.isBlank()) t else "$t $ap"
    }

    /** جدول الأحداث الموحد لكل التواريخ المطلوبة. */
    fun occurrences(settings: AppSettings, dates: List<LocalDate>): List<PrayerOccurrence> {
        val result = ArrayList<PrayerOccurrence>(dates.size * PrayerMeta.order.size)
        for (date in dates) {
            // منطقة التاريخ نفسه (منتصف نهاره المحلي) لا منطقة «الآن» — تضمن صحة
            // التحويل عبر تغييرات التوقيت الصيفي وتطابق إزاحة حساب الأوقات على Web.
            val zone = PrayerCalculator.zoneForDate(settings, date)
            val times = PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, date), settings)
            for (id in PrayerMeta.order) {
                val raw = times[id] ?: continue
                result += PrayerOccurrence(
                    id = id,
                    label = PrayerMeta.label(id),
                    epochMs = roundedEpochMs(date, raw, zone),
                    rawHour = raw,
                    date = date,
                    isPrayer = isPrayer(id)
                )
            }
        }
        result.sortBy { it.epochMs }
        return result
    }

    /** جدول الأحداث الموحد من [fromDate] إلى [toDate] شاملين. */
    fun occurrences(settings: AppSettings, fromDate: LocalDate, toDate: LocalDate): List<PrayerOccurrence> {
        val dates = ArrayList<LocalDate>()
        var d = fromDate
        while (d <= toDate) {
            dates += d
            d = d.plus(DatePeriod(days = 1))
        }
        return occurrences(settings, dates)
    }

    /** المعرّفات الظاهرة التي تُعدّ صلوات فعلية لهذا التاريخ (بلا شروق/غروب/إسفار). */
    fun visiblePrayerIds(settings: AppSettings, date: LocalDate): Set<String> =
        PrayerCalculator.visibleIds(settings, date).filterTo(LinkedHashSet()) { isPrayer(it) }

    /** أول حدث بعد [afterMs] يحقق [predicate]. */
    fun nextAfter(
        occurrences: List<PrayerOccurrence>,
        afterMs: Long,
        predicate: (PrayerOccurrence) -> Boolean = { true }
    ): PrayerOccurrence? = occurrences.firstOrNull { it.epochMs > afterMs && predicate(it) }

    /** آخر حدث قبل [beforeMs] يحقق [predicate]. */
    fun previousBefore(
        occurrences: List<PrayerOccurrence>,
        beforeMs: Long,
        predicate: (PrayerOccurrence) -> Boolean = { true }
    ): PrayerOccurrence? = occurrences.lastOrNull { it.epochMs < beforeMs && predicate(it) }

    /**
     * «الصلاة القادمة» الموحّدة في كل التطبيق: أول صلاة ظاهرة فعلية بعد [afterMs]
     * (وفق `visiblePrayers` ونفس قاعدة `isPrayer` — بلا شروق/غروب/إسفار).
     */
    fun nextVisiblePrayerAfter(
        settings: AppSettings,
        occurrences: List<PrayerOccurrence>,
        afterMs: Long
    ): PrayerOccurrence? {
        val visibleByDate = HashMap<LocalDate, Set<String>>()
        return nextAfter(occurrences, afterMs) { occ ->
            occ.isPrayer && occ.id in visibleByDate.getOrPut(occ.date) {
                visiblePrayerIds(settings, occ.date)
            }
        }
    }

    /** أول حدث بعد [afterMs] ضمن مجموعة معرّفات محددة. */
    fun nextInIds(
        occurrences: List<PrayerOccurrence>,
        afterMs: Long,
        ids: Set<String>
    ): PrayerOccurrence? = nextAfter(occurrences, afterMs) { it.id in ids }
}
