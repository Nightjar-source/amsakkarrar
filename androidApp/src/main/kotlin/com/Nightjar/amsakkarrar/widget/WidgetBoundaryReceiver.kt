package com.Nightjar.amsakkarrar.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.Nightjar.amsakkarrar.notifications.LiveNotificationManager

/**
 * يستقبل لحظة انتهاء عدّاد الودجت ويعيد بناء الودجتات فورًا.
 *
 * لماذا مستقبل منفصل عن `PrayerAlarmReceiver`؟
 * - مسار هذا المستقبل يجب أن يكون **قصيرًا وسريعًا**: أمامنا هامش أقل من
 *   ثانية قبل أن يبدأ `Chronometer` بعرض السالب، فلا نريد أن تمرّ قبله رسائل
 *   الأذان أو إعادة جدولة المنبهات.
 * - أيضًا لا نريد المخاطرة بتغيير سلوك الأذان/الإشعار الحي في ملف واحد.
 *
 * بعد التحديث يستدعي `WidgetUpdater.refreshInternal` جدولة الحد التالي
 * تلقائيًا، فيستمر السلسلة أوفلاين دون أي خدمة أو حلقة تعمل في الخلفية.
 */
class WidgetBoundaryReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        // المساران يعيدان بناء الودجت بنفس الطريقة القصيرة السريعة:
        // انتهاء العدّاد، أو تحوّل لون السماء ليطابق شاشة «اليوم» في موعده.
        if (action != WidgetBoundaryAlarm.ACTION && action != WidgetBoundaryAlarm.ACTION_SKY) return

        val pending = goAsync()
        // الودجت أولًا لأن العدّاد هو سبب هذا المسار؛ ثم الإشعار الحي للتكافؤ
        // مع ما كان يفعله WidgetRefreshWorker.doWork.
        // onDone تُستدعى مرة واحدة فقط من updateAllAsync، فـfinish آمنة هنا.
        WidgetUpdater.updateAllAsync(context) {
            runCatching { LiveNotificationManager.update(context) }
            runCatching { pending.finish() }
        }
    }
}
