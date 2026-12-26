package com.karrar.amsakiah.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.ui.motion.motionEffects
import com.karrar.amsakiah.ui.motion.motionSpatialFluid
import kotlin.math.PI
import kotlin.math.cos

/**
 * قوس مسار الصلوات والشمس والقمر الأفقي المتكيّف — يُعرض أسفل زر التقويم
 * وفوق بطاقات الصلوات في شاشة القوس الرئيسية، ويتمدد ويتقلص بسلاسة مائية.
 */
@Composable
fun PrayerHorizonArc(
    visibleIds: List<String>,
    todayTimes: Map<String, Double>,
    nowSeconds: Int,
    targetId: String?,
    moonPhase: Double,
    use24Hour: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    southernHemisphere: Boolean = false
) {
    val targetHeight = if (compact) 64.dp else 76.dp
    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = motionSpatialFluid(),
        label = "horizon-arc-height"
    )

    val sunriseHour = todayTimes["sunrise"] ?: 6.0
    val sunsetHour = todayTimes["sunset"] ?: todayTimes["maghrib"] ?: 18.0
    val nowHour = nowSeconds / 3600.0
    val dayLen = (sunsetHour - sunriseHour).coerceAtLeast(1.0)
    val nightLen = (24.0 - sunsetHour + sunriseHour).coerceAtLeast(1.0)
    // واقعية الدورة اليومية: شمس نهارًا بين الشروق والغروب، وقمر ليلًا بطوره الحقيقي
    // — لا يُعرضان معًا في اللحظة نفسها.
    val isDay = nowHour >= sunriseHour && nowHour < sunsetHour
    val rawProgress = if (isDay) {
        ((nowHour - sunriseHour) / dayLen).coerceIn(0.0, 1.0)
    } else {
        val sinceSunset = if (nowHour >= sunsetHour) nowHour - sunsetHour else nowHour + 24.0 - sunsetHour
        (sinceSunset / nightLen).coerceIn(0.0, 1.0)
    }.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = motionEffects(),
        label = "horizon-sun-moon-frac"
    )
    val animatedIsDay by animateFloatAsState(
        targetValue = if (isDay) 1f else 0f,
        animationSpec = motionEffects(),
        label = "horizon-day-night"
    )

    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 8.dp else 16.dp)
            .height(animatedHeight)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val horizonY = h * 0.56f

            // خط أفق خفيف جداً بدون خلفية أو صندوق
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(0f, horizonY),
                end = Offset(w, horizonY),
                strokeWidth = 1.dp.toPx()
            )

            // المنحنى الجيبي لمسار الصلوات — متمركز ومتمدد من الحافة إلى الحافة
            // مع هوامش صغيرة فقط، فيتكيف مع كل أحجام الشاشات والنوافذ بسلاسة.
            val curveLeft = w * 0.03f
            val curveSpan = w * 0.94f
            val amp = h * 0.34f
            val inactivePath = Path()
            val activePath = Path()
            val steps = 56
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = curveLeft + t * curveSpan
                val wave = cos((t - 0.5f) * 1.45f * PI).toFloat()
                val y = horizonY - wave * amp
                if (i == 0) inactivePath.moveTo(x, y) else inactivePath.lineTo(x, y)
                if (t in 0.16f..0.84f) {
                    if (activePath.isEmpty) activePath.moveTo(x, y) else activePath.lineTo(x, y)
                }
            }

            // لون القوس يتبع الحالة: ذهبي نهارًا وأزرق سماوي ليلًا (تحوّل ناعم بالزمن).
            val arcAccent = androidx.compose.ui.graphics.lerp(
                Color(0xFF93C5FD),
                Color(0xFFFFC107),
                animatedIsDay
            )
            drawPath(
                path = inactivePath,
                color = Color.White.copy(alpha = 0.26f),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
            // مسار التقدم الفعلي من بداية القوس إلى الموضع الحالي (شمس/قمر).
            val progressPath = Path()
            val maxStep = (steps * animatedProgress).toInt().coerceIn(0, steps)
            for (i in 0..maxStep) {
                val t = i / steps.toFloat()
                val x = curveLeft + t * curveSpan
                val wave = cos((t - 0.5f) * 1.45f * PI).toFloat()
                val y = horizonY - wave * amp
                if (i == 0) progressPath.moveTo(x, y) else progressPath.lineTo(x, y)
            }
            drawPath(
                path = progressPath,
                color = arcAccent,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = activePath,
                color = arcAccent.copy(alpha = 0.22f),
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )

            // نقاط وأوقات الصلوات الظاهرة على المنحنى حسب إعدادات المستخدم
            val shown = visibleIds.take(6)
            if (shown.isNotEmpty()) {
                val timeStyle = TextStyle(
                    fontSize = if (compact) 9.sp else 10.sp,
                    fontWeight = FontWeight.Bold,
                    textDirection = TextDirection.Ltr
                )
                shown.forEachIndexed { idx, id ->
                    // النقاط على المنحنى نفسه بنفس خريطة التمركز (curveLeft/curveSpan)
                    // فلا تظهر منزاحة عن مسارها في أي عرض شاشة.
                    val t = if (shown.size == 1) 0.5f else idx.toFloat() / (shown.size - 1).toFloat()
                    val x = curveLeft + t * curveSpan
                    val wave = cos((t - 0.5f) * 1.45f * PI).toFloat()
                    val y = horizonY - wave * amp
                    val isNext = id == targetId

                    drawCircle(
                        color = if (isNext) Color(0xFFFFD700) else Color.White.copy(alpha = 0.85f),
                        radius = (if (isNext) 4.2f else 2.8f).dp.toPx(),
                        center = Offset(x, y)
                    )

                    val rawHour = todayTimes[id] ?: 0.0
                    val formatted = PrayerCalculator.formatHour(rawHour, use24Hour).first
                    val measured = textMeasurer.measure(
                        text = formatted,
                        style = timeStyle.copy(color = if (isNext) Color(0xFFFFD700) else Color(0xFFE2E8F0))
                    )
                    val tx = (x - measured.size.width / 2f).coerceIn(4f, w - measured.size.width - 4f)
                    val ty = if (y < horizonY) {
                        (y - measured.size.height - 4.dp.toPx()).coerceAtLeast(2f)
                    } else {
                        (y + 4.dp.toPx()).coerceAtMost(h - measured.size.height - 2f)
                    }
                    drawText(measured, topLeft = Offset(tx, ty))
                }
            }

            // الشمس أو القمر عند تقدّم الوقت الفعلي على القوس — أحدهما فقط حسب النهار/الليل.
            val bodyT = 0.08f + animatedProgress * (0.92f - 0.08f)
            val bodyX = curveLeft + bodyT * curveSpan
            val bodyWave = cos((bodyT - 0.5f) * 1.45f * PI).toFloat()
            val bodyY = horizonY - bodyWave * amp
            val body = Offset(bodyX, bodyY)

            // الشمس نهارًا فقط — عند موضع الوقت الفعلي على المسار (نفس رسم الأيقونة الموحّد).
            if (animatedIsDay > 0.02f) {
                val sunR = (if (compact) 7.2.dp else 8.6.dp).toPx()
                drawRealisticSun(
                    center = body,
                    radius = sunR,
                    alpha = animatedIsDay.coerceIn(0f, 1f),
                    halo = true
                )
            }

            // القمر ليلًا فقط — عند موضع الوقت الفعلي على المسار (طوره الفلكي الحقيقي).
            val nightAlpha = (1f - animatedIsDay).coerceIn(0f, 1f)
            if (nightAlpha > 0.02f) {
                val moonR = (if (compact) 8.4.dp else 9.8.dp).toPx()
                drawCircle(
                    color = Color(0x4093C5FD).copy(alpha = 0.22f * nightAlpha),
                    radius = moonR * 1.58f,
                    center = body
                )
                drawRealisticMoon(
                    center = body,
                    radius = moonR,
                    phase = moonPhase,
                    showHalo = true,
                    alpha = nightAlpha,
                    southernHemisphere = southernHemisphere
                )
            }
        }
    }
}
