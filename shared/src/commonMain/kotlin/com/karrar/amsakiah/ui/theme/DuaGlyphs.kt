package com.karrar.amsakiah.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * أيقونات الأدعية والزيارات والمناجاة — أيقونة مخصّصة لكل عنصر.
 *
 * الأسلوب موحّد (24×24 تعبئة صلبة) لكن الشكل الأساسي يتبع وظيفة الدعاء
 * (زيارة = مرقد/قبة، مناجاة = هلال ونجوم، صحيفة سجادية = مصحف، تعقيب/صباح = شمس،
 * عوذة/حرز = درع، دعاء مهدوي = هلال وشعاع، دعاء عام = قلب)، ثم تُضاف لمعة/نقاط
 * زخرفية بموضع مشتق من معرّف العنصر نفسه فيختلف شكل كل بطاقة عن أختها ولو تشابه العنوان.
 * المرسوم مأخوذ من `assets/icons/duas/categories.json`.
 */
object DuaGlyphs {

    private data class GlyphPath(val data: String, val evenOdd: Boolean = false)

    private const val HEART =
        "M12.00,21.10C6.40,17.20 2.90,14.10 2.90,9.80C2.90,6.90 5.10,4.80 7.90,4.80" +
            "C9.70,4.80 11.20,5.80 12.00,7.40C12.80,5.80 14.30,4.80 16.10,4.80" +
            "C18.90,4.80 21.10,6.90 21.10,9.80C21.10,14.10 17.60,17.20 12.00,21.10Z"
    private const val CRESCENT =
        "M18.80,10.74A4.40,4.40 0 1,1 14.36,3.88A4.10,4.10 0 0,0 18.80,10.74Z"
    private const val STAR_4 =
        "M12.00,0.80L12.55,2.00L13.80,2.55L12.55,3.10L12.00,4.30L11.45,3.10L10.20,2.55L11.45,2.00Z"
    private const val SHRINE =
        // قبة وضريح مع باب محفور
        "M5.20,20.80h13.60v1.40h-13.60Z " +
            "M12.00,3.20C8.40,4.40 6.20,7.40 6.20,10.60L17.80,10.60C17.80,7.40 15.60,4.40 12.00,3.20Z " +
            "M6.60,12.00h10.80v8.20h-10.80Z " +
            "M10.40,13.80h1.20v4.40h-1.20Z"
    private const val BOOK =
        "M2.00,5.60C4.60,4.70 7.60,5.00 11.20,6.60L11.20,18.90C7.60,17.30 4.60,17.10 2.00,18.10Z " +
            "M22.00,5.60C19.40,4.70 16.40,5.00 12.80,6.60L12.80,18.90C16.40,17.30 19.40,17.10 22.00,18.10Z"
    private const val SUN =
        "M8.00,8.80a4.00,4.00 0 1,0 8.00,0a4.00,4.00 0 1,0 -8.00,0Z " +
            "M12.50,3.30L11.50,3.30L11.78,0.80L12.22,0.80Z M16.24,5.26L15.54,4.56L17.50,2.98L17.82,3.30Z " +
            "M17.50,9.30L17.50,8.30L20.00,8.58L20.00,9.03Z M15.54,13.04L16.24,12.34L17.82,14.30L17.50,14.62Z " +
            "M11.50,14.30L12.50,14.30L12.22,16.80L11.78,16.80Z M7.76,12.34L8.46,13.04L6.50,14.62L6.18,14.30Z " +
            "M6.50,8.30L6.50,9.30L4.00,9.03L4.00,8.58Z M8.46,4.56L7.76,5.26L6.18,3.30L6.50,2.98Z " +
            "M2.00,19.40h20.00v1.10h-20.00Z"
    private const val SHIELD =
        "M12.00,2.00L20.20,4.80V11.40C20.20,16.20 16.80,19.80 12.00,21.80" +
            "C7.20,19.80 3.80,16.20 3.80,11.40V4.80Z " +
            "M12.00,5.20L17.80,7.20V11.40C17.80,14.80 15.50,17.30 12.00,18.80" +
            "C8.50,17.30 6.20,14.80 6.20,11.40V7.20Z"
    private const val LANTERN =
        "M10.00,2.00L14.00,2.00L15.00,6.00L9.00,6.00Z " +
            "M8.00,7.00L16.00,7.00L18.00,17.00L6.00,17.00Z " +
            "M9.00,18.00L15.00,18.00L14.00,22.00L10.00,22.00Z"

