package com.Nightjar.amsakkarrar.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import androidx.compose.ui.graphics.toArgb
import com.karrar.amsakiah.ui.theme.SkyTheme
import com.Nightjar.amsakkarrar.R
import kotlin.math.max
import kotlin.math.min

/**
 * خلفية «ألوان اليوم» — نفس خلفية شاشة «اليوم» القمرية (القوس) على مدار الدقيقة.
 * تُولَّد كتلة (Bitmap) في كل تحديث ⇒ تطابق حرفيًا تدرّج القوس الأصلي بلا أكواد ألوان ثابتة.
 *
 * Glance / RemoteViews لا يرسمان تدرجات لونيّة، لذلك تُولَّد الخلفية كصورة
 * تُحقَن عبر `setImageBitmap` خلف بقية المحتوى في كل ودجت وإشعار.
 *
 * المصدر الوحيد للتدرّج: [SkyTheme.getDynamicSkyColors] بنفس خريطة أوقات اليوم
 * الفلكية التي تستخدمها شاشة «اليوم» ([skyTimes]) — فالانتقالات تقع عند وقتها
 * الحقيقي (شروق/غروب/شفق بحسب الموسم والخط الجغرافي) لا بساعات ثابتة.
 */
object ArcBackground {

    /** زوج الألوان للخلفية في لحظة زمنية محددة (top → bottom as ARGB). */
    data class SkyPair(val top: Int, val bottom: Int)

    fun skyPairFor(nowSeconds: Int, skyTimes: Map<String, Double>? = null): SkyPair {
        val (top, bottom, _) = SkyTheme.getDynamicSkyColors(nowSeconds.toFloat(), skyTimes)
        return SkyPair(top.toArgb(), bottom.toArgb())
    }

    /**
     * استخراج «اللون السائد» من تدرّج السماء نفسه — يغني عن مكتبة Palette،
     * ويُستخدم مع `setColorized(true)` لصبغ كامل بطاقة الإشعار (إخفاء الحواف).
     */
    fun dominantColorArgb(nowSeconds: Int, skyTimes: Map<String, Double>? = null): Int {
        val (top, bottom, glow) = SkyTheme.getDynamicSkyColors(nowSeconds.toFloat(), skyTimes)
        // اللون السائد = لون أعلى السماء (حيث يرسم النظام هيدر الإشعار في MIUI/One UI)
        // ممزوجًا بالوهج بنسبة 30% — فيصبغ الهيدر بنفس درجة البطاقة فلا تظهر حواف.
        val r = (top.red * 0.7f + glow.red * 0.3f).coerceIn(0f, 1f)
        val g = (top.green * 0.7f + glow.green * 0.3f).coerceIn(0f, 1f)
        val b = (top.blue * 0.7f + glow.blue * 0.3f).coerceIn(0f, 1f)
        return android.graphics.Color.rgb((r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt())
    }

    /**
     * لا نحتفظ بأي Bitmap في الذاكرة — كل استدعاء يُنشئ صورة صغيرة
     * (4×256 للخلفية، 660×54 للتقدم) ويُحقنها مباشرة في RemoteViews.
     * هذه الدالة موجودة لاستدعاء [android.app.Activity.onTrimMemory]،
     * ولا يوجد ما يُحرَّر فعليًا (امتثال لمعايير الذاكرة في Play).
     */
    fun releaseCaches() {
        // لا caches ثابتة — لا شيء لتحريره.
    }

    /**
     * شريط خلفي عمودي (4×256) بنفس تدرّج [renderFor] بالضبط — لأن التدرّج عمودي
     * بحت، توسيع العرض يضيف حمولة لا تفاصيل، ويتجاوز حمولة RemoteViews حد
     * المعاملة (~1MB) على سامسونغ فيسقط الإشعار/الودجت بصمت.
     * الصورة تُمدَّد عبر `scaleType="fitXY"` إلى كامل البطاقة، والفرق البصري صفر.
     */
    fun renderStrip(nowSeconds: Int, heightPx: Int = 256, skyTimes: Map<String, Double>? = null): Bitmap {
        val h = heightPx.coerceIn(64, 512)
        val (top, bottom, _) = SkyTheme.getDynamicSkyColors(nowSeconds.toFloat(), skyTimes)
        val out = Bitmap.createBitmap(4, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(top.toArgb(), bottom.toArgb()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, 4f, h.toFloat(), paint)
        return out
    }

    /**
     * خلفية القوس المتغيّرة حسب الوقت للإشعارات (بزوايا مستديرة متطابقة مع البطاقة المنسدلة وحدود زجاجية أنيقة):
     * - تحافظ على تدرّج القوس الحقيقي للوقت مع تظليل خفيف لضمان وضوح النصوص.
     * - تُقص بزوايا دائرية متطابقة مع المنسدلة دون زوايا حادة مكسورة.
     */
    fun renderNotifBackground(
        nowSeconds: Int,
        widthPx: Int = 720,
        heightPx: Int = 320,
        cornerRadiusPx: Float = 42f,
        skyTimes: Map<String, Double>? = null
    ): Bitmap {
        val (top, bottom, glow) = SkyTheme.getDynamicSkyColors(nowSeconds.toFloat(), skyTimes)
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val wF = widthPx.toFloat()
        val hF = heightPx.toFloat()

        // مزج محافظ يحفظ شخصية السماء المتغيرة مع تباين واضح للنص الأبيض والذهبي في كل أوقات النهار والليل
        val blendedTop = blendColors(top.toArgb(), 0xFF0E1424.toInt(), 0.72f)
        val blendedBottom = blendColors(bottom.toArgb(), 0xFF090D18.toInt(), 0.64f)

        val rect = RectF(1f, 1f, wF - 1f, hF - 1f)
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, hF,
                intArrayOf(blendedTop, blendedBottom),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, paint)

        // توهج القوس اللطيف خلف التوقيت
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                wF * 0.25f, hF * 0.35f, max(wF, hF) * 0.65f,
                intArrayOf(
                    android.graphics.Color.argb(72, android.graphics.Color.red(glow.toArgb()), android.graphics.Color.green(glow.toArgb()), android.graphics.Color.blue(glow.toArgb())),
                    0x00000000
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glowPaint)
        canvas.restore()

        // حدود زجاجية متناسقة تتطابق مع انحناء البطاقة المنسدلة للنظام
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0x38FFFFFF
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, borderPaint)

        return out
    }

