package com.Nightjar.amsakkarrar.widget

import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import com.Nightjar.amsakkarrar.R
import com.Nightjar.amsakkarrar.notifications.PrayerSnapshot
import com.karrar.amsakiah.core.state.PrayerCalculator
import kotlin.time.Clock
import kotlinx.datetime.toLocalDateTime

/** خلية صلاة داخل هيدر الودجت — وقت منسّق حسب إعدادات المستخدم (12/24 ساعة). */
private data class PrayerCell(
    val id: String,
    val label: String,
    val time: String,
    val period: String,
    val active: Boolean
)

/** الستة الأساسية لشبكة الـHero: الإمساك (حسب المذهب/الوضع) + الفجر..العشاء بالترتيب. */
private val HERO_GRID_CORE = listOf("imsak", "fajr", "dhuhr", "asr", "maghrib", "isha")

private val PRAYER_CELL_IDS = listOf(
    R.id.widget_prayer_1, R.id.widget_prayer_2, R.id.widget_prayer_3,
    R.id.widget_prayer_4, R.id.widget_prayer_5, R.id.widget_prayer_6
)
private val PRAYER_ICON_IDS = listOf(
    R.id.widget_prayer_1_icon, R.id.widget_prayer_2_icon, R.id.widget_prayer_3_icon,
    R.id.widget_prayer_4_icon, R.id.widget_prayer_5_icon, R.id.widget_prayer_6_icon
)
private val PRAYER_LABEL_IDS = listOf(
    R.id.widget_prayer_1_label, R.id.widget_prayer_2_label, R.id.widget_prayer_3_label,
    R.id.widget_prayer_4_label, R.id.widget_prayer_5_label, R.id.widget_prayer_6_label
)
private val PRAYER_TIME_IDS = listOf(
    R.id.widget_prayer_1_time, R.id.widget_prayer_2_time, R.id.widget_prayer_3_time,
    R.id.widget_prayer_4_time, R.id.widget_prayer_5_time, R.id.widget_prayer_6_time
)
private val PRAYER_PERIOD_IDS = listOf(
    R.id.widget_prayer_1_period, R.id.widget_prayer_2_period, R.id.widget_prayer_3_period,
    R.id.widget_prayer_4_period, R.id.widget_prayer_5_period, R.id.widget_prayer_6_period
)

/**
 * يعيد خلايا مربعات الصلوات الست للـHero — نفس ترتيب «الظاهرة» في اللقطة.
 *
 * الاختيار: الستة الأساسية أولًا (الإمساك إن كان ظاهرًا + الفجر..العشاء)؛
 * إن نقصت خانة (مثلًا الإمساك مخفي خارج رمضان) تُملأ من بقية الظاهرة
 * (الشروق/الغروب/منتصف الليل/الإسفار) بنفس ترتيب visibleIds — بحد أقصى 6 خانات.
 *
 * التنسيق: في وضع 12 ساعة تؤخذ الأوقات من اللقطة مباشرة (منسّقة صباحًا/مساءً)؛
 * وفي وضع 24 ساعة تُعاد من المحرك الفلكي لأن اللقطة تحتفظ بنسخة 12 ساعة فقط.
 */
private fun prayerCells(snapshot: PrayerSnapshot): List<PrayerCell> {
    val entries = snapshot.entries
    if (entries.isEmpty()) return emptyList()

    val coreIndices = entries.indices.filter { entries[it].id in HERO_GRID_CORE }
    val extraIndices = entries.indices.filter { entries[it].id !in HERO_GRID_CORE }
    val picked = (coreIndices + extraIndices).take(6).sorted()

    val use24 = snapshot.settings.use24Hour
    // حساب خام مرة واحدة فقط عند وضع 24 ساعة — نفس مصدر اللقطة نفسها.
    val rawTimes: Map<String, Double>? = if (use24) {
        runCatching {
            val settings = snapshot.settings
            val zone = PrayerCalculator.zoneOf(settings)
            val today = Clock.System.now().toLocalDateTime(zone).date
            PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, today), settings)
        }.getOrNull()
    } else {
        null
    }

    return picked.map { i ->
        val entry = entries[i]
        if (use24) {
            val time = rawTimes?.get(entry.id)
                ?.let { PrayerCalculator.formatHour(it, use24Hour = true).first }
                ?: entry.time.substringBefore(" ")
            PrayerCell(entry.id, entry.label, time, "", entry.isNext)
        } else {
            PrayerCell(
                id = entry.id,
                label = entry.label,
                time = entry.time.substringBefore(" "),
                period = entry.time.substringAfter(" ", "").trim(),
                active = entry.isNext
            )
        }
    }
}

