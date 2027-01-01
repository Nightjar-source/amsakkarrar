package com.Nightjar.amsakkarrar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock

/**
 * إنذارات دقيقة لبناء الودجت في وقته — مساران مستقلان:
 *
 * 1) [ACTION] — استباق انتهاء العدّاد بنحو ثانيتين (`PRE_SWITCH_LEAD_MS`):
 *    يُعاد بناء الودجت واللقطة قد انتقلت للصلاة التالية (هامش 2.4s) فيكون
 *    الانتقال سلسًا بلا ومضة صفر/سالب. (يبقى صالحًا أيضًا لو أُرسل عند الصفر.)
 * 2) [ACTION_SKY] — لحظة تحوّل لون السماء (فجر/شروق/زوال/عصر/غروب/مغرب/شفق).
 *
 * لماذا إنذارًا بدل WorkManager؟
 * - `Chronometer` في أندرويد **لا يتوقف عند الصفر**: بعد تجاوز الأساس يعرض
 *   السالب (‎`R.string.negative_duration`‎) ويبقى عليه حتى يصل تحديث الودجت.
 *   أول ظهور للسالب ≈ 1001ms بعد الأساس لأن النقرات محاذاة له.
 * - WorkManager يجدول المهام بتأخير غير دقيق، وقد يتأخر دقائق في وضع السكون
 *   (Doze) أو بفضل قيود شاومي/سامسونج/ون بلس — فتظهر نافذة سالبة طويلة.
 * - `setExactAndAllowWhileIdle` يوقظ الجهاز في الموعد نفسه فيعيد بناء الودجت
 *   قبل الصفر بقليل بهدف جديد ومدة موجبة، فينقلب العدّاد بلا أي إطار سالب —
 *   ويتغيّر لون الخلفية عند تحوّله تمامًا لا عندما يصل العامل الدوري المحدّد
 *   بفارق قد يبلغ 15 دقيقة.
 *
 * الأذونات `SCHEDULE_EXACT_ALARM` و`USE_EXACT_ALARM` معلنة في البيان؛ وعند
 * رفض المستخدم الدقّة نعود إلى `setAndAllowWhileIdle` ثم تكمل شبكة WorkManager.
 *
 * ملاحظة: لا يُستخدم `setAlarmClock` هنا عمداً — فهو يضيف أيقونة منبه في شريط
 * الحالة، بينما نحتاج إخفاءً دقيقًا فقط.
 */
object WidgetBoundaryAlarm {

    const val ACTION = "com.Nightjar.amsakkarrar.WIDGET_BOUNDARY"
    const val ACTION_SKY = "com.Nightjar.amsakkarrar.WIDGET_SKY_TRANSITION"
    const val ACTION_PROGRESS = "com.Nightjar.amsakkarrar.WIDGET_PROGRESS_SYNC"
    private const val REQUEST_CODE = 7701
    private const val SKY_REQUEST_CODE = 7702
    private const val PROGRESS_REQUEST_CODE = 7703

    /**
     * يجدول إعادة بناء الودجت بعد [delayMillis] (المستدعي يطرح الاستباق قبل الصلاة)
     * ويُعيد true عند نجاح جدولة إنذار (دقيق أو شبه دقيق). لا يرمي استثناءات إطلاقًا.
     */
    fun schedule(context: Context, delayMillis: Long): Boolean =
        setAlarm(context, delayMillis, boundaryPendingIntent(context))

    /** نفس الجدولة لكن لحظة التحوّل اللوني التالي — مسار مستقل تمامًا. */
    fun scheduleSky(context: Context, delayMillis: Long): Boolean =
        setAlarm(context, delayMillis, skyPendingIntent(context))

    /** جدولة تحديث شريط التقدم ليبقى متزامنًا مع حركة العدّاد (دون استنزاف بطارية). */
    fun scheduleProgress(context: Context, delayMillis: Long): Boolean =
        setAlarm(context, delayMillis, progressPendingIntent(context))

    /** إلغاء إنذار العدّاد (عند غياب ودجت مثبّت حتى لا نوقظ الجهاز بلا داعٍ). */
    fun cancel(context: Context) {
        cancelAlarm(context, boundaryPendingIntent(context, createIfMissing = false))
    }

    /** إلغاء إنذار التحوّل اللوني. */
    fun cancelSky(context: Context) {
        cancelAlarm(context, skyPendingIntent(context, createIfMissing = false))
    }

    /** إلغاء إنذار مزامنة شريط التقدم. */
    fun cancelProgress(context: Context) {
        cancelAlarm(context, progressPendingIntent(context, createIfMissing = false))
    }

    private fun setAlarm(context: Context, delayMillis: Long, pending: PendingIntent?): Boolean {
        if (pending == null) return false
        val appContext = context.applicationContext
        val at = SystemClock.elapsedRealtime() + delayMillis.coerceAtLeast(0L)
        return runCatching {
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            when {
                // قبل Marshmallow لا توجد قيود على الدقّة
                Build.VERSION.SDK_INT < Build.VERSION_CODES.M ->
                    alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending)

                // Android 12+ يرفض setExactAndAllowWhileIdle بلا إذن صريح،
                // فيجب الفحص أولًا وإلا رمي SecurityException.
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                    alarmManager.canScheduleExactAlarms() ->
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending
                    )

                else ->
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending
                    )
            }
            true
        }.getOrDefault(false)
    }

    private fun cancelAlarm(context: Context, pending: PendingIntent?) {
        if (pending == null) return
        val appContext = context.applicationContext
        runCatching {
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    private fun boundaryPendingIntent(context: Context, createIfMissing: Boolean = true): PendingIntent? =
        intentFor(context, ACTION, REQUEST_CODE, createIfMissing)

    private fun skyPendingIntent(context: Context, createIfMissing: Boolean = true): PendingIntent? =
        intentFor(context, ACTION_SKY, SKY_REQUEST_CODE, createIfMissing)

    private fun progressPendingIntent(context: Context, createIfMissing: Boolean = true): PendingIntent? =
        intentFor(context, ACTION_PROGRESS, PROGRESS_REQUEST_CODE, createIfMissing)

    private fun intentFor(
        context: Context,
        action: String,
        requestCode: Int,
        createIfMissing: Boolean
    ): PendingIntent? {
        val intent = Intent(context, WidgetBoundaryReceiver::class.java).apply {
            this.action = action
        }
        val flags = if (createIfMissing) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            // FLAG_NO_CREATE يعيد null إن لم يكن هناك إنذار مجدول — فلا شيء لإلغائه.
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }
}
