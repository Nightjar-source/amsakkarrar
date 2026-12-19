package com.karrar.amsakiah.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karrar.amsakiah.ui.motion.motionEffects
import com.karrar.amsakiah.ui.motion.motionSpatialFluid
import com.karrar.amsakiah.ui.motion.spatialFluidSpec
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.KararTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * ورقة سفلية على Spring Motion — full-bleed على كل عائلة أندرويد.
 *
 * - الورقة نافذة `Dialog(decorFitsSystemWindows = false)` كاملة الشاشة:
 *   التعتيمة full-bleed خلف أشرطة النظام والمقطوعات — فلا فراغات على أي جهاز،
 *   وصمام خروج يدوي بالضغط على التعتيمة.
 * - الحركة spring: انزلاق من الأسفل بنابض مكاني + تلاشٍ بنابض التأثيرات،
 *   وتتكرر مع كل فتح/إغلاق.
 * - مقضة سحب (Drag Handle) حسب معايير M3 Expressive.
 */
@Composable
fun SpringSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
    dismissibleFromScrim: Boolean = true,
    imePadding: Boolean = false,
    scrimColor: Color = KararTokens.Glass.scrim,
    containerShape: Shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    containerColor: Color = Color.Unspecified,
    minHeight: Dp = 0.dp,
    maxHeight: Dp = 640.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    /** إظهار مقضة السحب (توصية M3 Expressive للأوراق السفلية). */
    dragHandle: Boolean = true,
    content: @Composable () -> Unit
) {
    // «تقليل الحركة»: لا انزلاق، والورقة تظهر/تختفي فورًا.
    val reduceMotion = rememberReduceMotion()
    var composing by remember { mutableStateOf(visible) }
    // سحب الورقة للأسفل بالإصبع: مقاومة مطاطية ثم نابض يعيدها أو يغلقها (بلا ارتداد عنيف).
    val dragY = remember { Animatable(0f) }
    val dragScope = rememberCoroutineScope()
    val dismissThresholdPx = with(LocalDensity.current) { 104.dp.toPx() }
    val dragBackSpec = spatialFluidSpec<Float>(reduceMotion, dampingRatio = 0.9f, stiffness = 460f)
    LaunchedEffect(visible) {
        if (visible) dragY.snapTo(0f)
    }
    LaunchedEffect(visible, reduceMotion) {
        if (visible) composing = true else {
            // يكفي لإكمال نابض الخروج كاملًا (بلا قطع مبكر = بلا وميض/قفزة).
            delay(if (reduceMotion) 0L else 520L)
            composing = false
        }
    }

    // التعتيم: يدخل بنعومة، وعند الاختفاء يتأخر ~56 مللي ثانية لتبدأ الورقة
    // بالانزلاق قبل أن يخبو السواد (طلب المالك — بلا وميض مفاجئ).
    val scrimAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = when {
            reduceMotion -> snap()
            visible -> tween(durationMillis = 220)
            else -> tween(durationMillis = 170, delayMillis = 56)
        },
        label = "spring-sheet-scrim"
    )
    val sheetAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = when {
            reduceMotion -> snap()
            visible -> tween(durationMillis = 160)
            else -> tween(durationMillis = 150, delayMillis = 70)
        },
        label = "spring-sheet-alpha"
    )
    val sheetOffset by animateFloatAsState(
        targetValue = if (visible) 0f else 420f,
        // M3 Expressive: دخول بنابض مائع هادئ بلا ارتداد يقطع الشعور، وخروج أسرع بلا نطّ.
        animationSpec = when {
            reduceMotion -> snap()
            visible -> motionSpatialFluid(
                dampingRatio = 0.88f,
                stiffness = 460f
            )
            else -> motionSpatialFluid(
                dampingRatio = 0.92f,
                stiffness = 440f
            )
        },
        label = "spring-sheet-offset"
    )

    if (!composing) return

    val surface = if (containerColor == Color.Unspecified) KararColors.Card else containerColor

    Dialog(
        onDismissRequest = { if (dismissible) onDismissRequest() },
        properties = platformDialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = false
        )
    ) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            // التعتيمة full-bleed — تغطي خلف كل أشرطة النظام والمقطوعات.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimAlpha }
                    .background(scrimColor)
                    .clickable(
                        enabled = dismissible && dismissibleFromScrim && visible,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest
                    )
            )

            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val padded = if (imePadding) Modifier.imePadding() else Modifier
            Box(
                modifier = padded
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .heightIn(min = minHeight, max = maxHeight + navBottom)
                    .graphicsLayer { alpha = sheetAlpha; translationY = sheetOffset + dragY.value }
                    .pointerInput(visible, dismissible) {
                        if (!visible || !dismissible) return@pointerInput
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount > 0f || dragY.value > 0f) {
                                    change.consume()
                                    // مقاومة تدريجية بعد 120dp ثم متابعة 1:1 — إحساس ورقة حقيقية.
                                    val base = dragY.value
                                    val resisted = if (base > 0f) (base + dragAmount * (0.55f + 0.45f / (1f + base / 320f))).coerceAtLeast(0f)
                                    else (dragAmount * 0.85f).coerceAtLeast(0f)
                                    dragScope.launch { dragY.snapTo(resisted) }
                                }
                            },
                            onDragEnd = {
                                if (dragY.value > dismissThresholdPx) {
                                    onDismissRequest()
                                } else {
                                    dragScope.launch { dragY.animateTo(0f, dragBackSpec) }
                                }
                            },
                            onDragCancel = {
                                dragScope.launch { dragY.animateTo(0f, dragBackSpec) }
                            }
                        )
                    }
                    .shadow(22.dp, containerShape)
                    .clip(containerShape)
                    .background(surface)
                    .padding(contentPadding)
                    .padding(bottom = navBottom)
            ) {
                if (dragHandle) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 32.dp, height = 4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(KararColors.TextMuted.copy(alpha = 0.35f))
                        )
                    }
                }
                content()
            }
        }
    }
}
