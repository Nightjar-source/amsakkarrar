package com.karrar.amsakiah.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * حساب لون النص الأكثر تبايناً تلقائياً وفق معايير Material 3 و WCAG
 * لضمان مقروئية تامة فوق الخلفية السماوية المتغيرة (نهاراً وليلاً).
 */
fun contrastingTextColor(
    background: Color,
    lightContent: Color = Color.White,
    darkContent: Color = Color(0xFF0F172A)
): Color = if (background.luminance() > 0.42f) darkContent else lightContent

/**
 * ألوان «على السماء» الثابتة — لا تتبع الوضع الفاتح/الداكن.
 *
 * سبب الوجود: تدرّج السماء في شاشة «اليوم» **ملوّن دائمًا** (فجر برتقالي، نهار
 * أزرق، غروب أحمر، ليل كحلي). لو أخذت النصوصُ لون الثيم، صارت سوداء في الوضع
 * الفاتح فوق سماء زرقاء/حمراء ⇒ تباين ضعيف وقراءة متعبة. لذلك الزجاج داكن
 * والنص أبيض والذهب ساطع في الوضعين، كما في `amsak3d.tsx`.
 */
object OnSky {
    /**
     * زجاج «على السماء» بأسلوب المرجع amsak3d.tsx: `bg-white/10` مع `border-white/15`،
     * واللوح النشط `rgba(255,180,50,0.15)` بحد `rgba(255,200,50,0.4)` — لا "مستطيل أسود"
     * على الزرازير الزرقاء/الحمراء.
     */
    val glass = Color(0x1AFFFFFF)
    val glassSoft = Color(0x14FFFFFF)
    val glassDeep = Color(0x40FFFFFF)
    val glassActive = Color(0x26FFB432)
    val border = Color(0x1FFFFFFF)
    val borderStrong = Color(0x2EFFFFFF)
    val text = Color(0xFFF7F8FB)
    val textSecondary = Color(0xD9F7F8FB)
    val textMuted = Color(0x99F7F8FB)
    val gold = Color(0xFFFFD700)
    val goldDeep = Color(0xFFFFA000)
    val goldActiveBorder = Color(0x66FFC832)
    val shadow = Color(0x66000000)
}

data class SkyGradientPoint(
    val tSeconds: Float,
    val top: Color,
    val bottom: Color,
    val glow: Color
)

data class CelestialStar(
    val xPercent: Float,
    val yPercent: Float,
    val radius: Float,
    val delaySec: Float,
    val maxAlpha: Float
)

object SkyTheme {

    val skyGradients = listOf(
        SkyGradientPoint(0f, Color(8, 10, 25), Color(15, 15, 40), Color(70, 100, 255, 76)),
        SkyGradientPoint(4.5f * 3600f, Color(15, 12, 35), Color(40, 25, 60), Color(100, 80, 200, 102)),
        // الشروق الشتوي والفجر الصادق (شفق برتقالي ناري يعانق سماء الشفق البنفسجية)
        SkyGradientPoint(5.5f * 3600f, Color(0xFF281C38), Color(0xFFE65100), Color(0xFFFFA000)),
        SkyGradientPoint(6.5f * 3600f, Color(60, 120, 180), Color(250, 190, 120), Color(255, 220, 120, 153)),
        SkyGradientPoint(12f * 3600f, Color(25, 130, 220), Color(110, 200, 255), Color(255, 255, 255, 102)),
        SkyGradientPoint(17f * 3600f, Color(45, 90, 160), Color(220, 150, 110), Color(255, 190, 90, 128)),
        // الغروب الشتوي والشفق المغربي الناري (مطابق لألوان الصورة المرفقة)
        SkyGradientPoint(18.2f * 3600f, Color(0xFF2C1930), Color(0xFFE65100), Color(0xFFFFB300)),
        SkyGradientPoint(18.8f * 3600f, Color(0xFF1E142B), Color(0xFFC0392B), Color(0xFFE65100)),
        SkyGradientPoint(19.5f * 3600f, Color(18, 15, 40), Color(35, 20, 55), Color(90, 50, 150, 128)),
        SkyGradientPoint(24f * 3600f, Color(8, 10, 25), Color(15, 15, 40), Color(70, 100, 255, 76))
    )

