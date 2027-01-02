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
            platformNote = "على ويندوز وسطح المكتب لا يحتاج التطبيق لصلاحيات منبه دقيق أو بطارية؛ اختر المدينة يدويًا أو عبر IP."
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
