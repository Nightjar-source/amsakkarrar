package com.karrar.amsakiah.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.karrar.amsakiah.ui.sky.WeatherIconState
import com.karrar.amsakiah.ui.sky.WeatherVisuals
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * الأيقونة الموحّدة للطقس (نهارًا وليلًا) داخل التطبيق.
 *
 * ترسم نفس الحالات التي ترسمها ودجت المسار في أندرويد انطلاقًا من
 * [WeatherIconState] واحدة: شمس/هلال + غيوم/مطر/رذاذ/ثلج/برق/برد/ضباب.
 * مصدر الحقيقة الوحيد للحالة هو [WeatherVisuals.iconStateFor] في shared.
 *
 * تصميم v1.3.38: أشكال أسمك وأوضح وأكثر تشبّعًا (قمر بهلال ممتلئ لا حلقة رفيعة،
 * شمس بقرص أكبر وأشعة أغلظ، غيمة بظل سفلي واضح) لتُقرأ بوضوح حتى في مقاس 20–24dp
 * داخل كبسولة الطقس الداكنة.
 */
@Composable
fun WeatherGlyphIcon(
    code: Int?,
    isNight: Boolean,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val state = WeatherVisuals.iconStateFor(code, isNight)
    val description = contentDescription ?: WeatherVisuals.label(code, isNight)
    Canvas(
        modifier = modifier
            .semantics { this.contentDescription = description }
    ) {
        drawWeatherGlyph(state)
    }
}

