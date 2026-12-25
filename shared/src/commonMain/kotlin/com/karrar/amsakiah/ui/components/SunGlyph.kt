package com.karrar.amsakiah.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * أيقونة الشمس الموحّدة — نفس الرسم المستخدم في [SkyArc] ومنحنى الصلوات
 * وويدجت الشمس/القمر، بلا ازدواج في الألوان أو الأشعة.
 */
@Composable
fun SunGlyph(
    modifier: Modifier = Modifier,
    halo: Boolean = true
) {
    Canvas(modifier = modifier.size(22.dp)) {
        drawRealisticSun(
            center = Offset(size.width / 2f, size.height / 2f),
            radius = size.minDimension * 0.27f,
            halo = halo
        )
    }
}

/**
 * يرسم القرص الشمسي المتوهّج بنفس هندسة القوس السماوي:
 * 3 طبقات هالة + 16 شعاعًا متبادل الطول + قرص بتدرّج أبيض/أصفر/كهرماني.
 *
 * @param radius نصف قطر القرص الأساسي (يقابل 15*s في [SkyArc]).
 */
fun DrawScope.drawRealisticSun(
    center: Offset,
    radius: Float,
    alpha: Float = 1f,
    halo: Boolean = true
) {
    if (radius <= 0.2f || alpha <= 0.001f) return
    val a = alpha.coerceIn(0f, 1f)
    val sr = radius
    val scale = sr / 15f

    if (halo) {
        drawCircle(Color(0x18FFA500).copy(alpha = 0.094f * a), radius = sr * 2.8f, center = center)
        drawCircle(Color(0x38FFB703).copy(alpha = 0.22f * a), radius = sr * 1.9f, center = center)
        drawCircle(Color(0x66FDBA74).copy(alpha = 0.40f * a), radius = sr * 1.35f, center = center)
    }

    // 16 شعاعًا شمسيًا متبادلة الأطوال (22.5° خطوة) كما في القوس.
    for (deg in 0 until 360 step 22) {
        val rad = deg * PI / 180.0
        val isLongRay = deg % 45 == 0
        val dx = sin(rad).toFloat()
        val dy = cos(rad).toFloat()
        val startMul = 1.15f
        val endMul = if (isLongRay) 1.62f else 1.38f
        drawLine(
            color = (if (isLongRay) Color(0xFFFDE047) else Color(0xFFFBBF24))
                .copy(alpha = (if (isLongRay) 0.85f else 0.60f) * a),
            start = Offset(center.x + dx * sr * startMul, center.y - dy * sr * startMul),
            end = Offset(center.x + dx * sr * endMul, center.y - dy * sr * endMul),
            strokeWidth = (if (isLongRay) 1.6f else 1.1f) * scale,
            cap = StrokeCap.Round
        )
    }

    val diskR = sr * 0.88f
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to Color(0xFFFFFFFF),
                0.25f to Color(0xFFFEF9C3),
                0.55f to Color(0xFFFDE047),
                0.80f to Color(0xFFF59E0B),
                1f to Color(0xFFEA580C)
            ),
            center = Offset(center.x - sr * 0.25f, center.y - sr * 0.25f),
            radius = diskR
        ),
        radius = diskR,
        center = center,
        alpha = a
    )
}
