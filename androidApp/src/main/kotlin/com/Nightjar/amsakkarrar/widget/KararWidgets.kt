package com.Nightjar.amsakkarrar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.Nightjar.amsakkarrar.MainActivity
import com.Nightjar.amsakkarrar.R
import com.Nightjar.amsakkarrar.notifications.PrayerEntry
import com.Nightjar.amsakkarrar.notifications.PrayerSnapshot
import com.Nightjar.amsakkarrar.notifications.PrayerSnapshotLoader
import com.Nightjar.amsakkarrar.widget.ArcBackground
import com.Nightjar.amsakkarrar.notifications.SettingsLoader
import com.karrar.amsakiah.core.jinan.DailyDeed
import com.karrar.amsakiah.core.jinan.DailyDeedSource
import com.karrar.amsakiah.core.jinan.dailyDeeds
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.ui.theme.SkyTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

// ---------- ألوان الويدجت ----------
private val WidgetCard = Color(0x33000000)
private val WidgetActive = Color(0x26FFB432)
private val DayGradient = Color(0xFFFF9F1C)
private val NightGradient = Color(0xFF80A1D4)

/**
 * حبر الودجت المتباين مع خلفيته الفعلية (سماء ARC أو خلفية النمط) — يوفّره
 * [WidgetFrame] عبر [androidx.compose.runtime.CompositionLocalProvider] لكل عناصر المحتوى،
 * فيختار أبيض أو داكنًا وفق WCAG / Material 3 عبر [WidgetInk].
 */
private val LocalWidgetInk = androidx.compose.runtime.staticCompositionLocalOf<WidgetInk.Palette?> { null }

@Composable
private fun inkPrimary(): Color = LocalWidgetInk.current?.primaryColor ?: Color(0xFFFFFFFF)

@Composable
private fun inkSecondary(): Color = LocalWidgetInk.current?.secondaryColor ?: Color(0xFFE2E8F0)

@Composable
private fun inkMuted(): Color = LocalWidgetInk.current?.mutedColor ?: Color(0xFFCBD5E1)

@Composable
private fun inkAccent(): Color = LocalWidgetInk.current?.accentColor ?: Color(0xFFFFD700)

/**
 * ثلاث درجات تكيّف، تُحسب من حجم الودجت الفعلي على الشاشة:
 * - COMPACT: 2×2 (يُخفى غير الأساسي)
 * - MEDIUM : 4×3
 * - LARGE  : 4×4 و4×5 (كل العناصر)
 */
internal enum class WidgetTier { COMPACT, MEDIUM, LARGE }

@Composable
private fun rememberWidgetTier(): WidgetTier {
    val size = LocalSize.current
    // على Android 7–11 لا يوفّر المشغّل أبعادًا دقيقة، وقد تصل القيمة صفرًا
    // عند أول تركيب. نرجع إلى MEDIUM بدل الانهيار إلى COMPACT، لأن COMPACT
    // يُخفي الصلوات ويُظهر الودجت ناقصًا على أجهزة قديمة.
    if (size.width <= 0.dp || size.height <= 0.dp) return WidgetTier.MEDIUM
    // العرض هو الفيصل: 2 أعمدة = مصغّر، 4 أعمدة = كامل. الارتفاع يكمّل الحالة.
    return when {
        size.width < 200.dp || size.height < 120.dp -> WidgetTier.COMPACT
        size.width < 300.dp || size.height < 250.dp -> WidgetTier.MEDIUM
        else -> WidgetTier.LARGE
    }
}

private fun color(value: Color): ColorProvider = ColorProvider(value)

private fun launchIntent(context: Context, openRoute: String? = null): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_MAIN
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (openRoute != null) putExtra("open_route", openRoute)
    }

/** الصلاة الظاهرة في الودجت — من نوات الضبط مباشرة (نفس «القوس»). */
private fun PrayerSnapshot.widgetEntries(): List<PrayerEntry> {
    // الإدخالات مفلترة بحسب visiblePrayers في الإعدادات أصلًا — لا نكررها هنا.
    return entries
}

private fun tierPadding(tier: WidgetTier): Dp = when (tier) {
    WidgetTier.COMPACT -> 9.dp
    WidgetTier.MEDIUM -> 13.dp
    WidgetTier.LARGE -> 17.dp
}

private fun tierCorner(tier: WidgetTier): Dp = when (tier) {
    WidgetTier.COMPACT -> 22.dp
    WidgetTier.MEDIUM -> 28.dp
    WidgetTier.LARGE -> 32.dp
}

// ============================================================================
//  الإطار المتكيّف — خلفية + حدود + زر إعدادات + فتح التطبيق
// ============================================================================

/**
 * إطار الودجت — يتكيّف هندسيًا حسب المصنع (حواف سامسونج/شاومي/أوبو/غوغل…)
 * ويستخدم نفس خوارزمية «القوس» للون الخلفية عند اختيار النمط قوسُ السماء.
 *
 * الحواف حسب المصنع:
 * - Samsung One UI: 46dp · Xiaomi/Redmi/Poco: 40dp · OPPO/realme/OnePlus/vivo: 34dp
 * - Tecno/Infinix/itel: 30dp · Google: 28dp · الافتراضي: 34dp.
 * COMPACT تنحدر بـ12dp، MEDIUM تنحدر بـ6dp.
 */
