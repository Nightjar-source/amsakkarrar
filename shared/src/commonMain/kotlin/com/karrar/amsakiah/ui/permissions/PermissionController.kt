package com.karrar.amsakiah.ui.permissions

import androidx.compose.runtime.Composable

data class PermissionStatus(
    val notifications: Boolean = false,
    val location: Boolean = false,
    val exactAlarm: Boolean = false,
    val batteryOptimized: Boolean = false,
    val summary: String = ""
)

/**
 * قدرات الصلاحيات الفعلية لكل نظام تشغيل:
 * تفصل واجهة الإعدادات تلقائيًا بين Android و iOS و Desktop (Windows) و Web PWA
 * فلا تُعرض أزرار المنبهات الدقيقة أو استثناء البطارية أو البدء التلقائي إلا على أندرويد.
 */
data class PermissionCapabilities(
    val supportsNotifications: Boolean = true,
    val supportsLocation: Boolean = true,
    val supportsExactAlarm: Boolean = false,
    val supportsBatteryExemption: Boolean = false,
    val supportsAutostart: Boolean = false,
    val supportsAppSettings: Boolean = false,
    val platformNote: String? = null
)

interface PermissionController {
    val status: PermissionStatus
    val capabilities: PermissionCapabilities
        get() = PermissionCapabilities()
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
