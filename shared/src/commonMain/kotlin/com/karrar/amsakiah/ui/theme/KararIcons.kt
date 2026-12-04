package com.karrar.amsakiah.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BlurCircular
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * أيقونات التطبيق الدينية/الوظيفية.
 *
 * اخترنا أيقونات Material Symbols واضحة الدلالة بدل الأشكال العامة السابقة:
 * - اليوم: هلال ونجوم (NightsStay).
 * - الضبط: مقابض ضبط (Tune).
 * - التقويم: تقويم صريح (CalendarMonth).
 * - القبلة والمراقد: مسجد وقبة (Mosque).
 * - الأدعية: مصحف مفتوح (MenuBook).
 * - المسبحة: حلقة خرزات (BlurCircular).
 * - فقه المواقيت: ميزان العدل (Balance).
 *
 * ملاحظة: تُستبدل لاحقًا بأيقونات مرسومة مخصّصة إن لزم، مع الحفاظ على نفس
 * الأسماء حتى لا تتغير بقية الشاشات.
 */
object KararIcons {
    val Today: ImageVector = Icons.Filled.NightsStay
    val Settings: ImageVector = Icons.Filled.Tune
    val Calendar: ImageVector = Icons.Filled.CalendarMonth
    val Qibla: ImageVector = Icons.Filled.Mosque
    val Duas: ImageVector = Icons.AutoMirrored.Filled.MenuBook
    val Tasbih: ImageVector = Icons.Filled.BlurCircular
    val Fiqh: ImageVector = Icons.Filled.Balance

    /**
     * أيقونة وقت الصلاة الموحّدة — أيقونة مميزة لكل وقت دون أي تكرار بين الصلوات:
     * الإمساك (DarkMode)، الفجر (WbTwilight)، الإسفار (Flare)، الشروق (LightMode)،
     * الظهر (WbSunny)، العصر (BrightnessMedium)، الغروب (Brightness4)،
     * المغرب (Brightness3)، العشاء (NightsStay)، منتصف الليل (AutoAwesome).
     */
    fun prayer(id: String): ImageVector = when (id) {
        "imsak" -> Icons.Filled.DarkMode
        "fajr" -> Icons.Filled.WbTwilight
        "isfar" -> Icons.Filled.Flare
        "sunrise" -> Icons.Filled.LightMode
        "dhuhr" -> Icons.Filled.WbSunny
        "asr" -> Icons.Filled.BrightnessMedium
        "sunset" -> Icons.Filled.Brightness4
        "maghrib" -> Icons.Filled.Brightness3
        "isha" -> Icons.Filled.NightsStay
        "midnight" -> Icons.Filled.AutoAwesome
        else -> Icons.Filled.WbSunny
    }
}
