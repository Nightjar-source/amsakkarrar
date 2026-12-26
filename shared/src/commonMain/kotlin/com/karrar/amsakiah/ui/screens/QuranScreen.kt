package com.karrar.amsakiah.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.ui.state.AppState
import com.karrar.amsakiah.ui.components.GlassCard
import com.karrar.amsakiah.ui.hero.LocalHeroAnimatedContentScope
import com.karrar.amsakiah.ui.hero.rememberReaderTitleHeroModifier
import com.karrar.amsakiah.ui.navigation.LocalSearchQuery
import com.karrar.amsakiah.ui.motion.effectsSpec
import com.karrar.amsakiah.ui.motion.pressScale
import com.karrar.amsakiah.ui.motion.spatialSpec
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import com.karrar.amsakiah.ui.platform.PlatformBackHandler
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.LocalKararPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * القرآن الكريم — المصحف الشريف:
 * - فهرس 114 سورة محلي (يعمل أوفلاين بالكامل — الأسماء/الأعداد/النوع).
 * - عند فتح سورة يُجلب نصها من مصدر عام (alquran.cloud) **عند الحاجة فقط**؛
 *   فشل الجلب لا يُعطّل التطبيق: تُعرض رسالة محترمة مع زر «إعادة المحاولة».
 */
@Composable
fun QuranScreen(
    state: AppState,
    contentPadding: PaddingValues,
    onReaderVisibilityChanged: (Boolean) -> Unit = {}
) {
    var openedNumber by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }
    var openedMushafPage by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }
    val opened = remember(openedNumber) {
        openedNumber?.let { num -> SURAHS.firstOrNull { it.number == num } }
    }

    // معالج الرجوع المحلي: عند فتح سورة، الرجوع يعود لفهرس السور أولاً ولا يخرج لليوم
    PlatformBackHandler(enabled = opened != null) {
        openedNumber = null
        openedMushafPage = null
    }

    LaunchedEffect(opened != null) { onReaderVisibilityChanged(opened != null) }

    val reduceMotion = rememberReduceMotion()

    // في وضع القراءة: يُلغى padding الشل (الذي كان يترك شريطَي الحالة/التنقل
    // بلون مختلف خلف القارئ ويكسر full-bleed) — القارئ يرسم خلفيته بنفسه إلى كل
    // الحواف ويحترم Inset الحالة داخليًا. فهرس السور يبقى بإزاحة الشل كما هي.
    val readerOpen = opened != null

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Container-Transform-like للقارئ: الداخلة تنزلق من تحت + تلاشٍ بنابض
        // المكاني الشبيه، والخارجة تنزلق وتعيد نفسها؛ بلا شفافية صفرية للداخلة.
        androidx.compose.animation.AnimatedContent(
            targetState = opened,
            transitionSpec = {
                val spatial = spatialSpec<androidx.compose.ui.unit.IntOffset>(reduceMotion)
                val effects = effectsSpec<Float>(reduceMotion)
                (
                    slideInVertically(animationSpec = spatial) { full -> full / 5 } +
                        fadeIn(animationSpec = effects)
                    ).togetherWith(
                        slideOutVertically(animationSpec = spatial) { full -> full / 5 } +
                            fadeOut(animationSpec = effects)
                    )
            },
            label = "quran-reader-transform"
        ) { surah ->
            // نطاق AnimatedContent الداخلي هو مرجع العنصر المشترك لعنوان السورة ← عنوان القارئ.
            CompositionLocalProvider(LocalHeroAnimatedContentScope provides this) {
                when (surah) {
                    null -> QuranIndex(
                        contentPadding = contentPadding,
                        onOpen = { openedMushafPage = null; openedNumber = it.number },
                        onOpenAtPage = { target, page -> openedMushafPage = page; openedNumber = target.number }
                    )
                    else -> QuranReader(
                        state = state,
                        surah = surah,
                        initialMushafPage = openedMushafPage,
                        onClose = { openedNumber = null; openedMushafPage = null }
                    )
                }
            }
        }
    }
}

/** تطبيع الأرقام العربية/الفارسية إلى لاتينية حتى يعمل البحث بالرقم من أي لوحة مفاتيح. */
private fun normalizeDigits(input: String): String = buildString(input.length) {
    input.forEach { ch ->
        when (ch) {
            in '٠'..'٩' -> append('0' + (ch - '٠'))
            in '۰'..'۹' -> append('0' + (ch - '۰'))
            else -> append(ch)
        }
    }
}