@Composable
private fun WidgetFrame(
    context: Context,
    appWidgetId: Int,
    tier: WidgetTier,
    center: Boolean = true,
    snapshot: PrayerSnapshot,
    openRoute: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    // نسخة ألوان خفيفة واحدة — قراءة متزامنة O(1) من كاش الذاكرة (0ms)،
    // بلا suspend ولا دورة حياة، ومعزولة تمامًا عن ألوان واجهات التطبيق.
    val widgetColors = WidgetColors.snapshot(context, appWidgetId)
    val background = widgetColors.composeBackground
    val isArc = widgetColors.isArc
    val isBlur = WidgetStyleStore.current(context, appWidgetId) == WidgetStyleStore.BLUR
    val ink = remember(appWidgetId, widgetColors, snapshot.nowSeconds) {
        WidgetInk.forWidget(context, appWidgetId, snapshot)
    }
    val skyColors = remember(snapshot.nowSeconds, snapshot.skyTimes) {
        SkyTheme.getDynamicSkyColors(snapshot.nowSeconds.toFloat(), snapshot.skyTimes)
    }
    val border = if (isArc) {
        skyColors.third.copy(alpha = 0.75f) // skyGlow — يتبع وقت اليوم
    } else {
        widgetColors.composeBorder
    }
    val radius = when (tier) {
        WidgetTier.COMPACT -> (oemCornerRadius() - 12).coerceAtLeast(10)
        WidgetTier.MEDIUM -> (oemCornerRadius() - 6).coerceAtLeast(14)
        WidgetTier.LARGE -> oemCornerRadius()
    }
    val outerRadius = radius.dp
    val innerRadius = (radius - 2).dp
    val pad = tierPadding(tier)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(color(border))
            .cornerRadius(outerRadius)
    ) {
        // قوس السماء: خلفية مولّدة ديناميكيًا (Bitmap) حرفيًا مطابقة لتدرّج القوس الأصلي
        // — يحدث عند كل تحديث عبر WorkManager أو فتح التطبيق (لحظي وليس كل 15 د فقط).
        if (isArc) {
            AndroidRemoteViews(
                remoteViews = ArcBackground.backgroundRemoteViews(
                    context = context,
                    nowSeconds = snapshot.nowSeconds,
                    weatherCode = snapshot.weatherCode,
                    sunriseHour = snapshot.sunriseHour,
                    sunsetHour = snapshot.sunsetHour,
                    skyTimes = snapshot.skyTimes
                ),
                modifier = GlanceModifier.fillMaxSize()
            )
        } else if (isBlur) {
            // «ضبابي» حقيقي بصريًا: نفس سماء اليوم لكنها مموّهة بضباب بكسل فعلي
            // (تصغير ثم تكبير ناعم + طبقة زجاج بيضاء) بدل لون مسطّح — انظر docs/widget-blur.md.
            AndroidRemoteViews(
                remoteViews = ArcBackground.backgroundRemoteViews(
                    context = context,
                    nowSeconds = snapshot.nowSeconds,
                    weatherCode = null,
                    sunriseHour = snapshot.sunriseHour,
                    sunsetHour = snapshot.sunsetHour,
                    skyTimes = snapshot.skyTimes,
                    blurred = true
                ),
                modifier = GlanceModifier.fillMaxSize()
            )
        }
        androidx.compose.runtime.CompositionLocalProvider(LocalWidgetInk provides ink) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(1.dp)
                .then(
                    if (isArc || isBlur) {
                        GlanceModifier
                    } else {
                        GlanceModifier.background(background)
                    }
                )
                .cornerRadius(innerRadius)
                .padding(pad)
                .clickable(actionStartActivity(launchIntent(context, openRoute))),
            // المحتوى يُوزَّع على كامل ارتفاع الودجت بدل الالتصاق بالأعلى،
            // فلا يبقى فراغ أسفل البطاقة.
            verticalAlignment = if (center) Alignment.Vertical.CenterVertically else Alignment.Vertical.Top,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            content = content
        )
        }
    }
}

private fun oemCornerRadius(): Int =
    when (Build.MANUFACTURER.lowercase(java.util.Locale.ROOT).take(6)) {
        "samsung" -> 46
        "xiaomi" -> 40
        "redmi" -> 40
        "poco" -> 40
        "huawei" -> 40
        "honor" -> 40
        "magic" -> 40
        "oppo" -> 34
        "realme" -> 34
        "oneplus" -> 34
        "vivo" -> 34
        "tecno" -> 30
        "infinix" -> 30
        "itel" -> 30
        "google" -> 28
        else -> 34
    }

/**
 * كشيدة الشهر: «رمضـ 16 ـان» بخط Reem Kufi الأصلي (RemoteViews مطابقة للهيدر الرئيسي).
 */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun WidgetKashida(context: Context, snapshot: PrayerSnapshot, fontSize: Int = 26) {
    AndroidRemoteViews(
        remoteViews = kashidaRemoteViews(context, snapshot, fontSizeSp = fontSize.toFloat(), ink = LocalWidgetInk.current ?: WidgetInk.forWidget(context, snapshot = snapshot)),
        modifier = GlanceModifier.fillMaxWidth()
    )
}

/** شريط تقدّم بشكل حبة دواء متناسبة — يستخدم نفس رسم `WidgetProgressStrip` (الودجت والإشعار الحي). */
@Composable
private fun PillProgress(
    fraction: Float,
    isDaytime: Boolean,
    inset: Dp = 10.dp,
    height: Dp = 16.dp
) {
    val percent = (fraction.coerceIn(0f, 1f) * 100f)
    val bitmap = WidgetProgressStrip.render(percent, isDaytime)
    androidx.glance.Image(
        provider = androidx.glance.ImageProvider(bitmap),
        contentDescription = null,
        contentScale = androidx.glance.layout.ContentScale.FillBounds,
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(horizontal = inset)
            .height(height)
    )
}

