package com.karrar.amsakiah.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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

    val sunColor = Color(0xFFFFD54A)
    val rayColor = Color(0xFFFFC107)
    val moonColor = Color(0xFFFDE68A)
    val cloudColor = if (state.isNight) Color(0xFFCBD5E1) else Color(0xFFF1F5F9)
    val cloudShade = if (state.isNight) Color(0xFF94A3B8) else Color(0xFFCBD5E1)
    val rainColor = Color(0xFF7DD3FC)
    val snowColor = Color(0xFFF8FAFC)
    val boltColor = Color(0xFFFDE047)
    val fogColor = Color(0xFFCBD5E1)

    // 1) الشمس أو القمر/الهلال في الخلفية حسب النهار/الليل.
    if (state.hasSun) {
        val cx = 15.5f
        val cy = 7.5f
        drawCircle(sunColor, radius = 4.2f * unit, center = p(cx, cy))
        for (i in 0 until 8) {
            val angle = (i * 45.0) * PI / 180.0
            val start = p(cx + 5.4f * cos(angle).toFloat(), cy + 5.4f * sin(angle).toFloat())
            val end = p(cx + 7.0f * cos(angle).toFloat(), cy + 7.0f * sin(angle).toFloat())
            drawLine(rayColor, start, end, strokeWidth = 1.1f * unit, cap = StrokeCap.Round)
        }
    } else if (state.hasMoon) {
        val outer = Path().apply {
            addOval(Rect(p(10.5f, 3.5f), Size(9f * unit, 9f * unit)))
            addOval(Rect(p(13.0f, 2.5f), Size(8.5f * unit, 8.5f * unit)))
            fillType = PathFillType.EvenOdd
        }
        drawPath(outer, moonColor)
        // نجمة صغيرة بجوار الهلال.
        drawCircle(Color(0xFFE2E8F0), radius = 0.7f * unit, center = p(9.0f, 5.0f))
    }

    // 2) الغيوم.
    if (state.hasCloud) {
        val shiftY = when {
            state.hasRain || state.hasSnow || state.hasHail -> 0.5f
            state.hasFog -> 0.5f
            else -> 2.5f
        }
        val shiftX = if (state.hasSun || state.hasMoon) 1.8f else 0f
        drawRoundRect(
            color = cloudColor,
            topLeft = p(5.5f + shiftX, 9.5f + shiftY),
            size = Size(14f * unit, 5.2f * unit),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.6f * unit)
        )
        drawCircle(cloudColor, radius = 3.5f * unit, center = p(10.5f + shiftX, 10.0f + shiftY))
        drawCircle(cloudColor, radius = 4.2f * unit, center = p(14.0f + shiftX, 9.0f + shiftY))
        drawRoundRect(
            color = cloudShade,
            topLeft = p(6.8f + shiftX, 13.0f + shiftY),
            size = Size(11.5f * unit, 1.4f * unit),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.7f * unit)
        )
    }

    // 3) الضباب (خطوط أفقية).
    if (state.hasFog) {
        val ys = floatArrayOf(16.8f, 19.0f, 21.0f)
        for ((idx, y) in ys.withIndex()) {
            val startX = if (idx % 2 == 0) 4.5f else 7.0f
            val endX = if (idx % 2 == 0) 19.5f else 17.5f
            drawLine(
                fogColor,
                p(startX, y),
                p(endX, y),
                strokeWidth = 1.3f * unit,
                cap = StrokeCap.Round
            )
        }
    }

    // 4) المطر/الرذاذ.
    if (state.hasRain) {
        val heavy = state.family.name == "HEAVY_RAIN" || state.family.name == "THUNDER" || state.family.name == "HAIL"
        val drops = if (heavy) 4 else if (state.family.name == "DRIZZLE") 2 else 3
        val xs = if (heavy) floatArrayOf(7.5f, 10.5f, 13.5f, 16.5f) else floatArrayOf(8.5f, 12.5f, 16.5f)
        for (i in 0 until drops) {
            val x = xs[i]
            val top = 16.4f + (i % 2) * 0.6f
            val bottom = if (state.family.name == "DRIZZLE") top + 1.6f else top + 3.2f
            drawLine(
                rainColor,
                p(x, top),
                p(x - 0.6f, bottom),
                strokeWidth = 1.25f * unit,
                cap = StrokeCap.Round
            )
        }
    }

    // 5) الثلج (ندفات).
    if (state.hasSnow) {
        val pts = floatArrayOf(8f, 18f, 12f, 20f, 16f, 18f)
        for (i in pts.indices step 2) {
            val cx = pts[i]
            val cy = pts[i + 1]
            drawLine(snowColor, p(cx - 1.2f, cy), p(cx + 1.2f, cy), strokeWidth = 1.0f * unit, cap = StrokeCap.Round)
            drawLine(snowColor, p(cx, cy - 1.2f), p(cx, cy + 1.2f), strokeWidth = 1.0f * unit, cap = StrokeCap.Round)
            drawLine(snowColor, p(cx - 0.8f, cy - 0.8f), p(cx + 0.8f, cy + 0.8f), strokeWidth = 0.8f * unit, cap = StrokeCap.Round)
            drawLine(snowColor, p(cx - 0.8f, cy + 0.8f), p(cx + 0.8f, cy - 0.8f), strokeWidth = 0.8f * unit, cap = StrokeCap.Round)
        }
    }

    // 6) البرق.
    if (state.hasBolt) {
        val bolt = Path().apply {
            moveTo(12.8f * unit, 14.8f * unit)
            lineTo(10.2f * unit, 19.2f * unit)
            lineTo(12.2f * unit, 19.2f * unit)
            lineTo(11.2f * unit, 22.8f * unit)
            lineTo(15.0f * unit, 17.6f * unit)
            lineTo(13.0f * unit, 17.6f * unit)
            lineTo(14.2f * unit, 14.8f * unit)
            close()
        }
        drawPath(bolt, boltColor)
    }

    // 7) البرد (حبيبات).
    if (state.hasHail) {
        val pts = floatArrayOf(8.5f, 19.0f, 12.5f, 20.5f, 16.5f, 19.5f)
        for (i in pts.indices step 2) {
            drawCircle(Color.White, radius = 1.05f * unit, center = p(pts[i], pts[i + 1]))
            drawCircle(
                Color(0xFF93C5FD),
                radius = 1.05f * unit,
                center = p(pts[i], pts[i + 1]),
                style = Stroke(width = 0.45f * unit)
            )
        }
    }
}