/**
 * يملأ مربعات الصلوات الست داخل RemoteViews الهيدر — مع أيقونة كل صلاة المميزة
 * وكلمة صباحاً/مساءً بالجانب لتفادي الفراغات.
 */
private fun applyPrayerCells(
    views: RemoteViews,
    snapshot: PrayerSnapshot,
    compact: Boolean,
    ink: WidgetInk.Palette
) {
    val cells = prayerCells(snapshot)
    // خلايا الصلوات في الجزء السفلي من الودجت — حبر منطقته السفلية حسب تدرّج السماء الفعلي.
    val zone = ink.bottom
    val lightSurface = zone.isDarkInk
    val normalCell = when {
        compact && lightSurface -> R.drawable.widget_prayer_cell_compact_light
        compact -> R.drawable.widget_prayer_cell_compact
        lightSurface -> R.drawable.widget_prayer_cell_light
        else -> R.drawable.widget_prayer_cell
    }
    val activeCell = when {
        compact && lightSurface -> R.drawable.widget_prayer_cell_active_compact_light
        compact -> R.drawable.widget_prayer_cell_active_compact
        lightSurface -> R.drawable.widget_prayer_cell_active_light
        else -> R.drawable.widget_prayer_cell_active
    }

    for (i in 0 until 6) {
        val cell = cells.getOrNull(i)
        if (cell == null) {
            views.setViewVisibility(PRAYER_CELL_IDS[i], android.view.View.GONE)
            continue
        }
        views.setViewVisibility(PRAYER_CELL_IDS[i], android.view.View.VISIBLE)
        views.setImageViewResource(PRAYER_ICON_IDS[i], widgetPrayerIconRes(cell.id))
        val iconTint = if (cell.active) zone.accent else zone.muted
        views.setInt(PRAYER_ICON_IDS[i], "setColorFilter", iconTint)
        views.setTextViewText(PRAYER_LABEL_IDS[i], cell.label)
        views.setTextViewText(PRAYER_TIME_IDS[i], cell.time)

        if (cell.period.isEmpty()) {
            views.setViewVisibility(PRAYER_PERIOD_IDS[i], android.view.View.GONE)
        } else {
            views.setViewVisibility(PRAYER_PERIOD_IDS[i], android.view.View.VISIBLE)
            views.setTextViewText(PRAYER_PERIOD_IDS[i], cell.period)
            views.setTextColor(PRAYER_PERIOD_IDS[i], if (cell.active) zone.accent else zone.muted)
        }

        views.setInt(
            PRAYER_CELL_IDS[i],
            "setBackgroundResource",
            if (cell.active) activeCell else normalCell
        )
        views.setTextColor(PRAYER_LABEL_IDS[i], if (cell.active) zone.accent else zone.secondary)
        views.setTextColor(PRAYER_TIME_IDS[i], if (cell.active) zone.accent else zone.primary)
    }
}

/**
 * يرسم أيقونتي الشمس والقمر بجانب اسم الشهر بنفس رسم القوس السماوي
 * ([ArcBackground.sunGlyphBitmap] / [ArcBackground.moonGlyphBitmap]) وبنفس
 * الطور الفلكي الحقيقي الموجود في اللقطة — لا إيموجي ولا شكل تقريبي.
 */
