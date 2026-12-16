package com.karrar.amsakiah.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * أيقونات شاشة «المفاتيح» — أسلوب موحّد (تعبئة صلبة 24×24، زوايا مستديرة، تفاصيل ثانوية
 * متوازنة) لكن كل أيقونة مرسومة خصيصًا لوظيفتها بدل تكرار MenuBook/Key/Calendar:
 *
 * - quran: مصحف مفتوح تحلّق فوقه نجمة.
 * - jinan: مفتاح تقليدي بحلقة وفتحة وأسنان.
 * - dailydeeds: تقويم مؤطّر تتوسّطه نجمة اليوم.
 * - duas: قلب مرفوع بأشعة تسبيح.
 * - qibla: بوصلة باتجاه الكعبة.
 * - tasbih: تفاحة مسبحة (خرزات حول حلقة + شرّابة).
 * - tasks: ورقة ملاحظة بنجمة محفورة.
 *
 * نفس المسارات مصدَّرة إلى مجلد `assets/icons/keys/` (ملفات SVG) عبر `assets/scripts/export_svgs.py`.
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

    private val quran: ImageVector by lazy {
        build("quran", listOf(
            GlyphPath("M2.00,5.60C4.60,4.70 7.60,5.00 11.20,6.60L11.20,18.90C7.60,17.30 4.60,17.10 2.00,18.10Z"),
            GlyphPath("M22.00,5.60C19.40,4.70 16.40,5.00 12.80,6.60L12.80,18.90C16.40,17.30 19.40,17.10 22.00,18.10Z"),
            GlyphPath("M12.00,1.20L12.60,2.70L14.10,3.30L12.60,3.90L12.00,5.40L11.40,3.90L9.90,3.30L11.40,2.70Z")
        ))
    }

    private val jinan: ImageVector by lazy {
        build("jinan", listOf(
            // حلقة المفتاح مع الفتحة الدائرية (EvenOdd)
            GlyphPath(
                "M3.20,7.20a4.80,4.80 0 1,0 9.60,0a4.80,4.80 0 1,0 -9.60,0Z " +
                    "M5.30,7.20a2.70,2.70 0 1,0 5.40,0a2.70,2.70 0 1,0 -5.40,0Z",
                evenOdd = true
            ),
            // الساق والأسنان
            GlyphPath("M11.10,7.20L12.90,7.20L12.90,21.30L11.10,21.30Z"),
            GlyphPath("M12.90,15.10L16.60,15.10L16.60,16.80L12.90,16.80Z"),
            GlyphPath("M12.90,18.20L15.70,18.20L15.70,19.80L12.90,19.80Z")
        ))
    }

    private val dailydeeds: ImageVector by lazy {
        build("dailydeeds", listOf(
            GlyphPath(
                "M4.00,4.60h16.00a2.00,2.00 0 0,1 2.00,2.00v13.20a2.00,2.00 0 0,1 -2.00,2.00h-16.00a2.00,2.00 0 0,1 -2.00,-2.00v-13.20a2.00,2.00 0 0,1 2.00,-2.00Z " +
                    "M4.50,9.80h15.00v9.60h-15.00Z",
                evenOdd = true
            ),
            GlyphPath("M7.00,2.40h1.70v3.20h-1.70Z"),
            GlyphPath("M15.30,2.40h1.70v3.20h-1.70Z"),
            GlyphPath("M12.00,11.00L12.90,13.20L15.20,14.10L12.90,15.00L12.00,17.20L11.10,15.00L8.80,14.10L11.10,13.20Z")
        ))
    }

    private val duas: ImageVector by lazy {
        build("duas", listOf(
            GlyphPath(
                "M12.00,21.10C6.40,17.20 2.90,14.10 2.90,9.80C2.90,6.90 5.10,4.80 7.90,4.80" +
                    "C9.70,4.80 11.20,5.80 12.00,7.40C12.80,5.80 14.30,4.80 16.10,4.80" +
                    "C18.90,4.80 21.10,6.90 21.10,9.80C21.10,14.10 17.60,17.20 12.00,21.10Z"
            ),
            GlyphPath("M12.00,0.80L12.55,2.00L13.80,2.55L12.55,3.10L12.00,4.30L11.45,3.10L10.20,2.55L11.45,2.00Z"),
            GlyphPath("M4.60,2.90L4.95,3.75L5.80,4.10L4.95,4.45L4.60,5.30L4.25,4.45L3.40,4.10L4.25,3.75Z"),
            GlyphPath("M19.40,2.90L19.75,3.75L20.60,4.10L19.75,4.45L19.40,5.30L19.05,4.45L18.20,4.10L19.05,3.75Z")
        ))
    }

    private val qibla: ImageVector by lazy {
        build("qibla", listOf(
            GlyphPath(
                "M12.00,1.80a10.20,10.20 0 1,0 0.01,0Z " +
                    "M12.00,3.70a8.30,8.30 0 1,0 0.01,0Z",
                evenOdd = true
            ),
            // إبرة البوصلة: رأس نحو القبلة (الأعلى) وذيل خفيف
            GlyphPath("M12.00,5.80L15.20,12.40L12.00,14.30L8.80,12.40Z"),
            GlyphPath("M12.00,18.60a1.35,1.35 0 1,0 0.01,0Z")
        ))
    }

    private val tasbih: ImageVector by lazy {
        fun bead(cx: Float, cy: Float, r: Float = 1.65f): GlyphPath =
            GlyphPath("M${cx - r},${cy}a${r},${r} 0 1,0 ${2 * r},0a${r},${r} 0 1,0 ${-2 * r},0Z")
        build("tasbih", listOf(
            bead(12.00f, 4.00f),
            bead(17.20f, 5.40f),
            bead(20.40f, 9.60f),
            bead(20.40f, 14.60f),
            bead(17.20f, 18.80f),
            bead(12.00f, 20.20f),
            bead(6.80f, 18.80f),
            bead(3.60f, 14.60f),
            bead(3.60f, 9.60f),
            bead(6.80f, 5.40f),
            // الشرّابة/الإمامة أسفل الحلقة
            GlyphPath("M11.20,21.60h1.60v2.20h-1.60Z"),
            GlyphPath("M10.40,23.00h3.20l-0.70,1.00h-1.80Z")
        ))
    }

    private val tasks: ImageVector by lazy {
        build("tasks", listOf(
            GlyphPath(
                // ورقة بزاوية مطوية ونجمة محفورة (EvenOdd) وسطران أسفلها
                "M5.00,2.00h9.20l5.80,5.80v13.00a1.60,1.60 0 0,1 -1.60,1.60h-13.40a1.60,1.60 0 0,1 -1.60,-1.60v-17.20a1.60,1.60 0 0,1 1.60,-1.60Z " +
                    "M12.00,8.20L13.20,11.00L16.20,11.30L13.90,13.30L14.60,16.20L12.00,14.60L9.40,16.20L10.10,13.30L7.80,11.30L10.80,11.00Z",
                evenOdd = true
            ),
            GlyphPath("M15.00,2.80l4.90,4.90h-4.90Z"),
            GlyphPath("M6.50,18.40h11.00v1.40h-11.00Z"),
            GlyphPath("M6.50,20.70h7.20v1.20h-7.20Z")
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
