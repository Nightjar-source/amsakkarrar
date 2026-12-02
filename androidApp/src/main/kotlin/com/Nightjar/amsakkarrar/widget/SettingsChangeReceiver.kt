package com.Nightjar.amsakkarrar.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.Nightjar.amsakkarrar.notifications.LiveNotificationManager
import com.Nightjar.amsakkarrar.notifications.PrayerAlarmScheduler

/**
 * مستقبل بث تغيير الإعدادات أو المدينة لحظيًا.
 * يحدث الودجتات والإشعار الحي والمنبهات والجدولة المحلية فور قيام المستخدم بتغيير
 * الإعدادات من داخل التطبيق أو الويدجت — يعمل أوفلاين بالكامل.
 */
class SettingsChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SETTINGS_CHANGED || intent.action == Intent.ACTION_LOCALE_CHANGED) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            runCatching { PrayerAlarmScheduler(appContext).rescheduleAll() }
            runCatching { WidgetRefreshWorker.syncPeriodic(appContext) }
            LiveNotificationManager.update(appContext)
            WidgetUpdater.updateAllAsync(appContext) {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SETTINGS_CHANGED = "com.Nightjar.amsakkarrar.ACTION_SETTINGS_CHANGED"
    }
}
