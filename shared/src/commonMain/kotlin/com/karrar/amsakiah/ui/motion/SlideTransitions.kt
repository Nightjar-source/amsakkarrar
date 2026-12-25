package com.karrar.amsakiah.ui.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import com.karrar.amsakiah.ui.theme.KararTokens

/**
 * انتقال تقليب الشهر «سلايد انزلاقي طبقات» نقي — بلا أي تلاشٍ:
 * - الداخلة تنزلق بعرضها الكامل من حافة الاتجاه (يمينًا في RTL عند التالي،
 *   ويسارًا عند السابق) وتستقر فوق الخارجة.
 * - الخارجة تتراجع بثلث العرض إلى الجهة المعاكسة فتبقى طبقة خلفية تحفظ السياق.
 * - `direction >= 0` يعني الشهر التالي، والسالب يعني الشهر السابق.
 * - `SizeTransform(clip = false)` يُبقي الطبقتين ظاهرتين أثناء التقاطع بلا قصّ.
 */
fun monthSlideTransition(
    direction: Int,
    rtl: Boolean,
    reduceMotion: Boolean
): ContentTransform {
    // بناء ContentTransform مباشر (واجهة مستقرة في Compose 1.13 على كل الأهداف)
    // لتجنّب اعتماد امتداد `using` الذي اختلف توقيعه بين إصدارات الحركة.
    fun transform(enterMs: Int, exitMs: Int, enterOffset: (Int) -> Int, exitOffset: (Int) -> Int) =
        ContentTransform(
            enterTransition = slideInHorizontally(
                animationSpec = tween<IntOffset>(durationMillis = enterMs, easing = KararTokens.Motion.Fluid),
                initialOffsetX = enterOffset
            ),
            exitTransition = slideOutHorizontally(
                animationSpec = tween<IntOffset>(durationMillis = exitMs, easing = KararTokens.Motion.Fluid),
                targetOffsetX = exitOffset
            ),
            targetContentZIndex = 0f,
            sizeTransform = SizeTransform(clip = false)
        )

    if (reduceMotion) {
        return transform(0, 0, { 0 }, { 0 })
    }
    val sign = when {
        direction >= 0 && rtl -> -1
        direction >= 0 -> 1
        rtl -> 1
        else -> -1
    }
    return transform(
        enterMs = 300,
        exitMs = 230,
        enterOffset = { sign * it },
        exitOffset = { -sign * it / 3 }
    )
}
