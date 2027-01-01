package com.karrar.amsakiah.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.ui.navigation.AppDestination
import com.karrar.amsakiah.ui.theme.LocalKararPalette
import com.karrar.amsakiah.ui.theme.KararTokens
import com.karrar.amsakiah.ui.motion.motionEffects
import com.karrar.amsakiah.ui.motion.motionSpatial
import com.karrar.amsakiah.ui.motion.motionSpatialFluid
import com.karrar.amsakiah.ui.motion.pressScale

/**
 * شريط التنقل العائم — إعادة تصميم «كرار» (DF-11): **عائم شفاف** فوق أي خلفية.
 *
 * المشكلة السابقة: سطح صلب كحلي/أسود (~95%) لا يذوب على السماء الملوّنة
 * في «اليوم» — يقرأ ككتلة سوداء عائمة. التصميم الحالي:
 *
 * - السطح: زجاج شفاف (داكن 10% أبيض / فاتح 65% أبيض مصنفر) — السماء
 *   والتدرّج يمران من خلاله، والظل خفيف لا يثقّل الكبسولة.
 * - العنصر النشط: كبسولة `palette.gold` مع أيقونة ونص `palette.onGold` — تباين ≥ 4.5:1 في الوضعين.
 * - غير النشط: أيقونة ونص `palette.textPrimary` بشفافية تُقرأ فوق أي لون سماء.
 * - أهداف لمس ≥ 56×48dp، والأيقونات 22dp مع تسمية ≥10sp دائمًا ظاهرة.
 * - مؤشر واحد ينزلق بحتف نابض خلف العنصر النشط (بلا «تمويه مائي» وسوائل بيضاء).
 * - سحب بالإصبع لاختيار الوجهة في الاتجاهين + دعم RTL.
 */

/**
 * ألوان الكبسولة العائمة الشفافة (DF-11): السماء/التدرّج يمران من خلالها —
 * لا سطح كحلي/أسود معتّم يطفو فوق الخلفية. تُقرأ فوق أي تدرّج سماوي (ليل/نهار)
 * وفوق تدرّجات الوضع الفاتح الدافئة.
 *
 * @return السطح، الحد
 */
private fun floatingNavColors(palette: com.karrar.amsakiah.ui.theme.KararPalette): Pair<Color, Color> =
    // سطح زجاجي معتم بنفس لوحة الوضع الحالي: يمنع تشابك نصوص الشاشة خلف الشريط
    // (كانت الشفافية 10% تجعل المحتوى يبدو متراكبًا مع تسميات الوجهات) ويبقى الأخفّ
    // من الكتل الصلبة. الحدّ من لوحة الزجاج نفسها.
    palette.glass to palette.borderStrong

