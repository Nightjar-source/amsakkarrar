package com.karrar.amsakiah.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * أيقونات شاشة «المفاتيح» — أسلوب موحّد (تعبئة صلبة 24×24، زوايا مستديرة، تفاصيل
 * ثانوية متوازنة) لكن كل أيقونة مرسومة يدويًا في الكود لوظيفتها بدل تكرار أيقونات Material:
 *
 * - quran: مصحف مفتوح بسطور محفورة ونجمة فوقه.
 * - jinan: مفتاح مزخرف بحلقة وفتحة ونجمة وأسنان.
 * - dailydeeds: تقويم تتوسطه نجمة اليوم.
 * - duas: قلب مرفوع بأشعّة تسبيح.
 * - qibla: بوصلة بحلقة وتدريجات وإبرة نحو القبلة.
 * - tasbih: مسبحة بخيط حلقي وخرزات وإمامة.
 * - tasks: ورقة ملاحظة بزاوية مطوية ونجمة وسطور.
 *
 * نفس المسارات مصدَّرة إلى `assets/icons/keys/` (SVG) عبر `assets/scripts/export_svgs.py`.
 */
internal object KeyGlyphs {
    private data class GlyphPath(val data: String, val evenOdd: Boolean = false)

    private fun build(name: String, paths: List<GlyphPath>): ImageVector =
        ImageVector.Builder(
            name = "KeyGlyph.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            paths.forEach { p ->
                addPath(
                    pathData = addPathNodes(p.data),
                    pathFillType = if (p.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
                    fill = SolidColor(Color.Black)
                )
            }
        }.build()

