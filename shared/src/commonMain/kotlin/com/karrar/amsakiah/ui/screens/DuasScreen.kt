package com.karrar.amsakiah.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.ime
import com.karrar.amsakiah.ui.components.platformImeNestedScroll
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.core.data.ShiaDuaItem
import com.karrar.amsakiah.core.data.ShiaDuasLibrary
import com.karrar.amsakiah.ui.adaptive.contentEnd
import com.karrar.amsakiah.ui.adaptive.contentStart
import com.karrar.amsakiah.ui.navigation.LocalSearchQuery
import com.karrar.amsakiah.ui.components.SectionTitle
import com.karrar.amsakiah.ui.hero.LocalHeroAnimatedContentScope
import com.karrar.amsakiah.ui.hero.rememberReaderTitleHeroModifier
import com.karrar.amsakiah.ui.motion.effectsSpec
import com.karrar.amsakiah.ui.motion.pressScale
import com.karrar.amsakiah.ui.motion.spatialSpec
import com.karrar.amsakiah.ui.player.DuaPlayerController
import com.karrar.amsakiah.ui.platform.PlatformBackHandler
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.KararTokens

/**
 * قسم الأدعية:
 * - فهرس قابل للبحث والتصنيف.
 * - كل دعاء يُفتح في شاشة مستقلة عبر معرّفه (id) لا في نافذة منبثقة.
 * - زر/إيماءة الرجوع تعيد إلى الفهرس (مع دعم Predictive Back).
 */
@Composable
fun DuasScreen(
    contentPadding: PaddingValues,
    player: DuaPlayerController,
    backSignal: Int = 0,
    onDetailVisibilityChanged: (Boolean) -> Unit = {},
    onDetailTitleChanged: (String?) -> Unit = {}
) {
    var selectedId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    val selected = ShiaDuasLibrary.byId(selectedId)
    // «تقليل الحركة»: تبديل الفهرس/الدعاء بتلاشٍ قصير بلا انزلاق.
    val reduceMotion = rememberReduceMotion()

    // الشل يعرض اسم الدعاء في شريط العنوان الموحّد نفسه (لا شريط ثانٍ).
    LaunchedEffect(selected?.id) {
        onDetailTitleChanged(selected?.title)
        onDetailVisibilityChanged(selected != null)
    }

    // زر الرجوع في الشريط الموحّد يغلق التفاصيل ويعيد الفهرس.
    LaunchedEffect(backSignal) {
        if (backSignal > 0) selectedId = null
    }

    PlatformBackHandler(enabled = selected != null) { selectedId = null }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                if (targetState != null) {
                    // دخول شاشة الدعاء: انزلاق خفيف من جهة البداية + تلاشٍ نابض.
                    (
                        slideInHorizontally(animationSpec = spatialSpec(reduceMotion)) { it / 4 } +
                            fadeIn(animationSpec = effectsSpec(reduceMotion))
                        ).togetherWith(
                        slideOutHorizontally(animationSpec = spatialSpec(reduceMotion)) { -it / 6 } +
                            fadeOut(animationSpec = effectsSpec(reduceMotion))
                        )
                } else {
                    // العودة إلى الفهرس: عكس الاتجاه.
                    (
                        slideInHorizontally(animationSpec = spatialSpec(reduceMotion)) { -it / 6 } +
                            fadeIn(animationSpec = effectsSpec(reduceMotion))
                        ).togetherWith(
                        slideOutHorizontally(animationSpec = spatialSpec(reduceMotion)) { it / 4 } +
                            fadeOut(animationSpec = effectsSpec(reduceMotion))
                        )
                }
            },
            label = "dua-navigation"
        ) { item ->
            // نطاق AnimatedContent الداخلي هو مرجع العنصر المشترك لعنوان بطاقة الدعاء ← عنوان القارئ.
            CompositionLocalProvider(LocalHeroAnimatedContentScope provides this) {
            if (item == null) {
                DuaList(
                    contentPadding = contentPadding,
                    bottomInset = if (player.hasTrack) KararTokens.Size.playerDockHeight else 0.dp,
                    onSelect = { selectedId = it.id },
                    onPlay = { player.play(it) },
                    player = player
                )
            } else {
                // القارئ الموحّد — نفس تصميم القرآن/الجنان: عناصر مفاتيح الجنان تُفتح مباشرة عبر contentId بلا استهلاك رام إضافي.
                val duaPlaying = player.currentId == item.id && player.playing
                UnifiedReaderScreen(
                    contentId = item.jinanId ?: 0,
                    title = item.title,
                    subtitle = item.category,
                    onBack = { selectedId = null },
                    onTitleChange = { /* يُمرَّر للشل تلقائيًا عبر LaunchedEffect */ },
                    bodyText = item.arabicText.takeIf { it.isNotBlank() },
                    heroKey = "dua-${item.id}",
                    playerSlot = if (item.hasAudio) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(KararColors.Gold)
                                    .clickable { player.play(item) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (duaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (duaPlaying) "إيقاف مؤقت" else "تشغيل التسجيل",
                                    tint = KararColors.OnGold,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    } else {
                        null
                    }
                )
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DuaList(
    contentPadding: PaddingValues,
    bottomInset: Dp,
    onSelect: (ShiaDuaItem) -> Unit,
    onPlay: (ShiaDuaItem) -> Unit,
    player: DuaPlayerController
) {
    val all = remember { ShiaDuasLibrary.duasList }
    val query = LocalSearchQuery.current.value
    var category by remember { mutableStateOf<String?>(null) }

    val categories = remember { all.map { it.category }.distinct() }
    val filtered = remember(query, category) {
        val q = query.trim()
        all.filter { item ->
            (category == null || item.category == category) &&
                (q.isEmpty() || item.title.contains(q) || item.subtitle.contains(q) || item.category.contains(q) || item.arabicText.contains(q))
        }
    }

    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val hMargin = com.karrar.amsakiah.ui.adaptive.adaptiveHorizontalMargin()
    val columns = com.karrar.amsakiah.ui.adaptive.adaptiveCardColumns(phoneLandscapeCols = 2)

    LazyVerticalGrid(
        columns = columns,
        modifier = Modifier
            .fillMaxWidth()
            .platformImeNestedScroll(),
        // هوامش Material 3 Adaptive متناسقة فوق مسافات الأمان عبر كل المقاسات
        contentPadding = PaddingValues(
            start = contentPadding.contentStart(hMargin),
            end = contentPadding.contentEnd(hMargin),
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + bottomInset + 8.dp + imeBottom
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    CategoryChip("الكل", category == null) { category = null }
                }
                items(categories) { cat ->
                    CategoryChip(cat, category == cat) { category = if (category == cat) null else cat }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.fillMaxWidth()) {
                SectionTitle("الأدعية والمناجاة (${filtered.size})")
            }
        }

        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = if (query.isNotBlank()) {
                        "لا توجد نتائج لـ«${query.trim()}» — جرّب كلمة أخرى."
                    } else {
                        "لا توجد أدعية في هذا التصنيف بعد."
                    },
                    color = KararColors.TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 28.dp)
                )
            }
        }

        items(
            count = filtered.size,
            key = { index -> filtered[index].id }
        ) { index ->
            val item = filtered[index]
            DuaCard(
                item = item,
                isCurrent = player.currentId == item.id,
                isPlaying = player.currentId == item.id && player.playing,
                isPreparing = player.currentId == item.id && player.durationMs <= 0L,
                onClick = { onSelect(item) },
                onPlay = { onPlay(item) }
            )
        }
    }
}

