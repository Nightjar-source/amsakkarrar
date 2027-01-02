package com.karrar.amsakiah.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.ui.motion.motionEffects
import com.karrar.amsakiah.ui.theme.KararTokens
import com.karrar.amsakiah.ui.theme.OnSky
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * أبعاد viewBox المطابقة حرفيًا لـ`amsak3d.tsx`:
 * `<svg viewBox="22 2 356 298" preserveAspectRatio="xMidYMid meet">`.
 */
private const val VB_X = 22f
private const val VB_Y = 2f
private const val VB_W = 356f
private const val VB_H = 298f

/**
 * مسار القوس من التصميم: `M 30 260 A 170 240 0 0 1 370 260`.
 * نرسمه عدديًا بنفس معادلة المرجع:
 * `ox = 200 + 170*cos(angle)` و`oy = 260 - 240*sin(angle)`.
 */
private const val ARC_CX = 200f
private const val ARC_CY = 260f
private const val ARC_RX = 170f
private const val ARC_RY = 240f

/**
 * هامش أفقي إضافي بوحدات `viewBox` يُضاف على جانبي مسرح القوس.
 *
 * في المرجع (`amsak3d.tsx`) يحمل الـ`<svg>` الصنف `overflow-visible`، لذلك يمتدّ
 * نصّا الطرفين (الشروق/الغروب/المغرب/الفجر) خارج حدود الـviewBox ولا يُقصّان.
 * في Compose نُوسّع المساحة الفعّالة بنفس المقدار، فيبقى النص كاملًا ومتوسّطًا
 * تحت نقطة طرفه، ولا يلمس حافة الشاشة (ثقب/شريط/DeX/نافذة حرة).
 */
const val SKY_ARC_EDGE_MARGIN_UNITS: Float = 16f

/**
 * نسبة أبعاد «مسرح» القوس بعد إضافة الهامش الجانبي:
 * `(356 + 2×16) / 298`. تُستخدم لحساب أبعاد المكوّن دون فراغ ميّت.
 */
const val SKY_ARC_STAGE_ASPECT: Float = 388f / 298f

/** محطة على القوس عند نسبة زمنية t (0 = اليسار/البداية، 1 = اليمين/النهاية). */
private fun arcPoint(t: Float): Pair<Float, Float> {
    val angle = PI - (t.coerceIn(0f, 1f) * PI)
    return Pair(
        ARC_CX + ARC_RX * cos(angle).toFloat(),
        ARC_CY - ARC_RY * sin(angle).toFloat()
    )
}

/**
 * القوس السماوي 3D — نسخة مطابقة لـ`amsak3d.tsx` (السطور 1807–1939).
 *
 * المكونات بالترتيب نفسه:
 * 1. مسار ظل أسود + مسار منقّط رقيق.
 * 2. هالة «mist» ضبابية خلف شريط التقدم (تدرّج نهاري/ليلي).
 * 3. شريط تقدم متدرّج + توهّج خارجي.
 * 4. الشمس أو القمر بطوره الفلكي الحقيقي، مع هالة.
 * 5. الوقت الحالي في المنتصف + «الوقت الحالي» + شارة المرحلة الفرعية.
 * 6. طرفا القوس مع اسم الوقت ووقته.
 *
 * @param progress نسبة التقدم 0..1 (من اليسار إلى اليمين).
 * @param isNight هل الفترة الحالية ليلية (تتحكم بالشمس/القمر وتدرّج القوس).
 * @param moonPhase طور القمر الفلكي الحقيقي 0..1 (0 ولادة، 0.5 بدر، 1 محاق).
 * @param southernHemisphere هل الراصد في نصف الكرة الجنوبي (يقلب جهة إضاءة القمر).
 * @param leftLabel اسم الطرف الأيسر (الشروق/المغرب...).
 * @param leftTime وقت الطرف الأيسر بصيغة 12 ساعة.
 * @param rightLabel اسم الطرف الأيمن (الغروب/المغرب/الشروق/الفجر).
 * @param rightTime وقت الطرف الأيمن بصيغة 12 ساعة.
 * @param subPhaseBadge شارة ذهبية صغيرة تحت «الوقت الحالي» عند تغيّر المرحلة.
 */
