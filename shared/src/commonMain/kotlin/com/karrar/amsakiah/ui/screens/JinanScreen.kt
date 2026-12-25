package com.karrar.amsakiah.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.core.jinan.JinanContentData
import com.karrar.amsakiah.core.jinan.JinanItem
import com.karrar.amsakiah.ui.hero.rememberReaderTitleHeroModifier
import com.karrar.amsakiah.ui.navigation.LocalSearchQuery
import com.karrar.amsakiah.ui.motion.pressScale
import com.karrar.amsakiah.ui.theme.KararColors

/**
 * شاشة «مفاتيح الجنان» — أبواب وفصول كأنها «أبواب» تُطوى وتُفتح:
 * - العنوان في الشريط العلوي الموحّد فقط (لا تكرار داخل الشاشة).
 * - موضع «البحث» في شريط العنوان (دائرة) — تقرأه هذه الشاشة عبر [LocalSearchQuery].
 * - الباب (باب/فصل/قسم) = صف عنوان + شارة عدد + سهم يتدوّر عند الطيّ.
 * - حالة الطيّ تُحفظ عبر [rememberSaveable] — تبقى بعد التنقل وإعادة التشغيل.
 */
@Composable
fun JinanScreen(
    contentPadding: PaddingValues,
    onOpenReader: (jinanItem: JinanItem) -> Unit
) {
    val query = LocalSearchQuery.current.value

    // فهرس كامل — يُسترجع من الذاكرة (by lazy) فلا تقلق Composition عن عمد.
    val parts = remember { JinanContentData.bookParts }

    // حالة الطيّ محفوظة: كل «باب» مطوي يُسجَّل بمعرّفه — تبقى بعد التنقل والإرثاء.
    val collapsedIds = rememberSaveable(
        saver = listSaver(
            save = { it.toList() },
            restore = { mutableStateListOf<String>().apply { addAll(it) } }
        )
    ) { mutableStateListOf<String>() }

    fun toggle(id: String) {
        if (id in collapsedIds) collapsedIds.remove(id) else collapsedIds.add(id)
    }

    val filteredParts = remember(query) {
        if (query.isBlank()) parts
        else {
            val q = query.trim().lowercase()
            parts.mapNotNull { part ->
                val matchingChapters = part.chapters.mapNotNull { chapter ->
                    val matchingSections = chapter.sections.mapNotNull { section ->
                        val matchingItems = section.items.filter { item ->
                            item.title.lowercase().contains(q)
                        }
                        if (matchingItems.isNotEmpty()) section.copy(items = matchingItems) else null
                    }
                    if (matchingSections.isNotEmpty()) chapter.copy(sections = matchingSections) else null
                }
                if (matchingChapters.isNotEmpty()) part.copy(chapters = matchingChapters) else null
            }
        }
    }

    // عند البحث: كل «الأبواب» تُفتح تلقائيًا لتظهر النتائج.
    val isSearching = query.isNotBlank()

    val layout = com.karrar.amsakiah.ui.adaptive.rememberAppAdaptiveLayout()
    val hMargin = com.karrar.amsakiah.ui.adaptive.adaptiveHorizontalMargin()
    val useTwoCols = !layout.widthSizeClass.let { it == com.karrar.amsakiah.ui.adaptive.AppWidthSizeClass.COMPACT }
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // تمثيل مسطّح للصفوف الظاهرة فقط ثم عرضها داخل LazyColumn: لا تُبنى مئات
        // العناصر المخفية عند فتح «مفاتيح الجنان» (سبَب التجمد السابق)، ولا طبقات
        // Offscreen ثقيلة لكل مستوى طي.
        val rows = remember(filteredParts, isSearching, collapsedIds.toList(), useTwoCols) {
            buildList<JinanRow> {
                filteredParts.forEach { part ->
                    val partId = "part:${part.id}"
                    val partCollapsed = !isSearching && partId in collapsedIds
                    add(
                        JinanRow.Header(
                            key = partId,
                            title = part.title,
                            count = part.chapters.sumOf { c -> c.sections.sumOf { s -> s.items.size } },
                            level = HeaderLevel.PART,
                            collapsed = partCollapsed,
                            toggleId = partId
                        )
                    )
                    if (partCollapsed) return@forEach
                    part.chapters.forEach { chapter ->
                        val chapterId = "chapter:${chapter.id}"
                        val chapterCollapsed = !isSearching && chapterId in collapsedIds
                        add(
                            JinanRow.Header(
                                key = chapterId,
                                title = chapter.title,
                                count = chapter.sections.sumOf { s -> s.items.size },
                                level = HeaderLevel.CHAPTER,
                                collapsed = chapterCollapsed,
                                toggleId = chapterId
                            )
                        )
                        if (chapterCollapsed) return@forEach
                        chapter.sections.forEach { section ->
                            val sectionId = "section:${section.id}"
                            val sectionCollapsed = !isSearching && sectionId in collapsedIds
                            add(
                                JinanRow.Header(
                                    key = sectionId,
                                    title = section.title,
                                    count = section.items.size,
                                    level = HeaderLevel.SECTION,
                                    collapsed = sectionCollapsed,
                                    toggleId = sectionId
                                )
                            )
                            if (sectionCollapsed) return@forEach
                            if (useTwoCols) {
                                section.items.chunked(2).forEachIndexed { index, pair ->
                                    add(JinanRow.Items("items:$sectionId:$index", pair))
                                }
                            } else {
                                section.items.forEachIndexed { index, item ->
                                    add(JinanRow.Items("items:$sectionId:$index", listOf(item)))
                                }
                            }
                        }
                    }
                }
            }
        }
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = hMargin + contentPadding.calculateStartPadding(layoutDirection),
                end = hMargin + contentPadding.calculateEndPadding(layoutDirection),
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = rows,
                key = { it.key },
                contentType = { row -> if (row is JinanRow.Header) row.level else 0 }
            ) { row ->
                when (row) {
                    is JinanRow.Header -> ExpandableHeader(
                        title = row.title,
                        count = row.count,
                        level = row.level,
                        collapsed = row.collapsed,
                        onToggle = { toggle(row.toggleId) }
                    )
                    is JinanRow.Items -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.items.forEach { item ->
                            Box(Modifier.weight(1f)) {
                                JinanItemRow(item) { onOpenReader(item) }
                            }
                        }
                        if (useTwoCols && row.items.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (filteredParts.isEmpty()) {
                item {
                    Text(
                        "لا توجد نتائج لـ«$query» — جرّب البحث بكلمات أخرى.",
                        color = KararColors.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 32.dp, horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

/** صف مسطّح داخل [LazyColumn] — ترويسة باب/فصل/قسم أو صف عناصر (عنصر/عنصران). */
private sealed interface JinanRow {
    val key: String

    data class Header(
        override val key: String,
        val title: String,
        val count: Int,
        val level: HeaderLevel,
        val collapsed: Boolean,
        val toggleId: String
    ) : JinanRow

    data class Items(
        override val key: String,
        val items: List<JinanItem>
    ) : JinanRow
}

/** مستوى العنوان: باب / فصل / قسم. */
private enum class HeaderLevel { PART, CHAPTER, SECTION }

/** رأس «باب» — يُطوى/يُفتح بالنقر، ويحمل شارة عدد العناصر والسهم يتدوّر. */
@Composable
private fun ExpandableHeader(
    title: String,
    count: Int,
    level: HeaderLevel,
    collapsed: Boolean,
    onToggle: () -> Unit
) {
    // مؤشر الاتجاه: مطوِيًّا «▼» (0°) ومفتوحًا «▲» (180°) — الاتجاه البديهي لكل «دين>ملف».
    val arrowRotation by animateFloatAsState(
        targetValue = if (collapsed) 0f else 180f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.7f,
            stiffness = 380f
        ),
        label = "jinan-arrow"
    )

    // المستطيلات لا تتمدد على الشاشات العريضة/المطوية — تُقيَّد بأقل من القياس 560dp
    // وتبقى مركزية بدل أن تُمطّ. (معيار التكيّف: عنوان قسم لا يحتاج عرضًا أطول من هذا.)
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        when (level) {
            HeaderLevel.PART -> PartHeader(title, count, collapsed, arrowRotation, onToggle)
            HeaderLevel.CHAPTER -> ChapterHeader(title, count, collapsed, arrowRotation, onToggle)
            HeaderLevel.SECTION -> SectionHeader(title, count, collapsed, arrowRotation, onToggle)
        }
    }
}

/** الباب — ترويسة كتاب: ««ـ الباب الأول ـ»» بخط كوفي صغير وخطوط شعرية جانبية. */
@Composable
private fun PartHeader(
    title: String,
    count: Int,
    collapsed: Boolean,
    arrowRotation: Float,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        KararColors.Gold.copy(alpha = 0.16f),
                        KararColors.CardSoft,
                        KararColors.Gold.copy(alpha = 0.16f)
                    )
                )
            )
            .border(1.dp, KararColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // خط شعري ذهبي + أيقونة الباب المخصّصة + العنوان بخط كوفي ريم — ثلاثية «باب كتاب».
        Box(
            Modifier
                .width(22.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(KararColors.Gold)
        )
        Spacer(Modifier.width(10.dp))
        Icon(
            imageVector = com.karrar.amsakiah.ui.theme.JinanGlyphs.icon(title),
            contentDescription = null,
            tint = KararColors.Gold,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = KararColors.Gold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp,
            fontFamily = com.karrar.amsakiah.ui.theme.KararFonts.ReemKufi,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$count",
            color = KararColors.TextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = if (collapsed) "فتح" else "طيّ",
            tint = KararColors.Gold,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = arrowRotation }
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .width(22.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(KararColors.Gold)
        )
    }
}

/** الفصل — عنوان رئيسي أكثر وضوحًا، بنقطة ذهبية وريشة بسيطة. */
@Composable
private fun ChapterHeader(
    title: String,
    count: Int,
    collapsed: Boolean,
    arrowRotation: Float,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(KararColors.CardSoft)
            .border(1.dp, KararColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = com.karrar.amsakiah.ui.theme.JinanGlyphs.icon(title),
            contentDescription = null,
            tint = KararColors.Gold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = KararColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$count",
            color = KararColors.TextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = if (collapsed) "فتح" else "طيّ",
            tint = KararColors.TextMuted,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = arrowRotation }
        )
    }
}