private fun applySunMoonGlyphs(
    context: Context,
    views: RemoteViews,
    snapshot: PrayerSnapshot,
    sunSizeDp: Float,
    moonSizeDp: Float = sunSizeDp
) {
    val density = context.resources.displayMetrics.density
    val sunPx = (sunSizeDp * density).toInt().coerceAtLeast(12)
    val moonPx = (moonSizeDp * density).toInt().coerceAtLeast(12)
    val south = snapshot.settings.latitude < 0.0
    val sun = runCatching { ArcBackground.sunGlyphBitmap(sunPx) }.getOrNull()
    val moon = runCatching {
        ArcBackground.moonGlyphBitmap(snapshot.moonPhase, moonPx, southernHemisphere = south)
    }.getOrNull()
    if (sun != null) {
        views.setImageViewBitmap(R.id.widget_kashida_sun, sun)
        views.setViewVisibility(R.id.widget_kashida_sun, android.view.View.VISIBLE)
    } else {
        views.setViewVisibility(R.id.widget_kashida_sun, android.view.View.GONE)
    }
    if (moon != null) {
        views.setImageViewBitmap(R.id.widget_kashida_moon, moon)
        views.setViewVisibility(R.id.widget_kashida_moon, android.view.View.VISIBLE)
    } else {
        views.setViewVisibility(R.id.widget_kashida_moon, android.view.View.GONE)
    }
}

/**
 * عدّاد ودجت أصلي (RemoteViews + Chronometer + ProgressBar).
 *
 * لماذا Chronometer؟
 * - أندرويد يقيّد تحديث الودجت إلى مرة كل 15 دقيقة، لذا لا يمكن تحديث الثواني
 *   عبر Glance/WorkManager كل ثانية.
 * - Chronometer داخليًا يعتمد على SystemClock.elapsedRealtime (ساعة الجهاز
 *   المونوتونية)، فيعدّ بنفسه كل ثانية بدون أي بث أو خدمة، ويستمر حتى لو
 *   تغيّر وقت الجهاز أو دخل في Doze.
 * - عند إعادة التشغيل أو تغيير الوقت/المنطقة يعيد BootReceiver بناء الودجت
 *   ويحسب القاعدة من جديد، فيبقى متزامنًا مع وقت الجهاز.
 */
fun countdownRemoteViews(
    context: Context,
    snapshot: PrayerSnapshot,
    compact: Boolean = false,
    ink: WidgetInk.Palette = WidgetInk.forWidget(context, snapshot = snapshot)
): RemoteViews {
    val layout = if (compact) R.layout.widget_chrono_compact else R.layout.widget_chrono_large
    val views = RemoteViews(context.packageName, layout)
    val midInk = ink.mid
    val bottomInk = ink.bottom

    views.setTextViewText(R.id.widget_chrono_label, "باقي على ${snapshot.nextLabel}")
    views.setTextColor(R.id.widget_chrono_label, if (compact) midInk.secondary else midInk.accent)
    views.setTextColor(R.id.widget_chrono, midInk.accent)
    if (compact) {
        // حبة العدّاد المصغّر: زجاج داكن أو فاتح وفق تباين الخلفية الفعلي.
        views.setInt(
            R.id.widget_chrono,
            "setBackgroundResource",
            if (midInk.isDarkInk) R.drawable.widget_chrono_pill_light else R.drawable.widget_chrono_pill
        )
    } else {
        views.setInt(
            R.id.widget_chrono_label,
            "setBackgroundResource",
            if (midInk.isDarkInk) R.drawable.widget_label_pill_light else R.drawable.widget_label_pill
        )
    }

    // مزامنة لحظية بالمللي ثانية بين العدّاد وشريط التقدم وقت الرسم نفسه (صفر انحراف).
    val nowWallMs = System.currentTimeMillis()
    val remainingMillis = if (snapshot.nextTargetEpochMs > nowWallMs) {
        (snapshot.nextTargetEpochMs - nowWallMs).coerceAtLeast(1_000L)
    } else {
        val driftMs = if (snapshot.generatedAtElapsed > 0L) {
            (SystemClock.elapsedRealtime() - snapshot.generatedAtElapsed).coerceAtLeast(0L)
        } else {
            0L
        }
        (snapshot.remainingMillis - driftMs).coerceAtLeast(1_000L)
    }
    views.setChronometer(
        R.id.widget_chrono,
        SystemClock.elapsedRealtime() + remainingMillis,
        null,
        true
    )
    @Suppress("NewApi")
    views.setChronometerCountDown(R.id.widget_chrono, true)

    if (!compact) {
        views.setTextViewText(R.id.widget_chrono_target, "موعد ${snapshot.nextTime} • ${snapshot.city}")
        views.setTextColor(R.id.widget_chrono_target, bottomInk.muted)
        // وحدات العدّاد الثلاث بنفس حبر منطقة الشريط السفلية (تباين WCAG).
        views.setTextColor(R.id.widget_chrono_unit_hour, bottomInk.secondary)
        views.setTextColor(R.id.widget_chrono_unit_min, bottomInk.secondary)
        views.setTextColor(R.id.widget_chrono_unit_sec, bottomInk.secondary)
        // شريط تقدم مرسوم كصورة (تدرج المرجع + رأس مستدير) — متزامن تمامًا مع الوقت المتبقي.
        val liveProgress = if (snapshot.periodStartEpochMs > 0L && snapshot.nextTargetEpochMs > snapshot.periodStartEpochMs) {
            ((nowWallMs - snapshot.periodStartEpochMs).toDouble() /
                (snapshot.nextTargetEpochMs - snapshot.periodStartEpochMs).toDouble()).toFloat()
        } else {
            snapshot.periodProgress
        }
        val percent = (liveProgress * 100f).coerceIn(0f, 100f)
        views.setImageViewBitmap(R.id.widget_chrono_progress, WidgetProgressStrip.render(percent, snapshot.isDaytime))
        // طرفا الشريط (widgetsnotifications.html: منتصف الليل ← الإمساك).
        views.setTextViewText(R.id.widget_progress_start, snapshot.periodStartLabel)
        views.setTextViewText(R.id.widget_progress_end, snapshot.periodEndLabel)
        views.setTextColor(R.id.widget_progress_start, bottomInk.muted)
        views.setTextColor(R.id.widget_progress_end, bottomInk.muted)
    }

    return views
}

