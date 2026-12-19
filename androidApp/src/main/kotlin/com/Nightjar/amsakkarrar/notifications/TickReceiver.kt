package com.Nightjar.amsakkarrar.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.Nightjar.amsakkarrar.widget.WidgetUpdater
import com.karrar.amsakiah.core.settings.AppDataStore

/**
 * تحديث لحظي: يبث النظام TIME_TICK كل دقيقة، وDATE_CHANGED/TIME_SET (TIME_CHANGED)
 * وTIMEZONE_CHANGED عند تغيير التاريخ/الساعة/المنطقة — يُحدِّث الودجت والإشعار
 * الحي فورًا (بدون كاش وبلا انتظار 15 د).
 */
class TickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_TIME_TICK &&
            action != Intent.ACTION_DATE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_USER_PRESENT
        ) return
        val appContext = context.applicationContext
        if (action == Intent.ACTION_TIME_TICK) {
            if (AppDataStore.readWidgetStyle("__live_was_enabled") == "true") {
                runCatching { LiveNotificationManager.update(appContext) }
            }
        } else if (action == Intent.ACTION_USER_PRESENT) {
            // عند إيقاظ الشاشة/فتح القفل: تحديث الودجت والإشعار الحي فورًا (بلا إعادة جدولة المنبهات).
            runCatching { LiveNotificationManager.update(appContext) }
        } else {
            runCatching { PrayerAlarmScheduler(appContext).rescheduleAll() }
            runCatching { LiveNotificationManager.update(appContext) }
        }
        val pending = goAsync()
        WidgetUpdater.updateAllAsync(appContext) { pending.finish() }
    }
}
