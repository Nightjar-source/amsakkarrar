package com.Nightjar.amsakkarrar.widget

import android.content.Context
import android.graphics.Bitmap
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
     * شريط التقدم البيضوي (Pill) — يُرسَم كصورة، لأن `ProgressBar`/`layer-list`
     * غير موثوقَين على Samsung One UI (يظهران كـ«حبة داكنة مصمتة» بلا تدرّج
     * ولا تعبئة مرئية).
     *
     * يطابق `widgetsnotifications.html` حرفيًا:
     * - المسار (Track): شكل بيضوي كامل — مصمت `#66000000` مع إطار رفيع `#14FFFFFF`
     *   (نفس `rgba(255,255,255,0.08)` في المرجع).
     * - التعبئة (Fill): تدرّج أفقي — نهارًا `#FFE066→#FF9F1C→#E71D36` (grad-day)،
     *   وليلًا `#80A1D4→#C0D6DF→#F2F5EA` (grad-night) — بنفس الترتيب والنسب.
     * - نهاية مستديرة كاملة (نصف قطر = نصف الارتفاع) لكلٍّ من المسار والتعبئة.
     * - هالة ضوئية خفيفة خلف التعبئة (مقابل `box-shadow … 0.6` في المرجع) ولمعة
     *   علوية ثابتة داخل التعبئة (مقابل الزجاج/shimmer) — بلا أي حركة.
     *
     * @param percent قيمة 0..100 (تُقصّ دائمًا داخل المدى).
     * @param widthPx العرض بالبكسل — يُمدَّد عبر `fitXY` على `match_parent`،
     *   فيكفي رسم بنسبة عريضة دون القلق من العرض الدقيق للبطاقة.
     * @param heightPx الارتفاع بالبكسل؛ نصفه = نصف قطر الطرفين.
     */
    fun progressBitmap(
        isDay: Boolean,
        percent: Float,
        widthPx: Int,
        heightPx: Int,
        fillFromEnd: Boolean = true
    ): Bitmap {
        val w = widthPx.coerceIn(64, 2048)
        val h = heightPx.coerceIn(8, 256)
        val wF = w.toFloat()
        val hF = h.toFloat()
        val radius = hF / 2f
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // 1) المسار (Track) — مصمت داكن شبه شفاف كما في المرجع
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x66000000.toInt()
        }
        val trackPath = Path().apply {
            addRoundRect(RectF(0f, 0f, wF, hF), radius, radius, Path.Direction.CW)
        }
        canvas.drawPath(trackPath, trackPaint)

        // ظل داخلي علوي خفيف — box-shadow: inset 0 3px 8px rgba(0,0,0,0.7) في المرجع
        canvas.save()
        canvas.clipPath(trackPath)
        val insetShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, hF * 0.55f,
                intArrayOf(0x90000000.toInt(), 0x00000000),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, wF, hF, insetShadow)
        canvas.restore()

        // إطار رفيع شفاف (1px تقريبًا) فوق المسار
        val strokeWidth = max(1f, hF * 0.05f)
        val halfStroke = strokeWidth / 2f
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0x14FFFFFF.toInt()
            this.strokeWidth = strokeWidth
        }
        canvas.drawRoundRect(
            RectF(halfStroke, halfStroke, wF - halfStroke, hF - halfStroke),
            max(0f, radius - halfStroke),
            max(0f, radius - halfStroke),
            strokePaint
        )

        // 2) التعبئة (Fill) — التدرّج حسب الفترة (نهار/ليل) بنفس نسب المرجع.
        //    fillFromEnd=true هو الافتراضي لأن كل استخداماتنا داخل RTL: تبدأ
        //    التعبئة من اليمين (النهاية) وتنمو نحو اليسار، وتدرّجها يبدأ من
        //    طرفها الأيمن — فتتطابق Notification والودجت بالاتجاه نفسه تمامًا.
        val pct = (percent / 100f).coerceIn(0f, 1f)
        if (pct >= 0f) {
            // لا تدَع التعبئة تتقلص لأقل من قطر الحبة عند البداية أو نسب ضئيلة (0..8%)
            val fillW = (wF * pct).coerceAtLeast(min(hF * 0.9f, wF)).coerceAtMost(wF)
            val fillStart = if (fillFromEnd) wF - fillW else 0f
            val fillEnd = fillStart + fillW
            val fillR = min(radius, fillW / 2f)
            // تدرج شريط التقدم:
            // في النهار: تدرج الشمس الذهبي الدافئ الموحد والمتناسق مع خطوط وأرقام التطبيق والودجت
            // تدرج متصل بين درجات الذهب والكهرمان دون أي لون أحمر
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
            val glowColor = if (isDay) 0x33FFB300.toInt() else 0x3380A1D4.toInt()

            // هالة خفيفة تحيط بالتعبئة (بدل box-shadow — RemoteViews لا ترسم ظلال)
            val glowExpand = hF * 0.16f
            val glowHalf = glowExpand * 0.5f
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = glowColor
            }
            canvas.drawRoundRect(
                RectF(fillStart - glowHalf, -glowHalf, fillEnd + glowHalf, hF + glowHalf),
                fillR + glowHalf,
                fillR + glowHalf,
                glowPaint
            )

            // جسم التعبئة — تدرّج أفقي ينتهي عند نهاية التعبئة نفسها (كما في CSS)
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
            val fillPath = Path().apply {
                addRoundRect(RectF(fillStart, 0f, fillEnd, hF), fillR, fillR, Path.Direction.CW)
            }
            canvas.drawPath(fillPath, fillPaint)

            // لمعة علوية ثابتة داخل التعبئة (زجاج) — مقصوصة على شكل التعبئة
            canvas.save()
            canvas.clipPath(fillPath)
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, hF * 0.45f,
                    intArrayOf(0x4DFFFFFF.toInt(), 0x00FFFFFF),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(fillStart, 0f, fillEnd, hF * 0.45f, sheenPaint)
            canvas.restore()
        }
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
        val r = com.Nightjar.amsakkarrar.R
        val views = android.widget.RemoteViews(context.packageName, r.layout.widget_background_arc)
        val sky = renderSkyBase(
            nowSeconds = nowSeconds,
            sunriseHour = sunriseHour,
            sunsetHour = sunsetHour,
            skyTimes = skyTimes,
            blurred = blurred
        )
        views.setImageViewBitmap(r.id.arc_bg_image, sky)
        if (blurred) {
            // زجاج ضبابي: طبقة بيضاء شفافة فوق السماء المموّهة (بديل صادق لغياب blur خلف
            // الـwallpaper في RemoteViews — انظر docs/widget-blur.md).
            views.setInt(r.id.arc_frost, "setBackgroundColor", 0x33FFFFFF)
        } else {
            views.setInt(r.id.arc_frost, "setBackgroundColor", 0x00000000)
        }
        val frames = renderWeatherFrames(
            weatherCode = weatherCode,
            nowSeconds = nowSeconds,
            sunriseHour = sunriseHour,
            sunsetHour = sunsetHour,
            skyTimes = skyTimes
        )
        val frameIds = intArrayOf(r.id.arc_frame_0, r.id.arc_frame_1, r.id.arc_frame_2, r.id.arc_frame_3)
        if (frames == null) {
            views.setViewVisibility(r.id.arc_weather_flip, android.view.View.GONE)
        } else {
            views.setViewVisibility(r.id.arc_weather_flip, android.view.View.VISIBLE)
            frameIds.forEachIndexed { i, id ->
                views.setImageViewBitmap(id, frames[i % frames.size])
            }
            // سرعة التبديل حسب نوع الطقس (مطر 162ms / ثلج 1375ms / سحاب 21250ms)
            // — ViewFlipper يدير المؤقّت داخل عملية المشغّل بلا إيقاظ التطبيق.
            views.setInt(
                r.id.arc_weather_flip,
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
        val isCloudy = weatherCode in 1..48
        val isRain = (weatherCode in 51..67) || (weatherCode in 80..82) || weatherCode >= 95
        val isSnow = (weatherCode in 71..77) || weatherCode == 85 || weatherCode == 86
        if (!isCloudy && !isRain && !isSnow) return null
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
        if (weatherCode == null) return 650L
        val isRain = (weatherCode in 51..67) || (weatherCode in 80..82) || weatherCode >= 95
        val isSnow = (weatherCode in 71..77) || weatherCode == 85 || weatherCode == 86
        return when {
            isRain -> 162L
            isSnow -> 1375L
            weatherCode in 1..48 -> 21250L
            else -> 650L
        }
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
     * حساب لون النص الأكثر تبايناً تلقائياً (WCAG / Material 3) فوق لون الخلفية المعطى.
     */
    fun contrastingTextColorArgb(
        bgArgb: Int,
        lightArgb: Int = 0xFFFFFFFF.toInt(),
        darkArgb: Int = 0xFF0F172A.toInt()
    ): Int {
        val r = android.graphics.Color.red(bgArgb) / 255.0
        val g = android.graphics.Color.green(bgArgb) / 255.0
        val b = android.graphics.Color.blue(bgArgb) / 255.0
        val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return if (lum > 0.42) darkArgb else lightArgb
    }

    /**
     * رسم مسار الشمس الجيبي مع نقاط وأوقات الصلوات الظاهرة والقمر الواقعي المضيء (مثل الصورة الأولى).
     */
    fun sunMoonArcBitmap(
        nowSeconds: Int,
        sunriseHour: Double,
        sunsetHour: Double,
        hijriDay: Int,
        entries: List<com.Nightjar.amsakkarrar.notifications.PrayerEntry> = emptyList(),
        widthPx: Int = 520,
        heightPx: Int = 150
    ): Bitmap {
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val wF = widthPx.toFloat()
        val hF = heightPx.toFloat()
        val horizonY = hF * 0.56f

        // 1) مسار نظيف بدون خط مستقيم أفقي (حسب طلب المستخدم)
        val nightBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x16000000 }
        canvas.drawRect(0f, horizonY, wF, hF, nightBg)

        // 2) المنحنى الجيبي لمسار الشمس والصلوات
        val nowHour = nowSeconds / 3600.0
        val dayLen = (sunsetHour - sunriseHour).coerceAtLeast(1.0)
        val dayFrac = ((nowHour - sunriseHour) / dayLen).coerceIn(0.0, 1.0).toFloat()

        val inactivePath = Path()
        val activePath = Path()
        val steps = 60
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = wF * 0.05f + t * wF * 0.74f
            val wave = kotlin.math.cos((t - 0.5f) * 1.45f * kotlin.math.PI).toFloat()
            val y = horizonY - wave * (hF * 0.36f)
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
                color = 0x44FFFFFF
            }
        )
        canvas.drawPath(
            activePath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4.5f
                strokeCap = Paint.Cap.ROUND
                color = 0xFFFFC107.toInt()
            }
        )

        // نقاط وأوقات الصلوات على المنحنى (حسب ضبط الإعدادات)
        val shown = entries.take(6)
        if (shown.isNotEmpty()) {
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF8FAFC.toInt()
                textSize = hF * 0.11f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            val nextLabelPaint = Paint(labelPaint).apply {
                color = 0xFFFFD700.toInt()
            }
            shown.forEachIndexed { idx, entry ->
                val t = if (shown.size == 1) 0.5f else idx.toFloat() / (shown.size - 1).toFloat()
                val x = wF * 0.07f + t * wF * 0.70f
                val wave = kotlin.math.cos((t - 0.5f) * 1.45f * kotlin.math.PI).toFloat()
                val y = horizonY - wave * (hF * 0.36f)
                val dotColor = if (entry.isNext) 0xFFFFD700.toInt() else 0xCCF8FAFC.toInt()
                canvas.drawCircle(x, y, if (entry.isNext) 5.5f else 3.8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor })
                val shortTime = entry.time.replace(" صباحاً", "").replace(" مساءً", "").replace(" ص", "").replace(" م", "")
                val textY = if (y < horizonY) y - 10f else y + hF * 0.14f
                canvas.drawText(shortTime, x, textY.coerceIn(14f, hF - 4f), if (entry.isNext) nextLabelPaint else labelPaint)
            }
        }

        // نقطة الشمس المتوهجة على المسار
        val sunT = 0.16f + dayFrac * (0.84f - 0.16f)
        val sunX = wF * 0.05f + sunT * wF * 0.74f
        val sunWave = kotlin.math.cos((sunT - 0.5f) * 1.45f * kotlin.math.PI).toFloat()
        val sunY = horizonY - sunWave * (hF * 0.36f)
        canvas.drawCircle(sunX, sunY, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44FFD54F })
        canvas.drawCircle(sunX, sunY, 7.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFCA28.toInt() })

        // 3) القمر الواقعي ثلاثي الأبعاد (Earthshine أزرق + بحار القمر + حد ظل ناعم متدرّج)
        val moonR = hF * 0.25f
        val moonCx = wF - moonR - 12f
        val moonCy = hF * 0.44f
        val geom = com.karrar.amsakiah.core.astronomy.moonGeometry(hijriDay, 1f)
        val k = geom.illuminationRatio

        // هالة خارجية ناعمة
        canvas.drawCircle(
            moonCx,
            moonCy,
            moonR * 1.55f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    moonCx, moonCy, moonR * 1.55f,
                    intArrayOf(0x30DCE6FA, 0x00000000),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        val moonClip = Path().apply { addCircle(moonCx, moonCy, moonR, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(moonClip)

        // الجانب المظلم بضياء الأرض الأزرق الداكن
        canvas.drawCircle(
            moonCx,
            moonCy,
            moonR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    moonCx, moonCy - moonR * 0.12f, moonR * 1.15f,
                    intArrayOf(0xFF394D7A.toInt(), 0xFF283966.toInt(), 0xFF172240.toInt()),
                    floatArrayOf(0f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        // بحار على الجانب المظلم
        val darkMariaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x30111D3B }
        canvas.drawOval(RectF(moonCx - moonR * 0.65f, moonCy - moonR * 0.30f, moonCx - moonR * 0.05f, moonCy + moonR * 0.38f), darkMariaPaint)
        canvas.drawCircle(moonCx + moonR * 0.18f, moonCy - moonR * 0.18f, moonR * 0.25f, darkMariaPaint)

        if (!geom.isNewMoon) {
            val rx = geom.rx * moonR
            val litPath = Path().apply {
                val outer = RectF(moonCx - moonR, moonCy - moonR, moonCx + moonR, moonCy + moonR)
                val inner = RectF(moonCx - rx, moonCy - moonR, moonCx + rx, moonCy + moonR)
                if (geom.isFullMoon) {
                    addCircle(moonCx, moonCy, moonR, Path.Direction.CW)
                } else {
                    addArc(outer, 270f, if (geom.isWaxing) 180f else -180f)
                    val crescent = geom.isWaxing == (k < 0.5f)
                    arcTo(inner, 90f, if (crescent) -180f else 180f)
                    close()
                }
            }
            val litShift = if (geom.isWaxing) moonR * 0.24f else -moonR * 0.24f
            canvas.drawPath(
                litPath,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        moonCx + litShift, moonCy - moonR * 0.15f, moonR * 1.35f,
                        intArrayOf(0xFFF6F5EE.toInt(), 0xFFD9DCE2.toInt(), 0xFF9EA6B8.toInt()),
                        floatArrayOf(0f, 0.58f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )
            // البحار القمرية في الجزء المضاء فقط
            canvas.save()
            canvas.clipPath(litPath)
            val litMariaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x3A687285 }
            canvas.drawCircle(moonCx + moonR * 0.24f, moonCy - moonR * 0.18f, moonR * 0.24f, litMariaPaint)
            canvas.drawCircle(moonCx - moonR * 0.18f, moonCy + moonR * 0.28f, moonR * 0.20f, litMariaPaint)
            canvas.drawCircle(moonCx + moonR * 0.48f, moonCy + moonR * 0.15f, moonR * 0.16f, litMariaPaint)
            canvas.restore()

            // تدرج حد الظل الناعم
            if (!geom.isFullMoon) {
                val crescent = geom.isWaxing == (k < 0.5f)
                val termPath = Path().apply {
                    addArc(RectF(moonCx - rx, moonCy - moonR, moonCx + rx, moonCy + moonR), 90f, if (crescent) -180f else 180f)
                }
                canvas.drawPath(
                    termPath,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = max(2f, moonR * 0.14f)
                        color = 0x3D2B3C67
                    }
                )
            }
        }

        // تعتيم حافة الكرة ثلاثي الأبعاد
        canvas.drawCircle(
            moonCx,
            moonCy,
            moonR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    moonCx, moonCy, moonR,
                    intArrayOf(0x00000000, 0x00000000, 0x55080E1E),
                    floatArrayOf(0f, 0.78f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.restore()

        return out
    }
}
