package com.Nightjar.amsakkarrar

import android.Manifest
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.karrar.amsakiah.App
import com.karrar.amsakiah.core.AndroidAppContext
import com.karrar.amsakiah.core.audio.SoundTestBridge
import com.karrar.amsakiah.core.state.SettingsChangeBus
import com.karrar.amsakiah.ui.state.AppNavigationRequests
import com.karrar.amsakiah.ui.startup.StartupGate
import com.Nightjar.amsakkarrar.notifications.AdhanService
import com.Nightjar.amsakkarrar.notifications.LiveNotificationManager
import com.Nightjar.amsakkarrar.notifications.NotificationChannels
import com.Nightjar.amsakkarrar.notifications.NotificationPermissionGate
import com.Nightjar.amsakkarrar.notifications.PrayerAlarmScheduler
import com.Nightjar.amsakkarrar.widget.WidgetPinHelper
import com.Nightjar.amsakkarrar.widget.WidgetRefreshWorker
import com.Nightjar.amsakkarrar.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val settingsSyncScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * مزامنة فورية: أي تغيير في الإعدادات داخل التطبيق (المدينة، الطريقة،
     * التعديلات، الودجت، الإشعار الحي...) يحدّث الودجت الأربعة والإشعار
     * والمنبهات مباشرة دون انتظار إعادة فتح التطبيق.
     */
    private val settingsChangeListener: () -> Unit = {
        val appContext = applicationContext
        settingsSyncScope.launch {
            runCatching { WidgetUpdater.updateAll(appContext) }
            runCatching { LiveNotificationManager.update(appContext) }
            runCatching { PrayerAlarmScheduler(appContext).rescheduleAll() }
            runCatching { WidgetRefreshWorker.syncPeriodic(appContext) }
        }
    }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                LiveNotificationManager.update(this)
                PrayerAlarmScheduler(this).rescheduleAll()
            }
            // تحديث واجهة الصلاحيات وكل ما يعتمد على إذن الإشعارات فورًا.
            SettingsChangeBus.notifyChanged()
        }

    /**
     * طلب إذن الإشعارات النظامي تلقائيًا **بعد** استقرار الواجهة الرئيسية
     * (مرة واحدة فقط): لا نكسر الإقلاع بنافذة تظهر فوق السبلاش.
     */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (NotificationPermissionGate.isGranted(this)) return
        val prefs = getSharedPreferences("karar_perms", MODE_PRIVATE)
        if (prefs.getBoolean("notif_asked", false)) return
        prefs.edit().putBoolean("notif_asked", true).apply()
        runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // نُبقي سبلاش النظام حتى ترسم شاشة البداية الثانية أول إطار لها،
        // فيحدث الوصل بينهما على نفس الخلفية بلا وميض ولا قفزة أيقونة.
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { !StartupGate.contentReady }
        // Handoff سائل: بعد جهوزية شاشة Compose تحتها، تتلاشى أيقونة سبلاش النظام
        // مع تكبير بسيط (نابض إبطاء) بدل الاختفاء المفاجئ — نفس الخلفية #080514.
        splash.setOnExitAnimationListener { provider ->
            val icon = provider.iconView
            if (icon != null) {
                val handoff = android.view.animation.AnimationSet(true)
                handoff.addAnimation(
                    android.view.animation.AlphaAnimation(1f, 0f).apply {
                        duration = 240
                    }
                )
                handoff.addAnimation(
                    android.view.animation.ScaleAnimation(
                        1f, 1.12f, 1f, 1.12f,
                        android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f,
                        android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f
                    ).apply { duration = 240 }
                )
                handoff.duration = 240
                handoff.interpolator = android.view.animation.DecelerateInterpolator()
                handoff.fillAfter = true
                handoff.setAnimationListener(object : android.view.animation.Animation.AnimationListener {
                    override fun onAnimationStart(animation: android.view.animation.Animation?) = Unit
                    override fun onAnimationRepeat(animation: android.view.animation.Animation?) = Unit
                    override fun onAnimationEnd(animation: android.view.animation.Animation?) {
                        provider.remove()
                    }
                })
                icon.startAnimation(handoff)
            } else {
                provider.remove()
            }
        }
        // EE2E: الشرائط شفافة تمامًا بلا scrim — الخلفية المتدرجة للتطبيق هي التي
        // تظهر خلف أيقونات النظام، لا كتلة داكنة يفرضها Android (تباين افتراضي).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        // Android 10+: منع فرض scrim إضافي على شريط التنقل (كتلة سوداء).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        AndroidAppContext.init(this)
        com.karrar.amsakiah.core.settings.AppDataStore.initialize(this)
        NotificationChannels.createAll(this)
        WidgetPinHelper.install(this)
        installSoundTestBridge()
        PrayerAlarmScheduler(this).rescheduleAll()
        WidgetUpdater.updateAll(this)
        WidgetRefreshWorker.syncPeriodic(this)
        SettingsChangeBus.addListener(settingsChangeListener)
        intent?.getStringExtra("open_route")?.let { AppNavigationRequests.setPendingOpenRoute(it) }

        setContent {
            App()
        }
        // طلب إذن الإشعارات بعد أن تستقر الواجهة الرئيسية (لا فوق السبلاش).
        window.decorView.postDelayed({
            if (!isFinishing && !isDestroyed) requestNotificationPermissionIfNeeded()
        }, 1200L)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra("open_route")?.let { AppNavigationRequests.setPendingOpenRoute(it) }
    }

    override fun onDestroy() {
        SettingsChangeBus.removeListener(settingsChangeListener)
        settingsSyncScope.cancel()
        super.onDestroy()
    }

    /**
     * معايير الذاكرة في Google Play (فبراير 2027): نُحرِّر أي صور نقطية
     * مؤقتة عند دخول الخلفية حتى لا نحتفظ بـBitmap أثناء عدم ظهور الواجهة.
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            com.Nightjar.amsakkarrar.widget.ArcBackground.releaseCaches()
        }
    }

    override fun onResume() {
        super.onResume()
        WidgetUpdater.updateAll(this)
        // قد يكون المستخدم منح الإذن أو سحبه من إعدادات النظام أثناء الخلفية.
        runCatching { PrayerAlarmScheduler(this).rescheduleAll() }
        LiveNotificationManager.update(this)
    }

    /** زر «تجربة صوت الأذان» في الإعدادات يشغّل نفس خدمة الأذان الحقيقية. */
    private fun installSoundTestBridge() {
        SoundTestBridge.install(
            play = {
                runCatching {
                    val intent = Intent(this, AdhanService::class.java).apply {
                        action = AdhanService.ACTION_PREVIEW
                        putExtra(AdhanService.EXTRA_PRAYER, "تجربة")
                        putExtra(AdhanService.EXTRA_VIBRATE, false)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(intent)
                    } else {
                        startService(intent)
                    }
                }.isSuccess
            },
            showLive = {
                val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
                if (!granted) {
                    // لا يكفي «لا يحدث شيء» — اطلب الإذن أولًا بموافقة موحدة، وأخبر المستخدم.
                    Toast.makeText(this, "فعّل إذن الإشعارات أولًا لتجربة الإشعار", Toast.LENGTH_LONG).show()
                    getSharedPreferences("karar_perms", MODE_PRIVATE).edit().putBoolean("notif_asked", true).apply()
                    runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    false
                } else {
                    LiveNotificationManager.update(this, force = true)
                    true
                }
            },
            isSupported = true
        )
    }
}
