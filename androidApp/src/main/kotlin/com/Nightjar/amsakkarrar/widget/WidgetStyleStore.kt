package com.Nightjar.amsakkarrar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.karrar.amsakiah.core.settings.AppDataStore
import com.karrar.amsakiah.core.widgets.WidgetPinBridge

/**
 * نمط خلفية الودجتات — يُحفظ في SharedPreferences.
 *
 * يدعم نمطين من التخزين:
 * - نمط عام لكل الودجتات (من شاشة «الخلفية» داخل التطبيق).
 * - نمط خاص لكل ودجت عبر `appWidgetId` (من شاشة إعدادات الودجت / شاشة «الودجتات»).
 *
 * ملاحظة تقنية: RemoteViews لا يدعم Blur الحقيقي (RenderEffect) خارج عملية
 * التطبيق، لذلك «الضبابي» يُحاكى بطبقة شبه شفافة مع حدود لامعة، والشفاف
 * يعرض خلفية الشاشة الرئيسية.
 */
object WidgetStyleStore {

    const val MATERIAL = WidgetPinBridge.STYLE_MATERIAL
    const val GLASS = WidgetPinBridge.STYLE_GLASS
    const val BLUR = WidgetPinBridge.STYLE_BLUR
    const val TRANSPARENT = WidgetPinBridge.STYLE_TRANSPARENT
    const val DEEP = WidgetPinBridge.STYLE_DEEP
    const val ARC = WidgetPinBridge.STYLE_ARC

    private const val KEY = "style"
    private const val KEY_PREFIX = "style_"
    private const val ALPHA_KEY = "alpha"
    private const val ALPHA_PREFIX = "alpha_"

    private val VALID = setOf(MATERIAL, GLASS, BLUR, TRANSPARENT, DEEP, ARC)

    private fun sanitize(value: String?): String =
        value?.takeIf { it in VALID } ?: ARC

    /** النمط العام الافتراضي (يُستخدم عندما لا يوجد نمط خاص بالودجت) — قوسُ السماء. */
    fun current(context: Context): String = sanitize(AppDataStore.readWidgetStyle(KEY))

    /** نمط ودجت محدّد، مع الرجوع إلى النمط العام. */
    fun current(context: Context, appWidgetId: Int): String {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return current(context)
        val value = AppDataStore.readWidgetStyle(KEY_PREFIX + appWidgetId)
        return if (value == null) current(context) else sanitize(value)
    }

    fun set(context: Context, style: String) {
        AppDataStore.writeWidgetStyle(KEY, sanitize(style))
    }

    /** يحفظ نمط ودجت واحد فقط دون التأثير على بقية الودجتات. */
    fun set(context: Context, style: String, appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            set(context, style)
        } else {
            AppDataStore.writeWidgetStyle(KEY_PREFIX + appWidgetId, sanitize(style))
        }
    }

    /** درجة عتامة/شفافية الخلفية (0.15 = شفاف جدًا .. 1.0 = كامل الوضوح). */
    fun opacity(context: Context): Float =
        AppDataStore.readWidgetStyle(ALPHA_KEY)?.toFloatOrNull()?.coerceIn(0.15f, 1f) ?: 1f

    fun opacity(context: Context, appWidgetId: Int): Float {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return opacity(context)
        val raw = AppDataStore.readWidgetStyle(ALPHA_PREFIX + appWidgetId)?.toFloatOrNull()
        return raw?.coerceIn(0.15f, 1f) ?: opacity(context)
    }

    fun setOpacity(context: Context, value: Float) {
        AppDataStore.writeWidgetStyle(ALPHA_KEY, value.coerceIn(0.15f, 1f).toString())
    }

    fun setOpacity(context: Context, value: Float, appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            setOpacity(context, value)
        } else {
            AppDataStore.writeWidgetStyle(ALPHA_PREFIX + appWidgetId, value.coerceIn(0.15f, 1f).toString())
        }
    }

    private fun applyAlpha(argb: Long, factor: Float): Long {
        val baseAlpha = (argb ushr 24) and 0xFF
        val scaled = (baseAlpha * factor.coerceIn(0.15f, 1f)).toLong().coerceIn(0L, 255L)
        return (scaled shl 24) or (argb and 0x00FFFFFFL)
    }

    /** لون ARGB للخلفية الرئيسية — لرتكاب ARC يُستبدل بالتدرج الحقيقي داخل الودجت. */
    fun backgroundArgb(context: Context, appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID): Long {
        val base = when (current(context, appWidgetId)) {
            MATERIAL -> 0xFF0E1626
            GLASS -> 0xCC141C2E
            BLUR -> 0xD91B2438
            TRANSPARENT -> 0x33000000
            ARC -> 0xFF0C1324
            else -> 0xF2050A15
        }
        return applyAlpha(base, opacity(context, appWidgetId))
    }

    /** لون الحدود اللامعة (يُحاكي border في Glance عبر إطار خارجي). */
    fun borderArgb(context: Context, appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID): Long =
        when (current(context, appWidgetId)) {
            GLASS -> 0x66FFFFFF
            BLUR -> 0x40FFFFFF
            TRANSPARENT -> 0x22FFFFFF
            ARC -> 0x88FFD700
            else -> 0x1AFFD700
        }

    /** لون ARGB للخلفية الثانوية (البطاقات الداخلية). */
    fun softBackgroundArgb(context: Context, appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID): Long =
        when (current(context, appWidgetId)) {
            MATERIAL -> 0xFF1B2438
            GLASS -> 0x33FFFFFF
            BLUR -> 0x99FFFFFF
            TRANSPARENT -> 0x1FFFFFFF
            ARC -> 0x55FFFFFF
            else -> 0xE60F1524
        }

    /** هل الخلفية فاتحة بما يكفي لاستخدام نص داكن؟ */
    fun isLight(context: Context): Boolean = current(context) == MATERIAL
}
