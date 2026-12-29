package com.karrar.amsakiah

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.karrar.amsakiah.ui.permissions.rememberPermissionController
import com.karrar.amsakiah.ui.state.AppState
import com.karrar.amsakiah.core.weather.WeatherInfo
import com.karrar.amsakiah.core.weather.fetchWeather
import com.karrar.amsakiah.core.jinan.MonthAlmanacCache
import com.karrar.amsakiah.core.jinan.buildMonthAlmanac
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.ui.components.GlassCard
import com.karrar.amsakiah.ui.components.SpringDialog
import com.karrar.amsakiah.ui.navigation.AppShell
import com.karrar.amsakiah.ui.splash.SplashScreen
import com.karrar.amsakiah.ui.theme.KararTheme
import com.karrar.amsakiah.ui.motion.motionEffects
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun App(onReady: () -> Unit = {}) {
    val state = remember { AppState() }
    var weather by remember { mutableStateOf<WeatherInfo?>(null) }
    var showSplash by remember { mutableStateOf(true) }
    val permissions = rememberPermissionController()

    DisposableEffect(state) {
        onDispose { state.dispose() }
    }

    // تهيئة قاعدة المدن الأوفلاين (‏‎8.7MB‎‏) + الاكتشاف الذكي للمدينة عبر IP عند أول تثبيت.
    // قاعدة المدن هي أثقل خطوة إقلاع؛ لذلك على الويب نُبقي شاشة الإقلاع (HTML)
    // ظاهرة حتى تنتهي، ثم نُبلّغ `onReady` فتُخفى — فلا شاشة بيضاء/فارغة أبدًا.
    LaunchedEffect(Unit) {
        runCatching { state.prepareCities() }
        onReady()

        // الاكتشاف التلقائي للمرة الأولى فقط — بلا صلاحيات ولا انتظار:
        // تلميح المنطقة الزمنية/البلد أوفلاين أولًا (بغداد، العراق افتراضيًا)،
        // ثم IP كخيار تلقائي ثانٍ إن توفر الإنترنت. GPS يُطلب فقط باختيار المستخدم.
        runCatching { state.autoDetectLocationOnStartup() }
    }

    // مزامنة المواقيت أونلاين (API) من ملف الكفيل عند اختيار المستخدم لمصدر API
    var previousDataSource by remember { mutableStateOf(state.settings.dataSource) }
    LaunchedEffect(
        state.settings.dataSource,
        state.settings.latitude,
        state.settings.longitude,
        state.settings.methodCode,
        state.settings.asrMethod
    ) {
        val prevSource = previousDataSource
        previousDataSource = state.settings.dataSource
        if (state.settings.dataSource == "api") {
            val today = PrayerCalculator.todayDate(state.settings)
            val ok = withContext(Dispatchers.Default) {
                com.karrar.amsakiah.core.network.OnlinePrayerTimes.syncFor(state.settings, today)
            }
            if (ok) {
                state.tick()
                state.showToast(
                    "تمت المزامنة الأونلاين بنجاح",
                    com.karrar.amsakiah.ui.state.ToastKind.SUCCESS,
                    section = com.karrar.amsakiah.ui.state.ToastSection.GENERAL
                )
            } else {
                // حسب ملف الكفيل: المزامنة الأونلاين لا تعمل بدون إنترنت — نُنبّه المستخدم ولا نُعطّل الحساب الأوفلاين.
                state.showToast(
                    "النت لا يعمل — لا يمكن المزامنة الأونلاين",
                    com.karrar.amsakiah.ui.state.ToastKind.ERROR,
                    section = com.karrar.amsakiah.ui.state.ToastSection.GENERAL
                )
            }
        } else if (prevSource == "api") {
            // عند التحويل من الأونلاين إلى الأوفلاين: توست تأكيد واضح (كان غائبًا سابقًا).
            state.showToast(
                "تم الانتقال إلى وضع الأوفلاين — المحرك الفلكي يعمل بدون إنترنت",
                com.karrar.amsakiah.ui.state.ToastKind.SUCCESS,
                section = com.karrar.amsakiah.ui.state.ToastSection.GENERAL
            )
        }
    }

    // المعالجة المسبقة لمفاتيح الجنان (تُقل بعد الإقلاع، على خيط خلفي):
    // 1) فهرس الأعمال المسبق (DeedIndex) — تطبيع كل عنوان مرة واحدة فقط.
    // 2) تحليل JSON كامل للكتاب (~2.9MB) مرة واحدة لكل جلسة.
    // 3) بناء منقصة الأشهر الاثني عشر وتخزينها — فتح «أعمال اليوم» أو تبديل
    //    الشهر لا يظهر أي «جارٍ الفحص» ولا يتجمّد التطبيق.
    LaunchedEffect(Unit) {
        // على الويب (WasmJS) يوجد خيط تنفيذ واحد: أي عمل ثقيل يُجمّد الرسم كليًا.
        // لذلك نؤجل البدء، ونترك نصوص مفاتيح الجنان للشاشات التي تطلبها (AppShell
        // وUnifiedReaderScreen يستدعيان prepareJinanContent عند أول فتح)،
        // ونبني الشهر الحالي فقط ونترك البقية لشاشة الأعمال (تبنيها عند الطلب).
        val web = com.karrar.amsakiah.ui.platform.isWebUi
        if (web) delay(1200)

        if (!web) {
            // 1) فهرس الأعمال المسبق (DeedIndex) — تطبيع كل عنوان مرة واحدة فقط.
            withContext(Dispatchers.Default) { runCatching { com.karrar.amsakiah.core.jinan.DeedIndex.warmUp() } }
            // 2) تحليل JSON كامل لمفاتيح الجنان (~2.9MB) مرة واحدة لكل جلسة.
            runCatching { state.prepareJinanContent() }
            // 3) تسخين المصحف الشريف لفتح أي سورة فورًا.
            withContext(Dispatchers.Default) {
                runCatching {
                    if (!com.karrar.amsakiah.core.quran.QuranTexts.isLoaded) {
                        val bytes = com.karrar.amsakiah.resources.Res.readBytes("files/quran_texts.json")
                        com.karrar.amsakiah.core.quran.QuranTexts.load(bytes)
                        com.karrar.amsakiah.core.quran.QuranTexts.formattedSurah(1)
                    }
                }
            }
        }

        // 4) منقصة الشهر الحالي (أهم شاشة) — ثم بقية الأشهر على المنصات الأصلية فقط.
        val settings = state.settings
        val today = PrayerCalculator.todayDate(settings)
        val hijri = PrayerCalculator.hijriFor(settings, today)
        withContext(Dispatchers.Default) {
            runCatching {
                val current = buildMonthAlmanac(settings, hijri.year, hijri.monthNum, today)
                MonthAlmanacCache.put(current, settings.hijriOffset)
            }
        }
        if (web) return@LaunchedEffect
        for (month in 1..12) {
            if (month == hijri.monthNum) continue
            withContext(Dispatchers.Default) {
                runCatching {
                    val almanac = buildMonthAlmanac(settings, hijri.year, month, today)
                    MonthAlmanacCache.put(almanac, settings.hijriOffset)
                }
            }
        }
    }

    // المؤقّت العام (ثانية واحدة) — يتوقف تمامًا عند خروج التطبيق من المقدمة
    // حتى لا يوقظ المعالج كل ثانية في الخلفية. وفي كل عودة للمقدمة نزامن
    // حالة الموقع بصمت: إن صار مفعّلًا تتلاشى كبسولة «معطّلة» ويعود التطبيق للعمل.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            state.tick()
            // إن كان آخر خطأ هو إطفاء خدمة الموقع — أعد الفحص بصمت.
            if (state.locationServiceDisabled) {
                if (state.syncLocationSystemState() && state.settings.useGps) {
                    try {
                        state.detectLocation()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // صامت — لا نزعج المستخدم إن فشلت إعادة الكشف على العودة
                    }
                }
            }
            while (true) {
                delay(1000)
                state.tick()
            }
        }
    }

    // مدة السبلاش الدنيا + طلب إذن الإشعارات بعد انتهاء شاشة البداية بثوانٍ، مع تذكير ذكي دوري كل 3 أيام إذا نسي المستخدم تفعيله
    LaunchedEffect(Unit) {
        // على الويب توجد شاشة إقلاع HTML مطابقة للسبلاش؛ فلا حاجة لإطالة سبلاش Compose.
        delay(if (com.karrar.amsakiah.ui.platform.isWebUi) 520L else 1200L)
        showSplash = false
        delay(1800)
        permissions.refresh()
        if (!permissions.status.notifications) {
            if (state.settings.lastNotifPermReminderMs == 0L) {
                state.update { it.copy(lastNotifPermReminderMs = state.now.toEpochMilliseconds()) }
                permissions.requestNotifications()
            } else if (state.settings.adhanEnabled || state.settings.liveNotification) {
                val nowMs = state.now.toEpochMilliseconds()
                val threeDaysMs = 3L * 24L * 60L * 60L * 1000L
                if (nowMs - state.settings.lastNotifPermReminderMs >= threeDaysMs) {
                    state.update { it.copy(lastNotifPermReminderMs = nowMs) }
                    state.showToast(
                        "فعّل إشعارات النظام لاستقبال الأذان والعدّاد بوقتها",
                        com.karrar.amsakiah.ui.state.ToastKind.ERROR,
                        "تفعيل من النظام",
                        com.karrar.amsakiah.ui.state.ToastSection.NOTIFICATIONS
                    )
                }
            }
        }
    }

    // الطقس الاختياري (إنترنت) — يتوقف في الخلفية ولا يستهلك شبكة/بطارية.
    LaunchedEffect(
        lifecycleOwner,
        state.settings.latitude,
        state.settings.longitude,
        state.settings.showWeather
    ) {
        if (!state.settings.showWeather) {
            weather = null
            com.karrar.amsakiah.core.settings.SettingsStorage.writeWeather("", -1)
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val fresh = runCatching {
                    fetchWeather(state.settings.latitude, state.settings.longitude)
                }.getOrNull()
                // لا نمسح القيمة القديمة عند فشل التحديث: يمنع وميض اختفاء الطقس.
                if (fresh != null) {
                    weather = fresh
                    val summary = com.karrar.amsakiah.ui.sky.WeatherVisuals.summary(fresh.temperatureC, fresh.code)
                    com.karrar.amsakiah.core.settings.SettingsStorage.writeWeather(summary, fresh.code)
                }
                delay(20 * 60 * 1000L)
            }
        }
    }

    // الوضع (تلقائي/فاتح/مظلم) يُقرأ من الإعدادات فيتبدّل فورًا بلا إعادة تشغيل.
    KararTheme(mode = state.settings.themeMode) {
        // حجم الخط المختار من الضبط يُطبَّق عالميًا على كل النصوص.
        val baseDensity = LocalDensity.current
        val scaledFont = baseDensity.fontScale * state.settings.fontScale
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalDensity provides Density(baseDensity.density, scaledFont)
        ) {
            // لا طبقة خلفية صلبة هنا: الشل يرسم خلفية واحدة full-bleed خلف
            // أشرطة النظام، والمحتوى وحده يُزاح — فلا كتل لونية على الحواف.
            Box(Modifier.fillMaxSize()) {
                AppShell(state = state, weather = weather)

                AnimatedVisibility(
                    visible = showSplash,
                    exit = fadeOut(animationSpec = motionEffects())
                ) {
                    SplashScreen(settings = state.settings)
                }
            }
        }
    }
}