/** رسم حالة الأيقونة على Canvas بوحدات 24×24 متكيّفة مع حجم العنصر. */
fun DrawScope.drawWeatherGlyph(state: WeatherIconState) {
    val unit = size.minDimension / 24f
    fun p(x: Float, y: Float) = Offset(x * unit, y * unit)

    val sunCore = Color(0xFFFFD43B)
    val sunHighlight = Color(0xFFFFF3B0)
    val sunRay = Color(0xFFFFB300)
    val moonColor = Color(0xFFFFE8A3)
    val cloudColor = if (state.isNight) Color(0xFFD7E3F4) else Color(0xFFFFFFFF)
    val cloudShade = if (state.isNight) Color(0xFF8FA6C6) else Color(0xFFB6C7DB)
    val rainColor = Color(0xFF4FC3F7)
    val snowColor = Color(0xFFF1F7FF)
    val boltColor = Color(0xFFFFD600)
    val fogColor = Color(0xFFCDD9E8)

    val hasBody = state.hasSun || state.hasMoon
    val hasPrecip = state.hasRain || state.hasSnow || state.hasHail

    fun drawSun(cx: Float, cy: Float, r: Float, rayInner: Float, rayOuter: Float) {
        // هالة دافئة خفيفة ثم القرص المتدرّج
        drawCircle(sunRay.copy(alpha = 0.22f), radius = r * 1.52f, center = p(cx, cy))
        drawCircle(sunCore, radius = r, center = p(cx, cy))
        drawCircle(
            sunHighlight,
            radius = r * 0.56f,
            center = p(cx - r * 0.18f, cy - r * 0.18f)
        )
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val ca = cos(angle).toFloat()
            val sa = sin(angle).toFloat()
            drawLine(
                color = sunRay,
                start = p(cx + rayInner * ca, cy + rayInner * sa),
                end = p(cx + rayOuter * ca, cy + rayOuter * sa),
                strokeWidth = 1.65f * unit,
                cap = StrokeCap.Round
            )
        }
    }

    fun drawCrescent(cx: Float, cy: Float, r: Float) {
        // هلال ممتلئ واضح: قرص كامل مضيء يُطرح منه قرص مُزاح (وليس حلقة رفيعة)
        val outer = Rect(p(cx - r, cy - r), Size(2f * r * unit, 2f * r * unit))
        val cutR = r * 0.86f
        val cutCx = cx + r * 0.52f
        val cutCy = cy - r * 0.30f
        val inner = Rect(
            p(cutCx - cutR, cutCy - cutR),
            Size(2f * cutR * unit, 2f * cutR * unit)
        )
        val crescent = Path().apply {
            addOval(outer)
            addOval(inner)
            fillType = PathFillType.EvenOdd
        }
        drawCircle(moonColor.copy(alpha = 0.20f), radius = r * 1.10f, center = p(cx, cy))
        drawPath(crescent, moonColor)
        // نجمة صغيرة دافئة بجوار الهلال
        drawCircle(
            Color(0xFFFFF6D5),
            radius = 0.95f * unit,
            center = p(cx + r * 0.92f, cy + r * 0.62f)
        )
    }

    fun drawCloud(cx: Float, topY: Float, width: Float, height: Float) {
        val left = cx - width / 2f
        val baseTop = topY + height * 0.46f
        val baseH = height * 0.52f
        val corner = CornerRadius(baseH * 0.48f * unit)

        // فتعلات الغيمة
        drawCircle(
            cloudColor,
            radius = height * 0.34f * unit,
            center = p(cx - width * 0.24f, baseTop + baseH * 0.18f)
        )
        drawCircle(
            cloudColor,
            radius = height * 0.45f * unit,
            center = p(cx - width * 0.02f, topY + height * 0.34f)
        )
        drawCircle(
            cloudColor,
            radius = height * 0.32f * unit,
            center = p(cx + width * 0.25f, baseTop + baseH * 0.16f)
        )
        // القاعدة المستديرة
        drawRoundRect(
            color = cloudColor,
            topLeft = p(left + width * 0.02f, baseTop),
            size = Size(width * 0.96f * unit, baseH * unit),
            cornerRadius = corner
        )
        // ظل سفلي يعطي عمقًا ويفصله عن خلفية السماء
        drawRoundRect(
            color = cloudShade,
            topLeft = p(left + width * 0.10f, baseTop + baseH * 0.64f),
            size = Size(width * 0.80f * unit, baseH * 0.36f * unit),
            cornerRadius = CornerRadius(baseH * 0.18f * unit)
        )
    }

    // 1) الشمس أو القمر/الهلال في الخلفية حسب النهار/الليل.
    if (state.hasSun && !state.hasCloud) {
        drawSun(cx = 12f, cy = 12f, r = 5.0f, rayInner = 6.8f, rayOuter = 9.3f)
    } else if (state.hasMoon && !state.hasCloud) {
        drawCrescent(cx = 12f, cy = 12f, r = 7.4f)
    } else if (state.hasSun) {
        drawSun(cx = 16.3f, cy = 7.4f, r = 4.0f, rayInner = 5.6f, rayOuter = 7.2f)
    } else if (state.hasMoon) {
        drawCrescent(cx = 16.0f, cy = 7.6f, r = 4.9f)
    }

    // 2) الغيوم: مع الشمس/القمر أصغر وأسفل؛ في حالات الهطول تُرفع قليلًا لإفساح المجال.
    if (state.hasCloud) {
        val cloudTopY = when {
            hasBody && hasPrecip -> 7.1f
            hasBody -> 8.8f
            hasPrecip -> 4.8f
            state.hasFog -> 5.2f
            else -> 6.8f
        }
        val cloudW = if (hasBody) 15.5f else 18.5f
        val cloudH = if (hasBody) 8.2f else 10.0f
        val cloudCx = if (hasBody) 11.0f else 12.0f
        drawCloud(cx = cloudCx, topY = cloudTopY, width = cloudW, height = cloudH)
    }

    // 3) الضباب (خطوط أفقية أسمك).
    if (state.hasFog) {
        val ys = floatArrayOf(16.8f, 19.0f, 21.2f)
        for ((idx, y) in ys.withIndex()) {
            val startX = if (idx % 2 == 0) 4.0f else 7.0f
            val endX = if (idx % 2 == 0) 20.0f else 17.0f
            drawLine(
                fogColor,
                p(startX, y),
                p(endX, y),
                strokeWidth = 1.6f * unit,
                cap = StrokeCap.Round
            )
        }
    }

    // 4) المطر/الرذاذ: قطرات أسمك وأطول.
    if (state.hasRain) {
        val heavy = state.family.name == "HEAVY_RAIN" || state.family.name == "THUNDER" || state.family.name == "HAIL"
        val drizzle = state.family.name == "DRIZZLE"
        val drops = if (heavy) 4 else if (drizzle) 2 else 3
        val xs = if (heavy) floatArrayOf(7.2f, 10.4f, 13.6f, 16.8f) else floatArrayOf(8.2f, 12.0f, 15.8f)
        for (i in 0 until drops) {
            val x = xs[i]
            val top = 17.6f + (i % 2) * 0.5f
            val bottom = if (drizzle) top + 1.7f else top + 3.4f
            drawLine(
                rainColor,
                p(x, top),
                p(x - 0.7f, bottom),
                strokeWidth = if (drizzle) 1.35f * unit else 1.65f * unit,
                cap = StrokeCap.Round
            )
        }
    }

    // 5) الثلج (ندفات أكثر وضوحًا).
    if (state.hasSnow) {
        val flakeCenters = arrayOf(7.5f to 19.2f, 12.0f to 20.6f, 16.5f to 19.2f)
        for ((cx, cy) in flakeCenters) {
            val arm = 1.35f
            val sw = 1.35f * unit
            drawLine(snowColor, p(cx - arm, cy), p(cx + arm, cy), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(snowColor, p(cx, cy - arm), p(cx, cy + arm), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(snowColor, p(cx - arm * 0.72f, cy - arm * 0.72f), p(cx + arm * 0.72f, cy + arm * 0.72f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
            drawLine(snowColor, p(cx - arm * 0.72f, cy + arm * 0.72f), p(cx + arm * 0.72f, cy - arm * 0.72f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
        }
    }

    // 6) البرق (أكبر وأوضح داخل الغيمة المرفوعة).
    if (state.hasBolt) {
        val bolt = Path().apply {
            moveTo(13.4f * unit, 13.6f * unit)
            lineTo(10.2f * unit, 18.8f * unit)
            lineTo(12.6f * unit, 18.8f * unit)
            lineTo(11.2f * unit, 22.8f * unit)
            lineTo(15.6f * unit, 17.2f * unit)
            lineTo(13.2f * unit, 17.2f * unit)
            lineTo(14.8f * unit, 13.6f * unit)
            close()
        }
        drawPath(bolt, boltColor)
    }

    // 7) البرد (حبيبات أكبر بحدّ أزرق).
    if (state.hasHail) {
        val pts = arrayOf(7.8f to 19.4f, 12.0f to 21.0f, 16.2f to 19.4f)
        for ((cx, cy) in pts) {
            drawCircle(Color.White, radius = 1.25f * unit, center = p(cx, cy))
            drawCircle(
                Color(0xFF64B5F6),
                radius = 1.25f * unit,
                center = p(cx, cy),
                style = Stroke(width = 0.55f * unit)
            )
        }
    }
}
