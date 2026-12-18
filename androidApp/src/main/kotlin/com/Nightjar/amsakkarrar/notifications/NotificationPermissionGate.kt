package com.Nightjar.amsakkarrar.notifications

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * بوابة إذن الإشعارات النظامي (`POST_NOTIFICATIONS` على Android 13+).
 *
 * **القرار (طلب المالك 2026-12-17):** لا يبدأ أي صوت أذان ولا إشعار حي ولا
 * منبه أذان إلا بعد منح الإذن فعليًا من النظام. الرفض = تعطيل كامل بلا أي
 * محاولة نشر صامتة أو جدولة منبهات بلا فائدة.
 *
 * تفحص الشرطين معًا:
 * 1) منح الصلاحية نفسها (API 33+).
 * 2) مفتاح «إظهار الإشعارات» العام للتطبيق في النظام (قد يكون مغلقًا حتى
 *    بعد منح الصلاحية — مستخدم Samsung/Xiaomi/Oppo يعطّله من الضبط السريع).
 */
object NotificationPermissionGate {

    fun isGranted(context: Context): Boolean {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (manager != null && !manager.areNotificationsEnabled()) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
