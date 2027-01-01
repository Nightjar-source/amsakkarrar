package com.karrar.amsakiah.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.mutableFloatStateOf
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
import com.karrar.amsakiah.ui.motion.spatialFluidSpec
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.KararTokens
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
    /** يُستدعى مرة واحدة بعد اكتمال حركة الخروج فعليًا (للتوجيه دون أن يظهر تحت الورقة). */
    onExitFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    // «تقليل الحركة»: لا انزلاق، والورقة تظهر/تختفي فورًا.
    val reduceMotion = rememberReduceMotion()
    var composing by remember { mutableStateOf(visible) }
    // تقدّم الحركة 0..1 يقود الإزاحة/الشفافية معًا؛ لا مؤقت إغلاق ثابت (delay) —
    // النافذة تبقى حتى ينتهي نابض الخروج فعليًا ثم تُفكّ فورًا. نبدأ من 0 كي
    // تحصل الورقة على دخول نابض حقيقي في أول إطار ظاهر (لا قفزة ظهور).
    val sheetProgress = remember { Animatable(0f) }
    val scrimProgress = remember { Animatable(0f) }
    // سحب الورقة للأسفل بالإصبع: مقاومة مطاطية ثم نابض يعيدها أو يغلقها (بلا ارتداد عنيف).
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val dragScope = rememberCoroutineScope()
    val dismissThresholdPx = with(LocalDensity.current) { 104.dp.toPx() }
    val dragBackSpec = spatialFluidSpec<Float>(reduceMotion, dampingRatio = 0.9f, stiffness = 460f)
    LaunchedEffect(visible) {
        if (visible) dragOffset = 0f
    }
    LaunchedEffect(visible, reduceMotion) {
        if (visible) {
            composing = true
            dragOffset = 0f
            if (reduceMotion) {
                scrimProgress.snapTo(1f)
                sheetProgress.snapTo(1f)
            } else {
                // الدخول: سماكة التعتيمة تتلاشى بسرعة (Effects) والورقة تصعد بنابض
                // Spatial مكاني حيوي (M3 Expressive) من أسفل الشاشة بجسم معتم تمامًا.
                launch {
                    scrimProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 180)
                    )
                }
                sheetProgress.snapTo(0f)
                sheetProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spatialFluidSpec(reduceMotion, dampingRatio = 0.86f, stiffness = 320f)
                )
            }
        } else if (composing) {
            // التعتيم يخبو فورًا مع بداية الانزلاق (لا تأخير) حتى لا يبقى غشاء داكن
            // معلّقًا فوق الشاشة بعد أن تبدأ الورقة بالخروج.
            val scrimJob = launch {
                scrimProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = if (reduceMotion) snap() else tween(durationMillis = 160)
                )
            }
            sheetProgress.animateTo(
                targetValue = 0f,
                animationSpec = spatialFluidSpec(reduceMotion, dampingRatio = 0.92f, stiffness = 440f)
            )
            // لا تُفكّ النافذة إلا بعد اكتمال خفوت التعتيمة والورقة معًا —
            // كان فكّها عند انتهاء الورقة وحدها يقفز بالتعتيمة المتبقية = ومضة الغلق.
            scrimJob.join()
            composing = false
            onExitFinished?.invoke()
        }
    }

    // إزاحة الإخفاء بالدينز (وليس 420 بكسل ثابتة!) حتى تخرج الورقة كاملة خارج الشاشة
    // مهما كان ارتفاعها أو كثافة الجهاز (420px على شاشة 3x = 140dp فقط تسبب قطعًا/قفزة).
    val hiddenOffsetPx = with(LocalDensity.current) { 760.dp.toPx() }
    val sheetProgressValue = sheetProgress.value.coerceIn(0f, 1f)
    // الورقة تبقى **معتمة تمامًا** أثناء الانزلاق للأسفل؛ التلاشي لا يبدأ إلا في آخر
    // ربع الحركة. ربط الشفافية بالإزاحة (سابقًا) كان يجعل الورقة نصف شفافة فوق الشاشة
    // أثناء الخروج فيظهر «تعرّض مزدوج»/شبح للشاشة السفلية خلف محتوى الورقة.
    val sheetAlpha = if (visible) 1f else (sheetProgressValue * 4f).coerceIn(0f, 1f)
    val sheetOffset = (1f - sheetProgressValue) * hiddenOffsetPx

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
            // التعتيمة full-bleed — تغطي خلف أشرطة النظام والمقطوعات.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimProgress.value }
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
                    .graphicsLayer { alpha = sheetAlpha; translationY = sheetOffset + dragOffset }
                    .pointerInput(visible, dismissible) {
                        if (!visible || !dismissible) return@pointerInput
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount > 0f || dragOffset > 0f) {
                                    change.consume()
                                    // مقاومة تدريجية بعد 120dp ثم متابعة 1:1 — إحساس ورقة حقيقية.
                                    val base = dragOffset
                                    dragOffset = if (base > 0f) (base + dragAmount * (0.55f + 0.45f / (1f + base / 320f))).coerceAtLeast(0f)
                                    else (dragAmount * 0.85f).coerceAtLeast(0f)
                                }
                            },
                            onDragEnd = {
                                if (dragOffset > dismissThresholdPx) {
                                    onDismissRequest()
                                } else {
                                    dragScope.launch {
                                        val start = dragOffset
                                        if (reduceMotion) {
                                            dragOffset = 0f
                                        } else {
                                            Animatable(start).animateTo(0f, dragBackSpec) { dragOffset = value }
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                dragScope.launch {
                                    val start = dragOffset
                                    if (reduceMotion) {
                                        dragOffset = 0f
                                    } else {
                                        Animatable(start).animateTo(0f, dragBackSpec) { dragOffset = value }
                                    }
                                }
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
