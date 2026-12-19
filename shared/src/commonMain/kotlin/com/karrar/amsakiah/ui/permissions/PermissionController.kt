package com.karrar.amsakiah.ui.permissions

import androidx.compose.runtime.Composable

data class PermissionStatus(
    val notifications: Boolean = false,
    val location: Boolean = false,
    val exactAlarm: Boolean = false,
    val batteryOptimized: Boolean = false,
    val summary: String = ""
)

interface PermissionController {
    val status: PermissionStatus
    fun refresh()
    fun requestNotifications()
    fun requestLocation()

    /**
     * طلب الموقع **مرة واحدة فقط عند أول تشغيل** (لتفعيل GPS فورًا بلا إنترنت).
     *
     * تختلف عن [requestLocation] في أنها:
     * - لا تزعج المستخدم إن سُئل سابقًا (رفض سابق = احترام القرار، بلا نافذة).
     * - لا تفتح إعدادات التطبيق أبدًا — هذا الإجراء من واجهة الصلاحيات لا الإقلاع.
     *
     * @return true إن أُطلقت نافذة النظام فعلًا (ينتظر المستدعي نتيجتها).
     */
    fun requestLocationIfNeverAsked(): Boolean = false

    fun requestExactAlarm()
    fun requestBatteryExemption()
    /** فتح شاشة البدء التلقائي (Autostart) على MIUI/HyperOS مع رجوع آمن لإعدادات التطبيق. */
    fun openAutostartSettings() = openAppSettings()
    fun openAppSettings()
    fun openNotificationSettings()
}

@Composable
expect fun rememberPermissionController(): PermissionController