internal fun widgetPrayerIconRes(id: String): Int = when (id) {
    "imsak" -> R.drawable.ic_prayer_imsak
    "fajr" -> R.drawable.ic_prayer_fajr
    "isfar" -> R.drawable.ic_prayer_isfar
    "sunrise" -> R.drawable.ic_prayer_sunrise
    "dhuhr" -> R.drawable.ic_prayer_dhuhr
    "asr" -> R.drawable.ic_prayer_asr
    "sunset" -> R.drawable.ic_prayer_sunset
    "maghrib" -> R.drawable.ic_prayer_maghrib
    "isha" -> R.drawable.ic_prayer_isha
    "midnight" -> R.drawable.ic_prayer_midnight
    else -> R.drawable.ic_prayer_dhuhr
}

@Composable
private fun PrayerBoxCell(entry: PrayerEntry, active: Boolean, modifier: GlanceModifier, compact: Boolean) {
    val timeOnly = entry.time.substringBefore(" ")
    val periodOnly = entry.time.substringAfter(" ", "").trim()
    val tintColor = if (active) inkAccent() else inkSecondary()
    val zone = LocalWidgetInk.current?.bottom
    val cellBackground = if (active) {
        zone?.activeSurfaceTintColor ?: WidgetActive
    } else {
        zone?.surfaceTintColor ?: WidgetCard
    }
    Column(
        modifier = modifier
            .background(cellBackground)
            .cornerRadius(if (compact) 10.dp else 14.dp)
            .padding(vertical = if (compact) 4.dp else 6.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            Image(
                provider = ImageProvider(widgetPrayerIconRes(entry.id)),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color(tintColor)),
                modifier = GlanceModifier.size(if (compact) 8.dp else 10.dp)
            )
            Spacer(GlanceModifier.width(3.dp))
            Text(
                text = entry.label,
                style = TextStyle(
                    color = color(tintColor),
                    fontSize = if (compact) 6.5.sp else 7.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(GlanceModifier.height(if (compact) 1.dp else 2.dp))
        Row(verticalAlignment = Alignment.Vertical.Bottom) {
            Text(
                text = timeOnly,
                style = TextStyle(
                    color = color(if (active) inkAccent() else inkPrimary()),
                    fontSize = if (compact) 9.sp else 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            if (periodOnly.isNotEmpty()) {
                Spacer(GlanceModifier.width(2.dp))
                Text(
                    text = periodOnly,
                    style = TextStyle(
                        color = color(if (active) inkAccent() else inkMuted()),
                        fontSize = if (compact) 5.5.sp else 6.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

/** شبكة 3×2 لمربعات الصلوات الست. */
@Composable
private fun PrayerGridRow(entries: List<PrayerEntry>, activeLabel: String, compact: Boolean = false) {
    if (entries.isEmpty()) return
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
    ) {
        entries.forEachIndexed { index, entry ->
            if (index > 0) Spacer(modifier = GlanceModifier.width(if (compact) 3.dp else 6.dp))
            PrayerBoxCell(
                entry = entry,
                active = entry.label == activeLabel,
                modifier = GlanceModifier.defaultWeight(),
                compact = compact
            )
        }
        repeat((3 - entries.size).coerceAtLeast(0)) {
            Spacer(modifier = GlanceModifier.defaultWeight())
        }
    }
}

private fun appWidgetIdFor(context: Context, id: GlanceId): Int =
    runCatching { GlanceAppWidgetManager(context).getAppWidgetId(id) }
        .getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)

// ============================================================================
//  1) ويدجت «اليوم» — التصميم الكامل المتكيّف
// ============================================================================
class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

class TodayWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode get() = SizeMode.Exact

    // بديل آمن عند فشل التركيب — سياسة Android 17 للودجتات.
    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) = WidgetErrorViews.show(context, appWidgetId, throwable)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = PrayerSnapshotLoader.load(context)
        val widgetId = appWidgetIdFor(context, id)
        provideContent {
            GlanceTheme { TodayWidgetContent(context, snapshot, widgetId) }
        }
    }
}

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun TodayWidgetContent(context: Context, snapshot: PrayerSnapshot, appWidgetId: Int) {
    val tier = rememberWidgetTier()
    val gridEntries = snapshot.widgetEntries()
    WidgetFrame(context, appWidgetId, tier, center = true, snapshot = snapshot) {
        when (tier) {
            WidgetTier.LARGE -> {
                // هيدر RemoteViews بخط Reem Kufi + شريط بيضوي سميك + العدّاد بوحدات
                // + شبكة الصلوات الست داخل الـHero نفسه (وليست صف Glance مكرر).
                AndroidRemoteViews(
                    remoteViews = todayHeroRemoteViews(context, snapshot, ink = LocalWidgetInk.current ?: WidgetInk.forWidget(context, snapshot = snapshot)),
                    modifier = GlanceModifier.fillMaxSize()
                )
            }
            WidgetTier.MEDIUM -> {
                AndroidRemoteViews(
                    remoteViews = todayHeroRemoteViews(context, snapshot, compact = true, ink = LocalWidgetInk.current ?: WidgetInk.forWidget(context, snapshot = snapshot)),
                    modifier = GlanceModifier.fillMaxSize()
                )
            }
            WidgetTier.COMPACT -> {
                WidgetKashida(context, snapshot, fontSize = 17)
                Spacer(GlanceModifier.defaultWeight())
                AndroidRemoteViews(
                    remoteViews = countdownRemoteViews(context, snapshot, compact = true, ink = LocalWidgetInk.current ?: WidgetInk.forWidget(context, snapshot = snapshot)),
                    modifier = GlanceModifier.fillMaxWidth()
                )
                Spacer(GlanceModifier.height(4.dp))
                PillProgress(snapshot.periodProgress, snapshot.isDaytime, inset = 4.dp, height = 16.dp)
                Spacer(GlanceModifier.defaultWeight())
                // أول 3 من الصلوات المعروضة في الضبط فقط — بدون فراغات ميتة عند التصغير
                PrayerGridRow(gridEntries.take(3), snapshot.nextLabel, compact = true)
            }
        }
    }
}

// ============================================================================
//  2) ويدجت «المواقيت» — مربعات الصلوات
// ============================================================================
class TimesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TimesWidget()
}

class TimesWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode get() = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) = WidgetErrorViews.show(context, appWidgetId, throwable)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = PrayerSnapshotLoader.load(context)
        val widgetId = appWidgetIdFor(context, id)
        provideContent {
            GlanceTheme { TimesWidgetContent(context, snapshot, widgetId) }
        }
    }
}

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun TimesWidgetContent(context: Context, snapshot: PrayerSnapshot, appWidgetId: Int) {
    val tier = rememberWidgetTier()
    val gridEntries = snapshot.widgetEntries()
    WidgetFrame(context, appWidgetId, tier, snapshot = snapshot) {
        if (tier != WidgetTier.COMPACT) {
            WidgetKashida(context, snapshot, fontSize = if (tier == WidgetTier.MEDIUM) 18 else 22)
            Spacer(GlanceModifier.height(2.dp))
        }
        Text(
            text = if (tier == WidgetTier.COMPACT) snapshot.city else "${snapshot.city} • ${snapshot.gregorianText}",
            style = TextStyle(
                color = color(if (tier == WidgetTier.COMPACT) inkAccent() else inkMuted()),
                fontSize = if (tier == WidgetTier.COMPACT) 9.sp else 8.sp,
                fontWeight = if (tier == WidgetTier.COMPACT) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        )
        Spacer(GlanceModifier.height(if (tier == WidgetTier.COMPACT) 3.dp else 7.dp))
        gridEntries.chunked(3).forEachIndexed { index, row ->
            if (index > 0) Spacer(GlanceModifier.height(if (tier == WidgetTier.COMPACT) 3.dp else 6.dp))
            PrayerGridRow(row, snapshot.nextLabel, compact = tier == WidgetTier.COMPACT)
        }
        Spacer(GlanceModifier.height(if (tier == WidgetTier.COMPACT) 3.dp else 6.dp))
        AndroidRemoteViews(
            remoteViews = countdownRemoteViews(context, snapshot, compact = tier != WidgetTier.LARGE, ink = LocalWidgetInk.current ?: WidgetInk.forWidget(context, snapshot = snapshot)),
            modifier = GlanceModifier.fillMaxWidth()
        )
    }
}

// ============================================================================
//  3) ويدجت «العدّاد» — الوقت المتبقي + وضع الجزيرة العريض
// ============================================================================
class CountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CountdownWidget()
}

class CountdownWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode get() = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) = WidgetErrorViews.show(context, appWidgetId, throwable)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = PrayerSnapshotLoader.load(context)
        val widgetId = appWidgetIdFor(context, id)
        provideContent {
            GlanceTheme { CountdownWidgetContent(context, snapshot, widgetId) }
        }
    }
}

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun CountdownWidgetContent(context: Context, snapshot: PrayerSnapshot, appWidgetId: Int) {
    val size = LocalSize.current
    val tier = rememberWidgetTier()
    // وضع «الجزيرة»: عريض وقصير — يُعرض أفقياً كشريط حالة
    val island = size.width > 230.dp && size.height < 135.dp
    WidgetFrame(context, appWidgetId, tier, center = !island, snapshot = snapshot) {
        if (island) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "باقي على ${snapshot.nextLabel}",
                        style = TextStyle(color = color(inkAccent()), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${snapshot.city} • ${snapshot.nextTime}",
                        style = TextStyle(color = color(inkMuted()), fontSize = 8.sp)
                    )
                }
                AndroidRemoteViews(
                    remoteViews = countdownRemoteViews(context, snapshot, compact = true, ink = LocalWidgetInk.current ?: WidgetInk.forWidget(context, snapshot = snapshot)),
                    modifier = GlanceModifier.width(150.dp)
                )
            }
            Spacer(GlanceModifier.height(5.dp))
            PillProgress(snapshot.periodProgress, snapshot.isDaytime, inset = tierPadding(tier) + 1.dp)
        } else {
            if (tier != WidgetTier.COMPACT) {
                WidgetKashida(context, snapshot, fontSize = if (tier == WidgetTier.MEDIUM) 16 else 19)
                Spacer(GlanceModifier.height(4.dp))
            }
            AndroidRemoteViews(
                remoteViews = countdownRemoteViews(context, snapshot, compact = tier == WidgetTier.COMPACT, ink = LocalWidgetInk.current ?: WidgetInk.forWidget(context, snapshot = snapshot)),
                modifier = GlanceModifier.fillMaxWidth()
            )
            if (tier == WidgetTier.COMPACT) {
                Spacer(GlanceModifier.defaultWeight())
                PillProgress(snapshot.periodProgress, snapshot.isDaytime, inset = 4.dp, height = 15.dp)
            }
            Spacer(GlanceModifier.height(3.dp))
            Text(
                text = snapshot.city,
                style = TextStyle(
                    color = color(inkMuted()),
                    fontSize = if (tier == WidgetTier.COMPACT) 6.5.sp else 7.sp,
                    textAlign = TextAlign.Center
                )
            )
        }
    }
}