/** القسم («أعمال رمضان»/«التعقيبات») — اللوح الديني الأبرز: ۞ + كوفي ريم + زخرفة جانبية. */
@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    collapsed: Boolean,
    arrowRotation: Float,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        KararColors.Teal.copy(alpha = 0.20f),
                        KararColors.CardSoft
                    )
                )
            )
            .border(1.dp, KararColors.Teal.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = com.karrar.amsakiah.ui.theme.JinanGlyphs.icon(title),
            contentDescription = null,
            tint = KararColors.Gold,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = KararColors.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 19.sp,
            fontFamily = com.karrar.amsakiah.ui.theme.KararFonts.ReemKufi,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$count",
            color = KararColors.Gold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = if (collapsed) "فتح" else "طيّ",
            tint = KararColors.Teal,
            modifier = Modifier
                .size(19.dp)
                .graphicsLayer { rotationZ = arrowRotation }
        )
    }
}

@Composable
private fun JinanItemRow(item: JinanItem, onClick: () -> Unit) {
    val rowSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .pressScale(rowSource, 0.96f)
            .clickable(
                interactionSource = rowSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(KararColors.Teal.copy(alpha = 0.8f))
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = item.title,
            color = KararColors.TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .then(rememberReaderTitleHeroModifier("content-${item.id}")),
            lineHeight = 18.sp
        )
    }
}

/**
 * تُعرض حين لا يوجد نص مفتوح بعد (الشاشات اللوحية/المتوسطة) — اللوحة اليمنى
 * من مشهد «القائمة-التفصيل» تبقى فارغة حتى يختار المستخدم نصًا.
 */
@Composable
internal fun JinanDetailPlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Key,
                contentDescription = null,
                tint = KararColors.Gold.copy(alpha = 0.85f),
                modifier = Modifier.size(54.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "اختر نصًا من «مفاتيح الجنان»",
                color = KararColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "تظهر الأدعية والصلوات والزيارات مباشرة في هذه اللوحة.",
                color = KararColors.TextMuted,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
        }
    }
}
