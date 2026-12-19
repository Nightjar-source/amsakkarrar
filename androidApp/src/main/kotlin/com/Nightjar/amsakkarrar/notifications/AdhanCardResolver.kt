package com.Nightjar.amsakkarrar.notifications

import android.content.Context
import com.karrar.amsakiah.core.settings.AppSettings
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.core.state.PrayerMeta
import com.karrar.amsakiah.core.state.PrayerOccurrence
import com.karrar.amsakiah.core.state.PrayerSchedule
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import kotlin.math.abs

/** بيانات بطاقة الأذان (وقت الصلاة الحالية والصلاة القادمة) من المصدر الموحّد. */
data class AdhanCardTimes(
    val currentTime: String,
    val nextLabel: String,
    val nextTime: String
)

/**
 * مستخرج بيانات بطاقة الأذان من **نفس** الجدول الموحّد `PrayerSchedule`
 * الذي تستخدمه شاشة اليوم والإشعار الحي والودجت والمنبهات.
 *
 * كان سابقًا يبحث عن الصلاة داخل `snapshot.entries` (الأوقات الظاهرة فقط،
 * وفيها الشروق والغروب) بفهرس الاسم، فيعطي «الشروق» صلاةً قادمةً بعد الفجر
 * أو صفرًا عند صلاة غير ظاهرة. الآن:
 * - المعرّف (`prayer_id`) هوية الصلاة الحالية (مع احتياط بالاسم للمسارات القديمة).
 * - «الصلاة القادمة» = أول صلاة ظاهرة فعلية بعد لحظة الصلاة الحالية من الجدول
 *   نفسه (بلا شروق/غروب/إسفار) — تطابق الإشعار الحي وشاشة اليوم.
 */
object AdhanCardResolver {

    /** نافذة مطابقة الصلاة الحالية حول وقت الأذان (تحمّل تأخر/تبكير المنبه). */
    private const val MATCH_WINDOW_MS = 12 * 60 * 60 * 1000L

    fun resolve(
        context: Context,
        prayerId: String?,
        prayerLabel: String,
        nowMs: Long = System.currentTimeMillis()
    ): AdhanCardTimes = resolve(SettingsLoader.load(context), prayerId, prayerLabel, nowMs)

    fun resolve(
        settings: AppSettings,
        prayerId: String?,
        prayerLabel: String,
        nowMs: Long = System.currentTimeMillis()
    ): AdhanCardTimes {
        val zone = PrayerCalculator.zoneOf(settings)
        val today = PrayerCalculator.todayDate(settings)
        val occurrences = PrayerSchedule.occurrences(
            settings,
            today.plus(DatePeriod(days = -1)),
            today.plus(DatePeriod(days = 2))
        )

        // المعرّف أولًا، ثم الاسم احتياطًا (مثلاً معاينة/مسار قديم لا يحمل معرّفًا).
        val resolvedId = prayerId?.takeIf { it.isNotBlank() }
            ?: PrayerMeta.labels.entries.firstOrNull { it.value == prayerLabel }?.key

        val currentOcc: PrayerOccurrence? = resolvedId?.let { id ->
            occurrences.asSequence()
                .filter { it.id == id }
                .filter { abs(it.epochMs - nowMs) <= MATCH_WINDOW_MS }
                .minByOrNull { abs(it.epochMs - nowMs) }
        }

        val nextOcc: PrayerOccurrence? = if (currentOcc != null) {
            PrayerSchedule.nextVisiblePrayerAfter(settings, occurrences, currentOcc.epochMs)
        } else {
            PrayerSchedule.nextVisiblePrayerAfter(settings, occurrences, nowMs)
        }

        val currentTime = if (currentOcc != null) {
            PrayerSchedule.timeText(currentOcc.epochMs, zone)
        } else {
            // معاينة يدوية أو حدث بلا وقت مطابق: ساعة الآن بدل اختيار صلاة عشوائية.
            PrayerSchedule.timeText(nowMs, zone)
        }
        return AdhanCardTimes(
            currentTime = currentTime,
            nextLabel = nextOcc?.label.orEmpty(),
            nextTime = nextOcc?.let { PrayerSchedule.timeText(it.epochMs, zone) } ?: "--:--"
        )
    }
}