/**
 * هيدر الودجت الرئيسي — RemoteViews لأن خط Reem Kufi لا يعمل في Glance.
 *
 * يعرض: كشيدة الشهر + التاريخ الميلادي + حبة «باقي على…» + Chronometer أصلي
 * بوحدات + شريط تقدم بيضوي سميك (صورة بتدرج المرجع) + طرفا الشريط
 * + شبكة مربعات الصلوات الست — كما في `widgetsnotifications.html`.
 */
fun todayHeroRemoteViews(
    context: Context,
    snapshot: PrayerSnapshot,
    compact: Boolean = false,
    ink: WidgetInk.Palette = WidgetInk.forWidget(context, snapshot = snapshot)
): RemoteViews {
    val layout = if (compact) R.layout.widget_today_hero_compact else R.layout.widget_today_hero
    val views = RemoteViews(context.packageName, layout)
    val topInk = ink.top
    val midInk = ink.mid
    val bottomInk = ink.bottom
    // شمس + قمر بجانب اسم الشهر بنفس رسم القوس وطور القمر الفلكي الحقيقي.
    applySunMoonGlyphs(
        context, views, snapshot,
        sunSizeDp = if (compact) 17f else 23f,
        moonSizeDp = if (compact) 16f else 22f
    )
    val (pre, post) = com.karrar.amsakiah.ui.theme.SkyTheme.getKashidaMonthParts(snapshot.hijriMonth)
    views.setTextViewText(R.id.widget_kashida_pre, pre)
    views.setTextViewText(R.id.widget_kashida_day, snapshot.hijriDay.toString())
    views.setTextViewText(R.id.widget_kashida_post, post)
    // ألوان الكشيدة متباينة حسب أعلى الخلفية: أطراف الشهر بالحبر الأساسي ورقم اليوم باللون المميز.
    views.setTextColor(R.id.widget_kashida_pre, topInk.primary)
    views.setTextColor(R.id.widget_kashida_day, topInk.accent)
    views.setTextColor(R.id.widget_kashida_post, topInk.primary)
    // تصغير ديناميكي يمنع تداخل رقم اليوم مع الكشيدة عند المساحات الصغيرة.
    val wingSp = if (compact) 18f else 24f
    val daySp = if (compact) 14f else 18f
    views.setTextViewTextSize(R.id.widget_kashida_pre, android.util.TypedValue.COMPLEX_UNIT_SP, wingSp)
    views.setTextViewTextSize(R.id.widget_kashida_day, android.util.TypedValue.COMPLEX_UNIT_SP, daySp)
    views.setTextViewTextSize(R.id.widget_kashida_post, android.util.TypedValue.COMPLEX_UNIT_SP, wingSp)
    views.setTextViewText(R.id.widget_hero_date, "${snapshot.gregorianText} • ${snapshot.city}، ${snapshot.settings.countryName}")
    views.setTextColor(R.id.widget_hero_date, topInk.secondary)
    if (snapshot.weatherText.isNotBlank()) {
        // نفس قاعدة شاشة «اليوم» تمامًا: الشروق ثم المغرب (وليس الغروب) لتمييز النهار/الليل.
        val sunrise = snapshot.skyTimes["sunrise"] ?: snapshot.sunriseHour
        val sunset = snapshot.skyTimes["maghrib"] ?: snapshot.skyTimes["sunset"] ?: snapshot.sunsetHour
        val weatherIsNight = com.karrar.amsakiah.ui.sky.WeatherVisuals.isNight(
            snapshot.nowSeconds, sunrise, sunset
        )
        val label = if (snapshot.weatherCode != null) {
            com.karrar.amsakiah.ui.sky.WeatherVisuals.label(snapshot.weatherCode, weatherIsNight)
        } else null
        views.setTextViewText(
            R.id.widget_hero_weather,
            if (label != null) {
                // نستبدل النص المخزّن بملخص موحّد (حرارة • حالة) حتى لا تختلف التسمية بين التطبيق والودجت.
                val temp = Regex("-?\\d+").find(snapshot.weatherText)?.value
                if (temp != null) "$temp° • $label" else snapshot.weatherText
            } else {
                snapshot.weatherText
            }
        )
        val iconSizePx = ((if (compact) 13 else 16) * context.resources.displayMetrics.density).toInt()
        val iconBitmap = runCatching {
            WeatherGlyphRenderer.render(snapshot.weatherCode, weatherIsNight, iconSizePx)
        }.getOrNull()
        if (iconBitmap != null) {
            views.setImageViewBitmap(R.id.widget_hero_weather_icon, iconBitmap)
            views.setViewVisibility(R.id.widget_hero_weather_icon, android.view.View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_hero_weather_icon, android.view.View.GONE)
        }
        views.setViewVisibility(R.id.widget_hero_weather_row, android.view.View.VISIBLE)
    } else {
        views.setViewVisibility(R.id.widget_hero_weather_row, android.view.View.GONE)
    }
    views.setTextViewText(R.id.widget_hero_label, "باقي على ${snapshot.nextLabel}")
    views.setTextColor(R.id.widget_hero_label, midInk.accent)
    views.setInt(
        R.id.widget_hero_label,
        "setBackgroundResource",
        if (midInk.isDarkInk) R.drawable.widget_label_pill_light else R.drawable.widget_label_pill
    )
    views.setTextColor(R.id.widget_hero_chrono, midInk.primary)
    views.setTextColor(R.id.widget_hero_weather, topInk.secondary)
    views.setTextColor(R.id.widget_hero_progress_start, bottomInk.muted)
    views.setTextColor(R.id.widget_hero_progress_end, bottomInk.muted)

    val nowWallMs = System.currentTimeMillis()
    val remainingMillis = if (snapshot.nextTargetEpochMs > nowWallMs) {
        (snapshot.nextTargetEpochMs - nowWallMs).coerceAtLeast(1_000L)
    } else {
        val driftMs = if (snapshot.generatedAtElapsed > 0L) {
            (SystemClock.elapsedRealtime() - snapshot.generatedAtElapsed).coerceAtLeast(0L)
        } else {
            0L
        }
        (snapshot.remainingMillis - driftMs).coerceAtLeast(1_000L)
    }
    views.setChronometer(
        R.id.widget_hero_chrono,
        SystemClock.elapsedRealtime() + remainingMillis,
        null,
        true
    )
    @Suppress("NewApi")
    views.setChronometerCountDown(R.id.widget_hero_chrono, true)

    val liveProgress = if (snapshot.periodStartEpochMs > 0L && snapshot.nextTargetEpochMs > snapshot.periodStartEpochMs) {
        ((nowWallMs - snapshot.periodStartEpochMs).toDouble() /
            (snapshot.nextTargetEpochMs - snapshot.periodStartEpochMs).toDouble()).toFloat()
    } else {
        snapshot.periodProgress
    }
    val percent = (liveProgress * 100f).coerceIn(0f, 100f)
    views.setImageViewBitmap(R.id.widget_hero_progress, WidgetProgressStrip.render(percent, snapshot.isDaytime))
    views.setTextViewText(R.id.widget_hero_progress_start, snapshot.periodStartLabel)
    views.setTextViewText(R.id.widget_hero_progress_end, snapshot.periodEndLabel)
    // شبكة الصلوات الست داخل الـHero نفسه — نفس هوية Glance PrayerBoxCell
    // (القادمة ذهبية شفافة، والباقية زجاج أبيض شفاف) مع احترام 12/24 ساعة.
    applyPrayerCells(views, snapshot, compact, ink)
    return views
}