    private fun blendColors(foreground: Int, background: Int, alpha: Float): Int {
        val a = alpha.coerceIn(0f, 1f)
        val r = (android.graphics.Color.red(foreground) * a + android.graphics.Color.red(background) * (1 - a)).toInt()
        val g = (android.graphics.Color.green(foreground) * a + android.graphics.Color.green(background) * (1 - a)).toInt()
        val b = (android.graphics.Color.blue(foreground) * a + android.graphics.Color.blue(background) * (1 - a)).toInt()
        return android.graphics.Color.rgb(r, g, b)
    }

    /**
     * يبني صورة الخلفية 480×480 بكسل (تُمدّد على الودجت/الإشعار عبر scaleType="fitXY").
     * كلٌّ من الودجت والإشعارات تستخدم الخلفية نفسها — تزامن كلي حرفي.
     *
     * ملاحظة: التدرّج عمودي بحت، لذا لا تغيّر زيادة العرض أي تفاصيل لونية؛
     * الحفاظ على 480×480 يعطي حافة حادة على الشاشات عالية الكثافة.
     */
    fun renderFor(nowSeconds: Int, paddingPx: Int = 0, sizePx: Int = 480, skyTimes: Map<String, Double>? = null): Bitmap {
        val (top, bottom, _) = SkyTheme.getDynamicSkyColors(nowSeconds.toFloat(), skyTimes)
        val side = sizePx.coerceIn(64, 960)
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val gd = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(top.toArgb(), bottom.toArgb())
        )
        gd.cornerRadius = 0f
        val pad = paddingPx.coerceAtLeast(0)
        gd.setBounds(pad, pad, canvas.width - pad, canvas.height - pad)
        gd.draw(canvas)
        return out
    }

    /**
     * شريط التقدم البيضوي المصقول (Pill) — يُرسَم كصورة، لأن `ProgressBar`/`layer-list`
     * غير موثوقَين على Samsung One UI (يظهران كـ«حبة داكنة مصمتة» بلا تدرّج
     * ولا تعبئة مرئية).
     *
     * التصميم المصقول:
     * - هامش رأسي داخلي (~10%) للهالة والحدود كي لا تُقصّ الحواف عند `fitXY`.
     * - المسار (Track): حبة بيضوية كاملة بتدرّج زجاجي داكن + ظل داخلي علوي
     *   + لمعة سفلية خفيفة + إطار رفيع `#3DFFFFFF` — حواف ناعمة anti-aliased.
     * - التعبئة (Fill): تبدأ من اليمين في RTL وتزداد مع مرور الفترة، بتدرّج
     *   نهاري ذهبي / ليلي أزرق، مقصوصة داخل شكل المسار فتطابق انحناءه تمامًا.
     * - عند 0% تبقى «بقية» بيضوية صغيرة (لا تختفي كليًا) ثم تتمدد حتى 100%.
     * - لمعة علوية + ظل سفلي خفيف داخل التعبئة + هالة ناعمة حولها (بلا حركة).
     *
     * @param percent قيمة 0..100 (تُقصّ دائمًا داخل المدى).
     * @param widthPx العرض بالبكسل — يُمدَّد عبر `fitXY` على `match_parent`.
     * @param heightPx الارتفاع بالبكسل (ارتفاع الصورة الكامل بما فيه الهامش).
     */
    fun progressBitmap(
        isDay: Boolean,
        percent: Float,
        widthPx: Int,
        heightPx: Int,
        fillFromEnd: Boolean = true
    ): Bitmap {
        val w = widthPx.coerceIn(64, 2048)
        val h = heightPx.coerceIn(12, 256)
        val wF = w.toFloat()
        val hF = h.toFloat()
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // هامش رأسي يترك مساحة للهالة والحدود دون قصّها داخل صورة البتmaps.
        val marginY = (hF * 0.10f).coerceAtLeast(1f)
        val trackTop = marginY
        val trackBottom = hF - marginY
        val trackH = (trackBottom - trackTop).coerceAtLeast(4f)
        val radius = trackH / 2f
        val trackRect = RectF(0f, trackTop, wF, trackBottom)
        val trackPath = Path().apply {
            addRoundRect(trackRect, radius, radius, Path.Direction.CW)
        }

        // 1) المسار — حبة زجاجية داكنة بتدرّج رأسي خفيف
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            isDither = true
            shader = LinearGradient(
                0f, trackTop, 0f, trackBottom,
                intArrayOf(0x800B1220.toInt(), 0x52070B14.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(trackPath, trackPaint)

        // ظل داخلي علوي + لمعة سفلية خفيفة (مقصوصة على شكل المسار)
        canvas.save()
        canvas.clipPath(trackPath)
        val innerShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isDither = true
            shader = LinearGradient(
                0f, trackTop, 0f, trackTop + trackH * 0.58f,
                intArrayOf(0x7A000000.toInt(), 0x00000000),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(trackRect, innerShadow)
        val bottomSheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isDither = true
            shader = LinearGradient(
                0f, trackTop + trackH * 0.55f, 0f, trackBottom,
                intArrayOf(0x00000000, 0x1FFFFFFF),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(trackRect, bottomSheen)
        canvas.restore()

        // إطار رفيع شفاف — يعطي حافة زجاجية مصقولة
        val strokeWidth = max(1f, trackH * 0.055f)
        val halfStroke = strokeWidth / 2f
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0x3DFFFFFF.toInt()
            this.strokeWidth = strokeWidth
            isDither = true
        }
        canvas.drawRoundRect(
            RectF(halfStroke, trackTop + halfStroke, wF - halfStroke, trackBottom - halfStroke),
            max(0f, radius - halfStroke),
            max(0f, radius - halfStroke),
            strokePaint
        )

        // 2) التعبئة — تُرسم فوق المسار ومقصوصة على شكل المسار الداخلي.
        // fillFromEnd=true هو الافتراضي لأن كل استخداماتنا داخل RTL: تبدأ
        // التعبئة من اليمين (بداية الفترة) وتنمو نحو اليسار مع مرور الوقت.
        val pct = (percent / 100f).coerceIn(0f, 1f)
        val innerInset = strokeWidth + trackH * 0.03f
        val innerRect = RectF(
            innerInset,
            trackTop + innerInset,
            wF - innerInset,
            trackBottom - innerInset
        )
        if (innerRect.width() <= 0f || innerRect.height() <= 0f) return out
        val innerH = innerRect.height()
        val innerR = innerH / 2f
        val innerPath = Path().apply {
            addRoundRect(innerRect, innerR, innerR, Path.Direction.CW)
        }

        // «بقية» صغيرة جدًا عند الصفر (تكاد تختفي وتبقى لمحة بيضوية رقيقة فقط)
        val minimumFill = (innerH * 0.28f).coerceAtMost(innerRect.width())
        val fillW = (innerRect.width() * pct).coerceAtLeast(minimumFill).coerceAtMost(innerRect.width())
        val fillStart = if (fillFromEnd) innerRect.right - fillW else innerRect.left
        val fillEnd = fillStart + fillW
        val fillR = min(innerR, fillW / 2f)
        // نخفّف الهالة والوضوح قليلًا عند النسب الضئيلة جدًا (<5%) حتى لا تبدو ككرة ضخمة عند الصفر
        val lowFade = (0.35f + (pct / 0.05f).coerceIn(0f, 1f) * 0.65f)

        // هالة ناعمة خلف التعبئة (بدل box-shadow — تُقصّ داخل حدود المسار)
        val glowPad = (trackH * 0.11f).coerceAtLeast(1.2f)
        val glowBaseAlpha = (0x55 * lowFade).toInt().coerceIn(0, 0x55)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isDay) {
                android.graphics.Color.argb(glowBaseAlpha, 0xFF, 0xC1, 0x07)
            } else {
                android.graphics.Color.argb(glowBaseAlpha, 0x80, 0xA1, 0xD4)
            }
            maskFilter = BlurMaskFilter(glowPad + 0.5f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.clipPath(trackPath)
        canvas.drawRoundRect(
            RectF(fillStart - glowPad, trackTop + 0.6f, fillEnd + glowPad, trackBottom - 0.6f),
            fillR + glowPad,
            fillR + glowPad,
            glowPaint
        )
        canvas.restore()

        // تدرّج التعبئة — نهارًا ذهبي دافئ، وليلًا أزرق هادئ
        val fillColors = if (isDay) {
            if (fillFromEnd) {
                intArrayOf(0xFFFFB300.toInt(), 0xFFFFCA28.toInt(), 0xFFFFE082.toInt())
            } else {
                intArrayOf(0xFFFFE082.toInt(), 0xFFFFCA28.toInt(), 0xFFFFB300.toInt())
            }
        } else {
            if (fillFromEnd) {
                intArrayOf(0xFF7986CB.toInt(), 0xFF9FA8DA.toInt(), 0xFFC5CAE9.toInt())
            } else {
                intArrayOf(0xFFC5CAE9.toInt(), 0xFF9FA8DA.toInt(), 0xFF7986CB.toInt())
            }
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            isDither = true
            shader = LinearGradient(
                fillStart, 0f, fillEnd, 0f,
                fillColors,
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val fillRect = RectF(fillStart, innerRect.top, fillEnd, innerRect.bottom)
        val fillPath = Path().apply {
            addRoundRect(fillRect, fillR, fillR, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(innerPath)
        canvas.drawPath(fillPath, fillPaint)

        // ظل سفلي خفيف + لمعة علوية زجاجية داخل التعبئة
        canvas.save()
        canvas.clipPath(fillPath)
        val depthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isDither = true
            shader = LinearGradient(
                0f, innerRect.top, 0f, innerRect.bottom,
                intArrayOf(0x00000000, 0x00000000, 0x26000000.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(innerRect, depthPaint)
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isDither = true
            shader = LinearGradient(
                0f, innerRect.top, 0f, innerRect.top + innerH * 0.52f,
                intArrayOf(0x59FFFFFF, 0x14FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(innerRect, sheenPaint)
        canvas.restore()
        canvas.restore()

        return out
    }

    /** لون تُغلف طبقة ترفع نقطة مرور «glow» بلطف (يؤطّر الخلفية). */
    fun glowArgb(nowSeconds: Int, skyTimes: Map<String, Double>? = null): Int {
        val (_, _, glow) = SkyTheme.getDynamicSkyColors(nowSeconds.toFloat(), skyTimes)
        return glow.toArgb()
    }

    /**
     * خلفية الودجت الحيّة: طبقة سماء ساكنة (تدرّج + توهج + نجوم) + طبقة طقس متحركة
     * عبر [android.widget.ViewFlipper] (autoStart) تتبدّل إطاراتها داخل عملية المشغّل
     * نفسه دون إيقاظ التطبيق — نفس معايير RemoteViews المدعومة رسميًا
     * (ViewFlipper/ImageView) وبأقل حمولة ممكنة تحت حد 1MB للمعاملة.
     */
    fun backgroundRemoteViews(
        context: Context,
        nowSeconds: Int,
        weatherCode: Int? = null,
        sunriseHour: Double = 6.0,
        sunsetHour: Double = 18.0,
        skyTimes: Map<String, Double>? = null,
        blurred: Boolean = false
    ): android.widget.RemoteViews {
        val views = android.widget.RemoteViews(context.packageName, R.layout.widget_background_arc)
        val sky = renderSkyBase(
            nowSeconds = nowSeconds,
            sunriseHour = sunriseHour,
            sunsetHour = sunsetHour,
            skyTimes = skyTimes,
            blurred = blurred
        )
        views.setImageViewBitmap(R.id.arc_bg_image, sky)
        if (blurred) {
            // زجاج ضبابي: طبقة بيضاء شفافة فوق السماء المموّهة (بديل صادق لغياب blur خلف
            // الـwallpaper في RemoteViews — انظر docs/widget-blur.md).
            views.setInt(R.id.arc_frost, "setBackgroundColor", 0x33FFFFFF)
        } else {
            views.setInt(R.id.arc_frost, "setBackgroundColor", 0x00000000)
        }
        val frames = renderWeatherFrames(
            weatherCode = weatherCode,
            nowSeconds = nowSeconds,
            sunriseHour = sunriseHour,
            sunsetHour = sunsetHour,
            skyTimes = skyTimes
        )
        val frameIds = intArrayOf(R.id.arc_frame_0, R.id.arc_frame_1, R.id.arc_frame_2, R.id.arc_frame_3)
        if (frames == null) {
            views.setViewVisibility(R.id.arc_weather_flip, android.view.View.GONE)
        } else {
            views.setViewVisibility(R.id.arc_weather_flip, android.view.View.VISIBLE)
            frameIds.forEachIndexed { i, id ->
                views.setImageViewBitmap(id, frames[i % frames.size])
            }
            // سرعة التبديل حسب نوع الطقس (مطر 162ms / ثلج 1375ms / سحاب 21250ms)
            // — ViewFlipper يدير المؤقّت داخل عملية المشغّل بلا إيقاظ التطبيق.
            views.setInt(
                R.id.arc_weather_flip,
                "setFlipInterval",
                weatherFlipIntervalMs(weatherCode).toInt()
            )
        }
        return views
    }

    /** عدد إطارات الطقس المتحركة في الودجت (دورة قصيرة يكرّرها ViewFlipper تلقائيًا). */
    const val WEATHER_FRAME_COUNT = 4

    /** صورة السماء الأساسية (تدرّج + توهج + نجوم) — 160×120 تمدّد بسلاسة وتخفّض الحمولة. */
    fun renderSkyBase(
        nowSeconds: Int,
        sunriseHour: Double = 6.0,
        sunsetHour: Double = 18.0,
        widthPx: Int = 160,
        heightPx: Int = 120,
        skyTimes: Map<String, Double>? = null,
        blurred: Boolean = false
    ): Bitmap {
        val (top, bottom, glow) = SkyTheme.getDynamicSkyColors(nowSeconds.toFloat(), skyTimes)
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val wF = widthPx.toFloat()
        val hF = heightPx.toFloat()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, hF,
                intArrayOf(top.toArgb(), bottom.toArgb()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, wF, hF, bgPaint)

        val sunriseSec = (skyTimes?.get("sunrise") ?: sunriseHour) * 3600.0
        val maghribSec = (skyTimes?.get("maghrib") ?: sunsetHour) * 3600.0
        val isNight = nowSeconds < sunriseSec || nowSeconds >= maghribSec
        if (isNight) {
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            SkyTheme.celestialStars.forEach { star ->
                starPaint.color = 0xFFFFFFFF.toInt()
                starPaint.alpha = (star.maxAlpha * 210).toInt().coerceIn(40, 230)
                canvas.drawCircle(
                    star.xPercent * wF / 100f,
                    star.yPercent * hF / 100f,
                    (star.radius * 1.25f).coerceAtLeast(1f),
                    starPaint
                )
            }
        }

        val glowColor = glow.toArgb()
        val skyGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                wF * 0.5f, hF * 0.36f, max(wF, hF) * 0.72f,
                intArrayOf(glowColor, 0x00000000),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, wF, hF, skyGlowPaint)

        if (!blurred) return out
        // «ضبابي» الحقيقي للخلفية: تصغير مكعّب ثم تكبير ناعم (box blur فعلي على البكسلات)
        // ينتج تدرّجًا زجاجيًا مموّهًا حقيقيًا بدل الادعاء بوجود blur خلفي غير مدعوم.
        val small = Bitmap.createScaledBitmap(out, 16, 12, true)
        val blurredOut = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val c2 = Canvas(blurredOut)
        val p2 = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        c2.drawBitmap(small, null, RectF(0f, 0f, wF, hF), p2)
        if (small !== out) small.recycle()
        return blurredOut
    }

    /**
     * إطارات طبقة الطقس المتحركة (شفافة الخلفية) — 4 إطارات لكل دورة، بنفس أنماط
     * وألوان [com.karrar.amsakiah.ui.components.WeatherEffects] في شاشة القوس:
     * - مطر: تبليط 60×90dp بخطين مائلين لكل بلاطة (الدورة 650ms ⇒ إطار كل ~162ms).
     * - ثلج: تبليط 80×80dp بثلاث حبيبات لكل بلاطة (الدورة 5500ms ⇒ إطار كل 1375ms).
     * - سحاب: عناقيد بيضوية تنجرف ببطء (دورة 85s ⇒ إطار كل ~21s).
     * تُعاد `null` إذا كان الجو صحوًا (فتُخفى الطبقة تمامًا بلا أي عمل إضافي).
     */
    fun renderWeatherFrames(
        weatherCode: Int?,
        nowSeconds: Int,
        sunriseHour: Double = 6.0,
        sunsetHour: Double = 18.0,
        widthPx: Int = 200,
        heightPx: Int = 150,
        skyTimes: Map<String, Double>? = null
    ): List<Bitmap>? {
        if (weatherCode == null) return null
        // قاعدة القواعد الوحيدة في shared: نفس التصنيف والدورة اللذين يستخدمهما القوس والسبلاش.
        val spec = com.karrar.amsakiah.ui.sky.WeatherRules.specFor(weatherCode)
        val isCloudy = spec.hasClouds
        val isRain = spec.hasRain
        val isSnow = spec.hasSnow
        if (!spec.isActive) return null
        val sunriseSec = (skyTimes?.get("sunrise") ?: sunriseHour) * 3600.0
        val maghribSec = (skyTimes?.get("maghrib") ?: sunsetHour) * 3600.0
        val isNight = nowSeconds < sunriseSec || nowSeconds >= maghribSec
        return (0 until WEATHER_FRAME_COUNT).map { phaseIndex ->
            renderWeatherOverlay(
                isCloudy = isCloudy,
                isRain = isRain,
                isSnow = isSnow,
                isNight = isNight,
                phase = phaseIndex.toFloat() / WEATHER_FRAME_COUNT.toFloat(),
                widthPx = widthPx,
                heightPx = heightPx
            )
        }
    }

    /** فاصل تبديل الإطارات (ms) حسب نوع الطقس — ليطابق سرعة شاشة القوس. */
    fun weatherFlipIntervalMs(weatherCode: Int?): Long {
        // مصدر واحد للفاصل الزمني: يطابق دورة WeatherEffects تمامًا (مطر 650ms/4، ثلج 5500ms/4، سحاب 85s/4).
        return com.karrar.amsakiah.ui.sky.WeatherRules.widgetFrameIntervalMs(weatherCode)
    }

    private fun renderWeatherOverlay(
        isCloudy: Boolean,
        isRain: Boolean,
        isSnow: Boolean,
        isNight: Boolean,
        phase: Float,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        // RGB_565 يخفض الحمولة إلى النصف (إطارات بلا قناة ألفا مطلوبة هنا لأن الخلفية
        // شفافة أصلًا — نستخدم ARGB_8888 فقط لأن RGB_565 لا يدعم الشفافية).
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val wF = widthPx.toFloat()
        val hF = heightPx.toFloat()
        val p = phase.coerceIn(0f, 1f)

        // السحاب/الضباب — مطابق لعناقيد WeatherEffects (نفس ألوان الليل/النهار).
        if (isCloudy || isRain || isSnow) {
            val cloudTop = if (isNight) 0xFF94A3B8.toInt() else 0xFFFFFFFF.toInt()
            val cloudMid = if (isNight) 0xFF64748B.toInt() else 0xFFE2E8F0.toInt()
            val cloudAlpha = if (isRain) 0.42f else 0.55f
            val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = android.graphics.Color.argb((cloudAlpha * 255).toInt(), 226, 232, 240)
            }
            // انزياح السحب: ±6px حول المركز على امتداد الدورة (28dp على شاشة ~390dp).
            val dx = (p - 0.5f) * 12f
            val unit = wF
            fun oval(cx: Float, top: Float, wFrac: Float, hFrac: Float, offset: Float) {
                canvas.drawOval(
                    RectF(
                        cx - wFrac * unit * 0.5f + offset,
                        top,
                        cx + wFrac * unit * 0.5f + offset,
                        top + hFrac * hF
                    ),
                    veilPaint
                )
            }
            oval(unit * 0.20f, hF * 0.10f, 0.38f, 0.22f, dx)
            oval(unit * 0.76f, hF * 0.08f, 0.34f, 0.20f, -dx)
            if (isRain || isSnow || (isCloudy && p >= 0f)) {
                val midPaint = Paint(veilPaint).apply {
                    color = android.graphics.Color.argb((0.38f * 255).toInt(), 0x64, 0x74, 0x8B)
                }
                fun oval2(cx: Float, top: Float, wFrac: Float, hFrac: Float, offset: Float) {
                    canvas.drawOval(
                        RectF(
                            cx - wFrac * unit * 0.5f + offset,
                            top,
                            cx + wFrac * unit * 0.5f + offset,
                            top + hFrac * hF
                        ),
                        midPaint
                    )
                }
                oval2(unit * 0.50f, hF * 0.20f, 0.30f, 0.18f, dx * 0.7f)
                oval2(unit * 0.02f, hF * 0.23f, 0.24f, 0.15f, -dx * 0.6f)
            }
            // لون السحاب الأعلى (ألمع) كلمسة علوية
            canvas.drawOval(
                RectF(wF * 0.10f + dx, hF * 0.02f, wF * 0.42f + dx, hF * 0.13f),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = withAlpha(cloudTop, (0.30f * 255).toInt())
                }
            )
            canvas.drawOval(
                RectF(wF * 0.60f - dx, hF * 0.01f, wF * 0.90f - dx, hF * 0.12f),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = withAlpha(cloudMid, (0.28f * 255).toInt())
                }
            )
        }

        if (isRain) {
            // تبليط 60×90dp مطابق لخلفية المطر في شاشة القوس — إزاحة رأسية ربع بلاطة لكل إطار.
            val tileW = wF / 5.2f
            val tileH = tileW * 1.5f
            val offsetY = p * tileH
            val cols = kotlin.math.ceil(wF / tileW).toInt().coerceAtLeast(1) + 1
            val rows = kotlin.math.ceil(hF / tileH).toInt().coerceAtLeast(1) + 2
            val light = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x8CBAE6FD.toInt()
                strokeWidth = (wF / 200f).coerceAtLeast(1f) * 1.2f
                strokeCap = Paint.Cap.ROUND
            }
            val pale = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x6BE0F2FE.toInt()
                strokeWidth = (wF / 200f).coerceAtLeast(1f) * 1.0f
                strokeCap = Paint.Cap.ROUND
            }
            val s = tileW / 60f
            for (col in 0 until cols) {
                val x = col * tileW - tileW * 0.5f
                for (row in -1 until rows) {
                    val y = row * tileH + offsetY
                    canvas.drawLine(x + 18f * s, y + 10f * s, x + 12f * s, y + 36f * s, light)
                    canvas.drawLine(x + 48f * s, y + 42f * s, x + 42f * s, y + 68f * s, pale)
                }
            }
        }

        if (isSnow) {
            // تبليط 80×80dp — ثلاث حبيبات لكل بلاطة مع تمايل خفيف.
            val tile = wF / 4.6f
            val offsetY = p * tile
            val cols = kotlin.math.ceil(wF / tile).toInt().coerceAtLeast(1) + 1
            val rows = kotlin.math.ceil(hF / tile).toInt().coerceAtLeast(1) + 2
            val s = tile / 80f
            val angleBase = p * 2f * Math.PI.toFloat()
            val white78 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xC7FFFFFF.toInt(); style = Paint.Style.FILL }
            val pale62 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x9EE2E8F0.toInt(); style = Paint.Style.FILL }
            val white70 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB3FFFFFF.toInt(); style = Paint.Style.FILL }
            for (col in 0 until cols) {
                val x = col * tile
                for (row in -1 until rows) {
                    val y = row * tile + offsetY
                    val sway = kotlin.math.sin(angleBase + col + row) * 4f * s
                    canvas.drawCircle(x + 20f * s + sway, y + 20f * s, 1.7f * s, white78)
                    canvas.drawCircle(x + 58f * s - sway, y + 48f * s, 1.2f * s, pale62)
                    canvas.drawCircle(x + 35f * s + sway * 0.5f, y + 68f * s, 1.4f * s, white70)
                }
            }
        }
        return out
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        android.graphics.Color.argb(
            alpha.coerceIn(0, 255),
            android.graphics.Color.red(color),
            android.graphics.Color.green(color),
            android.graphics.Color.blue(color)
        )

    /**
     * يبني صورة السماء + الطقس في إطار واحد (للتوافق مع أي استدعاء قديم/معاينات).
     */
    fun renderHeroBackdrop(
        nowSeconds: Int,
        weatherCode: Int? = null,
        sunriseHour: Double = 6.0,
        sunsetHour: Double = 18.0,
        widthPx: Int = 360,
        heightPx: Int = 260,
        skyTimes: Map<String, Double>? = null
    ): Bitmap {
        val base = renderSkyBase(
            nowSeconds = nowSeconds,
            sunriseHour = sunriseHour,
            sunsetHour = sunsetHour,
            widthPx = widthPx,
            heightPx = heightPx,
            skyTimes = skyTimes
        )
        val frames = renderWeatherFrames(
            weatherCode = weatherCode,
            nowSeconds = nowSeconds,
            sunriseHour = sunriseHour,
            sunsetHour = sunsetHour,
            widthPx = widthPx,
            heightPx = heightPx,
            skyTimes = skyTimes
        ) ?: return base
        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        canvas.drawBitmap(frames.first(), 0f, 0f, null)
        frames.forEach { it.recycle() }
        return out
    }

    /**
     * حساب لون النص الأكثر تبايناً تلقائياً وفق معادلة WCAG 2.1 / Material Design 3
     * (السطوع النسبي الخطّي — وليس قيم sRGB الخام).
     */
    fun contrastingTextColorArgb(
        bgArgb: Int,
        lightArgb: Int = 0xFFFFFFFF.toInt(),
        darkArgb: Int = 0xFF0B1220.toInt()
    ): Int {
        val bgLum = com.karrar.amsakiah.ui.theme.wcagRelativeLuminance(
            android.graphics.Color.red(bgArgb),
            android.graphics.Color.green(bgArgb),
            android.graphics.Color.blue(bgArgb)
        )
        val lightLum = com.karrar.amsakiah.ui.theme.wcagRelativeLuminance(
            android.graphics.Color.red(lightArgb),
            android.graphics.Color.green(lightArgb),
            android.graphics.Color.blue(lightArgb)
        )
        val darkLum = com.karrar.amsakiah.ui.theme.wcagRelativeLuminance(
            android.graphics.Color.red(darkArgb),
            android.graphics.Color.green(darkArgb),
            android.graphics.Color.blue(darkArgb)
        )
        val lightRatio = com.karrar.amsakiah.ui.theme.wcagContrastRatio(lightLum, bgLum)
        val darkRatio = com.karrar.amsakiah.ui.theme.wcagContrastRatio(darkLum, bgLum)
        return if (darkRatio >= lightRatio) darkArgb else lightArgb
    }

    /**
     * رسم مسار الشمس الجيبي مع نقاط وأوقات الصلوات الظاهرة والقمر الواقعي المضيء (مثل الصورة الأولى).
     * الشمس والقمر يُرسمان بنفس دالتي القوس والطور ([drawSunGlyph]/[drawMoonGlyph])
     * والطور الفلكي الحقيقي [moonPhase] الموحّد مع التطبيق.
     */
    fun sunMoonArcBitmap(
        nowSeconds: Int,
        sunriseHour: Double,
        sunsetHour: Double,
        moonPhase: Double,
        entries: List<com.Nightjar.amsakkarrar.notifications.PrayerEntry> = emptyList(),
        widthPx: Int = 520,
        heightPx: Int = 150,
        isDarkInk: Boolean = false,
        primaryArgb: Int = if (isDarkInk) 0xFF0B1220.toInt() else 0xFFF8FAFC.toInt(),
        accentArgb: Int = if (isDarkInk) 0xFF422400.toInt() else 0xFFFFD700.toInt(),
        southernHemisphere: Boolean = false
    ): Bitmap {
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val wF = widthPx.toFloat()
        val hF = heightPx.toFloat()
        val horizonY = hF * 0.56f

        // 1) مسار نظيف بدون خط مستقيم أفقي (حسب طلب المستخدم)
        val nightBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkInk) 0x180B1220 else 0x16000000
        }
        canvas.drawRect(0f, horizonY, wF, hF, nightBg)

        // 2) المنحنى الجيبي لمسار الشمس والصلوات (مسافة واضحة تفصله عن القمر يمينًا)
        val nowHour = nowSeconds / 3600.0
        val dayLen = (sunsetHour - sunriseHour).coerceAtLeast(1.0)
        val dayFrac = ((nowHour - sunriseHour) / dayLen).coerceIn(0.0, 1.0).toFloat()
        val arcLeft = wF * 0.05f
        val arcSpan = wF * 0.69f
        val arcAmp = hF * 0.35f

        val inactivePath = Path()
        val activePath = Path()
        val steps = 60
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = arcLeft + t * arcSpan
            val wave = kotlin.math.cos((t - 0.5f) * 1.45f * kotlin.math.PI).toFloat()
            val y = horizonY - wave * arcAmp
            if (i == 0) inactivePath.moveTo(x, y) else inactivePath.lineTo(x, y)
            if (t >= 0.16f && t <= 0.84f) {
                if (activePath.isEmpty) activePath.moveTo(x, y) else activePath.lineTo(x, y)
            }
        }
        canvas.drawPath(
            inactivePath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = if (isDarkInk) 0x4D0B1220 else 0x55FFFFFF
            }
        )
        canvas.drawPath(
            activePath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4.8f
                strokeCap = Paint.Cap.ROUND
                color = if (isDarkInk) 0xFF8A5200.toInt() else 0xFFFFC107.toInt()
            }
        )

        // خط أفق خفيف جداً يبرز موقع الشمس والقمر فوق الأفق أو تحته
        canvas.drawLine(
            0f, horizonY, wF, horizonY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDarkInk) 0x330B1220 else 0x28FFFFFF
                strokeWidth = 1.5f
            }
        )

        // نقاط وأوقات الصلوات على المنحنى (حسب ضبط الإعدادات وألوان الحبر المتباينة)
        val shown = entries.take(6)
        if (shown.isNotEmpty()) {
            val shadowColor = if (isDarkInk) 0x66FFFFFF else 0xCC000000.toInt()
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryArgb
                textSize = hF * 0.11f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                setShadowLayer(if (isDarkInk) 3f else 4f, 0f, 1f, shadowColor)
            }
            val nextLabelPaint = Paint(labelPaint).apply {
                color = accentArgb
            }
            shown.forEachIndexed { idx, entry ->
                val t = if (shown.size == 1) 0.5f else idx.toFloat() / (shown.size - 1).toFloat()
                val x = arcLeft + wF * 0.02f + t * (arcSpan - wF * 0.04f)
                val wave = kotlin.math.cos((t - 0.5f) * 1.45f * kotlin.math.PI).toFloat()
                val y = horizonY - wave * arcAmp
                val dotColor = if (entry.isNext) accentArgb else primaryArgb
                canvas.drawCircle(x, y, if (entry.isNext) 5.8f else 4.0f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor })
                val shortTime = entry.time.replace(" صباحاً", "").replace(" مساءً", "").replace(" ص", "").replace(" م", "")
                val textY = if (y < horizonY) y - 10f else y + hF * 0.15f
                canvas.drawText(shortTime, x, textY.coerceIn(15f, hF - 4f), if (entry.isNext) nextLabelPaint else labelPaint)
            }
        }

        // الشمس الواضحة المتوهّجة — نفس رسم القوس الموحّد (SunGlyph)
        val sunT = 0.16f + dayFrac * (0.84f - 0.16f)
        val sunX = arcLeft + sunT * arcSpan
        val sunWave = kotlin.math.cos((sunT - 0.5f) * 1.45f * kotlin.math.PI).toFloat()
        val sunY = horizonY - sunWave * arcAmp
        val sunR = (hF * 0.088f).coerceIn(10f, 16f)
        drawSunGlyph(canvas, sunX, sunY, sunR)

        // 3) القمر الواقعي الواضح ثلاثي الأبعاد (Earthshine أزرق + بحار القمر + حافة مضيئة جليّة)
        val moonR = hF * 0.27f
        val moonCx = wF - moonR - 14f
        val moonCy = hF * 0.45f
        drawMoonGlyph(canvas, moonCx, moonCy, moonR, moonPhase, southernHemisphere)

        return out
    }

    // ========================================================================
    //  أيقونات الشمس والقمر الموحّدة (نسخ بصرية مطابقة لـ SunGlyph / MoonPhaseIcon)
    // ========================================================================

    /** صورة شمس شفافة الخلفية للأيقونة بجانب اسم الشهر — نفس رسم SunGlyph في القوس. */
    fun sunGlyphBitmap(sizePx: Int): Bitmap {
        val size = sizePx.coerceAtLeast(8)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val c = size / 2f
        drawSunGlyph(canvas, c, c, size * 0.27f)
        return out
    }

    /** صورة قمر شفافة الخلفية بطوره الفلكي الحقيقي — نفس رسم MoonPhaseIcon في القوس. */
    fun moonGlyphBitmap(
        phase: Double,
        sizePx: Int,
        southernHemisphere: Boolean = false
    ): Bitmap {
        val size = sizePx.coerceAtLeast(8)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val c = size / 2f
        drawMoonGlyph(canvas, c, c, size * 0.42f, phase, southernHemisphere)
        return out
    }

    /** الشمس: هالتها الثلاثية + 16 شعاعًا متبادل الطول + قرص متدرّج (مطابق لـ drawRealisticSun). */
    private fun drawSunGlyph(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val sr = radius
        val scale = sr / 15f
        canvas.drawCircle(cx, cy, sr * 2.8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x18FFA500 })
        canvas.drawCircle(cx, cy, sr * 1.9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x38FFB703 })
        canvas.drawCircle(cx, cy, sr * 1.35f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FDBA74 })

        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        for (deg in 0 until 360 step 22) {
            val rad = deg * kotlin.math.PI / 180.0
            val isLong = deg % 45 == 0
            val dx = kotlin.math.sin(rad).toFloat()
            val dy = kotlin.math.cos(rad).toFloat()
            val startMul = 1.15f
            val endMul = if (isLong) 1.62f else 1.38f
            rayPaint.strokeWidth = (if (isLong) 1.6f else 1.1f) * scale
            rayPaint.color = if (isLong) 0xD9FDE047.toInt() else 0x99FBBF24.toInt()
            canvas.drawLine(
                cx + dx * sr * startMul,
                cy - dy * sr * startMul,
                cx + dx * sr * endMul,
                cy - dy * sr * endMul,
                rayPaint
            )
        }

        val diskR = sr * 0.88f
        canvas.drawCircle(
            cx,
            cy,
            diskR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx - sr * 0.25f, cy - sr * 0.25f, diskR,
                    intArrayOf(0xFFFFFFFF.toInt(), 0xFFFEF9C3.toInt(), 0xFFFDE047.toInt(), 0xFFF59E0B.toInt(), 0xFFEA580C.toInt()),
                    floatArrayOf(0f, 0.25f, 0.55f, 0.80f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
    }

    /**
     * القمر: ضوء أرضي + بحار وفوهات + جزء مضاء بحد ظل ناعم (مطابق لرسم MoonPhaseIcon).
     * يعتمد على [phase] الفلكي 0..1 بدل اليوم الهجري.
     */
    private fun drawMoonGlyph(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        phase: Double,
        southernHemisphere: Boolean
    ) {
        val r = radius
        if (r <= 0.5f) return
        val geom = com.karrar.amsakiah.core.astronomy.moonGeometry(phase, 1f)
        val k = geom.illuminationRatio

        canvas.save()
        if (southernHemisphere) canvas.scale(-1f, 1f, cx, cy)

        // الهالة — مضبوطة قرب القرص (1.55r) حتى تُقرأ استدارة القمر بوضوح
        canvas.drawCircle(
            cx, cy, r * 1.55f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, r * 1.55f,
                    intArrayOf(0x30DCE6FA, 0x168EA8D8, 0x064A6494, 0x00000000),
                    floatArrayOf(0f, 0.50f, 0.80f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        val fullSphere = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(fullSphere)

        // الجانب المظلم (Earthshine)
        val darkCenterX = cx + (if (geom.isWaxing) -r * 0.12f else r * 0.12f)
        canvas.drawCircle(
            cx, cy, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    darkCenterX, cy - r * 0.12f, r * 1.15f,
                    intArrayOf(0xFF394D7A.toInt(), 0xFF2B3C67.toInt(), 0xFF202F54.toInt(), 0xFF172240.toInt()),
                    floatArrayOf(0f, 0.55f, 0.85f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        drawMoonMariaCanvas(canvas, cx, cy, r, dark = true)

        if (!geom.isNewMoon) {
            val baseRx = max(r * 0.004f, geom.rx * r)
            val litPath = buildMoonLitPath(cx, cy, r, baseRx, geom.isWaxing, geom.isFullMoon, k)
            val litShift = if (geom.isWaxing) r * 0.25f else -r * 0.25f
            canvas.drawPath(
                litPath,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx + litShift, cy - r * 0.15f, r * 1.35f,
                        intArrayOf(0xFFFFFDF4.toInt(), 0xFFF0F0EB.toInt(), 0xFFD8DCE4.toInt(), 0xFFB8BFCB.toInt(), 0xFF9AA5BA.toInt()),
                        floatArrayOf(0f, 0.40f, 0.72f, 0.92f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )
            canvas.save()
            canvas.clipPath(litPath)
            drawMoonMariaCanvas(canvas, cx, cy, r, dark = false)
            canvas.restore()

            // تدرّج حد الظل الناعم (Feathered Terminator)
            if (!geom.isFullMoon) {
                val factors = floatArrayOf(0.18f, 0.12f, 0.06f)
                val alphas = floatArrayOf(0.16f, 0.24f, 0.30f)
                for (i in factors.indices) {
                    val delta = r * factors[i]
                    val softRx = max(r * 0.004f, baseRx + (if (k < 0.5f) delta else -delta))
                    val feather = buildMoonLitPath(cx, cy, r, softRx, geom.isWaxing, false, k)
                    val color = if (k < 0.5f) {
                        android.graphics.Color.argb((alphas[i] * 255f).toInt(), 0x28, 0x39, 0x66)
                    } else {
                        android.graphics.Color.argb((alphas[i] * 0.65f * 255f).toInt(), 0xD4, 0xD8, 0xE0)
                    }
                    canvas.drawPath(feather, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
                }
                val crescent = geom.isWaxing == (k < 0.5f)
                val termPath = Path().apply {
                    arcTo(
                        RectF(cx - baseRx, cy - r, cx + baseRx, cy + r),
                        90f,
                        if (crescent) -180f else 180f,
                        true
                    )
                }
                canvas.drawPath(
                    termPath,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = max(1.5f, r * 0.11f)
                        color = android.graphics.Color.argb((0.28f * 255f).toInt(), 0x31, 0x44, 0x72)
                    }
                )
            }
        }

        // التعتيم الحافي ثلاثي الأبعاد
        canvas.drawCircle(
            cx, cy, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, r,
                    intArrayOf(0x000D1528, 0x000D1528, 0x280D1528, 0x66080E1E),
                    floatArrayOf(0f, 0.76f, 0.92f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.restore()

        // حافة دائرية محددة + رشقة ضوء على الطرف المضيء (مطابق لـ MoonPhaseIcon):
        // يُقرأ القرص كدائرة قمر حقيقية بحافة مرسومة، والإضاءة تلمع من جهة الشمس.
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, r * 0.025f)
            color = 0x2EE8F0FF
        }
        canvas.drawCircle(cx, cy, r, rimPaint)
        if (!geom.isNewMoon) {
            val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(1.2f, r * 0.05f)
                strokeCap = Paint.Cap.ROUND
                color = 0x59FFF3D6.toInt()
            }
            val discRect = RectF(cx - r, cy - r, cx + r, cy + r)
            canvas.drawArc(discRect, if (geom.isWaxing) -90f else 90f, 180f, false, litPaint)
        }
        canvas.restore()
    }

    private fun buildMoonLitPath(
        cx: Float,
        cy: Float,
        r: Float,
        rx: Float,
        isWaxing: Boolean,
        isFullMoon: Boolean,
        k: Float
    ): Path = Path().apply {
        if (isFullMoon) {
            addCircle(cx, cy, r, Path.Direction.CW)
            return@apply
        }
        moveTo(cx, cy - r)
        arcTo(RectF(cx - r, cy - r, cx + r, cy + r), 270f, if (isWaxing) 180f else -180f, false)
        val crescent = isWaxing == (k < 0.5f)
        arcTo(RectF(cx - rx, cy - r, cx + rx, cy + r), 90f, if (crescent) -180f else 180f, false)
        close()
    }

    private fun drawMoonMariaCanvas(canvas: Canvas, cx: Float, cy: Float, r: Float, dark: Boolean) {
        val maria = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0x32111D3B else 0x3D6E7687
        }
        val deep = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0x260C152E else 0x30586173
        }
        val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0x10B0C4DE else 0x46FFFFFF
        }
        canvas.drawOval(RectF(cx - r * 0.68f, cy - r * 0.34f, cx - r * 0.06f, cy + r * 0.38f), maria)
        canvas.drawCircle(cx - r * 0.20f, cy - r * 0.32f, r * 0.28f, deep)
        canvas.drawOval(RectF(cx + r * 0.02f, cy - r * 0.44f, cx + r * 0.44f, cy - r * 0.08f), deep)
        canvas.drawOval(RectF(cx + r * 0.14f, cy - r * 0.12f, cx + r * 0.60f, cy + r * 0.28f), maria)
        canvas.drawOval(RectF(cx + r * 0.56f, cy - r * 0.26f, cx + r * 0.78f, cy - r * 0.02f), deep)
        canvas.drawCircle(cx + r * 0.48f, cy + r * 0.22f, r * 0.20f, maria)
        canvas.drawCircle(cx + r * 0.20f, cy + r * 0.30f, r * 0.18f, deep)
        canvas.drawCircle(cx - r * 0.22f, cy + r * 0.28f, r * 0.22f, maria)

        val tychoX = cx - r * 0.08f
        val tychoY = cy + r * 0.58f
        if (!dark) {
            val ray = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33FFFFFF
                strokeWidth = max(0.6f, r * 0.018f)
            }
            for (rayDeg in intArrayOf(22, 65, 118, 155, 210, 268, 320)) {
                val rad = rayDeg * kotlin.math.PI / 180.0
                canvas.drawLine(
                    tychoX, tychoY,
                    tychoX + r * 0.46f * kotlin.math.cos(rad).toFloat(),
                    tychoY + r * 0.46f * kotlin.math.sin(rad).toFloat(),
                    ray
                )
            }
        }
        canvas.drawCircle(tychoX, tychoY, r * 0.08f, deep)
        canvas.drawCircle(tychoX, tychoY, r * 0.036f, highlight)
        canvas.drawCircle(cx - r * 0.20f, cy + r * 0.05f, r * 0.075f, deep)
        canvas.drawCircle(cx - r * 0.20f, cy + r * 0.05f, r * 0.032f, highlight)
        canvas.drawCircle(cx - r * 0.44f, cy + r * 0.12f, r * 0.055f, deep)
        canvas.drawCircle(cx - r * 0.44f, cy + r * 0.12f, r * 0.025f, highlight)
    }
}