// ============================================================================
//  4) ويدجت «الهجري»
// ============================================================================
class HijriWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HijriWidget()
}

class HijriWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode get() = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) = WidgetErrorViews.show(context, appWidgetId, throwable)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = PrayerSnapshotLoader.load(context)
        val widgetId = appWidgetIdFor(context, id)
        provideContent {
            GlanceTheme { HijriWidgetContent(context, snapshot, widgetId) }
        }
    }
}

@Composable
private fun HijriWidgetContent(context: Context, snapshot: PrayerSnapshot, appWidgetId: Int) {
    val tier = rememberWidgetTier()
    WidgetFrame(context, appWidgetId, tier, center = true, snapshot = snapshot) {
        WidgetKashida(context, snapshot, fontSize = if (tier == WidgetTier.COMPACT) 16 else 20)
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = "${snapshot.hijriMonth} ${snapshot.hijriYear} هـ",
            style = TextStyle(
                color = color(inkPrimary()),
                fontSize = if (tier == WidgetTier.COMPACT) 9.sp else 11.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = snapshot.gregorianText,
            style = TextStyle(
                color = color(inkMuted()),
                fontSize = if (tier == WidgetTier.COMPACT) 6.5.sp else 8.sp,
                textAlign = TextAlign.Center
            )
        )
        if (tier != WidgetTier.COMPACT) {
            Spacer(GlanceModifier.height(5.dp))
            Text(
                text = "${snapshot.city} • ${snapshot.dayProgressPercent()}٪ من النهار",
                style = TextStyle(color = color(inkSecondary()), fontSize = 8.sp)
            )
            Spacer(GlanceModifier.height(5.dp))
            PillProgress(snapshot.dayProgress, snapshot.isDaytime, inset = 4.dp, height = 15.dp)
        } else {
            Spacer(GlanceModifier.height(3.dp))
            Text(
                text = snapshot.city,
                style = TextStyle(color = color(inkSecondary()), fontSize = 6.5.sp)
            )
        }
    }
}

