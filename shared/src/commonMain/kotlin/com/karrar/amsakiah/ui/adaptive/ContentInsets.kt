package com.karrar.amsakiah.ui.adaptive

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * هوامش المحتوى الأفقية الموحّدة.
 *
 * الشل (`AppShell`) يحسب مسافات النظام الآمنة مرة واحدة عبر
 * `WindowInsets.safeDrawing` ويضعها في `contentPadding` (ثقب الشاشة + أشرطة
 * النظام الجانبية في الأفقي/DeX/النوافذ الحرة). الشاشات التي تحتاج هامش
 * تصميم إضافيًا (16dp مثلًا) يجب أن تضيفه **فوق** هذه القيمة لا بدلًا منها،
 * وإلا يزحف المحتوى تحت شريط النظام على الشاشات العريضة.
 *
 * الخلفية تبقى full-bleed دائمًا (تُرسم قبل `padding`)، والإزاحة للمحتوى فقط.
 */
@Composable
fun PaddingValues.contentStart(extra: Dp = 0.dp): Dp =
    calculateStartPadding(LocalLayoutDirection.current) + extra

@Composable
fun PaddingValues.contentEnd(extra: Dp = 0.dp): Dp =
    calculateEndPadding(LocalLayoutDirection.current) + extra

/** هامش تصميم أفقي موحّد لكل الشاشات (يُضاف بعد مسافات النظام). */
val ScreenHorizontalMargin: Dp = 16.dp

/** هامش تصميم أفقي متكيّف وفق معايير Material 3 (16dp للهواتف، 24dp للمطويات/المتوسط، 32dp للتابلت وسطح المكتب). */
@Composable
fun adaptiveHorizontalMargin(): Dp = when (rememberAppAdaptiveLayout().widthSizeClass) {
    AppWidthSizeClass.COMPACT -> 16.dp
    AppWidthSizeClass.MEDIUM -> 24.dp
    AppWidthSizeClass.EXPANDED,
    AppWidthSizeClass.LARGE,
    AppWidthSizeClass.EXTRA_LARGE -> 32.dp
}

/** عدد الأعمدة المتكيّف لبطاقات المفاتيح والقرآن والأدعية عبر الهواتف والمطويات والأجهزة اللوحية. */
@Composable
fun adaptiveCardColumns(phoneLandscapeCols: Int = 2): GridCells {
    val layout = rememberAppAdaptiveLayout()
    return when (layout.widthSizeClass) {
        AppWidthSizeClass.COMPACT -> {
            if (layout.heightSizeClass == AppHeightSizeClass.COMPACT) GridCells.Fixed(phoneLandscapeCols)
            else GridCells.Fixed(1)
        }
        AppWidthSizeClass.MEDIUM -> GridCells.Fixed(2)
        AppWidthSizeClass.EXPANDED -> GridCells.Adaptive(minSize = 260.dp)
        AppWidthSizeClass.LARGE,
        AppWidthSizeClass.EXTRA_LARGE -> GridCells.Adaptive(minSize = 280.dp)
    }
}
