package com.Nightjar.amsakkarrar.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.karrar.amsakiah.ui.sky.WeatherIconState
import com.karrar.amsakiah.ui.sky.WeatherVisuals

/**
 * رسم أيقونة الطقس الموحّدة للودجت (RemoteViews) بنفس حالات وألوان
 * [com.karrar.amsakiah.ui.components.WeatherGlyphIcon] في التطبيق.
 *
 * المصدر الوحيد للحالة هو [WeatherVisuals.iconStateFor]؛ لذلك تظهر الشمس نهارًا
 * والقمر/الهلال ليلًا مع الغيوم/المطر/الثلج/البرق/البرد/الضباب نفسها في كل مكان.
 */
object WeatherGlyphRenderer {

    /** رسم أيقونة الطقس لحجم معيّن بالبكسل؛ يعيد null إذا لم يوجد رمز طقس. */
    fun render(code: Int?, isNight: Boolean, sizePx: Int): Bitmap? {
        if (code == null || code < 0) return null
        val size = sizePx.coerceIn(24, 256)
        val state = WeatherVisuals.iconStateFor(code, isNight)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val unit = size / 24f
        draw(canvas, state, unit)
        return bitmap
    }

    private fun draw(canvas: Canvas, state: WeatherIconState, unit: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }

        val sunColor = Color.parseColor("#FFD54A")
        val rayColor = Color.parseColor("#FFC107")
        val moonColor = Color.parseColor("#FDE68A")
        val cloudColor = if (state.isNight) Color.parseColor("#CBD5E1") else Color.parseColor("#F1F5F9")
        val cloudShade = if (state.isNight) Color.parseColor("#94A3B8") else Color.parseColor("#CBD5E1")
        val rainColor = Color.parseColor("#7DD3FC")
        val snowColor = Color.parseColor("#F8FAFC")
        val boltColor = Color.parseColor("#FDE047")
        val fogColor = Color.parseColor("#CBD5E1")

        fun p(x: Float, y: Float) = Pair(x * unit, y * unit)

        // الشمس / القمر.
        if (state.hasSun) {
            val cx = 15.5f
            val cy = 7.5f
            fill.color = sunColor
            canvas.drawCircle(cx * unit, cy * unit, 4.2f * unit, fill)
            stroke.color = rayColor
            stroke.strokeWidth = 1.1f * unit
            for (i in 0 until 8) {
                val a = Math.toRadians((i * 45).toDouble())
                val dx = kotlin.math.cos(a).toFloat()
                val dy = kotlin.math.sin(a).toFloat()
                canvas.drawLine(
                    (cx + 5.4f * dx) * unit, (cy + 5.4f * dy) * unit,
                    (cx + 7.0f * dx) * unit, (cy + 7.0f * dy) * unit,
                    stroke
                )
            }
        } else if (state.hasMoon) {
            val crescent = Path().apply {
                addOval(RectF(10.5f * unit, 3.5f * unit, 19.5f * unit, 12.5f * unit), Path.Direction.CW)
                addOval(RectF(13.0f * unit, 2.5f * unit, 21.5f * unit, 11.0f * unit), Path.Direction.CCW)
            }
            fill.color = moonColor
            canvas.drawPath(crescent, fill)
            fill.color = Color.parseColor("#E2E8F0")
            canvas.drawCircle(9.0f * unit, 5.0f * unit, 0.7f * unit, fill)
        }