private fun PrayerSnapshot.dayProgressPercent(): Int = (dayProgress * 100).roundToInt().coerceIn(0, 100)

// ============================================================================
//  5) ويدجت «الساعة» — TextClock أصلي + التاريخ
// ============================================================================
class ClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockWidget()
}

class ClockWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode get() = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) = WidgetErrorViews.show(context, appWidgetId, throwable)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = PrayerSnapshotLoader.load(context)
        val widgetId = appWidgetIdFor(context, id)
        provideContent {
            GlanceTheme { ClockWidgetContent(context, snapshot, widgetId) }
        }
    }
}

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun ClockWidgetContent(context: Context, snapshot: PrayerSnapshot, appWidgetId: Int) {
    val tier = rememberWidgetTier()
    WidgetFrame(context, appWidgetId, tier, center = true, snapshot = snapshot) {
        AndroidRemoteViews(
            remoteViews = clockRemoteViews(context, snapshot, compact = tier == WidgetTier.COMPACT, ink = LocalWidgetInk.current ?: WidgetInk.forWidget(context, snapshot = snapshot)),
            modifier = GlanceModifier.fillMaxWidth()
        )
        Spacer(GlanceModifier.height(if (tier == WidgetTier.COMPACT) 3.dp else 5.dp))
        Text(
            text = "باقي على ${snapshot.nextLabel} • ${snapshot.nextTime}",
            style = TextStyle(
                color = color(inkAccent()),
                fontSize = if (tier == WidgetTier.COMPACT) 6.5.sp else 8.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        )
    }
}

// ============================================================================
//  6) ويدجت «المسار» — خط زمني عمودي للصلوات
// ============================================================================
class JourneyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = JourneyWidget()
}

class JourneyWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode get() = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) = WidgetErrorViews.show(context, appWidgetId, throwable)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = PrayerSnapshotLoader.load(context)
        val widgetId = appWidgetIdFor(context, id)
        provideContent {
            GlanceTheme { JourneyWidgetContent(context, snapshot, widgetId) }
        }
    }
}

