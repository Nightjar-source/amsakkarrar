package com.karrar.amsakiah.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * أيقونات «مفاتيح الجنان» — أيقونة مخصّصة لكل باب/قيمة/شهر تظهر في رؤوس
 * الأبواب والفصول والأقسام داخل [com.karrar.amsakiah.ui.screens.JinanScreen].
 *
 * كلها مرسومة بالكود بنفس أسلوب [KeyGlyphs] (24×24، تعبئة صلبة متوازنة)
 * وتُختار بحسب كلمات العنوان: زيارة (مرقد وقبة) · دعاء/مناجاة (قلب وأشعة) ·
 * صلاة/تعقيب (مسبحة) · ليلة/مصباح (فانوس) · رمضان (هلال وفانوس) ·
 * شوال/عيد (نجمة احتفال) · محرم/عاشوراء (دمعة) · رجب/شعبان/جمادى/ربيع/صفر
 * (أهلّة ونجوم متمايزة) · غير ذلك (مفتاح مزخرف).
 */
internal object JinanGlyphs {

    private fun glyph(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(
            name = "JinanGlyph.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            paths.forEach { data ->
                addPath(
                    pathData = addPathNodes(data),
                    fill = SolidColor(Color.Black)
                )
            }
        }.build()

    /** قبة مرقد/ضريح — للزيارات. */
    private val shrine: ImageVector by lazy {
        glyph(
            "shrine",
            "M3.20,20.40h17.60v1.80h-17.60Z",
            "M5.20,12.20h13.60v8.20h-13.60Z",
            "M12.00,3.40c3.80,0 6.40,3.10 6.40,8.40h-12.80c0,-5.30 2.60,-8.40 6.40,-8.40Z",
            "M11.30,1.20h1.40v2.40h-1.40Z",
            "M12.00,13.60a1.70,1.70 0 1,0 0.01,0Z"
        )
    }

    /** قلب مرفوع بأشعة — للأدعية والمناجاة. */
    private val dua: ImageVector by lazy {
        glyph(
            "dua",
            "M12.00,21.00C6.60,17.30 3.30,14.30 3.30,10.30C3.30,7.50 5.40,5.50 8.10,5.50C9.80,5.50 11.20,6.50 12.00,8.00C12.80,6.50 14.20,5.50 15.90,5.50C18.60,5.50 20.70,7.50 20.70,10.30C20.70,14.30 17.40,17.30 12.00,21.00Z",
            "M12.00,0.70L12.55,1.90L13.80,2.45L12.55,3.00L12.00,4.20L11.45,3.00L10.20,2.45L11.45,1.90Z",
            "M4.10,2.60L4.50,3.50L5.40,3.90L4.50,4.30L4.10,5.20L3.70,4.30L2.80,3.90L3.70,3.50Z",
            "M19.90,2.60L20.30,3.50L21.20,3.90L20.30,4.30L19.90,5.20L19.50,4.30L18.60,3.90L19.50,3.50Z"
        )
    }

    /** مسبحة — للصلاة والتسبيح. */
    private val tasbih: ImageVector by lazy {
        glyph(
            "tasbih",
            "M12.00,2.60a2.00,2.00 0 1,0 0.01,0Z",
            "M18.20,4.90a1.85,1.85 0 1,0 0.01,0Z",
            "M21.50,10.30a1.85,1.85 0 1,0 0.01,0Z",
            "M20.10,16.90a1.85,1.85 0 1,0 0.01,0Z",
            "M15.20,20.80a1.85,1.85 0 1,0 0.01,0Z",
            "M8.80,20.80a1.85,1.85 0 1,0 0.01,0Z",
            "M3.90,16.90a1.85,1.85 0 1,0 0.01,0Z",
            "M2.50,10.30a1.85,1.85 0 1,0 0.01,0Z",
            "M5.80,4.90a1.85,1.85 0 1,0 0.01,0Z",
            "M11.20,21.40h1.60v2.00h-1.60Z",
            "M10.40,22.90h3.20l-0.70,0.90h-1.80Z"
        )
    }

