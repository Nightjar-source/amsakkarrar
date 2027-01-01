package com.Nightjar.amsakkarrar.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.Nightjar.amsakkarrar.notifications.LiveNotificationManager

/**
 * يستقبل إنذار الاستباق قبل انتهاء عدّاد الودجت (نحو ثانيتين) أو تحوّل السماء
 * أو مزامنة شريط التقدم، ويعيد بناء الودجتات والإشعار الحي فورًا بأقل تأخير ممكن.
 */
class WidgetBoundaryReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != WidgetBoundaryAlarm.ACTION &&
            action != WidgetBoundaryAlarm.ACTION_SKY &&
            action != WidgetBoundaryAlarm.ACTION_PROGRESS
        ) return

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = if (action == WidgetBoundaryAlarm.ACTION) {
            runCatching {
                pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "amsakkarrar:WidgetBoundaryWake")?.apply {
                    setReferenceCounted(false)
                    acquire(6_000L)
                }
            }.getOrNull()
        } else null

        val pending = goAsync()
        WidgetUpdater.updateAllAsync(context) {
            runCatching { LiveNotificationManager.update(context) }
            runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
            runCatching { pending.finish() }
        }
    }
}
