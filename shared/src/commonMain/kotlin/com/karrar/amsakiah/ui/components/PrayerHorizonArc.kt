package com.karrar.amsakiah.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.ui.theme.OnSky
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
    hijriDay: Int,
    use24Hour: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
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

            // المنحنى الجيبي لمسار الصلوات
            val curveLeft = w * 0.05f
            val curveSpan = w * 0.72f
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
            val horizonTint = androidx.compose.ui.graphics.lerp(
                Color(0xFF1E3A8A).copy(alpha = 0.30f),
                Color(0xFFFFC107).copy(alpha = 0.18f),
                animatedIsDay
            )
            // وهج الأفق حسب الوقت (دفء الشمس/برودة الليل)
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(horizonTint, Color.Transparent),
                    startY = horizonY - 18.dp.toPx(),
                    endY = h
                ),
                topLeft = Offset(0f, (horizonY - 18.dp.toPx()).coerceAtLeast(0f)),
                size = androidx.compose.ui.geometry.Size(w, (h - (horizonY - 18.dp.toPx()).coerceAtLeast(0f)).coerceAtLeast(0f))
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
                    fontSize = if (compact) 8.5.sp else 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    textDirection = TextDirection.Ltr
                )
                shown.forEachIndexed { idx, id ->
                    val t = if (shown.size == 1) 0.5f else idx.toFloat() / (shown.size - 1).toFloat()
                    val x = w * 0.07f + t * w * 0.68f
                    val wave = cos((t - 0.5f) * 1.45f * PI).toFloat()
                    val y = horizonY - wave * amp
                    val isNext = id == targetId

                    drawCircle(
                        color = if (isNext) Color(0xFFFFD700) else Color.White.copy(alpha = 0.85f),
                        radius = (if (isNext) 3.4f else 2.2f).dp.toPx(),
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

            // الشمس (تظهر نهارًا واضحة بأشعة متوهجة، مع شارة شمس صغيرة دالة على المسار)
            if (animatedIsDay > 0.02f) {
                val sunR = (if (compact) 7.2.dp else 8.6.dp).toPx()
                // هالة ثلاثية الطبقات أوضح على كل ألوان السماء
                drawCircle(Color(0x28FFA500).copy(alpha = 0.16f * animatedIsDay), radius = sunR * 2.8f, center = body)
                drawCircle(Color(0x48FFB703).copy(alpha = 0.30f * animatedIsDay), radius = sunR * 1.95f, center = body)
                drawCircle(Color(0x88FDE047).copy(alpha = 0.48f * animatedIsDay), radius = sunR * 1.38f, center = body)
                // 12 شعاعًا متبادل الطول
                for (deg in 0 until 360 step 30) {
                    val rad = deg * PI / 180.0
                    val long = deg % 90 == 0
                    val dx = kotlin.math.sin(rad).toFloat()
                    val dy = kotlin.math.cos(rad).toFloat()
                    drawLine(
                        color = Color(0xFFFEF08A).copy(alpha = (if (long) 0.95f else 0.72f) * animatedIsDay),
                        start = Offset(body.x + dx * sunR * 1.2f, body.y - dy * sunR * 1.2f),
                        end = Offset(body.x + dx * sunR * (if (long) 1.92f else 1.56f), body.y - dy * sunR * (if (long) 1.92f else 1.56f)),
                        strokeWidth = (if (long) 1.7.dp.toPx() else 1.2.dp.toPx()),
                        cap = StrokeCap.Round
                    )
                }
                // قرص الشمس بتدرّج عالي الديناميكية
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to Color(0xFFFFFFFF),
                            0.32f to Color(0xFFFEF9C3),
                            0.64f to Color(0xFFFDE047),
                            0.86f to Color(0xFFF59E0B),
                            1f to Color(0xFFEA580C)
                        ),
                        center = Offset(body.x - sunR * 0.25f, body.y - sunR * 0.25f),
                        radius = sunR * 0.98f
                    ),
                    radius = sunR,
                    center = body,
                    alpha = animatedIsDay.coerceIn(0f, 1f)
                )
            }

            // القمر الواقعي ثلاثي الأبعاد (Earthshine + Terminator ناعم + البحار القمرية)
            // واضح في الليل على المسار ويبقى ظاهرًا يمين القوس ليلًا ونهارًا ليُرى طور القمر دائمًا.
            val moonCenter = if (animatedIsDay < 0.5f) {
                body
            } else {
                Offset(w - (h * 0.26f).coerceAtMost(24.dp.toPx()) - 4.dp.toPx(), h * 0.44f)
            }
            val moonR = (h * 0.29f).coerceAtMost(25.dp.toPx())
            drawCircle(
                color = Color(0x4093C5FD),
                radius = moonR * 1.58f,
                center = moonCenter
            )
            drawRealisticMoon(
                center = moonCenter,
                radius = moonR,
                hijriDay = hijriDay,
                showHalo = true
            )
            // إبراز حلقة القمر النقية ليكون واضحًا على الخلفية النهارية والليلية
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = moonR,
                center = moonCenter,
                style = Stroke(width = 0.9.dp.toPx())
            )
        }
    }
}
