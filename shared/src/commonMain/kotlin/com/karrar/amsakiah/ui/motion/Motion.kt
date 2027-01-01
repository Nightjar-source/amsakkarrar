package com.karrar.amsakiah.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.theme.KararTokens

/**
 * مواصفات الحركة مع احترام «تقليل الحركة».
 *
 * كل حركة مكانية/تزيينية في التطبيق تمر من هنا بدل `KararTokens.Motion` مباشرة،
 * فتصبح النتيجة واحدة: نابض M3 Expressive في الوضع العادي، وقطع فوري (`snap`)
 * حين يطلب المستخدم تقليل الحركة — بلا أي إعادة تركيب إضافية ولا تغيير في الشجرة.
 */
@Composable
fun <T> motionSpatial(
    stiffness: Float = KararTokens.Motion.SpatialStiffnessDefault,
    dampingRatio: Float = KararTokens.Motion.SpatialDamping
): FiniteAnimationSpec<T> =
    if (rememberReduceMotion()) snap()
    else KararTokens.Motion.spatial(stiffness = stiffness, dampingRatio = dampingRatio)

/** نابض «سائل» (Fluid Spring): للمنسدلات/الحوارات الكبيرة — خفيف بلا ارتداد، سريع بلا قفزات. */
@Composable
fun <T> motionSpatialFluid(
    stiffness: Float = KararTokens.Motion.SpatialStiffnessFluid,
    dampingRatio: Float = KararTokens.Motion.SpatialDampingFluid
): FiniteAnimationSpec<T> =
    if (rememberReduceMotion()) snap()
    else KararTokens.Motion.spatial(stiffness = stiffness, dampingRatio = dampingRatio)

/** نابض «سائل» غير تركيبي — للتطبيقات داخل lambdas transitionSpec. */
fun <T> spatialFluidSpec(
    reduceMotion: Boolean,
    stiffness: Float = KararTokens.Motion.SpatialStiffnessFluid,
    dampingRatio: Float = KararTokens.Motion.SpatialDampingFluid
): FiniteAnimationSpec<T> =
    if (reduceMotion) snap() else KararTokens.Motion.spatial(stiffness = stiffness, dampingRatio = dampingRatio)

/** نابض التأثيرات (تلاشٍ/شفافية) — يُحترم فيه تقليل الحركة أيضًا. */
@Composable
fun <T> motionEffects(
    stiffness: Float = KararTokens.Motion.EffectsStiffnessDefault,
    dampingRatio: Float = KararTokens.Motion.EffectsDamping
): FiniteAnimationSpec<T> =
    if (rememberReduceMotion()) snap()
    else KararTokens.Motion.effects(stiffness = stiffness, dampingRatio = dampingRatio)

/**
 * هل نسمح بالحركات البيئية اللانهائية (نجوم/سحاب/مطر/نبض)؟
 * تُطفأ كليًا في وضع «تقليل الحركة».
 */
@Composable
fun ambientMotionEnabled(): Boolean = !rememberReduceMotion()

/**
 * نسخة غير تركيبية — للاستخدام داخل lambdas غير تركيبية مثل
 * `transitionSpec` في `AnimatedContent`. مرِّر قيمة «تقليل الحركة» من
 * النطاق التركيبي المحيط (`rememberReduceMotion()`).
 */
fun <T> spatialSpec(
    reduceMotion: Boolean,
    stiffness: Float = KararTokens.Motion.SpatialStiffnessDefault,
    dampingRatio: Float = KararTokens.Motion.SpatialDamping
): FiniteAnimationSpec<T> =
    if (reduceMotion) snap() else KararTokens.Motion.spatial(stiffness = stiffness, dampingRatio = dampingRatio)

fun <T> effectsSpec(
    reduceMotion: Boolean,
    stiffness: Float = KararTokens.Motion.EffectsStiffnessDefault,
    dampingRatio: Float = KararTokens.Motion.EffectsDamping
): FiniteAnimationSpec<T> =
    if (reduceMotion) snap() else KararTokens.Motion.effects(stiffness = stiffness, dampingRatio = dampingRatio)

/**
 * ظهور عنقودي (Staggered Pop In) عند أول تركيب فقط — مستوحى من `popInOnInitialLoad`
 * في مشروع المرجع: تلاشٍ + ارتفاع طفيف + تكبير 0.97→1 بمنحنى سريع الاستقرار
 * وتأخير 35ms لكل عنصر (بحد 6 عناصر حتى لا تتأخر البطاقات البعيدة).
 *
 * - يُخزَّن «ظهر» في `rememberSaveable` فلا تتكرر الحركة عند إعادة التمرير للعنصر.
 * - القراءة داخل `graphicsLayer` (طور الرسم) فلا إعادة تركيب لكل إطار.
 * - يحترم «تقليل الحركة»: يظهر فورًا بلا إزاحة.
 */
@Composable
fun Modifier.staggeredPopIn(
    index: Int = 0,
    maxStaggerIndex: Int = 6,
    travelDp: Dp = 18.dp
): Modifier {
    val reduceMotion = rememberReduceMotion()
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val progress = animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            tween(
                durationMillis = 320,
                delayMillis = index.coerceIn(0, maxStaggerIndex) * 35,
                easing = KararTokens.Motion.ExpressiveEntrance
            )
        },
        label = "staggered-pop-in-$index"
    )
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * travelDp.toPx()
        val scale = 0.97f + 0.03f * p
        scaleX = scale
        scaleY = scale
    }
}
