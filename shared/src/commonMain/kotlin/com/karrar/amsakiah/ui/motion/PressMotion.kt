package com.karrar.amsakiah.ui.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.theme.KararTokens

/**
 * **Motion Design للأزرار — Material 3 Expressive (Press Feedback)**:
 *
 * - انكماش سريع (`0.92`) بنابض Spatial السريع الرسمي (`stiffness = 650`, `damping = 0.75`)
 *   بدل النابض البطيء/المرتد بعنف — استجابة فورية عند اللمس وعودة ناعمة عند الرفع.
 * - لا تلاشٍ/تعتيم دائم للعنصر في حالة السكون (كان `alpha = 0.98` يجعل العناصر باهتة
 *   على الويب)؛ طبقة الحالة (State Layer) يتولاها `clickable`/`indication` نفسه.
 * - يُقرأ من `InteractionSource` نفسه الذي يملكه `clickable` — صفر تعارض.
 */
@Composable
fun Modifier.pressScale(
    source: InteractionSource,
    scaleTo: Float = 0.92f
): Modifier {
    // نقرأ الحالة دائمًا (بلا Early Return في Composable) حتى يبقى ترتيب
    // الفتحات ثابتًا لو غيّر المستخدم «تقليل الحركة» أثناء التشغيل.
    val reduceMotion = rememberReduceMotion()
    val pressed by source.collectIsPressedAsState()
    val animatedScale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) scaleTo else 1f,
        // M3 Expressive: نابض Spatial السريع (Fast Spatial Spring) — استجابة فورية
        // عند اللمس وعودة ناعمة عند الرفع بلا ارتداد مبالغ.
        animationSpec = motionSpatial(
            stiffness = KararTokens.Motion.SpatialStiffnessFast,
            dampingRatio = KararTokens.Motion.SpatialDampingFast
        ),
        label = "press-scale"
    )
    return this.graphicsLayer {
        scaleX = animatedScale
        scaleY = animatedScale
    }
}