    /** مصحف مفتوح بزخرفة نجمة وخطوط صفحات. */
    private val quran: ImageVector by lazy {
        build("quran", listOf(
            GlyphPath("M2.0,5.4 C4.8,4.4 8.0,4.9 11.4,6.4 L11.4,19.1 C8.0,17.6 4.8,17.2 2.0,18.2 Z M4.2,9.0 H8.9 V10.0 H4.2 Z M4.2,11.4 H8.9 V12.4 H4.2 Z M4.2,13.8 H7.4 V14.8 H4.2 Z", evenOdd = true),
            GlyphPath("M22.0,5.4 C19.2,4.4 16.0,4.9 12.6,6.4 L12.6,19.1 C16.0,17.6 19.2,17.2 22.0,18.2 Z M15.1,9.0 H19.8 V10.0 H15.1 Z M15.1,11.4 H19.8 V12.4 H15.1 Z M16.6,13.8 H19.8 V14.8 H16.6 Z", evenOdd = true),
            GlyphPath("M12,0.8 Q12,3.2 14.4,3.2 Q12,3.2 12,5.6 Q12,3.2 9.6,3.2 Q12,3.2 12,0.8Z")
        ))
    }
    /** مفتاح مزخرف بحلقة ونجمة وفتحة وأسنان. */
    private val jinan: ImageVector by lazy {
        build("jinan", listOf(
            GlyphPath("M2.2,7.0a5.2,5.2 0 1,0 10.4,0a5.2,5.2 0 1,0 -10.4,0Z M4.5,7.0a2.9,2.9 0 1,0 5.8,0a2.9,2.9 0 1,0 -5.8,0Z", evenOdd = true),
            GlyphPath("M7.4,5.85 Q7.4,7 8.55,7 Q7.4,7 7.4,8.15 Q7.4,7 6.25,7 Q7.4,7 7.4,5.85Z"),
            GlyphPath("M10.9,7.0 H12.7 V21.4 A0.9,0.9 0 0 1 10.9,21.4 Z"),
            GlyphPath("M12.7,14.2 H16.2 A0.9,0.9 0 0 1 17.1,15.1 V15.6 A0.9,0.9 0 0 1 16.2,16.5 H12.7 Z"),
            GlyphPath("M12.7,18.0 H15.2 A0.9,0.9 0 0 1 16.1,18.9 V19.3 A0.9,0.9 0 0 1 15.2,20.2 H12.7 Z"),
            GlyphPath("M9.6,8.8 H14.0 V10.2 H9.6 Z")
        ))
    }
    /** تقويم تتوسطه نجمة اليوم. */
    private val dailydeeds: ImageVector by lazy {
        build("dailydeeds", listOf(
            GlyphPath("M5.0,3.2 H19.0 A2.4,2.4 0 0 1 21.4,5.6 V19.0 A2.4,2.4 0 0 1 19.0,21.4 H5.0 A2.4,2.4 0 0 1 2.6,19.0 V5.6 A2.4,2.4 0 0 1 5.0,3.2 Z M2.6,8.4 H21.4 V9.6 H2.6 Z", evenOdd = true),
            GlyphPath("M7.0,1.4 H8.4 A0.8,0.8 0 0 1 9.2,2.2 V4.8 H6.2 V2.2 A0.8,0.8 0 0 1 7.0,1.4 Z"),
            GlyphPath("M14.8,1.4 H16.2 A0.8,0.8 0 0 1 17.0,2.2 V4.8 H14.0 V2.2 A0.8,0.8 0 0 1 14.8,1.4 Z"),
            GlyphPath("M12,10.8 Q12,14.8 16,14.8 Q12,14.8 12,18.8 Q12,14.8 8,14.8 Q12,14.8 12,10.8Z")
        ))
    }
    /** قلب مرفوع بأشعّة تسبيح. */
    private val duas: ImageVector by lazy {
        build("duas", listOf(
            GlyphPath("M12.0,20.9 C7.1,17.5 3.2,14.3 3.2,9.9 C3.2,7.0 5.4,5.0 8.1,5.0 C9.9,5.0 11.3,6.0 12.0,7.5 C12.7,6.0 14.1,5.0 15.9,5.0 C18.6,5.0 20.8,7.0 20.8,9.9 C20.8,14.3 16.9,17.5 12.0,20.9 Z"),
            GlyphPath("M12,1.4 Q12,3.7 14.3,3.7 Q12,3.7 12,6 Q12,3.7 9.7,3.7 Q12,3.7 12,1.4Z"),
            GlyphPath("M4.2,1.9 Q4.2,3.4 5.7,3.4 Q4.2,3.4 4.2,4.9 Q4.2,3.4 2.7,3.4 Q4.2,3.4 4.2,1.9Z"),
            GlyphPath("M19.8,1.9 Q19.8,3.4 21.3,3.4 Q19.8,3.4 19.8,4.9 Q19.8,3.4 18.3,3.4 Q19.8,3.4 19.8,1.9Z")
        ))
    }
    /** بوصلة بحلقة وتدريجات وإبرة نحو القبلة. */
    private val qibla: ImageVector by lazy {
        build("qibla", listOf(
            GlyphPath("M2.4,12.0a9.6,9.6 0 1,0 19.2,0a9.6,9.6 0 1,0 -19.2,0Z M4.2,12.0a7.8,7.8 0 1,0 15.6,0a7.8,7.8 0 1,0 -15.6,0Z", evenOdd = true),
            GlyphPath("M12,1 Q12,2.5 13.5,2.5 Q12,2.5 12,4 Q12,2.5 10.5,2.5 Q12,2.5 12,1Z"),
            GlyphPath("M11.15,20.9a0.85,0.85 0 1,0 1.7,0a0.85,0.85 0 1,0 -1.7,0Z"),
            GlyphPath("M2.25,12a0.85,0.85 0 1,0 1.7,0a0.85,0.85 0 1,0 -1.7,0Z"),
            GlyphPath("M20.05,12a0.85,0.85 0 1,0 1.7,0a0.85,0.85 0 1,0 -1.7,0Z"),
            GlyphPath("M12.0,4.6 L14.8,11.0 L12.0,12.4 L9.2,11.0 Z"),
            GlyphPath("M12.0,19.4 L13.6,14.2 L12.0,12.4 L10.4,14.2 Z")
        ))
    }
    /** مسبحة بخيط حلقي وخرزات وإمامة. */
    private val tasbih: ImageVector by lazy {
        build("tasbih", listOf(
            GlyphPath("M4.6,10.8a7.4,7.4 0 1,0 14.8,0a7.4,7.4 0 1,0 -14.8,0Z M5.15,10.8a6.85,6.85 0 1,0 13.7,0a6.85,6.85 0 1,0 -13.7,0Z", evenOdd = true),
            GlyphPath("M10.55,3.2a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M15.02,4.65a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M17.78,8.45a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M17.78,13.15a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M15.02,16.95a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M10.55,18.4a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M6.08,16.95a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M3.32,13.15a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M3.32,8.45a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M6.08,4.65a1.45,1.45 0 1,0 2.9,0a1.45,1.45 0 1,0 -2.9,0Z"),
            GlyphPath("M12.0,18.8 C13.4,20.2 13.4,21.8 12,22.4 C10.6,21.8 10.6,20.2 12,18.8 Z")
        ))
    }
    /** ورقة ملاحظة بزاوية مطوية ونجمة محفورة. */
    private val tasks: ImageVector by lazy {
        build("tasks", listOf(
            GlyphPath("M5.2,2.0 H14.2 L20.8,8.6 V20.4 A1.8,1.8 0 0 1 19.0,22.2 H5.2 A1.8,1.8 0 0 1 3.4,20.4 V3.8 A1.8,1.8 0 0 1 5.2,2.0 Z M11.4,8 Q11.4,11.2 14.6,11.2 Q11.4,11.2 11.4,14.4 Q11.4,11.2 8.2,11.2 Q11.4,11.2 11.4,8Z M6.2,17.2 H17.2 V18.4 H6.2 Z M6.2,19.7 H14.2 V20.8 H6.2 Z", evenOdd = true),
            GlyphPath("M14.6,2.4 L20.4,8.2 H15.8 A1.2,1.2 0 0 1 14.6,7.0 Z")
        ))
    }

    fun icon(id: String): ImageVector = when (id) {
        "quran" -> quran
        "jinan" -> jinan
        "dailydeeds" -> dailydeeds
        "duas" -> duas
        "qibla" -> qibla
        "tasbih" -> tasbih
        "tasks" -> tasks
        else -> jinan
    }
}