    val celestialStars = listOf(
        CelestialStar(7f, 12f, 1.3f, 0.2f, 0.9f),
        CelestialStar(16f, 24f, 1.8f, 1.1f, 1.0f),
        CelestialStar(25f, 9f, 1.1f, 2.3f, 0.7f),
        CelestialStar(34f, 18f, 1.5f, 0.7f, 0.85f),
        CelestialStar(44f, 7f, 2.0f, 1.7f, 0.95f),
        CelestialStar(56f, 11f, 1.2f, 0.4f, 0.8f),
        CelestialStar(67f, 22f, 1.7f, 1.9f, 0.9f),
        CelestialStar(77f, 10f, 1.4f, 2.6f, 0.75f),
        CelestialStar(88f, 16f, 1.9f, 0.9f, 0.95f),
        CelestialStar(93f, 29f, 1.2f, 1.4f, 0.8f),
        CelestialStar(12f, 38f, 1.4f, 2.1f, 0.7f),
        CelestialStar(29f, 33f, 1.1f, 0.5f, 0.65f),
        CelestialStar(73f, 36f, 1.5f, 1.3f, 0.8f),
        CelestialStar(84f, 41f, 1.1f, 2.0f, 0.7f)
    )

    fun lerpColor(c1: Color, c2: Color, fraction: Float): Color {
        val f = fraction.coerceIn(0f, 1f)
        return Color(
            red = c1.red + f * (c2.red - c1.red),
            green = c1.green + f * (c2.green - c1.green),
            blue = c1.blue + f * (c2.blue - c1.blue),
            alpha = c1.alpha + f * (c2.alpha - c1.alpha)
        )
    }

    fun getSkyColorsForSecond(currentSeconds: Float): Triple<Color, Color, Color> {
        return getDynamicSkyColors(currentSeconds, null)
    }

    /**
     * نقاط تحوّل التدرّج الفلكي لليوم الحالي (مرتّبة تصاعديًا بالثواني).
     *
     * تُستخدم في مكانين معًا لضمان التطابق الحرفي:
     * 1) رسم التدرّج في شاشة «اليوم» والودجت والإشعارات.
     * 2) جدولة حدث تحديث عند التحوّل تمامًا (انظر [nextTransitionSecond]).
     */
    fun dynamicSkyPoints(times: Map<String, Double>): List<SkyGradientPoint> {
        val fajrSec = (times["fajr"] ?: 5.3).toFloat() * 3600f
        val sunriseSec = (times["sunrise"] ?: 6.5).toFloat() * 3600f
        val dhuhrSec = (times["dhuhr"] ?: 12.2).toFloat() * 3600f
        val asrSec = (times["asr"] ?: 15.6).toFloat() * 3600f
        val sunsetSec = (times["sunset"] ?: (times["maghrib"]?.minus(0.25) ?: 18.0)).toFloat() * 3600f
        val maghribSec = (times["maghrib"] ?: 18.3).toFloat() * 3600f
        val nightFallSec = (maghribSec + 40f * 60f).coerceAtMost(86300f)
        val preDawnSec = (fajrSec - 45f * 60f).coerceAtLeast(100f)

        return listOf(
            SkyGradientPoint(0f, Color(8, 10, 25), Color(15, 15, 40), Color(70, 100, 255, 76)),
            SkyGradientPoint(preDawnSec, Color(15, 12, 35), Color(40, 25, 60), Color(100, 80, 200, 102)),
            // الشروق الشتوي والفجر الصادق
            SkyGradientPoint(fajrSec, Color(0xFF281C38), Color(0xFFE65100), Color(0xFFFFA000)),
            SkyGradientPoint(sunriseSec, Color(60, 120, 180), Color(250, 190, 120), Color(255, 220, 120, 153)),
            SkyGradientPoint(dhuhrSec, Color(25, 130, 220), Color(110, 200, 255), Color(255, 255, 255, 102)),
            SkyGradientPoint(asrSec, Color(45, 90, 160), Color(220, 150, 110), Color(255, 190, 90, 128)),
            // الغروب الشتوي والشفق المغربي الناري (مطابق لألوان الصورة المرفقة)
            SkyGradientPoint(sunsetSec, Color(0xFF2C1930), Color(0xFFE65100), Color(0xFFFFB300)),
            SkyGradientPoint(maghribSec, Color(0xFF1E142B), Color(0xFFC0392B), Color(0xFFE65100)),
            SkyGradientPoint(nightFallSec, Color(18, 15, 40), Color(35, 20, 55), Color(90, 50, 150, 128)),
            SkyGradientPoint(86400f, Color(8, 10, 25), Color(15, 15, 40), Color(70, 100, 255, 76))
        // فرز دفاعي: أي نقطة خارج الترتيب (عصر متأخر، مغرب مبكّر…) كانت تُرجع
        // لون الليل طوال فترة كاملة بدل التدرّج الصحيح.
        ).sortedBy { it.tSeconds }
    }