/**
 * ساعة الودجت — TextClock أصلي يتحدّث كل ثانية/دقيقة من نظام الوقت نفسه
 * دون أي بث أو خدمة أو تحديث من التطبيق.
 */
fun clockRemoteViews(
    context: Context,
    snapshot: PrayerSnapshot,
    compact: Boolean = false,
    ink: WidgetInk.Palette = WidgetInk.forWidget(context, snapshot = snapshot)
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_clock)
    val topInk = ink.top
    val midInk = ink.mid
    views.setTextColor(R.id.widget_clock_time, topInk.primary)
    views.setTextColor(R.id.widget_clock_day, topInk.accent)
    views.setTextColor(R.id.widget_clock_date, midInk.muted)
    views.setTextColor(R.id.widget_clock_city, midInk.muted)
    val parts = snapshot.gregorianText.split(" ")
    val dayName = parts.firstOrNull().orEmpty()
    views.setTextViewText(R.id.widget_clock_day, dayName)
    views.setTextViewText(R.id.widget_clock_date, snapshot.gregorianText.removePrefix("$dayName "))
    views.setTextViewText(R.id.widget_clock_city, snapshot.city)
    views.setViewVisibility(
        R.id.widget_clock_day,
        if (compact) android.view.View.GONE else android.view.View.VISIBLE
    )
    views.setViewVisibility(
        R.id.widget_clock_city,
        if (compact) android.view.View.GONE else android.view.View.VISIBLE
    )
    return views
}

