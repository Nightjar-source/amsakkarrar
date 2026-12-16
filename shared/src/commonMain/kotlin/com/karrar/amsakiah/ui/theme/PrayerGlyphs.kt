package com.karrar.amsakiah.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * أيقونات أوقات الصلاة الواقعية — مشاهد فلكية مرسومة خصيصًا (أفق + شمس/هلال + أشعة + نجوم)
 * تطابق ملفات vector في أندرويد [res/drawable/ic_prayer_*] حرفيًا، بدل أيقونات Material
 * العامة التي كانت متشابهة وغير معبّرة (DarkMode/WbSunny/Twilight).
 */
internal object PrayerGlyphs {
    private data class GlyphPath(val data: String, val evenOdd: Boolean = false)

    private fun build(name: String, paths: List<GlyphPath>): ImageVector =
        ImageVector.Builder(
            name = "PrayerGlyph.$name",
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

    private val imsak: ImageVector by lazy {
        build("imsak", listOf(
            GlyphPath("M18.80,10.74A4.40,4.40 0 1,1 14.36,3.88A4.10,4.10 0 0,0 18.80,10.74Z"),
            GlyphPath("M5.40,3.75L5.81,4.79L6.85,5.20L5.81,5.61L5.40,6.65L4.99,5.61L3.95,5.20L4.99,4.79Z"),
            GlyphPath("M9.20,2.05L9.47,2.73L10.15,3.00L9.47,3.27L9.20,3.95L8.93,3.27L8.25,3.00L8.93,2.73Z"),
            GlyphPath("M3.80,10.80a0.60,0.60 0 1,0 1.20,0a0.60,0.60 0 1,0 -1.20,0Z"),
            GlyphPath("M2.00,17.40h20.00v1.20h-20.00Z")
        ))
    }

    private val fajr: ImageVector by lazy {
        build("fajr", listOf(
            GlyphPath("M6.80,17.40A5.20,5.20 0 0,1 17.20,17.40Z"),
            GlyphPath("M6.36,13.57L5.86,14.43L3.75,12.89L3.97,12.51ZM9.03,11.26L8.17,11.76L7.11,9.37L7.49,9.15ZM12.50,10.60L11.50,10.60L11.78,8.00L12.22,8.00ZM15.83,11.76L14.97,11.26L16.51,9.15L16.89,9.37ZM18.14,14.43L17.64,13.57L20.03,12.51L20.25,12.89Z"),
            GlyphPath("M4.40,3.60L4.74,4.46L5.60,4.80L4.74,5.14L4.40,6.00L4.06,5.14L3.20,4.80L4.06,4.46Z"),
            GlyphPath("M2.00,17.40h20.00v1.20h-20.00Z")
        ))
    }

    private val isfar: ImageVector by lazy {
        build("isfar", listOf(
            GlyphPath("M8.10,11.40a3.90,3.90 0 1,0 7.80,0a3.90,3.90 0 1,0 -7.80,0Z"),
            GlyphPath("M12.50,6.10L11.50,6.10L11.78,3.80L12.22,3.80ZM16.10,8.01L15.39,7.30L17.21,5.87L17.53,6.19ZM17.30,11.90L17.30,10.90L19.60,11.18L19.60,11.62ZM15.39,15.50L16.10,14.79L17.53,16.61L17.21,16.93ZM11.50,16.70L12.50,16.70L12.22,19.00L11.78,19.00ZM7.90,14.79L8.61,15.50L6.79,16.93L6.47,16.61ZM6.70,10.90L6.70,11.90L4.40,11.63L4.40,11.18ZM8.61,7.30L7.90,8.01L6.47,6.19L6.79,5.87Z"),
            GlyphPath("M2.00,19.40h20.00v1.10h-20.00Z")
        ))
    }

    private val sunrise: ImageVector by lazy {
        build("sunrise", listOf(
            GlyphPath("M12.00,1.40L14.60,4.00L12.65,4.00L12.65,6.60L11.35,6.60L11.35,4.00L9.40,4.00Z"),
            GlyphPath("M7.20,17.20A4.80,4.80 0 0,1 16.80,17.20Z"),
            GlyphPath("M6.25,14.58L5.91,15.52L3.75,14.44L3.90,14.01ZM8.80,11.75L7.98,12.33L6.83,10.20L7.19,9.94ZM12.50,10.90L11.50,10.90L11.78,8.50L12.22,8.50ZM16.02,12.33L15.20,11.75L16.81,9.94L17.17,10.20ZM18.09,15.52L17.75,14.58L20.10,14.01L20.25,14.44Z"),
            GlyphPath("M2.00,17.20h20.00v1.20h-20.00Z")
        ))
    }

    private val dhuhr: ImageVector by lazy {
        build("dhuhr", listOf(
            GlyphPath("M8.00,8.80a4.00,4.00 0 1,0 8.00,0a4.00,4.00 0 1,0 -8.00,0Z"),
            GlyphPath("M12.50,3.30L11.50,3.30L11.78,0.80L12.22,0.80ZM16.24,5.26L15.54,4.56L17.50,2.98L17.82,3.30ZM17.50,9.30L17.50,8.30L20.00,8.58L20.00,9.03ZM15.54,13.04L16.24,12.34L17.82,14.30L17.50,14.62ZM11.50,14.30L12.50,14.30L12.22,16.80L11.78,16.80ZM7.76,12.34L8.46,13.04L6.50,14.62L6.18,14.30ZM6.50,8.30L6.50,9.30L4.00,9.03L4.00,8.58ZM8.46,4.56L7.76,5.26L6.18,3.30L6.50,2.98Z"),
            GlyphPath("M2.00,19.40h20.00v1.10h-20.00Z")
        ))
    }

    private val asr: ImageVector by lazy {
        build("asr", listOf(
            GlyphPath("M11.70,9.40a3.50,3.50 0 1,0 7.00,0a3.50,3.50 0 1,0 -7.00,0Z"),
            GlyphPath("M15.70,4.50L14.70,4.50L14.97,2.40L15.42,2.40ZM19.02,6.29L18.31,5.58L19.99,4.29L20.31,4.61ZM20.10,9.90L20.10,8.90L22.20,9.18L22.20,9.62ZM18.31,13.22L19.02,12.51L20.31,14.19L19.99,14.51ZM14.70,14.30L15.70,14.30L15.42,16.40L14.97,16.40ZM11.38,12.51L12.09,13.22L10.41,14.51L10.09,14.19ZM10.30,8.90L10.30,9.90L8.20,9.62L8.20,9.18ZM12.09,5.58L11.38,6.29L10.09,4.61L10.41,4.29Z"),
            GlyphPath("M2.00,18.00h20.00v1.20h-20.00Z"),
            GlyphPath("M2.40,19.60L17.40,19.60L19.80,20.60L3.40,20.80Z")
        ))
    }

    private val sunset: ImageVector by lazy {
        build("sunset", listOf(
            GlyphPath("M12.00,6.80L9.40,4.20L11.35,4.20L11.35,1.60L12.65,1.60L12.65,4.20L14.60,4.20Z"),
            GlyphPath("M7.20,17.20A4.80,4.80 0 0,1 16.80,17.20Z"),
            GlyphPath("M6.25,14.58L5.91,15.52L3.75,14.44L3.90,14.01ZM8.80,11.75L7.98,12.33L6.83,10.20L7.19,9.94ZM12.50,10.90L11.50,10.90L11.78,8.50L12.22,8.50ZM16.02,12.33L15.20,11.75L16.81,9.94L17.17,10.20ZM18.09,15.52L17.75,14.58L20.10,14.01L20.25,14.44Z"),
            GlyphPath("M2.00,17.20h20.00v1.20h-20.00Z")
        ))
    }

    private val maghrib: ImageVector by lazy {
        build("maghrib", listOf(
            GlyphPath("M7.93,6.81A2.90,2.90 0 1,1 5.02,2.53A2.60,2.60 0 0,0 7.93,6.81Z"),
            GlyphPath("M9.80,2.15L10.04,2.76L10.65,3.00L10.04,3.24L9.80,3.85L9.56,3.24L8.95,3.00L9.56,2.76Z"),
            GlyphPath("M7.00,18.00A5.00,5.00 0 0,1 17.00,18.00Z"),
            GlyphPath("M6.79,14.42L6.29,15.28L5.31,14.39L5.53,14.01ZM9.28,12.29L8.42,12.79L8.01,11.53L8.39,11.31ZM12.50,11.70L11.50,11.70L11.78,10.40L12.22,10.40ZM15.58,12.79L14.72,12.29L15.61,11.31L15.99,11.53ZM17.71,15.28L17.21,14.42L18.47,14.01L18.69,14.39Z"),
            GlyphPath("M2.00,18.00h20.00v1.20h-20.00Z")
        ))
    }

    private val isha: ImageVector by lazy {
        build("isha", listOf(
            GlyphPath("M19.26,13.22A5.70,5.70 0 1,1 12.58,5.14A5.30,5.30 0 0,0 19.26,13.22Z"),
            GlyphPath("M4.60,3.90L5.02,4.98L6.10,5.40L5.02,5.82L4.60,6.90L4.18,5.82L3.10,5.40L4.18,4.98Z"),
            GlyphPath("M7.60,13.50L7.91,14.29L8.70,14.60L7.91,14.91L7.60,15.70L7.29,14.91L6.50,14.60L7.29,14.29Z"),
            GlyphPath("M19.20,16.85L19.52,17.68L20.35,18.00L19.52,18.32L19.20,19.15L18.88,18.32L18.05,18.00L18.88,17.68Z"),
            GlyphPath("M3.60,11.60a0.60,0.60 0 1,0 1.20,0a0.60,0.60 0 1,0 -1.20,0Z"),
            GlyphPath("M19.95,5.20a0.65,0.65 0 1,0 1.30,0a0.65,0.65 0 1,0 -1.30,0Z")
        ))
    }

    private val midnight: ImageVector by lazy {
        build("midnight", listOf(
            GlyphPath("M3.40,12.00a8.60,8.60 0 1,0 17.20,0a8.60,8.60 0 1,0 -17.20,0Z M4.85,12.00a7.15,7.15 0 1,0 14.30,0a7.15,7.15 0 1,0 -14.30,0Z", evenOdd = true),
            GlyphPath("M11.35,5.30h1.30v6.70h-1.30Z"),
            GlyphPath("M10.65,12.00a1.35,1.35 0 1,0 2.70,0a1.35,1.35 0 1,0 -2.70,0Z"),
            GlyphPath("M2.50,1.55L2.79,2.31L3.55,2.60L2.79,2.89L2.50,3.65L2.21,2.89L1.45,2.60L2.21,2.31Z"),
            GlyphPath("M21.50,1.55L21.79,2.31L22.55,2.60L21.79,2.89L21.50,3.65L21.21,2.89L20.45,2.60L21.21,2.31Z"),
            GlyphPath("M2.50,20.35L2.79,21.11L3.55,21.40L2.79,21.69L2.50,22.45L2.21,21.69L1.45,21.40L2.21,21.11Z"),
            GlyphPath("M21.50,20.35L21.79,21.11L22.55,21.40L21.79,21.69L21.50,22.45L21.21,21.69L20.45,21.40L21.21,21.11Z")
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
