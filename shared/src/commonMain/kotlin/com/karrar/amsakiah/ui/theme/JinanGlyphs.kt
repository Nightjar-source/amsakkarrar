package com.karrar.amsakiah.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * أيقونات «مفاتيح الجنان» — أيقونة مخصّصة لكل باب/قيمة/شهر تظهر في رؤوس
 * الأبواب والفصول والأقسام داخل [com.karrar.amsakiah.ui.screens.JinanScreen].
 *
 * كلها مرسومة يدويًا بالكود بنفس أسلوب [KeyGlyphs] (24×24، تعبئة صلبة متوازنة
 * مع `evenOdd` للفجوات الداخلية) وتُختار بحسب كلمات العنوان: زيارة (مرقد وقبة) ·
 * دعاء/مناجاة (قلب وأشعة) · صلاة/تعقيب (مسبحة) · ليلة/مصباح (فانوس) ·
 * رمضان (هلال ونجوم) · شوال/عيد (نجمة احتفال) · محرم/عاشوراء (دمعة) ·
 * رجب/شعبان/جمادى/ربيع/صفر (أهلّة ونجوم متمايزة) · غير ذلك (مفتاح مزخرف).
 *
 * مصدَّرة إلى `assets/icons/jinan/` (SVG) عبر `assets/scripts/export_svgs.py`.
 */
internal object JinanGlyphs {
    private data class GlyphPath(val data: String, val evenOdd: Boolean = false)

