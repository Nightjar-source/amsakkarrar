package com.Nightjar.amsakkarrar.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.core.state.PrayerMeta
import com.karrar.amsakiah.core.state.PrayerSchedule
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus

/**
 * جدولة الأذان فقط (اختياري من الضبط) بالمنبهات الدقيقة لسبعة أيام قادمة،
 * وإعادة الجدولة عند الإقلاع أو تغيير الوقت/المنطقة الزمنية.
 *
 * لا يوجد إشعار تذكير منفصل: إشعارات التطبيق اثنان فقط — العدّاد الحي
 * وبطاقة الأذان — وكلاهما اختياري.
 */
class PrayerAlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun rescheduleAll() {
        val settings = SettingsLoader.load(context)
        // بلا إذن إشعارات لا نجدول أذانًا ولا إشعارًا حيًا (يُعاد الفحص عند
        // منح الإذن لأن الواجهة تستدعي rescheduleAll عبر SettingsChangeBus).
        val notifAllowed = NotificationPermissionGate.isGranted(context)
        val today = PrayerCalculator.todayDate(settings)

        // إلغاء كل ما سبق جدولته (بما فيه منبهات التذكير الملغاة من الإصدارات القديمة)
        for (day in 0..DAYS_AHEAD) {
            for (index in PrayerMeta.order.indices) {
                cancelAdhan(day, index)
                cancelLegacyReminder(day, index)
            }
        }
        cancel(PrayerAlarmReceiver.ACTION_LIVE_LEAD, LIVE_LEAD_REQUEST_CODE)
        cancel(PrayerAlarmReceiver.ACTION_LIVE_BOUNDARY, LIVE_BOUNDARY_REQUEST_CODE)

        val adhanIds = settings.adhanPrayers.toSet()
        val liveIds = PrayerCalculator.liveIds(settings, today).ifEmpty {
            PrayerCalculator.visibleIds(settings, today)
        }.toSet()
        val leadMs = settings.liveLeadMinutes.coerceAtLeast(0) * 60_000L
        var earliestLiveLeadTrigger: Pair<Long, String>? = null
        var earliestLiveBoundaryTrigger: Pair<Long, String>? = null

        // نفس الجدول الموحّد (`PrayerSchedule`) الذي تبني عليه اللقطة والإشعار والودجت:
        // تقريب الدقيقة واحد وطوابع مطلقة واحدة، فيقع الأذان في اللحظة المعروضة بالضبط.
        val dates = (0..DAYS_AHEAD).map { today.plus(DatePeriod(days = it)) }
        val dayIndex = dates.withIndex().associate { (index, date) -> date to index }
        val occurrences = PrayerSchedule.occurrences(settings, dates)
        val now = System.currentTimeMillis()

        for (occ in occurrences) {
            if (occ.epochMs <= now) continue
            val id = occ.id
            val triggerAt = occ.epochMs

            // منبه الأذان لا يُجدول إن بقي أقل من ثانيتين على الموعد (تفادي إطلاق فوري متكرر).
            val adhanScheduled =
                notifAllowed && settings.adhanEnabled && id in adhanIds && triggerAt > now + 2000
            if (adhanScheduled) {
                val day = dayIndex[occ.date] ?: continue
                val index = PrayerMeta.order.indexOf(id).coerceAtLeast(0)
                scheduleAdhan(day, index, id, triggerAt)
            }
            if (notifAllowed && settings.liveNotification && id in liveIds) {
                // نافذة الظهور المسبقة للإشعار الحي (liveLeadMinutes > 0) — إنذار واحد لأقرب نافذة.
                if (leadMs > 0) {
                    val leadAt = triggerAt - leadMs
                    if (leadAt > now + 2000 && (earliestLiveLeadTrigger == null || leadAt < earliestLiveLeadTrigger!!.first)) {
                        earliestLiveLeadTrigger = leadAt to id
                    }
                }
                // حلول وقت الصلاة نفسه: إن لم يكن منبه الأذان سيعمل لهذه الصلاة (الأذان مطفأ
                // أو الصلاة غير مختارة له)، نجدول إنذار حدّ دقيقًا يحدّث الإشعار الحي في اللحظة
                // نفسها (ينتقل للصلاة التالية أو يختفي إن لم تبدأ نافذتها) بدل انتظار التحديث الدوري.
                if (!adhanScheduled && triggerAt > now + 100 &&
                    (earliestLiveBoundaryTrigger == null || triggerAt < earliestLiveBoundaryTrigger!!.first)
                ) {
                    earliestLiveBoundaryTrigger = triggerAt to id
                }
            }
        }

