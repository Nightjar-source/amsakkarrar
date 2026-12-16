package com.Nightjar.amsakkarrar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.karrar.amsakiah.core.settings.AppDataStore
import com.Nightjar.amsakkarrar.notifications.PrayerSnapshot
import com.karrar.amsakiah.ui.theme.SkyTheme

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
 * لوحة حبر متباينة للودجت — تُشتق من لون خلفية الودجت الفعلي (سماء ARC أو
 * الخلفية المصمتة للنمط) وفق معادلة WCAG / Material 3 عبر
 * [ArcBackground.contrastingTextColorArgb]: أبيض فوق الداكن، وداكن فوق الفاتح.
 *
 * تُستخدم في Glance (Compose Color) وفي RemoteViews (ARGB int) معًا حتى يكون
 * لكل سطح في الودجت اللون الأكثر تباينًا مع خلفيته الفعلية.
 */
object WidgetInk {

    data class Palette(
        val primary: Int,
        val secondary: Int,
        val muted: Int,
        val accent: Int,
        val onAccent: Int
    ) {
        val primaryColor: Color get() = Color(primary)
        val secondaryColor: Color get() = Color(secondary)
        val mutedColor: Color get() = Color(muted)
        val accentColor: Color get() = Color(accent)
        val onAccentColor: Color get() = Color(onAccent)
    }

    private fun withAlpha(argb: Int, alpha: Int): Int =
        (argb and 0x00FFFFFF) or (alpha shl 24)

    fun forWidget(
        context: Context,
        appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
        snapshot: PrayerSnapshot? = null
    ): Palette {
        val style = WidgetStyleStore.current(context, appWidgetId)
        val bgArgb = if (style == WidgetStyleStore.ARC && snapshot != null) {
            val (top, bottom, _) = SkyTheme.getDynamicSkyColors(
                snapshot.nowSeconds.toFloat(),
                snapshot.skyTimes
            )
            androidx.compose.ui.graphics.lerp(top, bottom, 0.5f).toArgb()
        } else {
            WidgetStyleStore.backgroundArgb(context, appWidgetId).toInt()
        }
        val primary = ArcBackground.contrastingTextColorArgb(bgArgb)
        val isDarkInk = primary == 0xFF0F172A.toInt()
        val accent = if (isDarkInk) 0xFF6B4700.toInt() else 0xFFFFD700.toInt()
        return Palette(
            primary = primary,
            secondary = withAlpha(primary, 0xD9),
            muted = withAlpha(primary, 0x99),
            accent = accent,
            onAccent = ArcBackground.contrastingTextColorArgb(accent)
        )
    }
}