    private fun build(name: String, paths: List<GlyphPath>): ImageVector =
        ImageVector.Builder(
            name = "JinanGlyph.$name",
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

    /** قبة مرقد/ضريح بباب مقوّس ونوافذ وزخرفة — للزيارات. */
    private val shrine: ImageVector by lazy {
        build("shrine", listOf(
            GlyphPath("M5.0,11.8 H19.0 V20.6 H5.0 Z M10.2,20.6 V17.2 A1.8,1.8 0 0 1 13.8,17.2 V20.6 Z M7.2,15.6 V14.0 A0.7,0.7 0 0 1 8.6,14.0 V15.6 Z M15.4,15.6 V14.0 A0.7,0.7 0 0 1 16.8,14.0 V15.6 Z", evenOdd = true),
            GlyphPath("M5.2,11.8 C5.2,7.6 8.0,4.8 12.0,4.8 C16.0,4.8 18.8,7.6 18.8,11.8 Z"),
            GlyphPath("M12,0.3 Q12,2.2 13.9,2.2 Q12,2.2 12,4.1 Q12,2.2 10.1,2.2 Q12,2.2 12,0.3Z"),
            GlyphPath("M3.4,20.4 H20.6 A1.0,1.0 0 0 1 21.6,21.4 V21.9 A1.0,1.0 0 0 1 20.6,22.9 H3.4 A1.0,1.0 0 0 1 2.4,21.9 V21.4 A1.0,1.0 0 0 1 3.4,20.4 Z"),
        ))
    }
    /** قلب مرفوع بأشعّة — للأدعية والمناجاة. */
    private val dua: ImageVector by lazy {
        build("dua", listOf(
            GlyphPath("M12.0,20.9 C7.1,17.5 3.2,14.3 3.2,9.9 C3.2,7.0 5.4,5.0 8.1,5.0 C9.9,5.0 11.3,6.0 12.0,7.5 C12.7,6.0 14.1,5.0 15.9,5.0 C18.6,5.0 20.8,7.0 20.8,9.9 C20.8,14.3 16.9,17.5 12.0,20.9 Z"),
            GlyphPath("M12,0.6 Q12,2.8 14.2,2.8 Q12,2.8 12,5 Q12,2.8 9.8,2.8 Q12,2.8 12,0.6Z"),
            GlyphPath("M4.6,2.15 Q4.6,3.5 5.95,3.5 Q4.6,3.5 4.6,4.85 Q4.6,3.5 3.25,3.5 Q4.6,3.5 4.6,2.15Z"),
            GlyphPath("M19.4,2.15 Q19.4,3.5 20.75,3.5 Q19.4,3.5 19.4,4.85 Q19.4,3.5 18.05,3.5 Q19.4,3.5 19.4,2.15Z"),
        ))
    }
    /** مسبحة بخيط حلقي وخرزات وإمامة — للصلاة والتسبيح. */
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
            GlyphPath("M12.0,18.8 C13.4,20.2 13.4,21.8 12,22.4 C10.6,21.8 10.6,20.2 12,18.8 Z"),
        ))
    }
    /** هلال ونجمتان — لشهر رمضان. */
    private val ramadan: ImageVector by lazy {
        build("ramadan", listOf(
            GlyphPath("M13.4,2.9a9.1,9.1 0 1,0 0,18.2a7.4,7.4 0 1,1 0,-18.2Z"),
            GlyphPath("M17.8,3.6 Q17.8,6.6 20.8,6.6 Q17.8,6.6 17.8,9.6 Q17.8,6.6 14.8,6.6 Q17.8,6.6 17.8,3.6Z"),
            GlyphPath("M20.2,10.9 Q20.2,12.4 21.7,12.4 Q20.2,12.4 20.2,13.9 Q20.2,12.4 18.7,12.4 Q20.2,12.4 20.2,10.9Z"),
            GlyphPath("M15.15,12a0.85,0.85 0 1,0 1.7,0a0.85,0.85 0 1,0 -1.7,0Z"),
        ))
    }
    /** فانوس بنافذة ماسية وحلقات — لليالي المباركة. */
    private val lantern: ImageVector by lazy {
        build("lantern", listOf(
            GlyphPath("M12.0,0.7a1.3,1.3 0 1,0 0.01,0Z M12.0,1.25a0.75,0.75 0 1,0 0.01,0Z", evenOdd = true),
            GlyphPath("M8.7,4.2 H15.3 L16.8,6.6 H7.2 Z"),
            GlyphPath("M7.2,6.6 H16.8 L17.6,17.4 H6.4 Z M12.0,8.8 L14.6,12.0 L12.0,15.2 L9.4,12.0 Z", evenOdd = true),
            GlyphPath("M6.4,17.4 H17.6 L16.2,19.6 H7.8 Z"),
            GlyphPath("M11.2,19.8 H12.8 V21.2 H11.2 Z"),
            GlyphPath("M11.05,22.4a0.95,0.95 0 1,0 1.9,0a0.95,0.95 0 1,0 -1.9,0Z"),
        ))
    }
    /** دمعة بلمعة محفورة — لمحرم وعاشوراء وواقعة الطف. */
    private val tear: ImageVector by lazy {
        build("tear", listOf(
            GlyphPath("M12.0,2.0 C15.2,7.2 18.4,10.8 18.4,15.2 C18.4,18.8 15.5,21.8 12.0,21.8 C8.5,21.8 5.6,18.8 5.6,15.2 C5.6,10.8 8.8,7.2 12.0,2.0 Z M9.6,14.4 C9.6,12.8 10.4,11.4 11.6,10.2 C11.2,12.4 11.0,14.0 11.2,15.8 C10.5,15.5 9.6,14.9 9.6,14.4 Z", evenOdd = true),
        ))
    }
    /** نجمة احتفال مشعّة ونقاط فرح — لشوال والأعياد. */
    private val eid: ImageVector by lazy {
        build("eid", listOf(
            GlyphPath("M12,3L14.17,8.41L19.99,8.8L15.52,12.54L16.94,18.2L12,15.1L7.06,18.2L8.48,12.54L4.01,8.8L9.83,8.41Z"),
            GlyphPath("M12,18.7 Q12,20.4 13.7,20.4 Q12,20.4 12,22.1 Q12,20.4 10.3,20.4 Q12,20.4 12,18.7Z"),
            GlyphPath("M4,19.4a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
            GlyphPath("M18,19.4a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
        ))
    }
    /** هلال ونجوم متوهّجة — لشهر رجب. */
    private val rajab: ImageVector by lazy {
        build("rajab", listOf(
            GlyphPath("M12.8,3.4a8.8,8.8 0 1,0 0,17.2a7.1,7.1 0 1,1 0,-17.2Z"),
            GlyphPath("M18.4,2 Q18.4,4.4 20.8,4.4 Q18.4,4.4 18.4,6.8 Q18.4,4.4 16,4.4 Q18.4,4.4 18.4,2Z"),
            GlyphPath("M20.4,9.05 Q20.4,10.4 21.75,10.4 Q20.4,10.4 20.4,11.75 Q20.4,10.4 19.05,10.4 Q20.4,10.4 20.4,9.05Z"),
            GlyphPath("M18.6,14.8 Q18.6,16 19.8,16 Q18.6,16 18.6,17.2 Q18.6,16 17.4,16 Q18.6,16 18.6,14.8Z"),
        ))
    }
    /** هلال بثلاث لآلئ — لشعبان. */
    private val shaban: ImageVector by lazy {
        build("shaban", listOf(
            GlyphPath("M12.4,3.2a8.8,8.8 0 1,0 0,17.6a7.1,7.1 0 1,1 0,-17.6Z"),
            GlyphPath("M16.95,3.6a1.35,1.35 0 1,0 2.7,0a1.35,1.35 0 1,0 -2.7,0Z"),
            GlyphPath("M19.35,8.4a1.35,1.35 0 1,0 2.7,0a1.35,1.35 0 1,0 -2.7,0Z"),
            GlyphPath("M16.75,13.2a1.35,1.35 0 1,0 2.7,0a1.35,1.35 0 1,0 -2.7,0Z"),
        ))
    }
    /** هلال ونجمتان — لصفر. */
    private val safar: ImageVector by lazy {
        build("safar", listOf(
            GlyphPath("M12.2,3.6a8.6,8.6 0 1,0 0,16.8a6.9,6.9 0 1,1 0,-16.8Z"),
            GlyphPath("M18.6,3.4 Q18.6,6 21.2,6 Q18.6,6 18.6,8.6 Q18.6,6 16,6 Q18.6,6 18.6,3.4Z"),
            GlyphPath("M19.35,13a1.05,1.05 0 1,0 2.1,0a1.05,1.05 0 1,0 -2.1,0Z"),
            GlyphPath("M14.1,20.2a0.9,0.9 0 1,0 1.8,0a0.9,0.9 0 1,0 -1.8,0Z"),
        ))
    }
    /** زهرة ربيعية رباعية البتلات — لربيع الأول والآخر. */
    private val rabi: ImageVector by lazy {
        build("rabi", listOf(
            GlyphPath("M12.0,2.0 C14.9,5.8 14.9,8.9 12.0,12.0 C9.1,8.9 9.1,5.8 12.0,2.0 Z"),
            GlyphPath("M12.0,22.0 C9.1,18.2 9.1,15.1 12.0,12.0 C14.9,15.1 14.9,18.2 12.0,22.0 Z"),
            GlyphPath("M2.0,12.0 C5.8,9.1 8.9,9.1 12.0,12.0 C8.9,14.9 5.8,14.9 2.0,12.0 Z"),
            GlyphPath("M22.0,12.0 C18.2,14.9 15.1,14.9 12.0,12.0 C15.1,9.1 18.2,9.1 22.0,12.0 Z"),
            GlyphPath("M12.0,7.4a4.6,4.6 0 1,0 0.01,0Z M12.0,10.6a1.4,1.4 0 1,0 0.01,0Z", evenOdd = true),
        ))
    }
    /** بلّورة ثلجية سداسية — لجمادى الأولى والآخرة. */
    private val jumada: ImageVector by lazy {
        build("jumada", listOf(
            GlyphPath("M11.15,1.2 H12.85 V22.8 H11.15 Z"),
            GlyphPath("M2.6,6.2 L4.1,3.6 L21.4,20.4 L19.9,21.0 Z"),
            GlyphPath("M21.4,6.2 L19.9,3.6 L2.6,20.4 L4.1,21.0 Z"),
            GlyphPath("M8.6,4.4 L12.0,1.0 L15.4,4.4 L12.0,6.2 Z"),
            GlyphPath("M8.6,19.6 L12.0,23.0 L15.4,19.6 L12.0,17.8 Z"),
            GlyphPath("M10.3,12a1.7,1.7 0 1,0 3.4,0a1.7,1.7 0 1,0 -3.4,0Z"),
        ))
    }
    /** كعبة مشرّفة بحزام الكسوة وباب ونجوم — لذي الحجة. */
    private val dhuAlHijjah: ImageVector by lazy {
        build("dhuAlHijjah", listOf(
            GlyphPath("M5.4,8.0 H18.6 V20.4 H5.4 Z M5.4,11.0 H18.6 V12.0 H5.4 Z", evenOdd = true),
            GlyphPath("M10.5,13.6 H13.5 V19.8 H10.5 Z"),
            GlyphPath("M4.2,20.4 H19.8 V21.8 H4.2 Z"),
            GlyphPath("M18.2,0.9 Q18.2,3 20.3,3 Q18.2,3 18.2,5.1 Q18.2,3 16.1,3 Q18.2,3 18.2,0.9Z"),
            GlyphPath("M21,5.35 Q21,6.6 22.25,6.6 Q21,6.6 21,7.85 Q21,6.6 19.75,6.6 Q21,6.6 21,5.35Z"),
        ))
    }
    /** هلال وخيمة بمدخل مفتوح — لذي القعدة. */
    private val dhuAlQidah: ImageVector by lazy {
        build("dhuAlQidah", listOf(
            GlyphPath("M11.4,3.4a8.4,8.4 0 1,0 0,16.8a6.7,6.7 0 1,1 0,-16.8Z"),
            GlyphPath("M13.8,20.6 L18.9,8.2 L22.0,20.6 Z M17.4,20.6 L18.9,14.6 L20.4,20.6 Z", evenOdd = true),
            GlyphPath("M17.4,1.6 Q17.4,3.6 19.4,3.6 Q17.4,3.6 17.4,5.6 Q17.4,3.6 15.4,3.6 Q17.4,3.6 17.4,1.6Z"),
        ))
    }
    /** هلال ونجوم متلألئة — للأشهر الأخرى. */
    private val month: ImageVector by lazy {
        build("month", listOf(
            GlyphPath("M13.0,3.2a9.0,9.0 0 1,0 0,17.6a7.2,7.2 0 1,1 0,-17.6Z"),
            GlyphPath("M18.6,2.6 Q18.6,4.8 20.8,4.8 Q18.6,4.8 18.6,7 Q18.6,4.8 16.4,4.8 Q18.6,4.8 18.6,2.6Z"),
            GlyphPath("M20.4,9.8 Q20.4,11.2 21.8,11.2 Q20.4,11.2 20.4,12.6 Q20.4,11.2 19,11.2 Q20.4,11.2 20.4,9.8Z"),
            GlyphPath("M16.6,17.6a1,1 0 1,0 2,0a1,1 0 1,0 -2,0Z"),
        ))
    }
    /** مفتاح مزخرف — للأبواب العامة. */
    private val key: ImageVector by lazy {
        build("key", listOf(
            GlyphPath("M2.2,7.0a5.2,5.2 0 1,0 10.4,0a5.2,5.2 0 1,0 -10.4,0Z M4.5,7.0a2.9,2.9 0 1,0 5.8,0a2.9,2.9 0 1,0 -5.8,0Z", evenOdd = true),
            GlyphPath("M7.4,5.85 Q7.4,7 8.55,7 Q7.4,7 7.4,8.15 Q7.4,7 6.25,7 Q7.4,7 7.4,5.85Z"),
            GlyphPath("M10.9,7.0 H12.7 V21.4 A0.9,0.9 0 0 1 10.9,21.4 Z"),
            GlyphPath("M12.7,14.2 H16.2 A0.9,0.9 0 0 1 17.1,15.1 V15.6 A0.9,0.9 0 0 1 16.2,16.5 H12.7 Z"),
            GlyphPath("M12.7,18.0 H15.2 A0.9,0.9 0 0 1 16.1,18.9 V19.3 A0.9,0.9 0 0 1 15.2,20.2 H12.7 Z"),
        ))
    }

    fun icon(title: String): ImageVector = when {
        title.contains("زيارة") || title.contains("مرقد") || title.contains("ضريح") -> shrine
        title.contains("مناجاة") || title.contains("دعاء") || title.contains("أدعية") -> dua
        title.contains("صلاة") || title.contains("تسبيح") || title.contains("مسبحة") -> tasbih
        title.contains("رمضان") -> ramadan
        title.contains("شوال") || title.contains("عيد") || title.contains("فطر") || title.contains("أضحى") -> eid
        title.contains("محرم") || title.contains("عاشوراء") || title.contains("طف") || title.contains("كربلاء") -> tear
        title.contains("قدر") || title.contains("ليلة") || title.contains("مصباح") || title.contains("الجمعة") -> lantern
        title.contains("رجب") || title.contains("الأصب") -> rajab
        title.contains("شعبان") -> shaban
        title.contains("صفر") -> safar
        title.contains("ربيع") -> rabi
        title.contains("جمادى") -> jumada
        title.contains("الحجة") || title.contains("ذو الحجة") -> dhuAlHijjah
        title.contains("القعدة") || title.contains("ذو القعدة") -> dhuAlQidah
        title.contains("ذو") || title.contains("شهر") -> month
        else -> key
    }
}