/**
 * بطاقة دعاء — عمود أيقونة دائري بلا مستطيلات:
 * دائرة زجاجية ٧٢dp تحيطها حدود ذهبية خفيفة، الأيقونة ٣٢dp،
 * والعنوان (سطران كحد أقصى، موسّط) تحتها، ثم الفئة بخط صغير.
 * زر التشغيل يجلس كشارة صغيرة أسفل يمين الدائرة عند وجود صوت.
 */
@Composable
private fun DuaCard(
    item: ShiaDuaItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isPreparing: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit
) {
    val cardSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pressScale(cardSource, 0.95f)
            .clickable(
                interactionSource = cardSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            // الدائرة الزجاجية
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCurrent) KararColors.Gold.copy(alpha = 0.28f)
                        else KararColors.CardSoft
                    )
                    .then(
                        if (isCurrent) Modifier.border(2.dp, KararColors.Gold, CircleShape)
                        else Modifier.border(1.dp, KararColors.Border, CircleShape)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = com.karrar.amsakiah.ui.theme.DuaGlyphs.iconFor(item),
                    contentDescription = null,
                    tint = if (isCurrent) KararColors.Gold else KararColors.TextPrimary.copy(alpha = 0.9f),
                    modifier = Modifier.size(32.dp)
                )
            }
            // زر التشغيل الصوتي كشارة على الدائرة
            if (item.hasAudio) {
                val playSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .pressScale(playSource, 0.88f)
                        .background(
                            if (isCurrent) KararColors.Gold else KararColors.CardSoft
                        )
                        .border(1.dp, KararColors.Border, CircleShape)
                        .clickable(
                            interactionSource = playSource,
                            indication = LocalIndication.current,
                            onClick = onPlay
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = if (isCurrent) KararColors.OnGold else KararColors.Gold,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = item.title,
            color = if (isCurrent) KararColors.Gold else KararColors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = rememberReaderTitleHeroModifier("dua-${item.id}")
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = item.category,
            color = KararColors.TextMuted,
            fontSize = 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val chipSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(shape)
            .pressScale(chipSource, 0.93f)
            .background(
                if (selected) KararColors.Gold else KararColors.CardSoft,
                shape
            )
            .border(1.dp, KararColors.Border, shape)
            .clickable(
                interactionSource = chipSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) KararColors.OnGold else KararColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
