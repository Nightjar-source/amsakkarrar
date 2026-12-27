package com.karrar.amsakiah.core.arc

import com.karrar.amsakiah.core.day.dayCycleAt
import com.karrar.amsakiah.core.day.secondsOf

/**
 * حسابات القوس — منطق فلكي خالص بلا أي مرجع إلى Compose أو الواجهة.
 *
 * كل القرارات (بداية اليوم عند الفجر، النهار فجر→مغرب، الليل مغرب→فجر الغد،
 * المزج السلس بين القمر والشمس) تعيش في [dayCycleAt] في `core.day`،
 * وهذا الملف غلاف رقيق يعيد نفس النتيجة بصيغة [ArcPhase] للشاشات القديمة.
 */

/** مرحلة القوس لحظة زمنية: النسبة على القوس + طرفاه واسماه وساعاتهما. */
data class ArcPhase(
    val progress: Float,
    val leftLabel: String,
    val leftHour: Double,
    val rightLabel: String,
    val rightHour: Double,
    val badge: String?
)

/**
 * مرحلة القوس عند `nowSeconds` من منتصف الليل — نفس قواعد [dayCycleAt]:
 * - اليوم الشرعي يبدأ عند الفجر: من الفجر إلى المغرب مسار نهار واحد (0..1).
 * - من المغرب إلى فجر الغد مسار ليل واحد (0..1).
 * - الشروق علامة داخل النهار فلا توجد أي قفزة في تقدّمه.
 */
fun computeArcPhase(
    nowSeconds: Int,
    times: Map<String, Double>,
    tomorrowTimes: Map<String, Double>,
    isShia: Boolean,
    use24Hour: Boolean = false
): ArcPhase {
    val cycle = dayCycleAt(nowSeconds, times, tomorrowTimes, isShia, use24Hour)
    return ArcPhase(
        progress = cycle.progress,
        leftLabel = cycle.startLabel,
        leftHour = cycle.startHour,
        rightLabel = cycle.endLabel,
        rightHour = cycle.endHour,
        badge = cycle.badge
    )
}
