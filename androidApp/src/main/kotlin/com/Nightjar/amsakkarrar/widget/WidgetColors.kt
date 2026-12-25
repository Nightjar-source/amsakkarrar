package com.Nightjar.amsakkarrar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.karrar.amsakiah.core.settings.AppDataStore
import com.Nightjar.amsakkarrar.notifications.PrayerSnapshot
import com.karrar.amsakiah.ui.theme.SkyInkPalette
import com.karrar.amsakiah.ui.theme.SkyTheme
import com.karrar.amsakiah.ui.theme.blendOver
import com.karrar.amsakiah.ui.theme.resolveSkyInk

/**
 * **نسخة ألوان خفيفة للودجت فقط** — لا تُستخدم في أي شاشة من شاشات التطبيق.
 *
 * سبب التصميم (حسب قاعدة AppWidgetProvider):
 * - الودجت يعمل كـBroadcastReceiver متزامن على خيط النظام الرئيسي، ولا يدعم
 *   الدوال المعلّقة (suspend) عند بناء RemoteViews.
 * - لذلك تُقرأ الألوان من كاش الذاكرة الفوري في [AppDataStore] — عملية `O(1)`
 *   بلا انتظار DataStore ولا دورة حياة كاملة (0ms).
 * - واجهات التطبيق تستخدم `LocalKararPalette` الخاص بـ Compose، **وليست** هذه النسخة.
 */
object WidgetColors {

    /** قراءة مصغّرة متزامنة جدًا — تُستدعى داخل provideGlance/RemoteViews. */
    data class Snapshot(
        val background: Long,
        val border: Long,
        val soft: Long,
        val isArc: Boolean
    ) {
        /** تحويل إلى Compose Color للاستخدام داخل Glance فقط. */
        val composeBackground: Color get() = Color(background)
        val composeBorder: Color get() = Color(border)
        val composeSoft: Color get() = Color(soft)
    }

    fun snapshot(context: Context, appWidgetId: Int): Snapshot {
        val style = WidgetStyleStore.current(context, appWidgetId)
        return Snapshot(
            background = WidgetStyleStore.backgroundArgb(context, appWidgetId),
            border = WidgetStyleStore.borderArgb(context, appWidgetId),
            soft = WidgetStyleStore.softBackgroundArgb(context, appWidgetId),
            isArc = style == WidgetStyleStore.ARC
        )
    }

}

/**
 * لوحة حبر متباينة للودجت — تُشتق من لون خلفية الودجت الفعلي (سماء ARC،
 * السماء المموّهة + طبقة الصقيع في BLUR، أو الخلفية المصمتة للنمط) وفق
 * معايير Material Design 3 Expressive ومعادلة WCAG 2.1 الخطّية عبر
 * [resolveSkyInk] في `shared` — مصدر واحد للودجت والإشعارات والمعاينات.
 *
 * توفّر ثلاث مناطق (أعلى/وسط/أسفل) حتى يبقى النص مقروءًا في كل موضع حتى
 * عند تدرّج حاد مثل الفجر/الغروب (أعلى داكن وأسفل برتقالي ساطع).
 */
object WidgetInk {

    data class Zone(
        val isDarkInk: Boolean,
        val primary: Int,
        val secondary: Int,
        val muted: Int,
        val accent: Int,
        val accentAlt: Int,
        val accentCool: Int,
        val onAccent: Int,
        val surfaceTint: Int,
        val activeSurfaceTint: Int,
        val borderTint: Int
    ) {
        val primaryColor: Color get() = Color(primary)
        val secondaryColor: Color get() = Color(secondary)
        val mutedColor: Color get() = Color(muted)
        val accentColor: Color get() = Color(accent)
        val accentAltColor: Color get() = Color(accentAlt)
        val accentCoolColor: Color get() = Color(accentCool)
        val onAccentColor: Color get() = Color(onAccent)
        val surfaceTintColor: Color get() = Color(surfaceTint)
        val activeSurfaceTintColor: Color get() = Color(activeSurfaceTint)
        val borderTintColor: Color get() = Color(borderTint)
    }