    /** هلال ونجمة — لشهر رمضان. */
    private val ramadan: ImageVector by lazy {
        glyph(
            "ramadan",
            "M13.80,2.60a9.40,9.40 0 1,0 0,18.80a7.60,7.60 0 1,1 0,-18.80Z",
            "M17.60,5.20L18.50,7.40L20.80,7.70L19.10,9.20L19.60,11.50L17.60,10.20L15.60,11.50L16.10,9.20L14.40,7.70L16.70,7.40Z"
        )
    }

    /** فانوس — لليالي القدر وليلة الجمعة والمصباح. */
    private val lantern: ImageVector by lazy {
        glyph(
            "lantern",
            "M10.30,1.20h3.40v1.60h-3.40Z",
            "M11.20,2.80h1.60v1.40h-1.60Z",
            "M8.20,4.20h7.60l1.60,2.60h-10.80Z",
            "M7.20,6.80h9.60v12.20h-9.60Z",
            "M10.20,7.80a1.80,1.80 0 1,0 0.01,0Z",
            "M8.20,19.00h7.60l1.60,2.40h-10.80Z",
            "M10.30,21.40h3.40v1.50h-3.40Z"
        )
    }

    /** دمعة — لمحرم وعاشوراء وواقعة الطف. */
    private val tear: ImageVector by lazy {
        glyph(
            "tear",
            "M12.00,2.00C15.20,7.20 18.40,10.80 18.40,15.20C18.40,18.80 15.50,21.80 12.00,21.80C8.50,21.80 5.60,18.80 5.60,15.20C5.60,10.80 8.80,7.20 12.00,2.00Z",
            "M9.20,14.60C9.20,12.80 10.40,11.30 12.00,9.60C11.20,12.20 10.60,14.20 10.80,16.60C10.20,16.20 9.20,15.40 9.20,14.60Z"
        )
    }

    /** نجمة احتفال مشعّة — لشوال والأعياد. */
    private val eid: ImageVector by lazy {
        glyph(
            "eid",
            "M12.00,1.80L14.10,7.10L19.80,7.50L15.50,11.10L16.90,16.60L12.00,13.60L7.10,16.60L8.50,11.10L4.20,7.50L9.90,7.10Z",
            "M12.00,18.20a1.20,1.20 0 1,0 0.01,0Z",
            "M6.20,18.80a0.90,0.90 0 1,0 0.01,0Z",
            "M17.80,18.80a0.90,0.90 0 1,0 0.01,0Z"
        )
    }

    /** هلال بأشعّة — لشهر رجب. */
    private val rajab: ImageVector by lazy {
        glyph(
            "rajab",
            "M13.00,3.40a8.80,8.80 0 1,0 0,17.20a7.00,7.00 0 1,1 0,-17.20Z",
            "M18.60,4.00h1.40v9.00h-1.40Z",
            "M17.40,7.30h3.80v1.30h-3.80Z",
            "M17.60,12.00h3.40v1.30h-3.40Z",
            "M19.20,0.80a0.90,0.90 0 1,0 0.01,0Z"
        )
    }

    /** هلال بثلاث لآلئ — لشعبان. */
    private val shaban: ImageVector by lazy {
        glyph(
            "shaban",
            "M12.60,3.20a8.80,8.80 0 1,0 0,17.60a7.00,7.00 0 1,1 0,-17.60Z",
            "M18.40,3.40a1.30,1.30 0 1,0 0.01,0Z",
            "M20.80,8.20a1.30,1.30 0 1,0 0.01,0Z",
            "M18.20,13.20a1.30,1.30 0 1,0 0.01,0Z"
        )
    }

    /** هلال وقبة صفراء — لصفر. */
    private val safar: ImageVector by lazy {
        glyph(
            "safar",
            "M12.40,3.60a8.60,8.60 0 1,0 0,16.80a6.80,6.80 0 1,1 0,-16.80Z",
            "M15.60,9.20h5.60l-2.80,5.80Z",
            "M18.40,2.60a1.00,1.00 0 1,0 0.01,0Z",
            "M20.60,6.60a0.80,0.80 0 1,0 0.01,0Z"
        )
    }

