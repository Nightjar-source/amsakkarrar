package com.karrar.amsakiah.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * أيقونات أوقات الصلاة العشر — مشاهد فلكية مرسومة يدويًا في الكود (24×24):
 * خطوط الأشعة والأفق بستروك دائري الأطراف + أقراص/أهلّة/نجوم بتعبئة صلبة،
 * بأسلوب موحّد وناعم يطابق ملفات `res/drawable/ic_prayer_*.xml` حرفيًا
 * (تُصدَّر آليًا عبر `assets/scripts/export_svgs.py`).
 */
internal object PrayerGlyphs {
    private data class GlyphPath(
        val data: String,
        val evenOdd: Boolean = false,
        /** سماكة الخط إن كان المسار خطًا (null = تعبئة صلبة). */
        val stroke: Float? = null
    )

    private fun build(name: String, paths: List<GlyphPath>): ImageVector =
        ImageVector.Builder(
            name = "PrayerGlyph.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            paths.forEach { p ->
                val fill = if (p.stroke == null) SolidColor(Color.Black) else null
                val stroke = p.stroke?.let { SolidColor(Color.Black) }
                addPath(
                    pathData = addPathNodes(p.data),
                    pathFillType = if (p.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
                    fill = fill,
                    stroke = stroke,
                    strokeLineWidth = p.stroke ?: 0f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
        }.build()

    /** هلال الفجر الأول قبل الإمساك. */
    private val imsak: ImageVector by lazy {
        build("imsak", listOf(
            GlyphPath("M5.4,3.2 Q5.4,5.4 7.6,5.4 Q5.4,5.4 5.4,7.6 Q5.4,5.4 3.2,5.4 Q5.4,5.4 5.4,3.2Z"),
            GlyphPath("M9.9,1.75 Q9.9,3 11.15,3 Q9.9,3 9.9,4.25 Q9.9,3 8.65,3 Q9.9,3 9.9,1.75Z"),
            GlyphPath("M3.15,11.6a0.75,0.75 0 1,0 1.5,0a0.75,0.75 0 1,0 -1.5,0Z"),
            GlyphPath("M19.1,10.6A4.7,4.7 0 1,1 13.7,3.1A4.25,4.25 0 0,0 19.1,10.6Z"),
            GlyphPath("M2.4,20.4L21.6,20.4", stroke = 1.8f),
            GlyphPath("M6.2,17.4L10.2,17.4", stroke = 1.4f)
        ))
    }
    /** شمس الفجر نصف المشرقة فوق الأفق. */
    private val fajr: ImageVector by lazy {
        build("fajr", listOf(
            GlyphPath("M6.44,16.64L4.32,15.52 M8.66,14.26L7.39,12.22 M12,13.3L12,10.9 M15.34,14.26L16.61,12.22 M17.56,16.64L19.68,15.52", stroke = 1.7f),
            GlyphPath("M6.7,19.6A5.3,5.3 0 0,1 17.3,19.6Z"),
            GlyphPath("M2.4,19.6L21.6,19.6", stroke = 1.8f),
            GlyphPath("M5.2,3.2 Q5.2,5.2 7.2,5.2 Q5.2,5.2 5.2,7.2 Q5.2,5.2 3.2,5.2 Q5.2,5.2 5.2,3.2Z")
        ))
    }
    /** الشمس كاملة مرتفعة بعد الشروق. */
    private val isfar: ImageVector by lazy {
        build("isfar", listOf(
            GlyphPath("M17.8,11.2L20,11.2 M16.1,15.3L17.66,16.86 M12,17L12,19.2 M7.9,15.3L6.34,16.86 M6.2,11.2L4,11.2 M7.9,7.1L6.34,5.54 M12,5.4L12,3.2 M16.1,7.1L17.66,5.54", stroke = 1.6f),
            GlyphPath("M8,11.2a4,4 0 1,0 8,0a4,4 0 1,0 -8,0Z"),
            GlyphPath("M2.4,20.4L21.6,20.4", stroke = 1.8f)
        ))
    }
    /** شروق الشمس مع سهم صاعد. */
    private val sunrise: ImageVector by lazy {
        build("sunrise", listOf(
            GlyphPath("M12,7.4L12,3.2", stroke = 1.7f),
            GlyphPath("M8.9,6.3L12,3.2L15.1,6.3", stroke = 1.7f),
            GlyphPath("M6.38,16.98L4.39,16.05 M8.44,14.52L7.18,12.72 M15.56,14.52L16.82,12.72 M17.62,16.98L19.61,16.05", stroke = 1.6f),
            GlyphPath("M7,19.6A5,5 0 0,1 17,19.6Z"),
            GlyphPath("M2.4,19.6L21.6,19.6", stroke = 1.8f)
        ))
    }
    /** شمس الظهيرة في كبد السماء. */
    private val dhuhr: ImageVector by lazy {
        build("dhuhr", listOf(
            GlyphPath("M18.1,10.6L20.3,10.6 M16.31,14.91L17.87,16.47 M12,16.7L12,18.9 M7.69,14.91L6.13,16.47 M5.9,10.6L3.7,10.6 M7.69,6.29L6.13,4.73 M12,4.5L12,2.3 M16.31,6.29L17.87,4.73", stroke = 1.6f),
            GlyphPath("M7.7,10.6a4.3,4.3 0 1,0 8.6,0a4.3,4.3 0 1,0 -8.6,0Z"),
            GlyphPath("M2.4,20.6L21.6,20.6", stroke = 1.8f)
        ))
    }
    /** شمس العصر المائلة وظلّها الممتد. */
    private val asr: ImageVector by lazy {
        build("asr", listOf(
            GlyphPath("M20.8,10.4L22.8,10.4 M19.22,14.22L20.63,15.63 M15.4,15.8L15.4,17.8 M11.58,14.22L10.17,15.63 M10,10.4L8,10.4 M11.58,6.58L10.17,5.17 M15.4,5L15.4,3 M19.22,6.58L20.63,5.17", stroke = 1.5f),
            GlyphPath("M11.7,10.4a3.7,3.7 0 1,0 7.4,0a3.7,3.7 0 1,0 -7.4,0Z"),
            GlyphPath("M2.4,19.8L21.6,19.8", stroke = 1.8f),
            GlyphPath("M3.2,22.0L17.4,22.0", stroke = 1.4f)
        ))
    }
    /** غروب الشمس مع سهم هابط. */
    private val sunset: ImageVector by lazy {
        build("sunset", listOf(
            GlyphPath("M12,3.2L12,7.4", stroke = 1.7f),
            GlyphPath("M8.9,4.3L12,7.4L15.1,4.3", stroke = 1.7f),
            GlyphPath("M6.38,16.98L4.39,16.05 M8.44,14.52L7.18,12.72 M15.56,14.52L16.82,12.72 M17.62,16.98L19.61,16.05", stroke = 1.6f),
            GlyphPath("M7,19.6A5,5 0 0,1 17,19.6Z"),
            GlyphPath("M2.4,19.6L21.6,19.6", stroke = 1.8f)
        ))
    }
    /** المغرب: شمس تلامس الأفق وهلال ونجمة. */
    private val maghrib: ImageVector by lazy {
        build("maghrib", listOf(
            GlyphPath("M8.6,7.4A3.1,3.1 0 1,1 5.5,2.7A2.8,2.8 0 0,0 8.6,7.4Z"),
            GlyphPath("M10.9,1.2 Q10.9,2.7 12.4,2.7 Q10.9,2.7 10.9,4.2 Q10.9,2.7 9.4,2.7 Q10.9,2.7 10.9,1.2Z"),
            GlyphPath("M7.11,16.5L5.28,15.27 M9.23,14.59L8.2,12.65 M14.77,14.59L15.8,12.65 M16.89,16.5L18.72,15.27", stroke = 1.5f),
            GlyphPath("M7.2,19.8A4.8,4.8 0 0,1 16.8,19.8Z"),
            GlyphPath("M2.4,19.8L21.6,19.8", stroke = 1.8f)
        ))
    }
    /** العشاء: هلال ونجوم الليل. */
    private val isha: ImageVector by lazy {
        build("isha", listOf(
            GlyphPath("M19.2,13.1A5.8,5.8 0 1,1 12.4,5.0A5.35,5.35 0 0,0 19.2,13.1Z"),
            GlyphPath("M4.7,1.9 Q4.7,4.4 7.2,4.4 Q4.7,4.4 4.7,6.9 Q4.7,4.4 2.2,4.4 Q4.7,4.4 4.7,1.9Z"),
            GlyphPath("M8.2,12.7 Q8.2,14.2 9.7,14.2 Q8.2,14.2 8.2,15.7 Q8.2,14.2 6.7,14.2 Q8.2,14.2 8.2,12.7Z"),
            GlyphPath("M18.8,16.6 Q18.8,18.2 20.4,18.2 Q18.8,18.2 18.8,19.8 Q18.8,18.2 17.2,18.2 Q18.8,18.2 18.8,16.6Z"),
            GlyphPath("M3.2,11.2a0.8,0.8 0 1,0 1.6,0a0.8,0.8 0 1,0 -1.6,0Z"),
            GlyphPath("M19.55,5.6a0.85,0.85 0 1,0 1.7,0a0.85,0.85 0 1,0 -1.7,0Z")
        ))
    }
    /** منتصف الليل: ساعة وعقارب ونجوم. */
    private val midnight: ImageVector by lazy {
        build("midnight", listOf(
            GlyphPath("M12,3.1a8.9,8.9 0 1,0 0.01,0Z M12,5.2a6.8,6.8 0 1,0 0.01,0Z", evenOdd = true),
            GlyphPath("M12,12L12,7.4", stroke = 1.8f),
            GlyphPath("M12,12L15.4,14.2", stroke = 1.8f),
            GlyphPath("M10.85,12a1.15,1.15 0 1,0 2.3,0a1.15,1.15 0 1,0 -2.3,0Z"),
            GlyphPath("M3.2,1.9 Q3.2,3.4 4.7,3.4 Q3.2,3.4 3.2,4.9 Q3.2,3.4 1.7,3.4 Q3.2,3.4 3.2,1.9Z"),
            GlyphPath("M20.8,1.9 Q20.8,3.4 22.3,3.4 Q20.8,3.4 20.8,4.9 Q20.8,3.4 19.3,3.4 Q20.8,3.4 20.8,1.9Z"),
            GlyphPath("M3.2,19.25 Q3.2,20.6 4.55,20.6 Q3.2,20.6 3.2,21.95 Q3.2,20.6 1.85,20.6 Q3.2,20.6 3.2,19.25Z"),
            GlyphPath("M20.8,19.25 Q20.8,20.6 22.15,20.6 Q20.8,20.6 20.8,21.95 Q20.8,20.6 19.45,20.6 Q20.8,20.6 20.8,19.25Z")
        ))
    }

    fun icon(id: String): ImageVector = when (id) {
        "imsak" -> imsak
        "fajr" -> fajr
        "isfar" -> isfar
        "sunrise" -> sunrise
        "dhuhr" -> dhuhr
        "asr" -> asr
        "sunset" -> sunset
        "maghrib" -> maghrib
        "isha" -> isha
        "midnight" -> midnight
        else -> dhuhr
    }
}
