package com.karrar.amsakiah.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.karrar.amsakiah.ui.motion.spatialFluidSpec
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.theme.KararTokens
import kotlinx.coroutines.launch

/**
 * نافذة تأكيد/حوار على Spring Motion — full-bleed على كل عائلة أندرويد.
 *
 * لماذا ليست الحوارات الافتراضية `Dialog { … }`؟
 * - الوضع الافتراضي للنافذة (`usePlatformDefaultWidth = true`) يجعل نافذة
 *   الحوار بحجم البطاقة فقط، فيبقى خطّان داكنان/فارغان أعلى وأسفل منها على
 *   أجهزة Samsung One UI ومثيلاتها — وهو ما رصده المستخدم.
 * - هنا: نافذة `Dialog(decorFitsSystemWindows = false, usePlatformDefaultWidth = false)`
 *   تغطي الشاشة كاملة (خلف أشرطة النظام والمقطوعات)، ونرسم التعتيمة
 *   (scrim) بأنفسنا = full-bleed حقيقية على أي جهاز.
 *
 * الحركة كلها springs وتُعاد مع كل فتح/إغلاق:
 * - الدخول: تلاشٍ + Scale/Offset مكاني للبطاقة.
 * - الخروج: عكس ذلك — وشرط `composing` يبقي النافذة حتى تنتهي حركة الخروج
 *   فعليًا (Animatable) بلا مؤقت ثابت ولا قطع.
 *
 * ملاحظة: النقر خارج البطاقة يُدار يدويًا عبر التعتيمة (وليس عبر
 * `dismissOnClickOutside`) حتى لا تتداخلان الدعوَتان.
 */
@Composable
fun SpringDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
    /** للألواح التي تحتوي حقول إدخال — ترفع البطاقة فوق لوحة المفاتيح. */
    imePadding: Boolean = false,
    scrimColor: Color = KararTokens.Glass.scrim,
    contentPosition: Alignment = Alignment.Center,
    contentPadding: PaddingValues = PaddingValues(24.dp),
    content: @Composable () -> Unit
) {
    // «تقليل الحركة»: لا حركة خروج ننتظرها، والبطاقة تظهر/تختفي فورًا بلا زووم.
    val reduceMotion = rememberReduceMotion()
    var composing by remember { mutableStateOf(visible) }
    val cardProgress = remember { Animatable(0f) }
    val scrimProgress = remember { Animatable(0f) }
    LaunchedEffect(visible, reduceMotion) {
        if (visible) {
            composing = true
            if (reduceMotion) {
                scrimProgress.snapTo(1f)
                cardProgress.snapTo(1f)
            } else {
                // الدخول: تعتيمة سريعة (Effects) + بطاقة تتكبر وتنزلق قليلًا بنابض Spatial
                // حيوي — بلا انتظار حركة قبل التفاعل وبلا جسم شبه شفاف فوق المحتوى.
                launch {
                    scrimProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 180)
                    )
                }
                cardProgress.snapTo(0f)
                cardProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spatialFluidSpec(reduceMotion, dampingRatio = 0.84f, stiffness = 360f)
                )
            }
        } else if (composing) {
            // التعتيم يخبو مع بداية الاختفاء (بلا تأخير) فلا يبقى غشاء داكن معلّقًا.
            val scrimJob = launch {
                scrimProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = if (reduceMotion) snap() else tween(durationMillis = 160)
                )
            }
            cardProgress.animateTo(
                targetValue = 0f,
                animationSpec = spatialFluidSpec(reduceMotion, dampingRatio = 0.92f, stiffness = 440f)
            )
            scrimJob.join()
            composing = false
        }
    }
    val progress = cardProgress.value.coerceIn(0f, 1f)
    // البطاقة معتمة أثناء الدخول والانطواء؛ لا تتلاشى إلا في آخر ربع حركة الخروج (يمنع الشبح/التعرّض المزدوج).
    val cardAlpha = if (visible) 1f else (progress * 4f).coerceIn(0f, 1f)
    val cardScale = 0.88f + 0.12f * progress
    val cardOffsetY = 44f * (1f - progress)

    if (!composing) return

    Dialog(
        onDismissRequest = { if (dismissible) onDismissRequest() },
        properties = platformDialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = contentPosition
        ) {
            // ── التعتيمة full-bleed: تمتد خلف كل أشرطة النظام والمقطوعات ──
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimProgress.value }
                    .background(scrimColor)
                    .clickable(
                        enabled = dismissible && visible,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest
                    )
            )

            // ── البطاقة المرفوعة مع مراعاة مسافات الأمان الديناميكية للنظام ──
            val base = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 440.dp)
            val imeAware = if (imePadding) base.imePadding() else base
            Box(
                modifier = imeAware
                    .padding(contentPadding)
                    .graphicsLayer {
                        alpha = cardAlpha
                        scaleX = cardScale
                        scaleY = cardScale
                        translationY = cardOffsetY
                    }
            ) {
                content()
            }
        }
    }
}