    /** زهرة ربيعية — لربيع الأول والآخر. */
    private val rabi: ImageVector by lazy {
        glyph(
            "rabi",
            "M12.00,10.20a4.20,4.20 0 1,0 0.01,0Z",
            "M12.00,1.80C14.20,5.20 14.20,8.20 12.00,11.00C9.80,8.20 9.80,5.20 12.00,1.80Z",
            "M12.00,22.20C9.80,18.80 9.80,15.80 12.00,13.00C14.20,15.80 14.20,18.80 12.00,22.20Z",
            "M1.80,12.00C5.20,9.80 8.20,9.80 11.00,12.00C8.20,14.20 5.20,14.20 1.80,12.00Z",
            "M22.20,12.00C18.80,14.20 15.80,14.20 13.00,12.00C15.80,9.80 18.80,9.80 22.20,12.00Z"
        )
    }

    /** بلّورة ثلجية — لجمادى الأولى والآخرة. */
    private val jumada: ImageVector by lazy {
        glyph(
            "jumada",
            "M11.20,1.80h1.60v20.40h-1.60Z",
            "M2.10,6.90l0.80,-1.40l18.00,10.40l-0.80,1.40Z",
            "M21.10,6.90l-0.80,-1.40l-18.00,10.40l0.80,1.40Z",
            "M8.60,4.20L12.00,1.20L15.40,4.20L12.00,5.60Z",
            "M8.60,19.80L12.00,22.80L15.40,19.80L12.00,18.40Z"
        )
    }

    /** كعبة مشرّفة — لذي الحجة. */
    private val dhuAlHijjah: ImageVector by lazy {
        glyph(
            "dhuAlHijjah",
            "M6.00,7.20h12.00v13.60h-12.00Z",
            "M7.00,8.20h10.00v2.40h-10.00Z",
            "M10.60,11.60h2.80v9.20h-2.80Z",
            "M4.40,20.80h15.20v1.60h-15.20Z",
            "M17.60,2.20a1.50,1.50 0 1,0 0.01,0Z",
            "M20.00,5.40a1.00,1.00 0 1,0 0.01,0Z"
        )
    }

    /** هلال وخيمة — لذي القعدة. */
    private val dhuAlQidah: ImageVector by lazy {
        glyph(
            "dhuAlQidah",
            "M11.60,3.20a8.40,8.40 0 1,0 0,16.80a6.60,6.60 0 1,1 0,-16.80Z",
            "M13.60,14.60L19.60,8.20L21.60,20.80H15.60Z",
            "M17.60,12.40L19.20,17.20L16.20,17.20Z"
        )
    }

    /** هلال بأشعّة — للأشهر الأخرى. */
    private val month: ImageVector by lazy {
        glyph(
            "month",
            "M13.20,3.20a9.00,9.00 0 1,0 0,17.60a7.20,7.20 0 1,1 0,-17.60Z",
            "M18.40,2.40L19.00,3.90L20.50,4.50L19.00,5.10L18.40,6.60L17.80,5.10L16.30,4.50L17.80,3.90Z",
            "M19.20,8.20L19.60,9.20L20.60,9.60L19.60,10.00L19.20,11.00L18.80,10.00L17.80,9.60L18.80,9.20Z"
        )
    }

    /** مفتاح مزخرف — للأبواب العامة. */
    private val key: ImageVector by lazy {
        glyph(
            "key",
            "M3.60,7.20a4.60,4.60 0 1,0 9.20,0a4.60,4.60 0 1,0 -9.20,0Z",
            "M11.40,7.20h1.80v14.00h-1.80Z",
            "M13.20,15.20h3.80v1.70h-3.80Z",
            "M13.20,18.40h3.00v1.70h-3.00Z",
            "M7.20,7.20a1.40,1.40 0 1,0 2.80,0a1.40,1.40 0 1,0 -2.80,0Z"
        )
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