    data class Palette(
        val top: Zone,
        val mid: Zone,
        val bottom: Zone
    ) {
        // خصائص التوافق المبسّطة — تقرأ من المنطقة الوسطى (الافتراضية).
        val isDarkInk: Boolean get() = mid.isDarkInk
        val primary: Int get() = mid.primary
        val secondary: Int get() = mid.secondary
        val muted: Int get() = mid.muted
        val accent: Int get() = mid.accent
        val accentAlt: Int get() = mid.accentAlt
        val accentCool: Int get() = mid.accentCool
        val onAccent: Int get() = mid.onAccent
        val surfaceTint: Int get() = mid.surfaceTint
        val activeSurfaceTint: Int get() = mid.activeSurfaceTint
        val borderTint: Int get() = mid.borderTint

        val primaryColor: Color get() = mid.primaryColor
        val secondaryColor: Color get() = mid.secondaryColor
        val mutedColor: Color get() = mid.mutedColor
        val accentColor: Color get() = mid.accentColor
        val accentAltColor: Color get() = mid.accentAltColor
        val accentCoolColor: Color get() = mid.accentCoolColor
        val onAccentColor: Color get() = mid.onAccentColor
        val surfaceTintColor: Color get() = mid.surfaceTintColor
        val activeSurfaceTintColor: Color get() = mid.activeSurfaceTintColor
        val borderTintColor: Color get() = mid.borderTintColor
    }

    private fun SkyInkPalette.toZone(): Zone {
        val accentArgb = accent.toArgb()
        return Zone(
            isDarkInk = isDarkInk,
            primary = primary.toArgb(),
            secondary = secondary.toArgb(),
            muted = muted.toArgb(),
            accent = accentArgb,
            accentAlt = accentAlt.toArgb(),
            accentCool = accentCool.toArgb(),
            onAccent = ArcBackground.contrastingTextColorArgb(accentArgb),
            surfaceTint = surfaceTint.toArgb(),
            activeSurfaceTint = activeSurfaceTint.toArgb(),
            borderTint = borderTint.toArgb()
        )
    }

    fun fromSky(
        skyTop: Color,
        skyBottom: Color,
        blurredFrost: Boolean = false
    ): Palette {
        val topBase = if (blurredFrost) blendOver(Color.White, skyTop, 0.20f) else skyTop
        val botBase = if (blurredFrost) blendOver(Color.White, skyBottom, 0.20f) else skyBottom
        val topBg = androidx.compose.ui.graphics.lerp(topBase, botBase, 0.18f)
        val midBg = androidx.compose.ui.graphics.lerp(topBase, botBase, 0.50f)
        val botBg = androidx.compose.ui.graphics.lerp(topBase, botBase, 0.82f)
        return Palette(
            top = resolveSkyInk(topBg).toZone(),
            mid = resolveSkyInk(midBg).toZone(),
            bottom = resolveSkyInk(botBg).toZone()
        )
    }

    fun fromSolid(bgArgb: Long): Palette {
        val color = Color(bgArgb.toInt())
        val zone = resolveSkyInk(color).toZone()
        return Palette(top = zone, mid = zone, bottom = zone)
    }

    fun forWidget(
        context: Context,
        appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
        snapshot: PrayerSnapshot? = null
    ): Palette {
        val style = WidgetStyleStore.current(context, appWidgetId)
        return when {
            (style == WidgetStyleStore.ARC || style == WidgetStyleStore.BLUR) && snapshot != null -> {
                val (top, bottom, _) = SkyTheme.getDynamicSkyColors(
                    snapshot.nowSeconds.toFloat(),
                    snapshot.skyTimes
                )
                fromSky(top, bottom, blurredFrost = style == WidgetStyleStore.BLUR)
            }
            else -> fromSolid(WidgetStyleStore.backgroundArgb(context, appWidgetId))
        }
    }
}
