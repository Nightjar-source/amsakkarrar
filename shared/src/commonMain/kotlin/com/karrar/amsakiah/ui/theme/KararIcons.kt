package com.karrar.amsakiah.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BlurCircular
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Tune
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
 * أما أوقات الصلاة فلها مشاهد فلكية مرسومة خصيصًا في [PrayerGlyphs]
 * (أفق/شمس/هلال/نجوم) بدل أيقونات Material العامة.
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
     * أيقونة وقت الصلاة الموحّدة — مشهد واقعي مميز لكل وقت:
     * الإمساك (هلال ونجوم وأفق)، الفجر (نصف شمس بأشعة صاعدة)، الإسفار (شمس مرتفعة)،
     * الشروق (نصف شمس + سهم صعود)، الظهر (شمس في كبد السماء)، العصر (شمس مائلة + ظل طويل)،
     * الغروب (نصف شمس + سهم هبوط)، المغرب (شمس تلامس الأفق + هلال)، العشاء (هلال ونجوم)،
     * منتصف الليل (ساعة 12:00 ونجوم).
     */
    fun prayer(id: String): ImageVector = PrayerGlyphs.icon(id)

    /**
     * أيقونة بطاقات شاشة «المفاتيح» حسب وظيفتها (quran/jinan/dailydeeds/duas/qibla/tasbih/tasks).
     * كلها بأسلوب موحّد (تعبئة 24×24) لكن مرسومة خصيصًا لكل ميزة.
     */
    fun key(id: String): ImageVector = KeyGlyphs.icon(id)
}