@Composable
private fun JourneyWidgetContent(context: Context, snapshot: PrayerSnapshot, appWidgetId: Int) {
    val tier = rememberWidgetTier()
    val entries = snapshot.widgetEntries()
    // ويدجت مسار الصلوات يعرض المسار كاملاً افتراضياً في التخطيط المستطيل (Medium/Large) ويمتد بمرونة في Compact
    val visible = if (tier == WidgetTier.COMPACT) entries.take(6) else entries
    WidgetFrame(context, appWidgetId, tier, snapshot = snapshot) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "مسار الصلوات",
                style = TextStyle(
                    color = color(inkAccent()),
                    fontSize = if (tier == WidgetTier.COMPACT) 9.5.sp else 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = "باقي على ${snapshot.nextLabel}",
                style = TextStyle(color = color(inkAccent()), fontSize = if (tier == WidgetTier.COMPACT) 8.5.sp else 10.sp, fontWeight = FontWeight.Bold)
            )
        }
        Spacer(GlanceModifier.height(if (tier == WidgetTier.COMPACT) 3.dp else 5.dp))
        // مسار الشمس الجيبي فوق القمر الواقعي — بنفس رسم وطور القوس السماوي وحبر الخلفية الفعلي
        val journeyZone = LocalWidgetInk.current ?: WidgetInk.forWidget(context, snapshot = snapshot)
        val arcBmp = ArcBackground.sunMoonArcBitmap(
            nowSeconds = snapshot.nowSeconds,
            sunriseHour = snapshot.sunriseHour,
            sunsetHour = snapshot.sunsetHour,
            moonPhase = snapshot.moonPhase,
            entries = entries,
            isDarkInk = journeyZone.isDarkInk,
            primaryArgb = journeyZone.primary,
            accentArgb = journeyZone.accent,
            southernHemisphere = snapshot.settings.latitude < 0.0
        )
        androidx.glance.Image(
            provider = androidx.glance.ImageProvider(arcBmp),
            contentDescription = null,
            contentScale = androidx.glance.layout.ContentScale.Fit,
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
        )
        Spacer(GlanceModifier.height(if (tier == WidgetTier.COMPACT) 3.dp else 6.dp))
        // مربعات أوقات الصلاة (صفوف مستطيلة متزنة 3 في كل صف تظهر كل المسار بدون مسافات ضائعة)
        val chunkSize = 3
        visible.chunked(chunkSize).forEach { rowEntries ->
            Row(
                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                rowEntries.forEachIndexed { idx, entry ->
                    val active = entry.isNext
                    val labelColor = if (active) inkAccent() else inkSecondary()
                    val journeyZone = LocalWidgetInk.current?.bottom
                    val journeyCellBg = if (active) {
                        journeyZone?.activeSurfaceTintColor
                    } else {
                        journeyZone?.surfaceTintColor
                    }
                    val timePart = entry.time.substringBefore(" ")
                    val periodPart = entry.time.substringAfter(" ", "").trim()
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(journeyCellBg ?: Color(0x40F59E0B))
                            .cornerRadius(10.dp)
                            .padding(horizontal = 4.dp, vertical = if (tier == WidgetTier.COMPACT) 3.dp else 5.dp),
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                            Image(
                                provider = ImageProvider(widgetPrayerIconRes(entry.id)),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(color(labelColor)),
                                modifier = GlanceModifier.size(if (tier == WidgetTier.COMPACT) 8.dp else 9.5.dp)
                            )
                            Spacer(GlanceModifier.width(3.dp))
                            Text(
                                text = entry.label,
                                style = TextStyle(
                                    color = color(labelColor),
                                    fontSize = if (tier == WidgetTier.COMPACT) 7.5.sp else 8.8.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                        Row(verticalAlignment = Alignment.Vertical.Bottom) {
                            Text(
                                text = timePart,
                                style = TextStyle(
                                    color = color(if (active) inkPrimary() else inkMuted()),
                                    fontSize = if (tier == WidgetTier.COMPACT) 8.5.sp else 9.8.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                ),
                                maxLines = 1
                            )
                            if (periodPart.isNotEmpty()) {
                                Spacer(GlanceModifier.width(2.dp))
                                Text(
                                    text = periodPart,
                                    style = TextStyle(
                                        color = color(if (active) inkAccent() else inkMuted()),
                                        fontSize = if (tier == WidgetTier.COMPACT) 5.5.sp else 6.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (idx < rowEntries.lastIndex) {
                        Spacer(GlanceModifier.width(4.dp))
                    }
                }
            }
        }
    }
}

// ============================================================================
//  8) ويدجت «أعمال اليوم» — أعمال الليلة/اليوم/يوم الأسبوع/الشهر العامة
// ============================================================================
class DailyDeedsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyDeedsWidget()
}

class DailyDeedsWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode get() = SizeMode.Exact

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) = WidgetErrorViews.show(context, appWidgetId, throwable)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = SettingsLoader.load(context)
        val today = PrayerSnapshotLoader.todayDate(settings)
        val hijri = PrayerCalculator.hijriFor(settings, today)
        val rawDeeds = dailyDeeds(today, hijri)
        val snapshot = PrayerSnapshotLoader.load(context)
        val nowHour = snapshot.nowSeconds / 3600
        // مطابقة ترتيب شاشة «أعمال اليوم» حرفياً: المساء يقدم الليلة، والصباح يقدم اليوم + الأسبوع.
        val nightList = rawDeeds.filter { it.source == DailyDeedSource.MONTH_NIGHT && !it.monthWide }
        val dayList = rawDeeds.filter { it.source == DailyDeedSource.MONTH_DAY && !it.monthWide }
        val weekList = rawDeeds.filter { it.source == DailyDeedSource.WEEKDAY }
        val generalList = rawDeeds.filter { it.monthWide }
        val deeds = if (nowHour >= 12) {
            nightList + dayList + weekList + generalList
        } else {
            dayList + weekList + nightList + generalList
        }
        val widgetId = appWidgetIdFor(context, id)
        provideContent {
            val weekdayName = PrayerCalculator.weekDays.getOrNull(today.dayOfWeek.ordinal).orEmpty()
            GlanceTheme { DailyDeedsWidgetContent(context, snapshot, widgetId, deeds, weekdayName) }
        }
    }
}