        // الغيوم.
        if (state.hasCloud) {
            val shiftY = when {
                state.hasRain || state.hasSnow || state.hasHail || state.hasFog -> 0.5f
                else -> 2.5f
            }
            val shiftX = if (state.hasSun || state.hasMoon) 1.8f else 0f
            fill.color = cloudColor
            val body = RectF(
                (5.5f + shiftX) * unit, (9.5f + shiftY) * unit,
                (19.5f + shiftX) * unit, (14.7f + shiftY) * unit
            )
            canvas.drawRoundRect(body, 2.6f * unit, 2.6f * unit, fill)
            canvas.drawCircle((10.5f + shiftX) * unit, (10.0f + shiftY) * unit, 3.5f * unit, fill)
            canvas.drawCircle((14.0f + shiftX) * unit, (9.0f + shiftY) * unit, 4.2f * unit, fill)
            fill.color = cloudShade
            canvas.drawRoundRect(
                RectF(
                    (6.8f + shiftX) * unit, (13.0f + shiftY) * unit,
                    (18.3f + shiftX) * unit, (14.4f + shiftY) * unit
                ),
                0.7f * unit, 0.7f * unit, fill
            )
        }

        // الضباب.
        if (state.hasFog) {
            stroke.color = fogColor
            stroke.strokeWidth = 1.3f * unit
            val ys = floatArrayOf(16.8f, 19.0f, 21.0f)
            for ((idx, y) in ys.withIndex()) {
                val startX = if (idx % 2 == 0) 4.5f else 7.0f
                val endX = if (idx % 2 == 0) 19.5f else 17.5f
                canvas.drawLine(startX * unit, y * unit, endX * unit, y * unit, stroke)
            }
        }

        // المطر/الرذاذ.
        if (state.hasRain) {
            val heavy = state.family.name == "HEAVY_RAIN" || state.family.name == "THUNDER" || state.family.name == "HAIL"
            val drops = if (heavy) 4 else if (state.family.name == "DRIZZLE") 2 else 3
            val xs = if (heavy) floatArrayOf(7.5f, 10.5f, 13.5f, 16.5f) else floatArrayOf(8.5f, 12.5f, 16.5f)
            stroke.color = rainColor
            stroke.strokeWidth = 1.25f * unit
            for (i in 0 until drops) {
                val x = xs[i]
                val top = 16.4f + (i % 2) * 0.6f
                val bottom = if (state.family.name == "DRIZZLE") top + 1.6f else top + 3.2f
                canvas.drawLine(x * unit, top * unit, (x - 0.6f) * unit, bottom * unit, stroke)
            }
        }

        // الثلج.
        if (state.hasSnow) {
            stroke.color = snowColor
            val pts = floatArrayOf(8f, 18f, 12f, 20f, 16f, 18f)
            for (i in pts.indices step 2) {
                val cx = pts[i]
                val cy = pts[i + 1]
                stroke.strokeWidth = 1.0f * unit
                canvas.drawLine((cx - 1.2f) * unit, cy * unit, (cx + 1.2f) * unit, cy * unit, stroke)
                canvas.drawLine(cx * unit, (cy - 1.2f) * unit, cx * unit, (cy + 1.2f) * unit, stroke)
                stroke.strokeWidth = 0.8f * unit
                canvas.drawLine((cx - 0.8f) * unit, (cy - 0.8f) * unit, (cx + 0.8f) * unit, (cy + 0.8f) * unit, stroke)
                canvas.drawLine((cx - 0.8f) * unit, (cy + 0.8f) * unit, (cx + 0.8f) * unit, (cy - 0.8f) * unit, stroke)
            }
        }

        // البرق.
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
            fill.color = boltColor
            canvas.drawPath(bolt, fill)
        }

        // البرد.
        if (state.hasHail) {
            val pts = floatArrayOf(8.5f, 19.0f, 12.5f, 20.5f, 16.5f, 19.5f)
            for (i in pts.indices step 2) {
                fill.color = Color.WHITE
                canvas.drawCircle(pts[i] * unit, pts[i + 1] * unit, 1.05f * unit, fill)
                stroke.color = Color.parseColor("#93C5FD")
                stroke.strokeWidth = 0.45f * unit
                canvas.drawCircle(pts[i] * unit, pts[i + 1] * unit, 1.05f * unit, stroke)
            }
        }
    }
}