        earliestLiveLeadTrigger?.let { (leadAt, prayerId) ->
            scheduleLiveLead(prayerId, leadAt)
        }
        earliestLiveBoundaryTrigger?.let { (triggerAt, prayerId) ->
            scheduleLiveBoundary(prayerId, triggerAt)
        }
    }

    private fun scheduleLiveLead(prayerId: String, triggerAt: Long) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_LIVE_LEAD
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER, PrayerMeta.label(prayerId))
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, prayerId)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            LIVE_LEAD_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // بلا setAlarmClock: لا نريد أيقونة منبه في شريط الحالة لمجرد نافذة إشعار.
        setExact(pending, triggerAt, alarmClock = false)
    }

    private fun scheduleLiveBoundary(prayerId: String, triggerAt: Long) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_LIVE_BOUNDARY
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER, PrayerMeta.label(prayerId))
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, prayerId)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            LIVE_BOUNDARY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExact(pending, triggerAt, alarmClock = false)
    }

    private fun scheduleAdhan(day: Int, index: Int, prayerId: String, triggerAt: Long) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_ADHAN
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER, PrayerMeta.label(prayerId))
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, prayerId)
            putExtra(PrayerAlarmReceiver.EXTRA_SOUND, "adhan")
        }
        val pending = PendingIntent.getBroadcast(
            context,
            adhanRequestCode(day, index),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExact(pending, triggerAt)
    }

    private fun setExact(pending: PendingIntent, triggerAt: Long, alarmClock: Boolean = true) {
        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            when {
                alarmClock && canExact -> {
                    // setAlarmClock أعلى أولوية في أندرويد للأذان: يتجاوز وضع السكون (Doze)
                    // وقيود شاومي/سامسونج/ون بلس/تكنو/هونر.
                    val showIntent = NotificationDesign.contentIntent(context)
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pending)
                }
                canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                else ->
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    private fun cancelAdhan(day: Int, index: Int) =
        cancel(PrayerAlarmReceiver.ACTION_ADHAN, adhanRequestCode(day, index))

    /**
     * إلغاء منبهات التذكير التي جدولتها الإصدارات السابقة (requestCode 5000+).
     * ضروري عند التحديث حتى لا يبقى إشعار ثالث قديم يعمل في الخلفية.
     */
    private fun cancelLegacyReminder(day: Int, index: Int) =
        cancel(LEGACY_REMINDER_ACTION, reminderRequestCode(day, index))

    /**
     * يجب أن يطابق الـIntent المُجدول في **العمل** (action) وليس فقط
     * requestCode؛ فـPendingIntent يقارن action ضمن هويته. غياب action هنا
     * كان يجعل الإلغاء يفشل، فتبقى منبهات الصلوات الملغاة تعمل في الخلفية.
     */
    private fun cancel(action: String, requestCode: Int) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            this.action = action
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    companion object {
        const val DAYS_AHEAD = 6
        private const val LEGACY_REMINDER_ACTION = "com.Nightjar.amsakkarrar.REMINDER"
        private const val LIVE_LEAD_REQUEST_CODE = 8901
        private const val LIVE_BOUNDARY_REQUEST_CODE = 8902
        private fun adhanRequestCode(day: Int, index: Int) = day * 100 + index
        private fun reminderRequestCode(day: Int, index: Int) = 5000 + day * 100 + index
    }
}