@Composable
private fun QuranIndex(
    contentPadding: PaddingValues,
    onOpen: (SurahInfo) -> Unit,
    onOpenAtPage: (SurahInfo, Int) -> Unit
) {
    val query = LocalSearchQuery.current.value
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val q = remember(query) { normalizeDigits(query.trim()) }
    // بحث برقم صفحة المصحف الرسمي (1..604): يعرض الصفحة والسور التي تقع ضمنها دون الحاجة لفتح السورة.
    val pageQuery = remember(q) { q.toIntOrNull()?.takeIf { it in 1..604 } }
    val pageSurahs = remember(pageQuery) {
        if (pageQuery == null) emptyList()
        else SURAHS.filter { surah ->
            pageQuery in com.karrar.amsakiah.core.quran.QuranPages.surahStartPage(surah.number)..
                com.karrar.amsakiah.core.quran.QuranPages.surahEndPage(surah.number)
        }
    }
    val filtered = remember(q) {
        if (q.isBlank()) SURAHS
        else SURAHS.filter { surah ->
            surah.name.contains(q, ignoreCase = true) ||
                surah.number.toString() == q
        }
    }
    val hMargin = com.karrar.amsakiah.ui.adaptive.adaptiveHorizontalMargin()
    val columns = com.karrar.amsakiah.ui.adaptive.adaptiveCardColumns()
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = hMargin + contentPadding.calculateStartPadding(layoutDirection),
                end = hMargin + contentPadding.calculateEndPadding(layoutDirection),
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (pageQuery != null && pageSurahs.isNotEmpty()) {
                item(
                    key = "mushaf-page-result-$pageQuery",
                    span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }
                ) {
                    QuranPageSearchCard(
                        page = pageQuery,
                        surahs = pageSurahs,
                        onOpenAtPage = onOpenAtPage
                    )
                }
            }
            if (filtered.isEmpty() && pageQuery == null) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Text(
                        "لا توجد سورة بهذا الاسم — جرّب البحث بالاسم أو الرقم أو برقم الصفحة (1–604).",
                        color = KararColors.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 32.dp, horizontal = 8.dp)
                    )
                }
            }
            items(filtered, key = { it.number }) { surah ->
                RowSurah(surah, onOpen)
            }
        }
    }
}

/** بطاقة نتيجة البحث برقم صفحة المصحف: رقم الصفحة الرسمي والسور الواقعة فيها وزر فتح مباشر للصفحة. */
@Composable
private fun QuranPageSearchCard(
    page: Int,
    surahs: List<SurahInfo>,
    onOpenAtPage: (SurahInfo, Int) -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        corner = 20.dp,
        color = KararColors.Gold.copy(alpha = 0.10f),
        borderColor = KararColors.Gold.copy(alpha = 0.45f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "صفحة $page",
                    color = KararColors.Gold,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "من 604",
                    color = KararColors.TextMuted,
                    fontSize = 10.sp
                )
            }
            surahs.forEach { surah ->
                val start = com.karrar.amsakiah.core.quran.QuranPages.surahStartPage(surah.number)
                val end = com.karrar.amsakiah.core.quran.QuranPages.surahEndPage(surah.number)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "${surah.name} (${surah.number})",
                            color = KararColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (start == end) "صفحتها الوحيدة $start" else "صفحاتها $start–$end",
                            color = KararColors.TextMuted,
                            fontSize = 10.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(KararColors.Gold.copy(alpha = 0.18f))
                            .border(1.dp, KararColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { onOpenAtPage(surah, page) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "فتح الصفحة",
                            color = KararColors.Gold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowSurah(surah: SurahInfo, onOpen: (SurahInfo) -> Unit) {
    val cardSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .pressScale(cardSource, 0.96f)
            .clickable(
                interactionSource = cardSource,
                indication = null,
                onClick = { onOpen(surah) }
            ),
        corner = 18.dp,
        color = KararColors.CardSoft,
        borderColor = KararColors.Border,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // رقم السورة داخل دائرة ذهبية — لا تظهر أعداد غريبة عند تغيير الثيم.
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(KararColors.Gold.copy(alpha = 0.16f))
                    .border(1.dp, KararColors.Gold.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = surah.number.toString(),
                    color = KararColors.Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = surah.name,
                    color = KararColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = rememberReaderTitleHeroModifier("content-${1000 + surah.number}")
                )
                val startPage = com.karrar.amsakiah.core.quran.QuranPages.surahStartPage(surah.number)
                val endPage = com.karrar.amsakiah.core.quran.QuranPages.surahEndPage(surah.number)
                val pageLabel = if (startPage == endPage) "صفحة $startPage" else "صفحات $startPage–$endPage"
                Text(
                    text = "${surah.revelation} · ${surah.verses} آية · $pageLabel",
                    color = KararColors.TextMuted,
                    fontSize = 10.sp
                )
            }
            Text(
                "‹",
                color = KararColors.TextMuted,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.sp
            )
        }
    }
}