    private fun buildIcon(item: com.karrar.amsakiah.core.data.ShiaDuaItem): ImageVector {
        val category = item.category
        val title = item.title
        val isZiyara = category.contains("زيار") || title.contains("زيار")
        val isMunajat = title.contains("مناجاة") || category.contains("مناجاة")
        val isSahifa = category.contains("الصحيفة")
        val isMorning = category.contains("تعقيبات") || title.contains("الصباح") || title.contains("العهد")
        val isShield = category.contains("أذكار") || category.contains("عوذة") || title.contains("عوذة") || title.contains("حرز")
        val isMahdawi = category.contains("المهدي") || title.contains("الحجة") || title.contains("الغيبة")
        val isMonth = title.contains("شهر") || title.contains("رمضان") || category.contains("الأشهر")

        val base: List<GlyphPath> = when {
            isZiyara -> listOf(GlyphPath(SHRINE))
            isSahifa -> listOf(GlyphPath(BOOK))
            isMorning -> listOf(GlyphPath(SUN))
            isShield -> listOf(GlyphPath(SHIELD))
            isMonth -> listOf(GlyphPath(LANTERN))
            isMahdawi -> listOf(GlyphPath(CRESCENT), GlyphPath(starAt(16.6f, 5.2f, 0.62f)))
            isMunajat -> listOf(GlyphPath(CRESCENT), GlyphPath(starAt(17.4f, 5.6f, 0.60f)), GlyphPath(starAt(5.2f, 15.4f, 0.42f)))
            else -> listOf(GlyphPath(HEART))
        }

        // بصمة العنصر: نقاط زخرفية تحيط بالشكل بمواضع محسوبة من المعرّف — تميّز كل دعاء.
        val hash = item.id.fold(17) { acc, c -> acc * 31 + c.code }
        val count = 1 + (hash and 0x7fffffff) % 3
        val accents = buildList {
            for (i in 0 until count) {
                val angle = ((hash ushr (3 * i)) and 0xFF) / 256f * 6.283f
                val cx = 12f + kotlin.math.cos(angle) * 9.2f
                val cy = 12f + kotlin.math.sin(angle) * 9.2f
                val r = 0.55f + (i * 0.15f)
                add(GlyphPath(dotAt(cx, cy, r)))
            }
        }
        // طية قلب/درع فارغة عبر EvenOdd عند الحاجة ليظهر الشكل مفرّغًا داخليًا؟
        // نُبقي التعبئة الصلبة لأسلوب موحّد مع بقية أيقونات التطبيق.
        return ImageVector.Builder(
            name = "DuaGlyph.${item.id}",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            (base + accents).forEach { p ->
                addPath(
                    pathData = addPathNodes(p.data),
                    pathFillType = if (p.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
                    fill = SolidColor(Color.Black)
                )
            }
        }.build()
    }

    private fun dotAt(cx: Float, cy: Float, r: Float): String =
        "M${fmt(cx)},${fmt(cy - r)}a${fmt(r)},${fmt(r)} 0 1,0 0,${fmt(2 * r)}" +
            "a${fmt(r)},${fmt(r)} 0 1,0 0,${fmt(-2 * r)}Z"

    private fun starAt(cx: Float, cy: Float, scale: Float): String =
        "M${fmt(cx)},${fmt(cy - 2.2f * scale)}" +
            "L${fmt(cx + 0.6f * scale)},${fmt(cy - 0.6f * scale)}" +
            "L${fmt(cx + 2.2f * scale)},${fmt(cy)}" +
            "L${fmt(cx + 0.6f * scale)},${fmt(cy + 0.6f * scale)}" +
            "L${fmt(cx)},${fmt(cy + 2.2f * scale)}" +
            "L${fmt(cx - 0.6f * scale)},${fmt(cy + 0.6f * scale)}" +
            "L${fmt(cx - 2.2f * scale)},${fmt(cy)}" +
            "L${fmt(cx - 0.6f * scale)},${fmt(cy - 0.6f * scale)}Z"

    private fun fmt(v: Float): String {
        val rounded = kotlin.math.round(v * 100f) / 100f
        return rounded.toString()
    }

    /** كاش للأيقونات المولّدة — تتكرر إعادة التركيب لنفس العنصر. */
    private val cache = HashMap<String, ImageVector>()

    fun iconFor(item: com.karrar.amsakiah.core.data.ShiaDuaItem): ImageVector =
        cache.getOrPut(item.id) { buildIcon(item) }
}
