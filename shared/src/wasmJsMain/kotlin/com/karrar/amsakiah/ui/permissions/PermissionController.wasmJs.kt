package com.karrar.amsakiah.ui.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberPermissionController(): PermissionController = remember {
    object : PermissionController {
        override val capabilities = PermissionCapabilities(
            supportsNotifications = false,
            supportsLocation = false,
            supportsExactAlarm = false,
            supportsBatteryExemption = false,
            supportsAutostart = false,
            supportsAppSettings = false,
            platformNote = "في نسخة الويب التقدمي (PWA) تُدار الصلاحيات من إعدادات المتصفح مباشرة؛ يمكنك اختيار مدينتك من القائمة أو عبر IP دون أذونات أندرويد."
        )
        override val status = PermissionStatus(
            notifications = false,
            location = false,
            exactAlarm = false,
            batteryOptimized = false
        )
        override fun refresh() = Unit
        override fun requestNotifications() = Unit
        override fun requestLocation() = Unit
        override fun requestExactAlarm() = Unit
        override fun requestBatteryExemption() = Unit
        override fun openAppSettings() = Unit
        override fun openNotificationSettings() = Unit
    }
}
