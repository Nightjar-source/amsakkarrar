package com.karrar.amsakiah.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.karrar.amsakiah.core.astronomy.moonGeometry
import kotlin.math.max
import kotlin.math.cos
import kotlin.math.sin

/**
 * طور القمر الفلكي الواقعي عالي الدقة:
 * يشترك مع القوس السماوي ومنحنى الصلوات والودجت في دالة الرسم الموحدة [drawRealisticMoon]
 * لمطابقة مظهر الكرة القمرية الحقيقية: ضوء أرضي أزرق كحلي على الجانب المظلم،
 * وتضاريس البحار والفوهات القمرية عبر كامل الكرة، وتدرج ظلي ناعم (Feathered Terminator).
 *
 * @param phase الطور الفلكي الحقيقي 0..1 (0 ولادة، 0.5 بدر، 1 محاق).
 * @param southernHemisphere في نصف الكرة الجنوبي يظهر القمر مقلوبًا أفقيًا عن الشمال.
 */
@Composable
fun MoonPhaseIcon(
    phase: Double,
    modifier: Modifier = Modifier,
    southernHemisphere: Boolean = false
) {
    Canvas(modifier = modifier.size(78.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.42f
        drawRealisticMoon(
            center = center,
            radius = r,
            phase = phase,
            showHalo = true,
            southernHemisphere = southernHemisphere
        )
    }
}

/**
 * يرسم كرة قمرية ثلاثية الأبعاد واقعية بالكامل في موضع [center] ونصف قطر [radius].
 */
internal fun DrawScope.drawRealisticMoon(
    center: Offset,
    radius: Float,
    phase: Double,
    showHalo: Boolean = true,
    alpha: Float = 1f,
    southernHemisphere: Boolean = false
) {
    if (radius <= 0.5f || alpha <= 0.001f) return
    if (alpha >= 0.999f) {
        drawRealisticMoonCore(center, radius, phase, showHalo, southernHemisphere)
        return
    }
    val haloPad = radius * 2.1f
    drawContext.canvas.saveLayer(
        Rect(center.x - haloPad, center.y - haloPad, center.x + haloPad, center.y + haloPad),
        Paint().also { it.alpha = alpha }
    )
    drawRealisticMoonCore(center, radius, phase, showHalo, southernHemisphere)
    drawContext.canvas.restore()
}

private fun DrawScope.drawRealisticMoonCore(
    center: Offset,
    radius: Float,
    phase: Double,
    showHalo: Boolean = true,
    southernHemisphere: Boolean = false
) {
    if (radius <= 0.5f) return
    val r = radius
    val geom = moonGeometry(phase, 1f)
    val k = geom.illuminationRatio
    val flip = if (southernHemisphere) -1f else 1f

    scale(scaleX = flip, scaleY = 1f, pivot = center) {
        // 1. الهالة الجوية الخارجية — مضبوطة قرب القرص (1.55r) حتى يُقرأ القمر
        // دائرةً واضحة الحافة لا كرة ضبابية واسعة تخفي استدارته.
        if (showHalo) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0x30DCE6FA),
                        0.50f to Color(0x168EA8D8),
                        0.80f to Color(0x064A6494),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = r * 1.55f
                ),
                radius = r * 1.55f,
                center = center
            )
        }

        // 2. مسار القرص الكروي الكامل
        val fullSpherePath = Path().apply {
            addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
        }

        // 3. الجانب المظلم (Earthshine — أزرق سماوي ليلي واضح يبقى مرئيًا فوق
        // السماء السوداء تمامًا، فلا يختفي قرص القمر في المحاق/الأهلّة الرقيقة)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF41588C),
                    0.55f to Color(0xFF2F4374),
                    0.85f to Color(0xFF25355C),
                    1.0f to Color(0xFF1C2A4E)
                ),
                center = Offset(center.x + if (geom.isWaxing) -r * 0.12f else r * 0.12f, center.y - r * 0.12f),
                radius = r * 1.15f
            ),
            radius = r,
            center = center
        )

        // 4. رسم القرص داخل حدود الكرة فقط
        clipPath(fullSpherePath) {
            // تضاريس البحار القمرية على الجانب المظلم (تُرى بخفوت في ضوء الأرض الأزرق)
            drawMoonMariaAndCraters(center = center, r = r, isDarkSide = true)

            // الجزء المضاء حسب الطور الفلكي الحقيقي
            if (!geom.isNewMoon) {
                val baseRx = max(geom.rx * r, r * 0.004f)
                val litPath = buildLunarTerminatorPath(
                    center = center,
                    r = r,
                    rx = baseRx,
                    isWaxing = geom.isWaxing,
                    isFullMoon = geom.isFullMoon,
                    k = k
                )

                // إضاءة سطح القمر باللون اللؤلؤي الكريمي الواقعي لا الأصفر الحاد
                val litShift = if (geom.isWaxing) r * 0.25f else -r * 0.25f
                drawPath(
                    path = litPath,
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFFFFFDF4),
                            0.40f to Color(0xFFF0F0EB),
                            0.72f to Color(0xFFD8DCE4),
                            0.92f to Color(0xFFB8BFCB),
                            1.0f to Color(0xFF9AA5BA)
                        ),
                        center = Offset(center.x + litShift, center.y - r * 0.15f),
                        radius = r * 1.35f
                    )
                )

                // تضاريس البحار والفوهات القمرية الواقعية داخل الجزء المضاء
                clipPath(litPath) {
                    drawMoonMariaAndCraters(center = center, r = r, isDarkSide = false)
                }

                // 5. حد الظل المتدرّج الناعم (Feathered 3D Optical Terminator Diffusion)
                if (!geom.isFullMoon) {
                    val bandFactors = floatArrayOf(0.18f, 0.12f, 0.06f)
                    val bandAlphas = floatArrayOf(0.16f, 0.24f, 0.30f)
                    for (i in bandFactors.indices) {
                        val delta = r * bandFactors[i]
                        val softRx = max(
                            r * 0.004f,
                            baseRx + (if (k < 0.5f) delta else -delta)
                        )
                        val featherPath = buildLunarTerminatorPath(
                            center = center,
                            r = r,
                            rx = softRx,
                            isWaxing = geom.isWaxing,
                            isFullMoon = false,
                            k = k
                        )
                        drawPath(
                            path = featherPath,
                            color = if (k < 0.5f) Color(0xFF283966).copy(alpha = bandAlphas[i])
                            else Color(0xFFD4D8E0).copy(alpha = bandAlphas[i] * 0.65f)
                        )
                    }
                    // تظليل إضافي ناعم مباشرة عند حافة الانتقال لمحاكاة التدرج الكروي
                    val terminatorHighlight = Path().apply {
                        val terminatorCurveRect = Rect(center.x - baseRx, center.y - r, center.x + baseRx, center.y + r)
                        val crescent = geom.isWaxing == (k < 0.5f)
                        addArc(terminatorCurveRect, 90f, if (crescent) -180f else 180f)
                    }
                    drawPath(
                        path = terminatorHighlight,
                        color = Color(0xFF314472).copy(alpha = 0.28f),
                        style = Stroke(width = max(1.5f, r * 0.11f))
                    )
                }
            }

            // 6. التعتيم الحافي ثلاثي الأبعاد (3D Spherical Limb Darkening) — مخفّف
            // عند الحافة كي لا يذوب القرص المظلم في سواد السماء
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.80f to Color.Transparent,
                        0.93f to Color(0x220D1528),
                        1.0f to Color(0x4D080E1E)
                    ),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
        }

        // 7. هالة حافة خارجية خفيفة + حافة دائرية محددة + رشقة ضوء على الطرف
        // المضيء: يُقرأ القرص كدائرة قمر حقيقية بحافة واضحة على السماء الداكنة،
        // والإضاءة تلمّع من الجهة المواجهة للشمس حتى في الأهلّة الرقيقة.
        drawCircle(
            color = Color(0x2EDCE6FA),
            radius = r * 1.04f,
            style = Stroke(width = max(1.6f, r * 0.075f))
        )
        drawCircle(
            color = Color(0x80D8E6FF),
            radius = r,
            style = Stroke(width = max(1.2f, r * 0.032f))
        )
        if (!geom.isNewMoon) {
            val litLimb = Path().apply {
                addArc(
                    Rect(center.x - r, center.y - r, center.x + r, center.y + r),
                    if (geom.isWaxing) -90f else 90f,
                    180f
                )
            }
            drawPath(
                path = litLimb,
                color = Color(0x99FFE8B0),
                style = Stroke(width = max(1.4f, r * 0.06f))
            )
            // شفة ضوء رفيعة على الحد الفاصل المضيء تُبرز انحناء الهلال
            val crescent = geom.isWaxing == (k < 0.5f)
            if (!geom.isFullMoon && k > 0.02f) {
                val baseRx = max(geom.rx * r, r * 0.004f)
                val terminatorArc = Path().apply {
                    addArc(
                        Rect(center.x - baseRx, center.y - r, center.x + baseRx, center.y + r),
                        90f,
                        if (crescent) -180f else 180f
                    )
                }
                drawPath(
                    path = terminatorArc,
                    color = Color(0x55FFF3D6),
                    style = Stroke(width = max(1f, r * 0.035f))
                )
            }
        }
    }
}