/**
 * قارئ السورة — أوفلاين بالكامل: نص السورة محلي (`files/quran_texts.json`)،
 * ولا يُجلب أي شيء من الشبكة. يُعرض عبر القارئ الموحّد نفسه (خيارات + إخفاء).
 */
@Composable
private fun QuranReader(
    state: AppState,
    surah: SurahInfo,
    initialMushafPage: Int? = null,
    onClose: () -> Unit
) {
    var body by remember(surah.number) {
        mutableStateOf(com.karrar.amsakiah.core.quran.QuranTexts.formattedCached(surah.number))
    }

    LaunchedEffect(surah.number) {
        // تحميل المصحف + تنسيق السورة على Dispatchers.Default مع تحضير السورة المجاورة للتقليب الفوري.
        withContext(Dispatchers.Default) {
            if (!com.karrar.amsakiah.core.quran.QuranTexts.isLoaded) {
                runCatching {
                    com.karrar.amsakiah.resources.Res.readBytes("files/quran_texts.json")
                }.getOrNull()?.let { com.karrar.amsakiah.core.quran.QuranTexts.load(it) }
            }
            val loaded = com.karrar.amsakiah.core.quran.QuranTexts.formattedSurah(surah.number)
            body = loaded
            // تسخين صامت للسورة التالية والسابقة بالخلفية لأداء فوري (< 1ms) عند التقليب
            if (surah.number < 114) {
                runCatching { com.karrar.amsakiah.core.quran.QuranTexts.formattedSurah(surah.number + 1) }
            }
            if (surah.number > 1) {
                runCatching { com.karrar.amsakiah.core.quran.QuranTexts.formattedSurah(surah.number - 1) }
            }
        }
    }

    val text = body ?: run {
        // خلفية مصمتة من اللوحة نفسها — حتى لا تلمع خلفية الشل خلف رسالة التحميل
        Box(
            Modifier
                .fillMaxSize()
                .background(LocalKararPalette.current.surface),
            contentAlignment = Alignment.Center
        ) {
            Text("جارٍ فتح المصحف…", color = KararColors.TextMuted, fontSize = 12.sp)
        }
        return
    }

    // نسبة الكتاب الحقيقي: الجزء وصفحة المصحف (مصحف المدينة) بجوار النوع وعدد الآيات.
    val surahStartPage = com.karrar.amsakiah.core.quran.QuranPages.surahStartPage(surah.number)
    val surahJuz = com.karrar.amsakiah.core.quran.QuranPages.juzForPage(surahStartPage)

    UnifiedReaderScreen(
        contentId = 1000 + surah.number,
        title = "سورة ${surah.name}",
        subtitle = "${surah.revelation} · ${surah.verses} آية · الجزء $surahJuz · صفحة $surahStartPage",
        onBack = onClose,
        bodyText = text,
        initialMushafPage = initialMushafPage,
        isFavorite = 1000 + surah.number in state.settings.favoriteJinanItems,
        onToggleFavorite = {
            state.update { s ->
                val id = 1000 + surah.number
                val next = if (id in s.favoriteJinanItems) s.favoriteJinanItems - id else s.favoriteJinanItems + id
                s.copy(favoriteJinanItems = next)
            }
        },
        onSaveNote = { note ->
            state.update { s -> s.copy(notes = s.notes + note) }
            state.showToast(
                "حُفظت في «المهام والملاحظات»",
                com.karrar.amsakiah.ui.state.ToastKind.SUCCESS,
                section = com.karrar.amsakiah.ui.state.ToastSection.QURAN
            )
        }
    )
}

