package com.karrar.amsakiah.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import com.karrar.amsakiah.ui.components.platformImeNestedScroll
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import com.karrar.amsakiah.ui.motion.motionEffects
import com.karrar.amsakiah.ui.motion.motionSpatial
import com.karrar.amsakiah.ui.motion.motionSpatialFluid
import com.karrar.amsakiah.ui.motion.pressScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.karrar.amsakiah.core.jinan.JinanContentData
import com.karrar.amsakiah.core.jinan.JinanItem
import com.karrar.amsakiah.ui.state.AppState
import com.karrar.amsakiah.ui.components.GlassCard
import com.karrar.amsakiah.ui.components.SectionTitle
import com.karrar.amsakiah.ui.hero.rememberReaderTitleHeroModifier
import com.karrar.amsakiah.ui.theme.KararColors

/**
 * المهام والملاحظات — تبدأ فارغة (بلا أعمال جاهزة):
 *
 * 1) «محفوظاتي من «مفاتيح الجنان»» — كل نص نجّمه المستخدم ⭐ في القارئ يظهر هنا،
 *    مع اسم القسم، ويُفتح بالضغط عليه داخل القارئ نفسه.
 * 2) «ملاحظاتي» — ملاحظات حرة سريعة محلية بحتا.
 *
 * حذف من قائمة المهام المتراكمة سابقًا (اللي كانت 710 بواً مهمل) ليكون للمستخدم
 * الانطلاقة النظيفة: لا شيء مسبق، فقط ما اختاره بنفسه.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    state: AppState,
    contentPadding: PaddingValues,
    onOpenJinanReader: (JinanItem) -> Unit
) {
    val settings = state.settings
    var noteText by rememberSaveable { mutableStateOf("") }
    // الملاحظة المضافة لتوّها (تظهر بحركة سائلة) + الفهرس الذي يُحذف بعد انكماشه.
    var justAddedNote by remember { mutableStateOf<String?>(null) }
    var leavingNoteIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(justAddedNote) {
        if (justAddedNote != null) {
            delay(320)
            justAddedNote = null
        }
    }
    LaunchedEffect(leavingNoteIndex) {
        val idx = leavingNoteIndex ?: return@LaunchedEffect
        delay(260)
        leavingNoteIndex = null
        state.update { s ->
            if (idx in s.notes.indices) {
                s.copy(notes = s.notes.toMutableList().apply { removeAt(idx) })
            } else s
        }
    }
    // مساحة تمرير إضافية بمقدار عمق لوحة المفاتيح — الحقل المركّز يبقى ظاهرًا
    // أثناء الكتابة، وبلا قفزة عند إغلاقها (اللقطة لا تتقلص، فقط التمرير يتقدم).
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()

    // محفوظاتي من «مفاتيح الجنان» — نجّم القارئ ⇒ تظهر هنا فورًا.
    val favorites = settings.favoriteJinanItems.mapNotNull { id -> JinanContentData.findItemById(id) }

    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .platformImeNestedScroll(),
        contentPadding = PaddingValues(
            start = 16.dp + contentPadding.calculateStartPadding(layoutDirection),
            end = 16.dp + contentPadding.calculateEndPadding(layoutDirection),
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp + imeBottom
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // العنوان في الشريط العلوي الموحّد فقط — بلا تكرار داخل الشاشة.
        // ---------- المجموعة الأولى: محفوظاتي من «القرآن ومفاتيح الجنان» ----------
        item { SectionTitle("⭐ محفوظاتي (${favorites.size})") }
        if (favorites.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    corner = 18.dp,
                    color = KararColors.CardSoft,
                    borderColor = KararColors.Border,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(KararColors.CardSoft)
                                .border(1.dp, KararColors.Border, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = KararColors.Gold.copy(alpha = 0.9f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "لا توجد عناصر محفوظة بعد",
                            color = KararColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "اضبط ⭐ داخل القرآن الكريم أو مفاتيح الجنان، ثم شاهدها هنا.",
                            color = KararColors.TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 17.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        items(favorites, key = { "fav-${it.id}" }) { item ->
            val isQuran = item.id in 1001..1114
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(KararColors.CardSoft)
                    .border(1.dp, KararColors.Border, RoundedCornerShape(16.dp))
                    .clickable { onOpenJinanReader(item) }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isQuran) KararColors.Gold.copy(alpha = 0.16f) else KararColors.Purple.copy(alpha = 0.14f))
                        .border(1.dp, if (isQuran) KararColors.Gold.copy(alpha = 0.45f) else KararColors.Purple.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = if (isQuran) KararColors.Gold else KararColors.Purple,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.title,
                        color = KararColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = rememberReaderTitleHeroModifier("content-${item.id}")
                    )
                    Text(
                        if (isQuran) "القرآن الكريم" else "مفاتيح الجنان",
                        color = KararColors.TextMuted,
                        fontSize = 9.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                // نجمة مزالة — إزالة من المفضلة
                Icon(
                    Icons.Filled.Star,
                    contentDescription = "إزالة من المحفوظات",
                    tint = KararColors.Gold,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable {
                            state.update { s -> s.copy(favoriteJinanItems = s.favoriteJinanItems - item.id) }
                        }
                )
            }
        }

        // ---------- المجموعة الثانية: ملاحظاتي ----------
        item { SectionTitle("ملاحظاتي") }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // اتجاه الحقل يتبع أول حرف ذي اتجاه: عربي ⇒ RTL، إنجليزي ⇒ LTR.
                val fieldDir = if (isLatinFirst(noteText)) LayoutDirection.Ltr else LayoutDirection.Rtl
                CompositionLocalProvider(LocalLayoutDirection provides fieldDir) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("اكتب ملاحظة سريعة…", fontSize = 12.sp) },
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true
                    )
                }
                // زر + متحوّل الشكل (M3 Expressive): دائرة عند الفراغ ⇒ مربّع مستدير عند وجود نص،
                // والزوايا تُقصّ بنفس الشكل المتحرك فلا يظهر مربع خلف الدائرة أثناء الضغط.
                val addSource = remember { MutableInteractionSource() }
                val addCorner by animateDpAsState(
                    targetValue = if (noteText.isNotBlank()) 16.dp else 26.dp,
                    animationSpec = motionSpatialFluid(),
                    label = "note-add-morph"
                )
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .pressScale(addSource, 0.90f)
                        .clip(RoundedCornerShape(addCorner))
                        .background(KararColors.Gold)
                        .clickable(
                            interactionSource = addSource,
                            indication = LocalIndication.current
                        ) {
                            val text = noteText.trim()
                            if (text.isNotEmpty()) {
                                state.update { s -> s.copy(notes = listOf(text) + s.notes) }
                                justAddedNote = text
                                noteText = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "إضافة ملاحظة",
                        tint = KararColors.OnGold,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        items(settings.notes.size) { index ->
            val note = settings.notes[index]
            val isNew = note == justAddedNote && index == 0
            var shown by remember(note, index) { mutableStateOf(!isNew) }
            LaunchedEffect(isNew) {
                if (isNew) shown = true
            }
            AnimatedVisibility(
                visible = shown && leavingNoteIndex != index,
                enter = fadeIn(animationSpec = motionEffects()) +
                    slideInVertically(animationSpec = motionSpatial()) { -it / 3 } +
                    expandVertically(animationSpec = motionSpatial()),
                exit = fadeOut(animationSpec = motionEffects()) +
                    slideOutVertically(animationSpec = motionSpatial()) { -it / 3 } +
                    shrinkVertically(animationSpec = motionSpatial()),
                label = "note-item-$index"
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    corner = 16.dp,
                    color = KararColors.CardSoft,
                    borderColor = KararColors.Border,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val noteDir = if (isLatinFirst(note)) LayoutDirection.Ltr else LayoutDirection.Rtl
                        CompositionLocalProvider(LocalLayoutDirection provides noteDir) {
                            Text(
                                note,
                                color = KararColors.TextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val delSource = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .pressScale(delSource, 0.88f)
                                .clip(CircleShape)
                                .background(KararColors.Danger.copy(alpha = 0.12f))
                                .clickable(
                                    interactionSource = delSource,
                                    indication = LocalIndication.current
                                ) {
                                    if (leavingNoteIndex == null) leavingNoteIndex = index
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "حذف الملاحظة",
                                tint = KararColors.Danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** هل أول حرف ذي اتجاه في النص لاتيني؟ (لتوجيه الملاحظات العربية/الإنجليزية تلقائيًا). */
private fun isLatinFirst(text: String): Boolean {
    for (ch in text) {
        if (ch.isLetter()) {
            return ch in 'A'..'Z' || ch in 'a'..'z' || ch.code in 0x00C0..0x024F || ch.code in 0x1E00..0x1EFF
        }
    }
    return false
}