@Composable
fun SkyArc(
    progress: Float,
    isNight: Boolean,
    moonPhase: Double,
    timeText: String,
    meridiem: String,
    leftLabel: String,
    leftTime: String,
    rightLabel: String,
    rightTime: String,
    modifier: Modifier = Modifier,
    subPhaseBadge: String? = null,
    bottomLabel: String = "الوقت الحالي",
    southernHemisphere: Boolean = false,
    /** 0 = قمر، 1 = شمس، وبينهما مزج سلس (فجر→شروق ومغرب→شفق) من دورة اليوم الموحّدة. */
    sunMix: Float = if (isNight) 0f else 1f
) {
    val measurer = rememberTextMeasurer()
    // نصوص القوس فوق سماء ملوّنة في الوضعين ⇒ حبر «على السماء» الثابت.
    val skyText = OnSky.text

    // انتقال سلس لحركة الشمس/القمر والمسار (نابض بطيء بلا ارتداد: يتبع التغيّر
    // في أي لحظة بدل إعادة تشغيل مدة ثابتة، فلا «قفزة» عند تقادم الوقت).
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = motionEffects(
            stiffness = KararTokens.Motion.EffectsStiffnessSlow,
            dampingRatio = 1f
        ),
        label = "sky-arc-progress"
    )
    val animatedSunMix by animateFloatAsState(
        targetValue = sunMix.coerceIn(0f, 1f),
        animationSpec = motionEffects(
            stiffness = KararTokens.Motion.EffectsStiffnessSlow,
            dampingRatio = 1f
        ),
        label = "sky-arc-sun-mix"
    )

    Box(modifier = modifier) {
        Canvas(Modifier.fillMaxSize()) {
            // ---- تكيّف Edge-to-Edge حقيقي: مقياس أفقي ورأسي مستقلّان ----
            // الهامش الجانبي داخل المعادلة نفسها (لا حشو خارجي) فيبقى للنصّين
            // الطرفيين متّسع دائمًا؛ والتمدد الأفقي يملأ عرض الشاشة كاملًا حتى في
            // الوضع الأفقي/الشاشات العريضة بينما يبقى رأس القوس والقرص دائريّين.
            val edgeMargin = SKY_ARC_EDGE_MARGIN_UNITS
            val effectiveW = VB_W + edgeMargin * 2f
            val sx = size.width / effectiveW
            val sy = size.height / VB_H
            val s = min(sx, sy)
            val ox0 = -(VB_X - edgeMargin) * sx
            val oy0 = -VB_Y * sy

            fun px(x: Float) = ox0 + x * sx
            fun py(y: Float) = oy0 + y * sy

            fun unitSp(units: Float): TextUnit =
                (units * s / (density * fontScale)).sp

            fun paint(
                text: String,
                xUnits: Float,
                baselineUnits: Float,
                fontUnits: Float,
                color: Color,
                weight: FontWeight,
                letterSpacingUnits: Float = 0f,
                centered: Boolean = true,
                ltr: Boolean = false,
                shadowUnits: Float = 0f
            ) {
                if (text.isBlank()) return
                val style = TextStyle(
                    color = color,
                    fontSize = unitSp(fontUnits),
                    fontWeight = weight,
                    letterSpacing = unitSp(letterSpacingUnits),
                    textDirection = if (ltr) TextDirection.Ltr else TextDirection.Rtl
                )
                val layout = measurer.measure(AnnotatedString(text), style)
                val rawLeft = if (centered) px(xUnits) - layout.size.width / 2f else px(xUnits)
                // حماية أخيرة: لا يخرج أي حرف عن مساحة الرسم مهما كان طول النص
                // (نص طويل/تغيير حجم خط/عرض نافذة ضيق في DeX أو النوافذ الحرة).
                val maxLeft = (size.width - layout.size.width).coerceAtLeast(0f)
                val left = rawLeft.coerceIn(0f, maxLeft)
                if (shadowUnits > 0f) {
                    drawText(
                        textLayoutResult = layout,
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(left, py(baselineUnits) - layout.firstBaseline + shadowUnits * s)
                    )
                }
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(left, py(baselineUnits) - layout.firstBaseline)
                )
            }

            // ---- مسار القوس الكامل ----
            // بناء هندسي رسمي: `Path.addArc` على القطع الناقص نفسه
            // `M 30 260 A 170 240 0 0 1 370 260` بدل تقريب بـ120 خطًا.
            // الزاوية 180° = الطرف الأيسر، والزيادة حتى 360° تمرّ بالقمة وتنتهي يمينًا.
            fun buildArc(from: Float, to: Float): Path {
                val path = Path()
                if (to <= from) return path
                path.addArc(
                    oval = Rect(
                        left = px(ARC_CX - ARC_RX),
                        top = py(ARC_CY - ARC_RY),
                        right = px(ARC_CX + ARC_RX),
                        bottom = py(ARC_CY + ARC_RY)
                    ),
                    startAngleDegrees = 180f + 180f * from,
                    sweepAngleDegrees = 180f * (to - from)
                )
                return path
            }

            val fullPath = buildArc(0f, 1f)

            // 1) ظل أسود + خط منقّط (rgba(0,0,0,.45) / rgba(255,255,255,.14))
            drawPath(
                path = fullPath,
                color = Color.Black.copy(alpha = 0.45f),
                style = Stroke(width = 8f * s, cap = StrokeCap.Round)
            )
            drawPath(
                path = fullPath,
                color = skyText.copy(alpha = 0.18f),
                style = Stroke(
                    width = 2f * s,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * s, 8f * s))
                )
            )

            // 1.5) خط الأفق: خط أفقي متدرّج يصل طرفَي القوس (30,260) و(370,260)
            // ويمتدّ بهدوء حتى حدود المسرح — مرجع «خط الأفق» في مسار الصلوات.
            val horizonY = py(260f)
            drawLine(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0f to Color.Transparent,
                        0.12f to skyText.copy(alpha = 0.30f),
                        0.5f to skyText.copy(alpha = 0.42f),
                        0.88f to skyText.copy(alpha = 0.30f),
                        1f to Color.Transparent
                    ),
                    startX = px(VB_X - edgeMargin),
                    endX = px(VB_X + VB_W + edgeMargin)
                ),
                start = Offset(px(VB_X - edgeMargin), horizonY),
                end = Offset(px(VB_X + VB_W + edgeMargin), horizonY),
                strokeWidth = 1.4f * s,
                cap = StrokeCap.Round
            )
            // توهّج رفيع تحت خط الأفق
            drawLine(
                color = skyText.copy(alpha = 0.08f),
                start = Offset(px(30f), horizonY),
                end = Offset(px(370f), horizonY),
                strokeWidth = 6f * s,
                cap = StrokeCap.Round
            )

            val progressPath = buildArc(0f, animatedProgress)
            // ألوان المسار تتحوّل بسلاسة مع مزج الشمس/القمر (ليل أزرق ↔ نهار ذهبي).
            val sun = animatedSunMix.coerceIn(0f, 1f)
            val progressStops = arrayOf(
                0f to lerp(Color(0xFF80A1D4), Color(0xFFFFE066), sun),
                0.5f to lerp(Color(0xFFC0D6DF), Color(0xFFFF9F1C), sun),
                1f to lerp(Color(0xFFF2F5EA), Color(0xFFE71D36), sun)
            )
            val mistStops = arrayOf(
                0f to lerp(Color(0xFF38BDF8), Color(0xFFFDE047), sun).copy(alpha = 0.50f + 0.05f * sun),
                0.5f to lerp(Color(0xFF818CF8), Color(0xFFFB923C), sun).copy(alpha = 0.60f + 0.05f * sun),
                1f to lerp(Color(0xFFE2E8F0), Color(0xFFF43F5E), sun).copy(alpha = 0.50f + 0.05f * sun)
            )
            val progressBrush = Brush.linearGradient(
                colorStops = progressStops,
                start = Offset(px(30f), 0f),
                end = Offset(px(370f), 0f)
            )

            // 2) هالة mist خلف شريط التقدم (محاكاة feGaussianBlur بثلاث طبقات)
            if (animatedProgress > 0.001f) {
                val mistBrush = Brush.linearGradient(
                    colorStops = mistStops,
                    start = Offset(px(30f), 0f),
                    end = Offset(px(370f), 0f)
                )
                drawPath(
                    path = progressPath,
                    brush = mistBrush,
                    alpha = 0.16f,
                    style = Stroke(width = 34f * s, cap = StrokeCap.Round)
                )
                drawPath(
                    path = progressPath,
                    brush = mistBrush,
                    alpha = 0.22f,
                    style = Stroke(width = 22f * s, cap = StrokeCap.Round)
                )
                drawPath(
                    path = progressPath,
                    brush = mistBrush,
                    alpha = 0.30f,
                    style = Stroke(width = 12f * s, cap = StrokeCap.Round)
                )
            }

            // 3) شريط التقدم الرئيسي 4.5 + توهّج خارجي
            if (animatedProgress > 0.001f) {
                drawPath(
                    path = progressPath,
                    brush = progressBrush,
                    alpha = 0.28f,
                    style = Stroke(width = 14f * s, cap = StrokeCap.Round)
                )
                drawPath(
                    path = progressPath,
                    brush = progressBrush,
                    style = Stroke(width = 4.5f * s, cap = StrokeCap.Round)
                )
            }

            // 4) أيقونة ذكية ديناميكية عند نقطة التقدم: القمر والشمس يتبادلان تدريجيًا
            // عبر sunMix (فجر→شروق: القمر يبهت والشمس تشرق؛ مغرب→شفق: العكس).
            val (ux, uy) = arcPoint(animatedProgress)
            val body = Offset(px(ux), py(uy))
            // القمر يُزاح للداخل (نحو مركز القبة) بمقدار نصف قطره + هامش، فلا يغطّي
            // خط القوس ولا يطفو خارجه؛ يبقى واضحًا داخل القوس بأطواره الحقيقية.
            val moonRadiusUnits = 15f
            val dxIn = ARC_CX - ux
            val dyIn = ARC_CY - uy
            val inwardLen = sqrt(dxIn * dxIn + dyIn * dyIn).coerceAtLeast(1f)
            val moonInset = moonRadiusUnits + 9f
            val moonUx = ux + (dxIn / inwardLen) * moonInset
            val moonUy = uy + (dyIn / inwardLen) * moonInset
            val moonBody = Offset(px(moonUx), py(moonUy))
            if (sun > 0.01f) {
                drawRealisticSun(center = body, radius = 15f * s, alpha = sun)
            }
            if (sun < 0.99f) {
                // القمر الفلكي الموحّد ثلاثي الأبعاد مع الضياء الأزرق وتضاريس البحار وحد الظل الناعم
                drawRealisticMoon(
                    center = moonBody,
                    radius = moonRadiusUnits * s,
                    phase = moonPhase,
                    showHalo = true,
                    alpha = 1f - sun,
                    southernHemisphere = southernHemisphere
                )
            }

            // 5) الوقت الحالي في المنتصف — translate(200, 198)
            paint(
                text = timeText,
                xUnits = 200f,
                baselineUnits = 198f,
                fontUnits = 45f,
                color = skyText,
                weight = FontWeight.Bold,
                ltr = true,
                shadowUnits = 3f
            )
            if (meridiem.isNotBlank()) {
                paint(
                    text = meridiem,
                    xUnits = 122f,
                    baselineUnits = 211f,
                    fontUnits = 13f,
                    color = skyText.copy(alpha = 0.8f),
                    weight = FontWeight.Bold,
                    centered = false
                )
            }
            paint(
                text = bottomLabel,
                xUnits = 200f,
                baselineUnits = 234f,
                fontUnits = 11f,
                color = skyText.copy(alpha = 0.4f),
                weight = FontWeight.Bold,
                letterSpacingUnits = 4f
            )
            if (!subPhaseBadge.isNullOrBlank()) {
                paint(
                    text = subPhaseBadge,
                    xUnits = 200f,
                    baselineUnits = 252f,
                    fontUnits = 9.5f,
                    color = Color(0xFFFDE047).copy(alpha = 0.9f),
                    weight = FontWeight.Bold
                )
            }

            // 6) طرفا القوس (30,260) و(370,260)
            val left = Offset(px(30f), py(260f))
            val right = Offset(px(370f), py(260f))
            drawCircle(Color.Black.copy(alpha = 0.55f), radius = 6f * s, center = left)
            drawCircle(Color.Black.copy(alpha = 0.55f), radius = 6f * s, center = right)
            drawCircle(skyText, radius = 4.5f * s, center = left)
            drawCircle(skyText, radius = 4.5f * s, center = right)

            paint(
                text = leftLabel,
                xUnits = 30f,
                baselineUnits = 281f,
                fontUnits = 11f,
                color = skyText.copy(alpha = 0.92f),
                weight = FontWeight.Bold,
                shadowUnits = 1.5f
            )
            paint(
                text = leftTime,
                xUnits = 30f,
                baselineUnits = 295f,
                fontUnits = 9.5f,
                color = Color(0xFFFDE047).copy(alpha = 0.9f),
                weight = FontWeight.Bold,
                ltr = true
            )
            paint(
                text = rightLabel,
                xUnits = 370f,
                baselineUnits = 281f,
                fontUnits = 11f,
                color = skyText.copy(alpha = 0.92f),
                weight = FontWeight.Bold,
                shadowUnits = 1.5f
            )
            paint(
                text = rightTime,
                xUnits = 370f,
                baselineUnits = 295f,
                fontUnits = 9.5f,
                color = Color(0xFFFDE047).copy(alpha = 0.9f),
                weight = FontWeight.Bold,
                ltr = true
            )
        }
    }
}