    /**
     * ثانية اليوم **التالية** التي يتغيّر فيها لون التدرّج — لجدولة تحديث الودجت
     * عند التحوّل تمامًا (لا قبل موعده ولا بعده) بدل انتظار العامل الدوري كل 15 دقيقة.
     *
     * @return ثوانٍ داخل اليوم من نطاق 1..86400؛ لا تُعيد قيمة الحدث الحالي أبدًا.
     */
    fun nextTransitionSecond(times: Map<String, Double>?, nowSeconds: Int): Int {
        val now = ((nowSeconds % 86400) + 86400) % 86400
        val points: List<Float> = if (times.isNullOrEmpty()) {
            skyGradients.map { it.tSeconds }
        } else {
            dynamicSkyPoints(times).map { it.tSeconds }
        }
        val next = points.firstOrNull { it > now.toFloat() } ?: 86400f
        return next.toInt().coerceIn(1, 86400)
    }

    /**
     * حساب التدرج السماوي الفلكي اللحظي المتكيف تلقائياً مع الفصول (شتاءً وصيفاً):
     * تُحسب نقاط التحول من مواقيت الفجر، الشروق، الزوال، الغروب، والمغرب الحقيقية
     * لليوم الحالي بالمدينة المختارة، فيتحول إلى ليل كوني فور هبوط الشفق بعد المغرب.
     */
    fun getDynamicSkyColors(
        currentSeconds: Float,
        times: Map<String, Double>? = null
    ): Triple<Color, Color, Color> {
        val s = (currentSeconds % 86400f + 86400f) % 86400f
        // المصدر الوحيد لنقاط التحوّل: بدون أوقات اليوم نعود إلى الجدول المرجعي
        // الثابت، وبها نبني النقاط الفلكية الحقيقية — لا يوجد مساران متعارضان.
        val points = if (times.isNullOrEmpty()) skyGradients else dynamicSkyPoints(times)
        var curr = points.first()
        var next = points.first()
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            if (s >= a.tSeconds && s <= b.tSeconds) {
                curr = a
                next = b
                break
            }
        }
        val span = next.tSeconds - curr.tSeconds
        val fraction = if (span <= 0f) 0f else (s - curr.tSeconds) / span
        return Triple(
            lerpColor(curr.top, next.top, fraction),
            lerpColor(curr.bottom, next.bottom, fraction),
            lerpColor(curr.glow, next.glow, fraction)
        )
    }

    fun getKashidaMonthParts(monthName: String?): Pair<String, String> {
        val clean = (monthName ?: "رمضان").replace(Regex("[\u064B-\u065F\u0651\u0654]"), "")
        return when {
            clean.contains("محرم") -> Pair("محـ", "ـرم")
            clean.contains("صفر") -> Pair("صـ", "ـفر")
            clean.contains("ربيع الأول") -> Pair("ربيـ", "ـع الأول")
            clean.contains("ربيع الآخر") || clean.contains("ربيع الثاني") -> Pair("ربيـ", "ـع الآخر")
            clean.contains("جمادى الأولى") -> Pair("جمـ", "ـادى الأولى")
            clean.contains("جمادى الآخرة") || clean.contains("جمادى الثانية") -> Pair("جمـ", "ـادى الآخرة")
            clean.contains("رجب") -> Pair("رجـ", "ـب")
            clean.contains("شعبان") -> Pair("شعبـ", "ـان")
            clean.contains("رمضان") -> Pair("رمضـ", "ـان")
            clean.contains("شوال") -> Pair("شـ", "ـوال")
            clean.contains("القعدة") -> Pair(clean.replace("القعدة", "القعـ"), "ـدة")
            clean.contains("الحجة") -> Pair(clean.replace("الحجة", "الحجـ"), "ـة")
            clean.length > 2 -> Pair(clean.dropLast(1) + "ـ", "ـ" + clean.takeLast(1))
            else -> Pair(clean, "")
        }
    }
}