@Composable
fun LiquidFloatingBottomBar(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKararPalette.current
    val entries = AppDestination.entries
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    // اتجاه الواجهة: في RTL يكون أول عنصر من اليمين.
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
        androidx.compose.ui.unit.LayoutDirection.Rtl
    val shape = RoundedCornerShape(30.dp)
    val (containerColor, containerBorder) = floatingNavColors(palette)
    // السحب المستمر: الكبسولة الذهبية تتبع الإصبع لحظيًا ثم تُثبَّت الوجهة عند الرفع.
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var dragIndex by remember { mutableIntStateOf(-1) }
    val activeOrdinal = if (dragIndex >= 0) dragIndex else current.ordinal

    Box(
        modifier = modifier
            .widthIn(max = KararTokens.Size.navBarMaxWidth)
            .fillMaxWidth()
            .height(62.dp)
            .clip(shape)
            .background(containerColor)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0x16FF7043),
                        Color(0x14FFB300),
                        Color(0x168B5CF6)
                    )
                )
            )
            .border(BorderStroke(1.dp, containerBorder), shape)
            .padding(6.dp)
            .pointerInput(entries) {
                fun indexAt(x: Float): Int {
                    val ratio = (x / size.width).coerceIn(0f, 0.999f)
                    val fromLeft = (ratio * entries.size).toInt()
                    return if (rtl) entries.size - 1 - fromLeft else fromLeft
                }
                fun fractionAt(x: Float): Float {
                    val ratio = (x / size.width).coerceIn(0f, 1f)
                    // الكسر من حافة البداية (يسار LTR / يمين RTL) بوحدات الفتحات.
                    val fromStart = if (rtl) (1f - ratio) * entries.size else ratio * entries.size
                    return (fromStart - 0.5f).coerceIn(0f, (entries.size - 1).toFloat())
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFraction = fractionAt(offset.x)
                        dragIndex = indexAt(offset.x)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = fractionAt(change.position.x)
                        dragIndex = indexAt(change.position.x)
                    },
                    onDragEnd = {
                        val index = dragIndex
                        dragFraction = null
                        dragIndex = -1
                        if (index in entries.indices && index != current.ordinal) {
                            onSelect(entries[index])
                        }
                    },
                    onDragCancel = {
                        dragFraction = null
                        dragIndex = -1
                    }
                )
            }
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val slotWidth = maxWidth / entries.size
            // موضع الطفل رقم k: من اليسار = k·w (LTR)، ومن اليمين = W−(k+1)·w (RTL، لأن
            // الـRow يُحلّ من اليمين). مؤشر الـBox يبدأ عند TopStart (0 في LTR، عند W−w في
            // RTL)؛ لذلك الإزاحة المطلوبة = k·w في LTR و = −k·w في RTL.
            val direction = if (rtl) -1f else 1f
            val targetFraction = dragFraction ?: current.ordinal.toFloat()
            val offsetX by animateFloatAsState(
                targetValue = direction * targetFraction * slotWidth.value,
                animationSpec = if (dragFraction != null) snap<Float>() else motionSpatial(),
                label = "bar-offset"
            )
            // المؤشر النشط — كبسولة ذهبية صلبة (تباين مضمون فوق أي خلفية) بشكل M3 Expressive.
            // أثناء السحب يتمدد رأسيًا قليلًا ويلين طرفاه (فقاعة سائلة) ثم يعود بنابض.
            val indicatorCorner by animateDpAsState(
                targetValue = if (dragFraction != null) 14.dp else 18.dp,
                animationSpec = motionSpatialFluid(),
                label = "nav-indicator-corner"
            )
            val indicatorLift = animateFloatAsState(
                targetValue = if (dragFraction != null) 1f else 0f,
                animationSpec = motionSpatial(dampingRatio = 0.62f),
                label = "nav-indicator-lift"
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = offsetX * density
                        val lift = indicatorLift.value
                        scaleY = 1f + 0.08f * lift
                        scaleX = 1f - 0.02f * lift
                    }
                    .fillMaxHeight()
                    .width(slotWidth)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(indicatorCorner))
                    .background(palette.gold)
            )
            Row(Modifier.fillMaxSize()) {
                entries.forEach { destination ->
                    NavItem(
                        destination = destination,
                        selected = destination.ordinal == activeOrdinal,
                        onClick = { onSelect(destination) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun NavItem(
    destination: AppDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKararPalette.current
    // غير النشط: نص/أيقونة شبه كاملة التباين (لا رمادية باهتة) — أكبر وضوحًا فوق أي خلفية.
    val inactiveTint = palette.textPrimary.copy(alpha = if (palette.isDark) 0.78f else 0.72f)
    val iconTint by animateColorAsState(
        targetValue = if (selected) palette.onGold else inactiveTint,
        animationSpec = motionEffects(),
        label = "nav-icon-tint"
    )
    val labelTint by animateColorAsState(
        targetValue = if (selected) palette.onGold else inactiveTint,
        animationSpec = motionEffects(),
        label = "nav-label-tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = motionSpatial(dampingRatio = 0.62f),
        label = "nav-icon-scale"
    )
    val itemSource = remember { MutableInteractionSource() }
    val pressed by itemSource.collectIsPressedAsState()
    val itemCorner by animateDpAsState(
        targetValue = if (pressed) 14.dp else 24.dp,
        animationSpec = motionSpatialFluid(),
        label = "nav-item-corner"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(itemCorner))
            .pressScale(itemSource, 0.93f)
            .clickable(
                interactionSource = itemSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = destination.icon,
                contentDescription = destination.title,
                tint = iconTint,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
            )
            Text(
                text = destination.shortTitle,
                color = labelTint,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .padding(top = 1.dp, start = 1.dp, end = 1.dp)
            )
        }
    }
}

/**
 * الشريط الجانبي — اللغة نفسها رأسيًا (DF-11): سطح عائم شفاف يذوب على السماء
 * (نفس ألوان `floatingNavColors`) + كبسولة `gold` للنشط.
 * الارتفاع يُحسب من عدد العناصر الفعلي وبأهداف لمس ≥ 56dp لكل وجهة.
 */
@Composable
fun LiquidVerticalRail(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKararPalette.current
    val entries = AppDestination.entries
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val (containerColor, containerBorder) = floatingNavColors(palette)
    // السحب المستمر: المؤشر يتتبّع الإصبع لحظيًا (بلا قفز مباشر على أول لمسة)
    // ثم يُثبَّت الاختيار عند رفع الإصبع.
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var dragIndex by remember { mutableIntStateOf(-1) }
    val activeOrdinal = if (dragIndex >= 0) dragIndex else current.ordinal

    Box(
        modifier = modifier
            .height((entries.size * 64).dp + 16.dp)
            .widthIn(max = 88.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(containerColor)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x16FF7043),
                        Color(0x14FFB300),
                        Color(0x168B5CF6)
                    )
                )
            )
            .border(BorderStroke(1.dp, containerBorder), RoundedCornerShape(26.dp))
            .padding(8.dp)
            .pointerInput(entries) {
                fun indexAt(y: Float): Int =
                    ((y / size.height) * entries.size).toInt().coerceIn(0, entries.size - 1)
                fun fractionAt(y: Float): Float =
                    ((y / size.height) * entries.size - 0.5f).coerceIn(0f, (entries.size - 1).toFloat())
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        dragFraction = fractionAt(offset.y)
                        dragIndex = indexAt(offset.y)
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        dragFraction = fractionAt(change.position.y)
                        dragIndex = indexAt(change.position.y)
                    },
                    onDragEnd = {
                        val index = dragIndex
                        dragFraction = null
                        dragIndex = -1
                        if (index in entries.indices && index != current.ordinal) {
                            onSelect(entries[index])
                        }
                    },
                    onDragCancel = {
                        dragFraction = null
                        dragIndex = -1
                    }
                )
            }
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val slotHeight = maxHeight / entries.size
            val targetOrdinal = dragFraction ?: current.ordinal.toFloat()
            val offsetY by animateFloatAsState(
                targetValue = slotHeight.value * targetOrdinal,
                animationSpec = if (dragFraction != null) snap<Float>() else motionSpatial(),
                label = "rail-offset"
            )
            val railLift = animateFloatAsState(
                targetValue = if (dragFraction != null) 1f else 0f,
                animationSpec = motionSpatial(dampingRatio = 0.62f),
                label = "rail-indicator-lift"
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationY = offsetY * density
                        val lift = railLift.value
                        scaleX = 1f + 0.06f * lift
                        scaleY = 1f - 0.02f * lift
                    }
                    .fillMaxWidth()
                    .height(slotHeight)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.gold)
            )
            Column(Modifier.fillMaxSize()) {
                entries.forEach { destination ->
                    RailItem(
                        destination = destination,
                        selected = destination.ordinal == activeOrdinal,
                        onClick = { onSelect(destination) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(slotHeight)
                    )
                }
            }
        }
    }
}

@Composable
private fun RailItem(
    destination: AppDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKararPalette.current
    val inactiveTint = palette.textPrimary.copy(alpha = if (palette.isDark) 0.78f else 0.72f)
    val iconTint by animateColorAsState(
        targetValue = if (selected) palette.onGold else inactiveTint,
        animationSpec = motionEffects(),
        label = "rail-icon-tint"
    )
    val labelTint by animateColorAsState(
        targetValue = if (selected) palette.onGold else inactiveTint,
        animationSpec = motionEffects(),
        label = "rail-label-tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = motionSpatial(dampingRatio = 0.62f),
        label = "rail-icon-scale"
    )
    val railSource = remember { MutableInteractionSource() }
    val pressed by railSource.collectIsPressedAsState()
    val railCorner by animateDpAsState(
        targetValue = if (pressed) 12.dp else 20.dp,
        animationSpec = motionSpatialFluid(),
        label = "rail-item-corner"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(railCorner))
            .pressScale(railSource, 0.93f)
            .clickable(
                interactionSource = railSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = destination.icon,
                contentDescription = destination.title,
                tint = iconTint,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
            )
            Text(
                text = destination.shortTitle,
                color = labelTint,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
