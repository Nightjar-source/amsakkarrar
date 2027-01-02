package com.karrar.amsakiah.ui.permissions

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private class AndroidPermissionController(private val context: Context) : PermissionController {

    override val capabilities: PermissionCapabilities = PermissionCapabilities(
        supportsNotifications = true,
        supportsLocation = true,
        supportsExactAlarm = Build.VERSION.SDK_INT >= 31,
        supportsBatteryExemption = true,
        supportsAutostart = true,
        supportsAppSettings = true
    )

    override var status by mutableStateOf(readStatus())
        private set

    private fun readStatus(): PermissionStatus {
        val notifications = if (Build.VERSION.SDK_INT >= 33) {
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()
        }
        val location = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val exact = if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        } else true
        val battery = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .isIgnoringBatteryOptimizations(context.packageName)
        return PermissionStatus(notifications, location, exact, battery)
    }

    override fun refresh() {
        status = readStatus()
    }

    /** هل يُظهر النظام تأكيدًا فوق التطبيق؟ false عندما يكون مرفوضًا نهائيًا («عدم السؤال مجددًا»). */
    private fun permanentlyDenied(permission: String): Boolean {
        if (Build.VERSION.SDK_INT < 33) return false
        val activity = context as? android.app.Activity
        val granted = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        if (granted) return false
        // إن لم يعد النظام يسمح بالسؤال (رفض نهائي) → لا فائدة من نافذة فوق التطبيق.
        return activity == null || !activity.shouldShowRequestPermissionRationale(permission)
    }

    /** هل سُئل المستخدم عن الموقع من قبل (على الأقل نافذة واحدة)؟ */
    private fun hasAskedLocation(): Boolean = com.karrar.amsakiah.core.settings.AppDataStore.locationAsked()
    private fun markLocationAsked() = com.karrar.amsakiah.core.settings.AppDataStore.markLocationAsked()

    private fun hasAskedNotifications(): Boolean = context.getSharedPreferences("karar_perms", Context.MODE_PRIVATE)
        .getBoolean("notif_asked", false)
    private fun markNotificationsAsked() {
        context.getSharedPreferences("karar_perms", Context.MODE_PRIVATE)
            .edit().putBoolean("notif_asked", true).apply()
    }

    override fun requestNotifications() {
        val granted = if (Build.VERSION.SDK_INT >= 33) {
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()
        }
        // ممنوحة أصلًا: لا نافذة ولا إعدادات — حدّث الحالة فقط.
        if (granted) {
            refresh()
            return
        }
        if (Build.VERSION.SDK_INT >= 33) {
            if (hasAskedNotifications() && permanentlyDenied(Manifest.permission.POST_NOTIFICATIONS)) {
                // الرفض النهائي بعد السؤال سابقاً: نفتح صفحة إشعارات التطبيق في النظام مباشرة.
                openNotificationSettings()
                return
            }
            markNotificationsAsked()
            notificationLauncher?.launch(Manifest.permission.POST_NOTIFICATIONS)
                ?: run { openNotificationSettings() }
        } else {
            openNotificationSettings()
        }
    }

    override fun requestLocation() {
        val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        // ممنوحة أصلًا (شائع بعد منحها سابقًا): لا نطلبها مجددًا ولا نفتح
        // إعدادات التطبيق — هذا هو سبب فتح الإعدادات رغم أن الموقع مفعّل.
        if (fine || coarse) {
            refresh()
            return
        }
        val refusedAll = !fine && !coarse

        // فتح الإعدادات فقط بعد أن مررنا بنافذة واحدة على الأقل + رفض نهائي منه —
        // وإلا فالنظام لن يُظهر النافذة مرة أخرى، فنصبح كمن «يتجاهل» النظام.
        if (refusedAll && hasAskedLocation() &&
            permanentlyDenied(Manifest.permission.ACCESS_FINE_LOCATION) &&
            permanentlyDenied(Manifest.permission.ACCESS_COARSE_LOCATION)
        ) {
            openAppSettings()
            return
        }
        markLocationAsked()
        openSettingsOnDenial = true
        locationLauncher?.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        ) ?: openAppSettings()
    }

    /**
     * إقلاع GPS: نطلب الإذن مرة واحدة فقط في أول تشغيل، وبلا أي فتح للإعدادات.
     * إن رفض المستخدم سابقًا نحترم قراره ونمضي إلى الاحتياطي (IP ثم تلميحات الجهاز).
     */
    override fun requestLocationIfNeverAsked(): Boolean {
        val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) return false
        if (hasAskedLocation()) return false
        markLocationAsked()
        openSettingsOnDenial = false
        locationLauncher?.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        ) ?: return false
        return true
    }

    override fun requestExactAlarm() {
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    override fun requestBatteryExemption() {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    override fun openAppSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /**
     * Xiaomi/POCO (MIUI/HyperOS): شاشة «البدء التلقائي» الخاصة بمركز الأمان لا تُفتح بروابط قياسية،
     * فنجرب مكوّن MIUI الرسمي أولًا ثم إعدادات التطبيق كاحتياط مضمون على كل الأجهزة.
     */
    override fun openAutostartSettings() {
        val launched = runCatching {
            context.startActivity(
                Intent().apply {
                    component = android.content.ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
        if (!launched) {
            val launchedOem = runCatching {
                context.startActivity(
                    Intent().apply {
                        component = android.content.ComponentName(
                            "com.miui.powerkeeper",
                            "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
                        )
                        putExtra("package_name", context.packageName)
                        putExtra("package_label", "إمساكية كرار")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            }.getOrDefault(false)
            if (!launchedOem) openAppSettings()
        }
    }

    override fun openNotificationSettings() {
        val opened = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }.isSuccess
        } else false
        if (!opened) openAppSettings()
    }

    var notificationLauncher: androidx.activity.result.ActivityResultLauncher<String>? = null
    var locationLauncher: androidx.activity.result.ActivityResultLauncher<Array<String>>? = null
    /** true فقط عند الطلب من واجهة الصلاحيات: الرفض بعده يفتح إعدادات التطبيق. */
    var openSettingsOnDenial: Boolean = false
}

@Composable
actual fun rememberPermissionController(): PermissionController {
    val context = LocalContext.current
    val controller = remember { AndroidPermissionController(context) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { controller.refresh() }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        controller.refresh()
        // طلب المالك (2026-12-17): عند رفض إذن الموقع من نافذة النظام نفتح
        // إعدادات التطبيق مباشرة كي لا يبقى المستخدم حائرًا (لا في إقلاع GPS).
        if (controller.openSettingsOnDenial && !controller.status.location) {
            controller.openSettingsOnDenial = false
            controller.openAppSettings()
        }
    }

    controller.notificationLauncher = notificationLauncher
    controller.locationLauncher = locationLauncher

    androidx.compose.runtime.LaunchedEffect(Unit) { controller.refresh() }
    // التحديث عند كل عودة للتطبيق: المستخدم قد يمنح الصلاحية أو يسحبها من
    // إعدادات النظام/الضبط السريع فنرى الحالة الجديدة فورًا بلا إعادة تشغيل.
    androidx.lifecycle.compose.LifecycleResumeEffect(controller) {
        controller.refresh()
        onPauseOrDispose { }
    }

    return controller
}