@Composable
private fun DailyDeedsWidgetContent(
    context: Context,
    snapshot: PrayerSnapshot,
    appWidgetId: Int,
    deeds: List<DailyDeed>,
    weekdayName: String
) {
    val tier = rememberWidgetTier()
    val night = deeds.count { it.source == DailyDeedSource.MONTH_NIGHT }
    val day = deeds.count { it.source == DailyDeedSource.MONTH_DAY }
    val week = deeds.count { it.source == DailyDeedSource.WEEKDAY }

    WidgetFrame(context, appWidgetId, tier, center = false, snapshot = snapshot, openRoute = "daily_deeds") {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                if (night > 0) "أعمال اليوم والليلة" else "أعمال اليوم",
                style = TextStyle(
                    color = color(inkAccent()),
                    fontSize = if (tier == WidgetTier.COMPACT) 9.sp else 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                "${snapshot.hijriText} • ${snapshot.gregorianText.split(' ').firstOrNull().orEmpty()}",
                style = TextStyle(
                    color = color(inkMuted()),
                    fontSize = if (tier == WidgetTier.COMPACT) 6.5.sp else 8.sp
                )
            )
        }
        Spacer(GlanceModifier.height(if (tier == WidgetTier.COMPACT) 2.dp else 4.dp))

        // عدّادات ليلة / يوم / يوم الأسبوع بألوان متباينة وأرقام ديناميكية
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
        ) {
            DeedStatCell("الليلة", night, Color(0xFFF59E0B), GlanceModifier.defaultWeight())
            Spacer(GlanceModifier.width(4.dp))
            DeedStatCell("اليوم", day, inkAccent(), GlanceModifier.defaultWeight())
            Spacer(GlanceModifier.width(4.dp))
            DeedStatCell(weekdayName, week, Color(0xFF38BDF8), GlanceModifier.defaultWeight())
        }
        Spacer(GlanceModifier.height(if (tier == WidgetTier.COMPACT) 3.dp else 5.dp))

        // توزيع جميع الأعمال كما في شاشة الأعمال، مع كلمة «المزيد» بآخر سطر إذا لم يتسع الحجم
        Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            if (deeds.isEmpty()) {
                Text(
                    "لا توجد أعمال موقوتة لهذا اليوم",
                    style = TextStyle(color = color(inkMuted()), fontSize = 8.5.sp)
                )
            } else if (tier == WidgetTier.COMPACT) {
                val maxCompact = 4
                val hasMore = deeds.size > maxCompact
                val visible = if (hasMore) deeds.take(maxCompact - 1) else deeds
                visible.forEach { deed ->
                    DailyDeedWidgetRow(deed, compact = true, dense = true)
                }
                if (hasMore) {
                    DailyDeedsMoreRow(context, remaining = deeds.size - visible.size, compact = true)
                }
            } else {
                val maxSlots = if (tier == WidgetTier.LARGE) 16 else 10
                val hasMore = deeds.size > maxSlots
                val visible = if (hasMore) deeds.take(maxSlots - 1) else deeds
                val dense = visible.size > 6 || hasMore
                val half = if (hasMore) (visible.size + 2) / 2 else (visible.size + 1) / 2
                val firstCol = visible.take(half)
                val secondCol = visible.drop(half)
                Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        firstCol.forEach { DailyDeedWidgetRow(it, compact = dense, dense = dense) }
                    }
                    Spacer(GlanceModifier.width(if (tier == WidgetTier.LARGE) 8.dp else 6.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        secondCol.forEach { DailyDeedWidgetRow(it, compact = dense, dense = dense) }
                        if (hasMore) {
                            DailyDeedsMoreRow(context, remaining = deeds.size - visible.size, compact = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyDeedsMoreRow(context: Context, remaining: Int, compact: Boolean) {
    val openIntent = launchIntent(context).apply { putExtra("open_route", "daily_deeds") }
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = if (compact) 1.dp else 2.dp)
            .clickable(actionStartActivity(openIntent)),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = "المزيد (+$remaining) ‹",
            style = TextStyle(
                color = color(inkAccent()),
                fontSize = if (compact) 7.sp else 8.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun DailyDeedWidgetRow(deed: DailyDeed, compact: Boolean, dense: Boolean = false) {
    val barColor = when (deed.source) {
        DailyDeedSource.MONTH_NIGHT -> Color(0xFFF59E0B)
        DailyDeedSource.MONTH_DAY -> inkAccent()
        DailyDeedSource.WEEKDAY -> Color(0xFF38BDF8)
    }
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = if (compact || dense) 1.dp else 2.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .width(3.dp)
                .height(if (compact || dense) 9.dp else 13.dp)
                .background(barColor)
                .cornerRadius(1.5.dp)
        ) {}
        Spacer(GlanceModifier.width(4.dp))
        Text(
            deed.item.title,
            maxLines = if (dense) 1 else 2,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(
                color = color(inkPrimary()),
                fontSize = when {
                    compact -> 6.8.sp
                    dense -> 7.2.sp
                    else -> 8.sp
                }
            )
        )
    }
}

@Composable
private fun DeedStatCell(
    label: String,
    count: Int,
    accent: Color,
    modifier: GlanceModifier = GlanceModifier
) {
    val cellTint = LocalWidgetInk.current?.bottom?.surfaceTintColor ?: WidgetCard
    Column(
        modifier = modifier.background(cellTint).cornerRadius(10.dp).padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
    ) {
        Text(
            count.toString(),
            style = TextStyle(
                color = color(accent),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            label,
            style = TextStyle(color = color(inkMuted()), fontSize = 6.sp)
        )
    }
}

// ============================================================================
//  محدّث كل الودجت
// ============================================================================
object WidgetUpdater {

    // الترتيب مقصود: ودجتات العدّاد أولًا لتقليل تأخير التحوّل عند الثانية صفر.
    private val widgetPairs: List<Pair<GlanceAppWidget, Class<*>>> = listOf(
        TodayWidget() to TodayWidgetReceiver::class.java,
        CountdownWidget() to CountdownWidgetReceiver::class.java,
        TimesWidget() to TimesWidgetReceiver::class.java,
        JourneyWidget() to JourneyWidgetReceiver::class.java,
        HijriWidget() to HijriWidgetReceiver::class.java,
        ClockWidget() to ClockWidgetReceiver::class.java,
        DailyDeedsWidget() to DailyDeedsWidgetReceiver::class.java
    )

    /**
     * تنفيذ التحديث في الخلفية دائمًا.
     *
     * سبب التصميم:
     * - `GlanceAppWidget.updateAll` عملية معلّقة/حاجزة، واستدعاؤها من الخيط
     *   الرئيسي (onCreate/onResume/المستقبلات/لمسات الودجت) يسبب تقطيعًا وقد
     *   يصل إلى ANR مع سبعة ودجتات.
     * - القناة `CONFLATED` تدمج الطلبات المتلاحقة: أثناء تحديث جارٍ لا تتراكم
     *   طوابير، بل يُنفَّذ أحدث طلب مرة واحدة بعد انتهاء الحالي.
     * - `Mutex` يمنع تحديثين متوازيين لنفس الودجتات.
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val refreshLock = Mutex()
    private val requests = Channel<Context>(Channel.CONFLATED)

    init {
        scope.launch {
            for (appContext in requests) {
                runCatching { refreshInternal(appContext) }
            }
        }
    }

    /** تحديث غير حاجز — آمن من الخيط الرئيسي. */
    fun updateAll(context: Context) {
        requests.trySend(context.applicationContext)
    }

    /**
     * نسخة للمستقبلات (BroadcastReceiver):
     * تُنفّذ التحديث في الخلفية ثم تستدعي [onDone] — استخدمها مع `goAsync()`
     * لضمان عدم قتل العملية قبل اكتمال التحديث.
     */
    fun updateAllAsync(context: Context, onDone: () -> Unit) {
        val appContext = context.applicationContext
        scope.launch {
            // مهلة قصيرة تناسب نافذة BroadcastReceiver (~10 ثوانٍ) وتمنع التعليق.
            runCatching { withTimeoutOrNull(8_000) { refreshInternal(appContext) } }
            onDone()
        }
    }

    /** تحديث معلّق ينتظر إتمام كل الودجتات — يستخدمه العامل الدوري. */
    suspend fun updateAllSuspending(context: Context) {
        refreshInternal(context.applicationContext)
    }

    private suspend fun refreshInternal(appContext: Context) {
        refreshLock.withLock {
            val snapshot = runCatching { PrayerSnapshotLoader.load(appContext) }.getOrNull()
            // تحديث الودجتات المثبّتة فعليًا فقط (بأولوية للودجت الرئيسي والعدّاد) لسرعة لحظية.
            val manager = AppWidgetManager.getInstance(appContext)
            widgetPairs.forEach { (widget, receiver) ->
                val hasIds = runCatching {
                    manager.getAppWidgetIds(android.content.ComponentName(appContext, receiver)).isNotEmpty()
                }.getOrDefault(false)
                if (hasIds) runCatching { widget.updateAll(appContext) }
            }
            // WorkManager: تحديث دوري مضمون في الخلفية. العدّاد نفسه يعمل عبر
            // Chronometer أصلي داخل الودجت فلا يتوقف بين التحديثات.
            WidgetRefreshWorker.syncPeriodic(appContext)
            snapshot?.let {
                // إنذار الاستباق: يُعاد بناء الودجت نحو ثانيتين قبل موعد الصلاة
                // (نُسند للطابع المطلق للهدف لا للمدة المحسوبة سابقًا حتى لا يضيف
                // زمن تحديث الودجت تأخيرًا على الموعد). عندها يكون الهدف التالي
                // معروفًا ومبنيًا مسبقًا (LEAD_CUTOFF_MS = 2.4s) بلا ومضة صفر/سالب.
                val nowWallMs = System.currentTimeMillis()
                val delayToPreSwitch = if (it.nextTargetEpochMs > 0L) {
                    (it.nextTargetEpochMs - WidgetRefreshWorker.PRE_SWITCH_LEAD_MS - nowWallMs)
                        .coerceAtLeast(50L)
                } else {
                    (it.remainingMillis - WidgetRefreshWorker.PRE_SWITCH_LEAD_MS).coerceAtLeast(50L)
                }
                WidgetRefreshWorker.scheduleBoundary(appContext, delayToPreSwitch)
                // تحوّل لون السماء في وقته تمامًا (لا بفارق العامل الدوري).
                WidgetRefreshWorker.scheduleSkyTransition(appContext, it.nowSeconds, it.skyTimes)
                // مزامنة شريط التقدم مع حركة العد التنازلي (1% لكل خطوة بحد 2–10 دقائق).
                val periodMs = if (it.periodStartEpochMs > 0L && it.nextTargetEpochMs > it.periodStartEpochMs) {
                    it.nextTargetEpochMs - it.periodStartEpochMs
                } else {
                    (it.remainingMillis / (1f - it.periodProgress).coerceAtLeast(0.05f)).toLong()
                }
                WidgetRefreshWorker.scheduleProgressSync(appContext, periodMs, it.remainingMillis)
            }
        }
    }
}
