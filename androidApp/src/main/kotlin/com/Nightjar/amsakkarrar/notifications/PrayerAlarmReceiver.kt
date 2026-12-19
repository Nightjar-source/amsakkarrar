package com.Nightjar.amsakkarrar.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import com.Nightjar.amsakkarrar.widget.WidgetUpdater
import com.karrar.amsakiah.core.settings.AppDataStore

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerLabel = intent.getStringExtra(EXTRA_PRAYER) ?: return
        val prayerId = intent.getStringExtra(EXTRA_PRAYER_ID)
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = runCatching {
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "amsakkarrar:PrayerAlarmWake")?.apply {
                setReferenceCounted(false)
                acquire(15_000L)
            }
        }.getOrNull()

        val settings = SettingsLoader.load(context)
        // لا أذان ولا إشعار حي بلا إذن الإشعارات النظامي (الودجتات وحدها تُحدَّث).
        val notifAllowed = NotificationPermissionGate.isGranted(context)
        var suppressLiveAlert = false
        var fromLeadAlarm = false

        when (intent.action) {
            ACTION_ADHAN -> if (notifAllowed) {
                val serviceIntent = Intent(context, AdhanService::class.java).apply {
                    putExtra(AdhanService.EXTRA_PRAYER, prayerLabel)
                    putExtra(AdhanService.EXTRA_PRAYER_ID, prayerId)
                    putExtra(AdhanService.EXTRA_VIBRATE, settings.vibration)
                }
                val started = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                }.isSuccess
                if (!started) {
                    PrayerNotifier.showAdhanFallback(context, prayerLabel, prayerId)
                }
                // دخول وقت الصلاة يبدأ فترة جديدة: نصفر الإخفاء السابق لكن لا نُطلق صوت الإشعار الحي مع الأذان،
                // ونترك LiveNotificationManager يلتزم بوقت التفعيل المسبق (مثلاً قبل 15 دقيقة أو دائمي).
                AppDataStore.writeDismissedUntil(0L)
                suppressLiveAlert = true
            }
            ACTION_LIVE_LEAD -> if (notifAllowed) {
                // حلول وقت نافذة التنبيه المسبقة للإشعار الحي (قبل الصلاة بـ N دقيقة) — يعمل أوفلاين بالدقة.
                AppDataStore.writeDismissedUntil(0L)
                fromLeadAlarm = true
            }
            ACTION_LIVE_BOUNDARY -> if (notifAllowed) {
                // حلول وقت الصلاة نفسه عندما لا يُشغّل الأذان (أو الصلاة غير مختارة له):
                // تحديث صامت فوري للإشعار الحي إلى الصلاة التالية/إخفائه حسب نافذة الظهور.
                AppDataStore.writeDismissedUntil(0L)
                suppressLiveAlert = true
            }
        }

        // إعادة جدولة الأذان ونافذة/حد الإشعار الحي التالية تلقائيًا للعمل المتواصل أوفلاين.
        if (intent.action == ACTION_ADHAN ||
            intent.action == ACTION_LIVE_LEAD ||
            intent.action == ACTION_LIVE_BOUNDARY
        ) {
            runCatching { PrayerAlarmScheduler(context).rescheduleAll() }
        }
        runCatching {
            LiveNotificationManager.update(
                context = context,
                force = false,
                suppressAlert = suppressLiveAlert,
                fromLeadAlarm = fromLeadAlarm
            )
        }
        // تحديث الودجتات في الخلفية لا يمنع استمرار الإشعار/الأذان أعلاه.
        val pending = goAsync()
        WidgetUpdater.updateAllAsync(context) {
            runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
            pending.finish()
        }
    }

    companion object {
        const val ACTION_ADHAN = "com.Nightjar.amsakkarrar.ADHAN"
        const val ACTION_LIVE_LEAD = "com.Nightjar.amsakkarrar.LIVE_LEAD"
        const val ACTION_LIVE_BOUNDARY = "com.Nightjar.amsakkarrar.LIVE_BOUNDARY"
        const val EXTRA_PRAYER = "prayer_label"
        const val EXTRA_PRAYER_ID = "prayer_id"
        const val EXTRA_SOUND = "sound"
    }
}