/**
 * ترويسة الشهر الهجري بخط Reem Kufi الأصلي (RemoteViews لأن Glance يقيّد الخطوط لخطوط النظام فقط).
 * الترتيب/الألوان مطابقة لـ KashidaHeader: pre/post أبيض، رقم اليوم ذهبي.
 */
fun kashidaRemoteViews(
    context: Context,
    snapshot: PrayerSnapshot,
    fontSizeSp: Float = 20f,
    ink: WidgetInk.Palette = WidgetInk.forWidget(context, snapshot = snapshot)
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_kashida)
    val zone = ink.top
    applySunMoonGlyphs(context, views, snapshot, sunSizeDp = 21f, moonSizeDp = 20f)
    val (pre, post) = com.karrar.amsakiah.ui.theme.SkyTheme.getKashidaMonthParts(snapshot.hijriMonth)
    views.setTextViewText(R.id.widget_kashida_pre, pre)
    views.setTextViewText(R.id.widget_kashida_day, snapshot.hijriDay.toString())
    views.setTextViewText(R.id.widget_kashida_post, post)
    val wingSize = (fontSizeSp + 2f).coerceAtLeast(14f)
    val daySize = fontSizeSp.coerceAtLeast(13f)
    views.setTextViewTextSize(R.id.widget_kashida_pre, android.util.TypedValue.COMPLEX_UNIT_SP, wingSize)
    views.setTextViewTextSize(R.id.widget_kashida_day, android.util.TypedValue.COMPLEX_UNIT_SP, daySize)
    views.setTextViewTextSize(R.id.widget_kashida_post, android.util.TypedValue.COMPLEX_UNIT_SP, wingSize)
    // ألوان متباينة حسب الخلفية الفعلية (WCAG/M3).
    val wingColor = zone.primary
    val dayColor = zone.accent
    views.setTextColor(R.id.widget_kashida_pre, wingColor)
    views.setTextColor(R.id.widget_kashida_day, dayColor)
    views.setTextColor(R.id.widget_kashida_post, wingColor)
    return views
}