private fun buildLunarTerminatorPath(
    center: Offset,
    r: Float,
    rx: Float,
    isWaxing: Boolean,
    isFullMoon: Boolean,
    k: Float
): Path = Path().apply {
    moveTo(center.x, center.y - r)
    if (isFullMoon) {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    } else {
        addArc(
            Rect(center.x - r, center.y - r, center.x + r, center.y + r),
            270f,
            if (isWaxing) 180f else -180f
        )
        val crescent = isWaxing == (k < 0.5f)
        addArc(
            Rect(center.x - rx, center.y - r, center.x + rx, center.y + r),
            90f,
            if (crescent) -180f else 180f
        )
        close()
    }
}

private fun DrawScope.drawMoonMariaAndCraters(
    center: Offset,
    r: Float,
    isDarkSide: Boolean
) {
    val mariaColor = if (isDarkSide) Color(0x32111D3B) else Color(0x3D6E7687)
    val deepMariaColor = if (isDarkSide) Color(0x260C152E) else Color(0x30586173)
    val craterHighlight = if (isDarkSide) Color(0x10B0C4DE) else Color(0x46FFFFFF)

    // محيط العواصف (Oceanus Procellarum - يسار الكرة)
    drawOval(
        color = mariaColor,
        topLeft = Offset(center.x - r * 0.68f, center.y - r * 0.34f),
        size = Size(r * 0.62f, r * 0.72f)
    )
    // بحر الأمطار (Mare Imbrium - أعلى يسار/وسط)
    drawCircle(
        color = deepMariaColor,
        radius = r * 0.28f,
        center = Offset(center.x - r * 0.20f, center.y - r * 0.32f)
    )
    // بحر الصفاء وبحر السكون (Mare Serenitatis & Tranquillitatis - يمين الوسط والأعلى)
    drawOval(
        color = deepMariaColor,
        topLeft = Offset(center.x + r * 0.02f, center.y - r * 0.44f),
        size = Size(r * 0.42f, r * 0.36f)
    )
    drawOval(
        color = mariaColor,
        topLeft = Offset(center.x + r * 0.14f, center.y - r * 0.12f),
        size = Size(r * 0.46f, r * 0.40f)
    )
    // بحر الشدائد (Mare Crisium - أقصى يمين)
    drawOval(
        color = deepMariaColor,
        topLeft = Offset(center.x + r * 0.56f, center.y - r * 0.26f),
        size = Size(r * 0.22f, r * 0.24f)
    )
    // بحر الخصب والرحيق (Mare Fecunditatis & Nectaris - أسفل يمين)
    drawCircle(
        color = mariaColor,
        radius = r * 0.20f,
        center = Offset(center.x + r * 0.48f, center.y + r * 0.22f)
    )
    drawCircle(
        color = deepMariaColor,
        radius = r * 0.18f,
        center = Offset(center.x + r * 0.20f, center.y + r * 0.30f)
    )
    // بحر السحب والرطوبة (Mare Nubium & Humorum - أسفل يسار)
    drawCircle(
        color = mariaColor,
        radius = r * 0.22f,
        center = Offset(center.x - r * 0.22f, center.y + r * 0.28f)
    )

    // الفوهات القمرية وتألق المرتفعات (Tycho, Copernicus, Kepler)
    val tycho = Offset(center.x - r * 0.08f, center.y + r * 0.58f)
    if (!isDarkSide) {
        for (rayDeg in listOf(22, 65, 118, 155, 210, 268, 320)) {
            val rad = rayDeg * kotlin.math.PI / 180.0
            drawLine(
                color = Color.White.copy(alpha = 0.20f),
                start = tycho,
                end = Offset(
                    (tycho.x + r * 0.46f * cos(rad)).toFloat(),
                    (tycho.y + r * 0.46f * sin(rad)).toFloat()
                ),
                strokeWidth = max(0.6f, r * 0.018f)
            )
        }
    }
    drawCircle(deepMariaColor, radius = r * 0.08f, center = tycho)
    drawCircle(craterHighlight, radius = r * 0.036f, center = tycho)

    val copernicus = Offset(center.x - r * 0.20f, center.y + r * 0.05f)
    drawCircle(deepMariaColor, radius = r * 0.075f, center = copernicus)
    drawCircle(craterHighlight, radius = r * 0.032f, center = copernicus)

    val kepler = Offset(center.x - r * 0.44f, center.y + r * 0.12f)
    drawCircle(deepMariaColor, radius = r * 0.055f, center = kepler)
    drawCircle(craterHighlight, radius = r * 0.025f, center = kepler)
}
