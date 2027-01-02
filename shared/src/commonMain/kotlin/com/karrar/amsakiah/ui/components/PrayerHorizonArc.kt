package com.karrar.amsakiah.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.core.astronomy.MoonRiseSet
import com.karrar.amsakiah.core.day.dayCycleAt
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.ui.motion.motionEffects
import com.karrar.amsakiah.ui.motion.motionSpatialFluid
import com.karrar.amsakiah.ui.theme.LocalKararPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * قوس مسار الصلوات والشمس والقمر — تصميم M3 Expressive مطابق للمرجع:
 * - قوس مقوّس أنيق (قبة) يتقدم عليه مسار النهار ويتحرك عليه قرص الشمس المتوهج
 *   الأصفر (أو القمر ليلًا).
 * - طرفا القوس: أيقونة ووقت الشروق يسارًا، وأيقونة ووقت الغروب يمينًا.
 * - أسفل القوس: قرص طور القمر الفلكي الحقيقي بين وقتي شروق القمر وغروبه.
 * ارتفاعه أكبر من القوس القديم ليتسع لصف القمر دون تراكب، ويتمدد بسلاسة مائية.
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
    southernHemisphere: Boolean = false,
    tomorrowTimes: Map<String, Double> = emptyMap(),
    sunriseHour: Double? = todayTimes["sunrise"],
    sunsetHour: Double? = todayTimes["sunset"],
    moonRiseSet: MoonRiseSet? = null
) {
    val targetHeight = if (compact) 146.dp else 166.dp
    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = motionSpatialFluid(),
        label = "horizon-arc-height"
    )

    // المصدر الموحّد لدورة اليوم: بداية اليوم عند الفجر، نهار متصل فجر→مغرب،
    // وليل مغرب→فجر الغد؛ والمزج السلس بين القمر والشمس (فجر→شروق ومغرب→شفق).
    val cycle = dayCycleAt(
        nowSeconds = nowSeconds,
        todayTimes = todayTimes,
        tomorrowTimes = tomorrowTimes,
        isShia = true,
        use24Hour = use24Hour
    )
    val animatedProgress by animateFloatAsState(
        targetValue = cycle.progress,
        animationSpec = motionEffects(),
        label = "horizon-sun-moon-frac"
    )
    val animatedSunMix by animateFloatAsState(
        targetValue = cycle.sunMix.coerceIn(0f, 1f),
        animationSpec = motionEffects(),
        label = "horizon-sun-moon-mix"
    )

    fun formatTimeOrDash(hour: Double?): String =
        if (hour == null) "--:--" else PrayerCalculator.formatHour(hour, use24Hour).first

    val sunriseText = formatTimeOrDash(sunriseHour)
    val sunsetText = formatTimeOrDash(sunsetHour)
    val moonriseText = formatTimeOrDash(moonRiseSet?.moonriseHour)
    val moonsetText = formatTimeOrDash(moonRiseSet?.moonsetHour)

    // ألوان متكيفة مع الوضعين: على الأسطح الفاتحة تُقرأ من اللوحة الدلالية
    // لضمان تباين واضح للقوس والنقاط ونصوص الشروق/الغروب/القمر.
    val palette = LocalKararPalette.current
    val textMeasurer = rememberTextMeasurer()
    val inactiveArcColor =
        if (palette.isDark) Color.White.copy(alpha = 0.22f) else palette.textMuted.copy(alpha = 0.45f)
    val dotColor =
        if (palette.isDark) Color.White.copy(alpha = 0.78f) else palette.textMuted.copy(alpha = 0.60f)
    val nextDotColor = if (palette.isDark) Color(0xFFFFD700) else palette.gold
    val sunriseColor = if (palette.isDark) Color(0xFFFFD54F) else palette.gold
    val sunsetColor = if (palette.isDark) Color(0xFFFFB74D) else palette.goldDeep
    val sunriseTextColor = if (palette.isDark) Color(0xFFFFE082) else palette.gold
    val sunsetTextColor = if (palette.isDark) Color(0xFFFDE0A6) else palette.goldDeep
    val moonTextColor = if (palette.isDark) Color(0xFFD6E4FF) else palette.sky
    val moonArrowColor = if (palette.isDark) Color(0xFFB8D4FF) else palette.sky

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val sunLabelAlign = if (rtl) Alignment.BottomEnd else Alignment.BottomStart
    val setLabelAlign = if (rtl) Alignment.BottomStart else Alignment.BottomEnd
    val timeStyle = TextStyle(
        fontSize = if (compact) 10.sp else 11.sp,
        fontWeight = FontWeight.Bold,
        textDirection = TextDirection.Ltr
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 2.dp else 8.dp)
            .height(animatedHeight)
    ) {
        // ── منطقة القوس: القوس + وسيط الشمس/القمر + طرفا الشروق/الغروب ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val horizonY = h * 0.82f
                val curveLeft = w * 0.07f
                val curveSpan = w * 0.86f
                val amp = h * 0.58f
                val steps = 64

                fun curvePoint(t: Float): Offset {
                    val x = curveLeft + t * curveSpan
                    val wave = sin(t * PI).toFloat()
                    val y = horizonY - amp * wave
                    return Offset(x, y)
                }

                // ── خط الأفق: خط أفقي رفيع متوهّج يمتد تحت القوس من الحافة للحافة ──
                val horizonTint =
                    if (palette.isDark) Color(0xFFCFE0FF) else palette.textMuted
                drawLine(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.10f to horizonTint.copy(alpha = 0.38f),
                            0.5f to horizonTint.copy(alpha = 0.62f),
                            0.90f to horizonTint.copy(alpha = 0.38f),
                            1f to Color.Transparent
                        ),
                        startX = 0f,
                        endX = w
                    ),
                    start = Offset(0f, horizonY),
                    end = Offset(w, horizonY),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // توهّج ناعم أسفل خط الأفق
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            lerp(Color(0xFF93C5FD), Color(0xFFFFC107), animatedSunMix).copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        startX = curveLeft,
                        endX = curveLeft + curveSpan
                    ),
                    start = Offset(curveLeft, horizonY),
                    end = Offset(curveLeft + curveSpan, horizonY),
                    strokeWidth = 7.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // القوس غير المكتمل: خط رفيع شفاف ناعم
                val inactivePath = Path()
                for (i in 0..steps) {
                    val p = curvePoint(i / steps.toFloat())
                    if (i == 0) inactivePath.moveTo(p.x, p.y) else inactivePath.lineTo(p.x, p.y)
                }
                drawPath(
                    path = inactivePath,
                    color = inactiveArcColor,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )

                // لون القوس يتبع الحالة: ذهبي نهارًا وأزرق سماوي ليلًا (تحوّل ناعم بالزمن).
                val arcAccent = lerp(Color(0xFF93C5FD), Color(0xFFFFC107), animatedSunMix)

                // موضع القرص الموحّد (0.06..0.94) — يُستخدم لكل من طرف المسار والقرص معًا فلا يسبقه أو يتأخر عنه
                val bodyT = 0.06f + animatedProgress.coerceIn(0f, 1f) * 0.88f
                val body = curvePoint(bodyT)

                // مسار التقدم الفعلي (من بداية القوس إلى موضع الشمس/القمر الحالي بدقة)
                val progressPath = Path()
                val startT = 0.06f
                val startP = curvePoint(startT)
                progressPath.moveTo(startP.x, startP.y)
                for (i in 1..steps) {
                    val t = startT + (bodyT - startT) * (i / steps.toFloat())
                    val p = curvePoint(t)
                    progressPath.lineTo(p.x, p.y)
                }
                // هالة ناعمة تحت المسار النشط ثم الخط الحاد
                drawPath(
                    path = progressPath,
                    color = arcAccent.copy(alpha = 0.18f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = progressPath,
                    color = arcAccent,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )

                // نقاط أوقات الصلوات الظاهرة على القوس حسب أوقاتها الزمنية الفعلية من todayTimes
                // مع أوقاتها الصغيرة تحتها (مدمج: ترتيب زمني + تسميات).
                val dotIds = visibleIds.take(6).filter { it != "sunrise" && it != "sunset" }
                if (dotIds.isNotEmpty()) {
                    val arcStartHour = todayTimes["fajr"] ?: sunriseHour ?: 5.0
                    val arcEndHour = todayTimes["maghrib"] ?: sunsetHour ?: 18.0
                    val arcSpanHours = (arcEndHour - arcStartHour).takeIf { it > 0.5 }
                    val dotTimeStyle = TextStyle(
                        fontSize = if (compact) 8.sp else 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDirection = TextDirection.Ltr
                    )
                    dotIds.forEachIndexed { idx, id ->
                        val prayerHour = todayTimes[id]
                        val frac = if (prayerHour != null && arcSpanHours != null) {
                            ((prayerHour - arcStartHour) / arcSpanHours).toFloat().coerceIn(0f, 1f)
                        } else if (dotIds.size == 1) {
                            0.5f
                        } else {
                            idx.toFloat() / (dotIds.size - 1).toFloat()
                        }
                        val t = 0.06f + frac * 0.88f
                        val p = curvePoint(t)
                        val isNext = id == targetId
                        drawCircle(
                            color = if (isNext) nextDotColor else dotColor,
                            radius = (if (isNext) 3.6f else 2.4f).dp.toPx(),
                            center = p
                        )
                        val label = formatTimeOrDash(todayTimes[id])
                        if (label != "--:--") {
                            val measured = textMeasurer.measure(
                                AnnotatedString(label),
                                style = dotTimeStyle.copy(
                                    color = if (isNext) nextDotColor else dotColor
                                )
                            )
                            val tx = (p.x - measured.size.width / 2f)
                                .coerceIn(2.dp.toPx(), (w - measured.size.width - 2.dp.toPx()).coerceAtLeast(0f))
                            val above = p.y > horizonY - 18.dp.toPx()
                            val rawTy = if (above) {
                                p.y - measured.size.height - 3.dp.toPx()
                            } else {
                                p.y + (if (isNext) 7.dp else 5.dp).toPx()
                            }
                            val ty = rawTy.coerceIn(0f, (h - measured.size.height).coerceAtLeast(0f))
                            drawText(measured, topLeft = Offset(tx, ty))
                        }
                    }
                }

                val sunAlpha = animatedSunMix.coerceIn(0f, 1f)
                val moonAlpha = (1f - sunAlpha).coerceIn(0f, 1f)
                if (sunAlpha > 0.01f) {
                    val sunR = (if (compact) 5.2.dp else 6.0.dp).toPx()
                    // هالة ذهبية متوهجة واسعة
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x99FFD54F),
                                Color(0x44FFC107),
                                Color.Transparent
                            ),
                            center = body,
                            radius = sunR * 4.2f
                        ),
                        radius = sunR * 4.2f,
                        center = body,
                        alpha = sunAlpha
                    )
                    // أشعة قصيرة حول القرص
                    val rayAlpha = sunAlpha * 0.78f
                    for (i in 0 until 8) {
                        val angle = i * (PI / 4.0)
                        val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                        drawLine(
                            color = Color(0xFFFFD54F).copy(alpha = rayAlpha),
                            start = body + dir * (sunR * 1.5f),
                            end = body + dir * (sunR * 2.05f),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = Color(0xFFFFD54F), radius = sunR, center = body, alpha = sunAlpha)
                    drawCircle(color = Color(0xFFFFF8E1), radius = sunR * 0.55f, center = body, alpha = sunAlpha)
                }
                if (moonAlpha > 0.01f) {
                    val moonR = (if (compact) 7.2.dp else 8.2.dp).toPx()
                    // القمر داخل القوس: يُزاح نحو مركز القبة بمقدار نصف قطره + هامش
                    // حتى لا يجلس فوق خط المسار أو خارجه.
                    val domeCenter = Offset(w / 2f, horizonY)
                    val toCenter = domeCenter - body
                    val toCenterLen = kotlin.math.sqrt(
                        toCenter.x * toCenter.x + toCenter.y * toCenter.y
                    ).coerceAtLeast(1f)
                    val moonCenter = body + toCenter / toCenterLen * (moonR + 5.dp.toPx())
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x6693C5FD),
                                Color(0x2293C5FD),
                                Color.Transparent
                            ),
                            center = moonCenter,
                            radius = moonR * 3.0f
                        ),
                        radius = moonR * 3.0f,
                        center = moonCenter,
                        alpha = moonAlpha
                    )
                    drawRealisticMoon(
                        center = moonCenter,
                        radius = moonR,
                        phase = moonPhase,
                        showHalo = true,
                        alpha = moonAlpha,
                        southernHemisphere = southernHemisphere
                    )
                }
            }

            // وقت الشروق عند الطرف الأيسر (باتجاه LTR دائمًا لمطابقة اتجاه القوس)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.align(sunLabelAlign),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SunHorizonGlyph(
                        sunset = false,
                        color = sunriseColor,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = sunriseText,
                        style = timeStyle,
                        color = sunriseTextColor
                    )
                }
                Row(
                    modifier = Modifier.align(setLabelAlign),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sunsetText,
                        style = timeStyle,
                        color = sunsetTextColor
                    )
                    Spacer(Modifier.width(4.dp))
                    SunHorizonGlyph(
                        sunset = true,
                        color = sunsetColor,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp)
                    )
                }
            }
        }

        // ── صف القمر أسفل القوس: شروق القمر ← قرص الطور الحقيقي ← غروب القمر ──
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = if (compact) 2.dp else 4.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MoonHorizonArrow(
                    up = true,
                    color = moonArrowColor,
                    modifier = Modifier.size(10.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = moonriseText,
                    style = TextStyle(
                        fontSize = if (compact) 9.5.sp else 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDirection = TextDirection.Ltr
                    ),
                    color = moonTextColor
                )
                Spacer(Modifier.width(10.dp))
                // قرص طور القمر على خلفية ليلية داكنة ليبرز القرص والهلال بوضوح
                Box(
                    modifier = Modifier
                        .size(if (compact) 34.dp else 38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF14213C), Color(0xFF050912))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.36f
                        drawRealisticMoon(
                            center = center,
                            radius = r,
                            phase = moonPhase,
                            showHalo = true,
                            southernHemisphere = southernHemisphere
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = moonsetText,
                    style = TextStyle(
                        fontSize = if (compact) 9.5.sp else 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDirection = TextDirection.Ltr
                    ),
                    color = moonTextColor
                )
                Spacer(Modifier.width(3.dp))
                MoonHorizonArrow(
                    up = false,
                    color = moonArrowColor,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

/** أيقونة شروق/غروب أنيقة: نصف شمس على خط أفق + سهم لأعلى (شروق) أو لأسفل (غروب). */
@Composable
private fun SunHorizonGlyph(
    sunset: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (size.minDimension * 0.11f).coerceAtLeast(1.1f)

        // خط الأفق
        drawLine(
            color = color.copy(alpha = 0.9f),
            start = Offset(w * 0.06f, h * 0.80f),
            end = Offset(w * 0.94f, h * 0.80f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // نصف الشمس العليا فوق خط الأفق (قاعدتها على خط الأفق تمامًا)
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.28f, h * 0.58f),
            size = Size(w * 0.44f, h * 0.44f)
        )

        // أشعة جانبية قصيرة
        drawLine(
            color = color,
            start = Offset(w * 0.22f, h * 0.66f),
            end = Offset(w * 0.11f, h * 0.58f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.78f, h * 0.66f),
            end = Offset(w * 0.89f, h * 0.58f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // سهم الاتجاه أعلى القرص: لأعلى للشروق ولأسفل للغروب
        if (sunset) {
            val tipY = h * 0.30f
            drawLine(
                color = color,
                start = Offset(w * 0.5f, h * 0.08f),
                end = Offset(w * 0.5f, tipY),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(w * 0.5f, tipY),
                end = Offset(w * 0.34f, h * 0.15f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(w * 0.5f, tipY),
                end = Offset(w * 0.66f, h * 0.15f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        } else {
            val tipY = h * 0.06f
            drawLine(
                color = color,
                start = Offset(w * 0.5f, h * 0.28f),
                end = Offset(w * 0.5f, tipY),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(w * 0.5f, tipY),
                end = Offset(w * 0.34f, h * 0.21f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(w * 0.5f, tipY),
                end = Offset(w * 0.66f, h * 0.21f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/** سهم صغير رفيع لأعلى/لأسفل بجانب وقتي شروق القمر وغروبه. */
@Composable
private fun MoonHorizonArrow(
    up: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (size.minDimension * 0.16f).coerceAtLeast(1f)
        drawLine(
            color = color,
            start = Offset(w * 0.5f, h * 0.14f),
            end = Offset(w * 0.5f, h * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        if (up) {
            drawLine(color, Offset(w * 0.5f, h * 0.10f), Offset(w * 0.20f, h * 0.40f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(w * 0.5f, h * 0.10f), Offset(w * 0.80f, h * 0.40f), strokeWidth = stroke, cap = StrokeCap.Round)
        } else {
            drawLine(color, Offset(w * 0.5f, h * 0.90f), Offset(w * 0.20f, h * 0.60f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(w * 0.5f, h * 0.90f), Offset(w * 0.80f, h * 0.60f), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}
