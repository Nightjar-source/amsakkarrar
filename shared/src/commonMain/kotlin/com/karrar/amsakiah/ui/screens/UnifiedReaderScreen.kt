package com.karrar.amsakiah.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import com.karrar.amsakiah.ui.components.formatReaderNumber
import com.karrar.amsakiah.ui.components.systemPrefersEasternDigits
import com.karrar.amsakiah.ui.motion.effectsSpec
import com.karrar.amsakiah.ui.motion.motionEffects
import com.karrar.amsakiah.ui.motion.motionSpatialFluid
import com.karrar.amsakiah.ui.motion.pressScale
import com.karrar.amsakiah.ui.motion.spatialFluidSpec
import com.karrar.amsakiah.ui.navigation.LocalAppState
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.karrar.amsakiah.ui.platform.PlatformBackHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import com.karrar.amsakiah.core.jinan.JinanContentTexts
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.KararFonts
import com.karrar.amsakiah.ui.theme.LocalKararPalette

/**
 * القارئ الموحّد — لأي محتوى قابل للقراءة: دعاء/زيارة/مفاتيح الجنان/قرآن.
 *
 * التصميم:
 * - يحترم مساحة الحالة (لا تداخل مع الساعة/الإشعارات) — edge-to-edge بلا شريط داخلي محشو.
 * - شريط علوي عائم [رجوع | العنوان | المفضلة] + **شريط أدوات أفقي واحد** تحته:
 *   [A−] [A+] | حجوم الخط | [أشكال خلفية القراءة الستة + «تلقائي»] | [تشكيل/بلا تشكيل] | [ملء الشاشة] —
 *   لا قوائم منسدلة، وكل تغيير يُطبَّق فورًا داخل نفس النافذة.
 * - الخلفية: «تلقائي» يتبع وضع التطبيق (داكن/فاتح)، أو خلفية مختارة يدويًا تحفظ حتى يغيّرها المستخدم.
 * - النص بخط «أميري» بمحاذاة **Justify** (توزيع الكلمات بالتساوي من اليمين إلى اليسار) — مظهر كتب وصحف منتظم.
 * - «قراءة بلا واجهة» تخفي كل شيء ما عدا نقطة استرجاع في الأسفل.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun UnifiedReaderScreen(
    contentId: Int,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onTitleChange: (String?) -> Unit = {},
    bodyText: String? = null,
    playerSlot: (@Composable () -> Unit)? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    /** تُستدعى بملاحظة المستخدم من القارئ مباشرة — «المهام والملاحظات» تبغيها هنا أيضًا. */
    onSaveNote: ((String) -> Unit)? = null,
    /** عبارة أو كلمة للانتقال مباشرة إليها (مثل يوم معين في أعمال الشهر أو صلاة ليلة معينة). */
    initialQuery: String? = null
) {
    PlatformBackHandler(enabled = true) { onBack() }

    LaunchedEffect(title) { onTitleChange(title) }

    val appState = LocalAppState.current
    val initialSettings = appState?.settings
    val reduceMotion = rememberReduceMotion()
    val useEasternDigits = remember { systemPrefersEasternDigits() }

    var fontSize by remember(contentId) { mutableFloatStateOf(21f) }
    var chromeVisible by remember { mutableStateOf(true) }
    var toolsVisible by remember { mutableStateOf(false) }
    var noteDialogVisible by remember { mutableStateOf(false) }
    var themeId by remember(appState) { mutableStateOf(initialSettings?.readerThemeId ?: "paper") }
    var withDiacritics by remember(appState) { mutableStateOf(initialSettings?.readerWithDiacritics ?: true) }
    var fontIndex by remember(appState) { mutableIntStateOf(initialSettings?.readerFontIndex ?: 0) }
    // 0: ورقة حقيقية تقلب أفقياً (كتاب)، 1: تمرير مستمر عمودي
    // الافتراضي تكيّفي: شاشات كبيرة/عريضة/تابلت/مطوية → كتاب بوجهين، هاتف عمودي → تمرير عمودي.
    var readingLayoutMode by remember(appState) { mutableIntStateOf(initialSettings?.readerLayoutMode ?: 1) }
    var layoutUserPicked by remember { mutableStateOf(false) }

    fun setThemeIdPersist(next: String) {
        themeId = next
        appState?.update { it.copy(readerThemeId = next) }
    }
    fun setWithDiacriticsPersist(next: Boolean) {
        withDiacritics = next
        appState?.update { it.copy(readerWithDiacritics = next) }
    }
    fun setFontIndexPersist(next: Int) {
        fontIndex = next
        appState?.update { it.copy(readerFontIndex = next) }
    }
    fun setLayoutModePersist(next: Int) {
        layoutUserPicked = true
        readingLayoutMode = next
        appState?.update { it.copy(readerLayoutMode = next) }
    }
    val scope = rememberCoroutineScope()

    var loadedJinan by remember(contentId, bodyText) {
        mutableStateOf(
            if (bodyText != null || contentId <= 0) null
            else JinanContentTexts.getProcessed(contentId).takeIf { it.isNotBlank() }
        )
    }
    LaunchedEffect(contentId, bodyText) {
        if (bodyText == null && contentId > 0) {
            if (!JinanContentTexts.isLoaded.value) {
                appState?.prepareJinanContent()
            }
            val text = JinanContentTexts.getProcessedAsync(contentId)
            if (text.isNotBlank()) loadedJinan = text
        }
    }

    val body = remember(contentId, bodyText, loadedJinan, subtitle) {
        if (bodyText != null) {
            bodyText
        } else {
            val content = loadedJinan ?: JinanContentTexts.getProcessed(contentId).ifBlank { "" }
            if (content.isBlank()) {
                ""
            } else {
                val isQuranSurah = contentId in 901..1014 || contentId in 1001..1114
                val isTawbah = contentId == 909 || contentId == 1009
                val alreadyHasBismillah = anyBismillahLineRegex.containsMatchIn(content.take(180))
                buildString {
                    if (!isQuranSurah && !isTawbah && !alreadyHasBismillah) {
                        append("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n\n")
                    }
                    if (subtitle.isNotBlank() && !content.startsWith(subtitle) && !content.contains(subtitle)) {
                        append(subtitle).append("\n\n")
                    }
                    append(content)
                }
            }
        }
    }

    // رقم السورة إن كان القارئ يعرض مصحفًا (1001..1114 أو الترقيم القديم 901..1014).
    // يُستخدم لترقيم الصفحات بترقيم مصحف المدينة الحقيقي عبر QuranPages.
    val quranSurah = remember(contentId) {
        when (contentId) {
            in 1001..1114 -> contentId - 1000
            in 901..1014 -> contentId - 900
            else -> 0
        }
    }

    val theme = readerTheme(themeId)
    val readerFonts = listOf(
        KararFonts.Amiri to "أميري",
        KararFonts.ReemKufi to "كوفي",
        androidx.compose.ui.text.font.FontFamily.Serif to "Serif"
    )
    val activeFont = readerFonts[fontIndex.coerceIn(0, readerFonts.lastIndex)]

    Box(modifier = Modifier
        .fillMaxSize()
        .background(theme.back)) {

        // مسافة الحالة/التنقل تُقرأ مباشرة — الشل لا يمرر contentPadding للقارئ؛
        // الخلفية (theme.back) تمتد كامل الحواف بما فيها خلف شريط الحالة.
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        // الحواف الجانبية (الثقب/DeX في الأفقي) تحجزها Inset الآمن فقط — بلا مضاعفة
        // لأن الشل لا يمرر contentPadding لهذه الشاشة أصلًا.
        val safeDrawing = WindowInsets.safeDrawing.asPaddingValues()
        val layoutDirection = LocalLayoutDirection.current
        val safeStart = safeDrawing.calculateStartPadding(layoutDirection)
        val safeEnd = safeDrawing.calculateEndPadding(layoutDirection)

        // محتوى القراءة — Edge-to-Edge كامل بدون قصّ أو هوامش وهمية:
        // يمتد المحتوى فعليًا من حافة الشاشة إلى حافتها (فوق/تحت/يمين/يسار)،
        // والتمرير والتقليب يخرجان بسلاسة من الحافة الحقيقية للشاشة.
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val targetTopPad = if (chromeVisible) statusTop + 62.dp else statusTop + 14.dp
            val targetBottomPad = if (chromeVisible) navigationBottom + 66.dp else navigationBottom + 20.dp
            val topContentPad by animateDpAsState(
                targetValue = targetTopPad,
                animationSpec = motionSpatialFluid(),
                label = "reader-top-pad"
            )
            val bottomContentPad by animateDpAsState(
                targetValue = targetBottomPad,
                animationSpec = motionSpatialFluid(),
                label = "reader-bottom-pad"
            )
            // التكيّف الرسمي (WindowSizeClass & Material 3 Adaptive):
            // Compact (< 600dp): ورقة واحدة لملء شاشة الهاتف العمودية.
            // Medium/Expanded (>= 600dp) أو أفقي (Landscape): ورقتان متقابلتان كالكتاب الحقيقي.
            val isLandscapeOrWide = maxWidth >= 600.dp || (maxHeight < 500.dp && maxWidth >= 540.dp)
            val showTwoPages = isLandscapeOrWide && readingLayoutMode == 0
            // اختيار تلقائي للوضع الافتراضي (كتاب على العريض/التابلت/المطوية، عمودي على الهاتف العمودي)
            // حتى قبل أن يلمس المستخدم زر التبديل؛ وبعد اختياره اليدوي يحترم اختياره المحفوظ.
            LaunchedEffect(isLandscapeOrWide) {
                if (!layoutUserPicked) {
                    readingLayoutMode = if (isLandscapeOrWide) 0 else 1
                }
            }

            // سعة الصفحة تتبع مساحة القراءة الفعلية وحجم الخط معًا:
            // تدوير الجهاز/تغيير حجم النافذة (هاتف ← لوحي ← سطح مكتب) أو الضغط على A−/A+
            // يعيد حساب عدد الأحرف لكل صفحة فيعيد القارئ تدفّق النص تلقائيًا بدل قصّه.
            val pageWidthDp = if (showTwoPages) {
                (maxWidth.value - safeStart.value - safeEnd.value) / 2f
            } else {
                maxWidth.value - safeStart.value - safeEnd.value
            }
            val availWidthDp = (pageWidthDp - 32f).coerceAtLeast(140f)
            val availHeightDp = (maxHeight.value - topContentPad.value - bottomContentPad.value).coerceAtLeast(180f)
            val charsPerLine = (availWidthDp / (fontSize * 0.53f)).coerceAtLeast(10f)
            val linesPerPage = (availHeightDp / (fontSize * 1.75f)).coerceAtLeast(4f)
            val targetPageChars = (charsPerLine * linesPerPage * 0.88f).toInt().coerceIn(240, 2600)

            // تقسيم النصوص + بناء AnnotatedString بالكامل على Dispatchers.Default مع كاش LRU (صفر Regex على الخيط الرئيسي = 120Hz سلس)
            val cacheKey = ReaderCacheKey(contentId, body.length, withDiacritics, targetPageChars, themeId, fontSize)
            var pages by remember(cacheKey) {
                mutableStateOf(
                    if (body.isBlank()) {
                        emptyList()
                    } else {
                        ReaderPageCache.get(cacheKey) ?: if (body.length <= 1600) {
                            buildPreparedPages(body, withDiacritics, targetPageChars, theme, fontSize, quranSurah).also {
                                ReaderPageCache.put(cacheKey, it)
                            }
                        } else {
                            emptyList()
                        }
                    }
                )
            }
            LaunchedEffect(cacheKey, body) {
                if (body.isNotBlank() && pages.isEmpty()) {
                    pages = withContext(Dispatchers.Default) {
                        buildPreparedPages(body, withDiacritics, targetPageChars, theme, fontSize, quranSurah).also {
                            ReaderPageCache.put(cacheKey, it)
                        }
                    }
                }
            }

            if (pages.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = theme.title,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(32.dp)
                    )
                }
            } else {
            val spreadCount = if (showTwoPages) (pages.size + 1) / 2 else pages.size
            val initialPageIdx = remember(pages, initialQuery) {
                if (initialQuery.isNullOrBlank()) 0
                else {
                    val qNorm = normSearch(initialQuery)
                    pages.indexOfFirst { page ->
                        normSearch(page.raw).contains(qNorm)
                    }.takeIf { it >= 0 } ?: 0
                }
            }
            val initialSpread = if (showTwoPages) initialPageIdx / 2 else initialPageIdx
            val pagerState = rememberPagerState(initialPage = initialSpread) { spreadCount }
            val verticalListState = rememberLazyListState()
            val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
            var jumpDialogVisible by remember { mutableStateOf(false) }

            LaunchedEffect(initialSpread, readingLayoutMode) {
                if (readingLayoutMode == 1 && initialPageIdx > 0 && initialPageIdx < pages.size) {
                    verticalListState.scrollToItem(initialPageIdx)
                } else if (readingLayoutMode == 0 && initialSpread > 0 && initialSpread < spreadCount) {
                    pagerState.scrollToPage(initialSpread)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(toolsVisible, chromeVisible) {
                        detectTapGestures(
                            onTap = {
                                if (toolsVisible) {
                                    toolsVisible = false
                                } else {
                                    chromeVisible = !chromeVisible
                                }
                            }
                        )
                    }
            ) {
                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = readingLayoutMode to showTwoPages,
                    transitionSpec = {
                        fadeIn(animationSpec = effectsSpec(reduceMotion)) togetherWith
                            fadeOut(animationSpec = effectsSpec(reduceMotion))
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "reader-layout-mode"
                ) { (mode, twoPages) ->
                val layoutAnimScope = this
                val sharedReaderSurface = with(this@SharedTransitionLayout) {
                    rememberSharedContentState("reader-surface")
                }
                Box(
                    modifier = with(this@SharedTransitionLayout) {
                        Modifier
                            .fillMaxSize()
                            .sharedElement(sharedReaderSurface, layoutAnimScope)
                    }
                ) {
                if (mode == 1) {
                    // وضع التمرير العمودي المستمر (LazyColumn) — تمرير Edge-to-Edge بلا قص عند الحواف
                    LazyColumn(
                        state = verticalListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = safeStart + 16.dp,
                            end = safeEnd + 16.dp,
                            top = topContentPad,
                            bottom = bottomContentPad
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(
                            pages,
                            key = { idx, _ -> idx },
                            contentType = { _, _ -> "reader-page" }
                        ) { pageIdx, pageContent ->
                            ReaderBookPage(
                                pageNumber = pageIdx + 1,
                                totalPages = pages.size,
                                mushafPage = pageContent.mushafPage,
                                content = pageContent,
                                theme = theme,
                                activeFont = activeFont.first,
                                fontSize = fontSize,
                                scrollable = false,
                                easternDigits = useEasternDigits,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (pageIdx < pages.size - 1) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(theme.barBorder.copy(alpha = 0.35f))
                                )
                            }
                        }
                    }
                } else if (twoPages) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { spreadIndex ->
                        val rightIdx = spreadIndex * 2
                        val leftIdx = spreadIndex * 2 + 1
                        val pageOffset = ((pagerState.currentPage - spreadIndex) + pagerState.currentPageOffsetFraction)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    cameraDistance = 12f * density
                                    transformOrigin = TransformOrigin(if (pageOffset > 0) 0f else 1f, 0.5f)
                                    // تقليب صفحة كتاب حقيقي: دوران حول الكعب + انكماش منظوري خفيف
                                    rotationY = -46f * pageOffset.coerceIn(-1f, 1f)
                                    val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                                    val curl = 1f - 0.05f * absOffset
                                    scaleX = curl
                                    scaleY = 1f - 0.018f * absOffset
                                    alpha = 1f - (absOffset * 0.16f)
                                }
                                .drawWithContent {
                                    drawContent()
                                    val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                                    if (absOffset > 0.004f) {
                                        val shade = absOffset * 0.55f
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                if (pageOffset > 0f) {
                                                    listOf(Color.Transparent, Color.Transparent, Color.White.copy(alpha = shade * 0.18f), Color.Black.copy(alpha = shade))
                                                } else {
                                                    listOf(Color.Black.copy(alpha = shade), Color.White.copy(alpha = shade * 0.18f), Color.Transparent, Color.Transparent)
                                                }
                                            )
                                        )
                                    }
                                },
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            // الصفحة الأولى (اليمين في القراءة العربية RTL)
                            ReaderBookPage(
                                pageNumber = rightIdx + 1,
                                totalPages = pages.size,
                                mushafPage = pages[rightIdx].mushafPage,
                                content = pages[rightIdx],
                                theme = theme,
                                activeFont = activeFont.first,
                                fontSize = fontSize,
                                easternDigits = useEasternDigits,
                                contentPadding = PaddingValues(
                                    start = safeStart + 14.dp,
                                    end = 12.dp,
                                    top = topContentPad,
                                    bottom = bottomContentPad
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            // طية منتصف الكتاب (Spine Divider)
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .padding(top = topContentPad, bottom = bottomContentPad)
                                    .background(theme.barBorder.copy(alpha = 0.55f))
                            )
                            // الصفحة الثانية (اليسار في القراءة العربية RTL)
                            if (leftIdx < pages.size) {
                                ReaderBookPage(
                                    pageNumber = leftIdx + 1,
                                    totalPages = pages.size,
                                    mushafPage = pages[leftIdx].mushafPage,
                                    content = pages[leftIdx],
                                    theme = theme,
                                    activeFont = activeFont.first,
                                    fontSize = fontSize,
                                    easternDigits = useEasternDigits,
                                    contentPadding = PaddingValues(
                                        start = 12.dp,
                                        end = safeEnd + 14.dp,
                                        top = topContentPad,
                                        bottom = bottomContentPad
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Box(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIdx ->
                        val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction)
                        ReaderBookPage(
                            pageNumber = pageIdx + 1,
                            totalPages = pages.size,
                            mushafPage = pages[pageIdx].mushafPage,
                            content = pages[pageIdx],
                            theme = theme,
                            activeFont = activeFont.first,
                            fontSize = fontSize,
                            easternDigits = useEasternDigits,
                            contentPadding = PaddingValues(
                                start = safeStart + 16.dp,
                                end = safeEnd + 16.dp,
                                top = topContentPad,
                                bottom = bottomContentPad
                            ),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    cameraDistance = 12f * density
                                    transformOrigin = TransformOrigin(if (pageOffset > 0) 0f else 1f, 0.5f)
                                    // Page Curl: الورقة تنقلب حول كعب الكتاب بدوران حقيقي مع ظل انحناء
                                    rotationY = -54f * pageOffset.coerceIn(-1f, 1f)
                                    val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                                    scaleX = 1f - 0.06f * absOffset
                                    scaleY = 1f - 0.02f * absOffset
                                    alpha = 1f - (absOffset * 0.14f)
                                }
                                .drawWithContent {
                                    drawContent()
                                    val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                                    if (absOffset > 0.004f) {
                                        val shade = absOffset * 0.58f
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                if (pageOffset > 0f) {
                                                    listOf(Color.Transparent, Color.Transparent, Color.White.copy(alpha = shade * 0.20f), Color.Black.copy(alpha = shade))
                                                } else {
                                                    listOf(Color.Black.copy(alpha = shade), Color.White.copy(alpha = shade * 0.20f), Color.Transparent, Color.Transparent)
                                                }
                                            )
                                        )
                                    }
                                }
                        )
                    }
                }
                }
                }
                }

                AnimatedVisibility(
                    visible = chromeVisible && spreadCount > 1 && readingLayoutMode == 0,
                    enter = scaleIn(initialScale = 0.9f, animationSpec = spatialFluidSpec(reduceMotion)) +
                        fadeIn(animationSpec = effectsSpec(reduceMotion)),
                    exit = scaleOut(targetScale = 0.9f, animationSpec = spatialFluidSpec(reduceMotion)) +
                        fadeOut(animationSpec = effectsSpec(reduceMotion)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = navigationBottom + 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(theme.bar.copy(alpha = 0.92f))
                            .border(1.dp, theme.barBorder, CircleShape)
                            .clickable { jumpDialogVisible = true }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        val curNum = formatReaderNumber(pagerState.currentPage + 1, useEasternDigits)
                        val totNum = formatReaderNumber(spreadCount, useEasternDigits)
                        Text(
                            text = "صفحة $curNum / $totNum · انتقال",
                            color = theme.icon,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (jumpDialogVisible) {
                    var pageInput by remember { mutableStateOf("${pagerState.currentPage + 1}") }
                    com.karrar.amsakiah.ui.components.SpringDialog(
                        visible = true,
                        onDismissRequest = { jumpDialogVisible = false },
                        dismissible = true
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(com.karrar.amsakiah.ui.theme.LocalKararPalette.current.surfaceHigh)
                                .border(1.dp, com.karrar.amsakiah.ui.theme.LocalKararPalette.current.borderStrong, RoundedCornerShape(22.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "الانتقال إلى صفحة (${formatReaderNumber(1, useEasternDigits)} – ${formatReaderNumber(spreadCount, useEasternDigits)})",
                                color = com.karrar.amsakiah.ui.theme.LocalKararPalette.current.gold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            androidx.compose.material3.OutlinedTextField(
                                value = pageInput,
                                onValueChange = { s -> pageInput = s.filter { it.isDigit() } },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                androidx.compose.material3.TextButton(onClick = { jumpDialogVisible = false }) {
                                    Text("إلغاء")
                                }
                                androidx.compose.material3.TextButton(onClick = {
                                    val target = (pageInput.toIntOrNull() ?: 1).coerceIn(1, spreadCount) - 1
                                    jumpDialogVisible = false
                                    coroutineScope.launch { pagerState.animateScrollToPage(target) }
                                }) {
                                    Text("انتقال")
                                }
                            }
                        }
                    }
                }

            }
            }
        }

        // الشريحة العلوية: [رجوع] [العنوان] [المفضلة] + شريط الأدوات — تنزلق بسلاسة مائية كاملة من الحافة العلوية.
        AnimatedVisibility(
            visible = chromeVisible,
            enter = slideInVertically(animationSpec = spatialFluidSpec(reduceMotion)) { -it } +
                fadeIn(animationSpec = effectsSpec(reduceMotion)),
            exit = slideOutVertically(animationSpec = spatialFluidSpec(reduceMotion)) { -it } +
                fadeOut(animationSpec = effectsSpec(reduceMotion)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = statusTop + 6.dp, start = safeStart + 8.dp, end = safeEnd + 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = motionSpatialFluid())
            ) {
                // الشريط العلوي الزجاجي السائل — شفافية زجاجية + لمعان علوي + ظل ناعم بنابض M3 Expressive.
                val barShape = RoundedCornerShape(24.dp)
                val glassBg = theme.bar.copy(alpha = 0.84f)
                val glassHighlight = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = barShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.18f),
                            spotColor = Color.Black.copy(alpha = 0.18f)
                        )
                        .clip(barShape)
                        .background(glassBg)
                        .background(glassHighlight)
                        .border(1.dp, theme.barBorder.copy(alpha = 0.72f), barShape)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundIcon(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        description = "رجوع",
                        tint = theme.icon,
                        onClick = onBack
                    )
                    Text(
                        text = title,
                        color = theme.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    )
                    if (onToggleFavorite != null) {
                        RoundIcon(
                            icon = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                            description = if (isFavorite) "إزالة من المفضلة" else "أضف إلى المفضلة",
                            tint = if (isFavorite) theme.title else theme.icon,
                            selected = isFavorite,
                            onClick = onToggleFavorite
                        )
                    }
                    // زر التبديل بين وضع تقليب الكتاب الحقيقي أفقياً والتمرير العمودي
                    RoundIcon(
                        icon = if (readingLayoutMode == 0) Icons.AutoMirrored.Filled.MenuBook else Icons.Filled.ViewAgenda,
                        description = if (readingLayoutMode == 0) "وضع تقليب الكتاب — انقر للتمرير العمودي" else "وضع التمرير العمودي — انقر لتقليب الكتاب",
                        tint = if (readingLayoutMode == 0) theme.title else theme.icon,
                        selected = readingLayoutMode == 0,
                        onClick = { setLayoutModePersist(if (readingLayoutMode == 0) 1 else 0) }
                    )
                    // زر الأدوات المخصص — يظهر/يخفي شريط الأدوات بحركة مائية
                    RoundIcon(
                        icon = Icons.Filled.Tune,
                        description = if (toolsVisible) "إخفاء شريط الأدوات" else "إظهار شريط الأدوات",
                        tint = if (toolsVisible) theme.title else theme.icon,
                        selected = toolsVisible,
                        onClick = { toolsVisible = !toolsVisible }
                    )
                    if (onSaveNote != null) {
                        RoundIcon(
                            icon = Icons.AutoMirrored.Filled.Notes,
                            description = "حفظ ملاحظة في «المهام والملاحظات»",
                            tint = theme.icon,
                            onClick = { noteDialogVisible = true }
                        )
                    }
                }

                // شريط الأدوات الزجاجي — يظهر/يختفي بحركة سوائل Material 3 Expressive
                AnimatedVisibility(
                    visible = toolsVisible,
                    enter = expandVertically(animationSpec = spatialFluidSpec(reduceMotion), expandFrom = Alignment.Top) +
                        scaleIn(initialScale = 0.95f, animationSpec = spatialFluidSpec(reduceMotion)) +
                        fadeIn(animationSpec = effectsSpec(reduceMotion)),
                    exit = shrinkVertically(animationSpec = spatialFluidSpec(reduceMotion), shrinkTowards = Alignment.Top) +
                        scaleOut(targetScale = 0.95f, animationSpec = spatialFluidSpec(reduceMotion)) +
                        fadeOut(animationSpec = effectsSpec(reduceMotion))
                ) {
                    val toolsShape = RoundedCornerShape(22.dp)
                    Row(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .fillMaxWidth()
                            .height(46.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = toolsShape,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.15f),
                                spotColor = Color.Black.copy(alpha = 0.15f)
                            )
                            .clip(toolsShape)
                            .background(glassBg)
                            .background(glassHighlight)
                            .border(1.dp, theme.barBorder.copy(alpha = 0.72f), toolsShape)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextToolButton(label = "أ−", description = "تصغير الخط", tint = theme.icon) {
                            fontSize = (fontSize - 2f).coerceAtLeast(13f)
                        }
                        TextToolButton(label = "أ+", description = "تكبير الخط", tint = theme.icon) {
                            fontSize = (fontSize + 2f).coerceAtMost(36f)
                        }
                        Text(
                            text = formatReaderNumber(fontSize.toInt(), useEasternDigits),
                            color = theme.icon.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 11.sp,
                            modifier = Modifier.width(26.dp)
                        )
                        ToolDivider(theme.barBorder)

                        // نوع الخط — النقر يتبدل بالترتيب «أميري ← كوفي ← لاتيني» ويُحفظ فوراً
                        RoundIcon(
                            icon = Icons.Filled.TextFields,
                            description = "نوع الخط: ${activeFont.second} (انقر للتبديل)",
                            tint = if (fontIndex > 0) theme.title else theme.icon,
                            selected = fontIndex > 0,
                            onClick = { setFontIndexPersist((fontIndex + 1) % readerFonts.size) }
                        )
                        ToolDivider(theme.barBorder)

                        // أشكال خلفية القراءة — التبديل فوري ومحفوظ
                        ReaderTheme.entries.forEach { candidate ->
                            ThemeSwatch(
                                theme = readerTheme(candidate.id),
                                selected = candidate.id == themeId,
                                onSelect = { setThemeIdPersist(candidate.id) }
                            )
                        }
                        ToolDivider(theme.barBorder)

                        // التشكيل: إظهاره أو إزالته بنقرة مع حفظ الاختيار
                        DiacriticChip(
                            enabled = withDiacritics,
                            activeTint = theme.title,
                            inactiveTint = theme.icon,
                            onToggle = { setWithDiacriticsPersist(!withDiacritics) }
                        )
                        ToolDivider(theme.barBorder)

                        RoundIcon(
                            icon = Icons.Filled.Fullscreen,
                            description = "قراءة بلا واجهة — ملء الشاشة",
                            tint = theme.icon,
                            onClick = { chromeVisible = false }
                        )
                    }
                }
            }
        }

        // نافذة «حفظ ملاحظة» — تُخزَّن في «المهام والملاحظات» بمحتواها والعنوان.
        if (noteDialogVisible && onSaveNote != null) {
            NoteSaveDialog(
                title = title,
                onDismiss = { noteDialogVisible = false },
                onSave = { text ->
                    onSaveNote(text)
                    noteDialogVisible = false
                }
            )
        }

        // مشغّل الصوتيات — يطفو أسفل الشاشة حتى في وضع الملء (للتحكم بالصوت).
        playerSlot?.let { slot ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 20.dp)
            ) {
                slot()
            }
        }

        // نقطة استرجاع الواجهة في وضع الملء — تطفو في زاوية الحافة العلوية بدون تغطية النص
        AnimatedVisibility(
            visible = !chromeVisible,
            enter = scaleIn(initialScale = 0.8f, animationSpec = spatialFluidSpec(reduceMotion)) +
                fadeIn(animationSpec = effectsSpec(reduceMotion)),
            exit = scaleOut(targetScale = 0.8f, animationSpec = spatialFluidSpec(reduceMotion)) +
                fadeOut(animationSpec = effectsSpec(reduceMotion)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = safeStart + 16.dp, top = statusTop + 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(theme.bar.copy(alpha = 0.94f))
                    .border(1.dp, theme.barBorder, CircleShape)
                    .clickable { chromeVisible = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.FullscreenExit,
                    contentDescription = "إظهار الواجهة",
                    tint = theme.title,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** نافذة حفظ ملاحظة من القارئ — تخزنها في «المهام والملاحظات» بعنوان القارئ. */
@Composable
private fun NoteSaveDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    com.karrar.amsakiah.ui.components.SpringDialog(
        visible = true,
        onDismissRequest = onDismiss,
        dismissible = true,
        contentPosition = Alignment.BottomCenter,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        imePadding = true
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(com.karrar.amsakiah.ui.theme.LocalKararPalette.current.surfaceHigh)
                .border(1.dp, com.karrar.amsakiah.ui.theme.LocalKararPalette.current.borderStrong, RoundedCornerShape(24.dp))
                .padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            Text(
                text = "حفظ ملاحظة في «المهام والملاحظات»",
                color = com.karrar.amsakiah.ui.theme.LocalKararPalette.current.gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                color = com.karrar.amsakiah.ui.theme.LocalKararPalette.current.textMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("اكتب ملاحظتك…", fontSize = 13.sp) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) { Text("إلغاء") }
                TextButton(
                    onClick = { if (text.isNotBlank()) onSave("${text.trim()}\n— $title") }
                ) { Text("حفظ", fontWeight = FontWeight.Black) }
            }
        }
    }
}

/** أيقونة دائرية موحّدة لشرائح القارئ — توضح حالة التحديد بحد ولون متباين في كل أوضاع السطوع. */
@Composable
private fun RoundIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val roundSource = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    val bgColor by animateColorAsState(
        targetValue = if (selected) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.08f),
        animationSpec = motionEffects(),
        label = "round-icon-bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) tint.copy(alpha = 0.50f) else Color.Transparent,
        animationSpec = motionEffects(),
        label = "round-icon-border"
    )
    Box(
        modifier = Modifier
            .size(36.dp)
            .pressScale(roundSource, 0.9f)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = roundSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

/** زر نصي صغير «أ− / أ+». */
@Composable
private fun TextToolButton(label: String, description: String, tint: Color, onClick: () -> Unit) {
    val toolSource = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    Box(
        modifier = Modifier
            .size(36.dp)
            .pressScale(toolSource, 0.9f)
            .clip(RoundedCornerShape(18.dp))
            .background(tint.copy(alpha = 0.10f))
            .clickable(
                interactionSource = toolSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp
        )
    }
}

/** فاصل رأسي نحيف بين مجموعات شريط الأدوات. */
@Composable
private fun ToolDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(color)
    )
}

/** زر «تشكيل/بلا تشكيل» — يوضح حالته المحددة وغير المحددة بتباين واضح فوق كل خلفيات القارئ. */
@Composable
private fun DiacriticChip(
    enabled: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    onToggle: () -> Unit
) {
    val diaSource = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    val tint by animateColorAsState(
        targetValue = if (enabled) activeTint else inactiveTint,
        animationSpec = motionEffects(),
        label = "dia-tint"
    )
    val bg by animateColorAsState(
        targetValue = if (enabled) activeTint.copy(alpha = 0.20f) else inactiveTint.copy(alpha = 0.08f),
        animationSpec = motionEffects(),
        label = "dia-bg"
    )
    val border by animateColorAsState(
        targetValue = if (enabled) activeTint.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = motionEffects(),
        label = "dia-border"
    )
    Box(
        modifier = Modifier
            .height(36.dp)
            .pressScale(diaSource, 0.92f)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = diaSource,
                indication = null,
                onClick = onToggle
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.TextFields,
                contentDescription = if (enabled) "إخفاء التشكيل" else "إظهار التشكيل",
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (enabled) "تشكيل" else "بلا تشكيل",
                color = tint,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 11.sp
            )
        }
    }
}

/** شكل خلفية القراءة المختار — دائرة مصمتة بحد يُضيء عند التحديد. */
@Composable
private fun ThemeSwatch(
    theme: ReaderThemeResolved,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(theme.back, theme.swatchEdge)))
            .border(
                if (selected) 2.5.dp else 1.dp,
                if (selected) KararColors.Gold else theme.barBorder,
                CircleShape
            )
            .clickable(onClick = onSelect)
    )
}

// ---------- تعريف خلفيات القراءة ----------

/** خلفيات القراءة المتاحة — (auto = يتبع التطبيق). */
private enum class ReaderTheme { AUTO, PAPER, DARK, AMOLED, SEPIA, CREAM, FOREST, SAND }
// الخاصية id تُحترمها readerTheme للتبديل.
private val ReaderTheme.id: String
    get() = when (this) {
        ReaderTheme.AUTO -> "auto"
        ReaderTheme.DARK -> "dark"
        ReaderTheme.PAPER -> "paper"
        ReaderTheme.CREAM -> "cream"
        ReaderTheme.FOREST -> "forest"
        ReaderTheme.SAND -> "sand"
        ReaderTheme.AMOLED -> "amoled"
        ReaderTheme.SEPIA -> "sepia"
    }

private class ReaderThemeResolved(
    val back: Color,
    val text: Color,
    val title: Color,
    val bar: Color,
    val barBorder: Color,
    val icon: Color,
    val swatchEdge: Color
)

/** يبني المظهر الكامل للقارئ من معرّف الخلفية؛ «auto» يقرأ وضع التطبيق لحظيًا. */
@Composable
@androidx.compose.runtime.ReadOnlyComposable
private fun readerTheme(id: String): ReaderThemeResolved {
    val palette = LocalKararPalette.current
    return when (id) {
    "paper" -> ReaderThemeResolved(
        back = Color(0xFFFAF9F4),
        text = Color(0xFF2E2010),
        title = KararColors.GoldDeep,
        bar = Color(0xFFFAF9F4).copy(alpha = 0.96f),
        barBorder = Color(0x1A000000),
        icon = Color(0xFF5A4A1A),
        swatchEdge = Color(0xFFE8E2D2)
    )
    "dark" -> ReaderThemeResolved(
        back = Color(0xFF121212),
        text = Color(0xFFF2F2F7),
        title = KararColors.Gold,
        bar = Color(0xFF1F1F1F),
        barBorder = Color(0x33FFFFFF),
        icon = Color(0xFFD6D6DE),
        swatchEdge = Color(0xFF262626)
    )
    "amoled" -> ReaderThemeResolved(
        back = Color(0xFF000000),
        text = Color(0xFFE9E9EF),
        title = KararColors.Gold,
        bar = Color(0xFF0F0F0F),
        barBorder = Color(0x33FFFFFF),
        icon = Color(0xFFD6D6DE),
        swatchEdge = Color(0xFF000000)
    )
    "sepia" -> ReaderThemeResolved(
        back = Color(0xFFF2E7D0),
        text = Color(0xFF40301F),
        title = Color(0xFF7A4A16),
        bar = Color(0xFFE9DCC4),
        barBorder = Color(0x24100000),
        icon = Color(0xFF5A4020),
        swatchEdge = Color(0xFFCDBFA0)
    )
    "cream" -> ReaderThemeResolved(
        back = Color(0xFFF6EEDD),
        text = Color(0xFF4A2C14),
        title = Color(0xFF8A5A1E),
        bar = Color(0xFFEDE0CC),
        barBorder = Color(0x26000000),
        icon = Color(0xFF5A3A1A),
        swatchEdge = Color(0xFFDED0B8)
    )
    "forest" -> ReaderThemeResolved(
        back = Color(0xFF0F1F17),
        text = Color(0xFFD8E9DE),
        title = Color(0xFF6FD3A0),
        bar = Color(0xFF16301F),
        barBorder = Color(0x333FD08A),
        icon = Color(0xFF9BD8B4),
        swatchEdge = Color(0xFF1C3B28)
    )
    "sand" -> ReaderThemeResolved(
        back = Color(0xFF2B2118),
        text = Color(0xFFE8DCC9),
        title = Color(0xFFE0B878),
        bar = Color(0xFF3A2E23),
        barBorder = Color(0x40FFFFFF),
        icon = Color(0xFFCDB894),
        swatchEdge = Color(0xFF443429)
    )
    // auto — يتبع وضع التطبيق: داكن عميق أو فاتح دافئ لحظيًا بلا إعادة تركيب.
    else -> ReaderThemeResolved(
        back = palette.surface,
        text = palette.textPrimary,
        title = palette.gold,
        bar = palette.glassDeep,
        barBorder = palette.borderStrong,
        icon = palette.textSecondary,
        swatchEdge = palette.surfaceHigh
    )
    }
}

/**
 * يقسم النص إلى صفحات متوازنة بحجم كتاب حقيقي (≈ 750 إلى 950 حرفًا لكل صفحة)،
 * مع احترام نهايات الآيات ﴿...﴾ وعلامات الترقيم ونهايات الفقرات.
 */
private fun splitIntoBookPages(text: String, targetPageChars: Int = 850): List<String> {
    if (text.length <= targetPageChars) return listOf(text)
    val tokens = mutableListOf<String>()
    val currentToken = StringBuilder()
    var i = 0
    while (i < text.length) {
        val c = text[i]
        currentToken.append(c)
        if (c == '\n' || c == '.' || c == '،' || c == '؛' || c == '؟' || c == '!' || c == '۝' || c == '﴾') {
            tokens.add(currentToken.toString())
            currentToken.clear()
        }
        i++
    }
    if (currentToken.isNotEmpty()) {
        tokens.add(currentToken.toString())
    }

    val pages = mutableListOf<String>()
    val current = StringBuilder()
    for (token in tokens) {
        // إذا كان الرمز سطرًا جديدًا متعددًا أو فاصل سورة/عنوان رئيسي كبير، ننهي الصفحة إذا كانت ممتلئة بنسبة معقولة
        val isMajorBreak = token.startsWith("بِسْمِ اللَّهِ") || token.contains("\n\n\n")
        if ((current.length + token.length > targetPageChars && current.isNotBlank()) ||
            (isMajorBreak && current.length > targetPageChars / 2)
        ) {
            pages.add(current.toString().trim())
            current.clear()
        }
        current.append(token)
    }
    if (current.isNotBlank()) {
        pages.add(current.toString().trim())
    }
    return if (pages.isEmpty()) listOf(text) else pages
}

private data class PreparedReaderPage(
    val raw: String,
    val annotated: androidx.compose.ui.text.AnnotatedString,
    /** رقم الصفحة في مصحف المدينة (1..604) عند عرض سورة من القرآن؛ null لبقية النصوص. */
    val mushafPage: Int? = null
)

private data class ReaderCacheKey(
    val contentId: Int,
    val bodyLength: Int,
    val withDiacritics: Boolean,
    val targetChars: Int,
    val themeId: String,
    val fontSize: Float
)

private object ReaderPageCache {
    private val lock = Any()
    private val entries = LinkedHashMap<ReaderCacheKey, List<PreparedReaderPage>>()

    fun get(key: ReaderCacheKey): List<PreparedReaderPage>? =
        com.karrar.amsakiah.ui.components.platformSync(lock) { entries[key] }

    fun put(key: ReaderCacheKey, value: List<PreparedReaderPage>) {
        com.karrar.amsakiah.ui.components.platformSync(lock) {
            if (entries.size >= 8) {
                entries.keys.firstOrNull()?.let { entries.remove(it) }
            }
            entries[key] = value
        }
    }
}

private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
private val hamzaRegex = Regex("[أإآٱ]")
private val ayahPattern = Regex("﴿(\\d+)﴾")
private val easternAyahRegex = Regex("﴿[٠-٩]+﴾")
private val anyBismillahLineRegex = Regex(
    """(?m)^\s*ب[\u064B-\u065F]*س[\u064B-\u065F]*م[\u064B-\u065F]*\s+[اٱ]ل[\u064B-\u065F\u0670]*ل[\u064B-\u065F\u0670]*ه[\u064B-\u065F\u0670]*\s+[اٱ]لر[\u064B-\u065F\u0670]*ح[\u064B-\u065F\u0670]*م[\u064B-\u065F\u0670]*ن[\u064B-\u065F\u0670]*\s+[اٱ]لر[\u064B-\u065F\u0670]*ح[\u064B-\u065F\u0670]*ي[\u064B-\u065F\u0670]*م[\u064B-\u065F\u0670]*(?:\s*﴿[1١]﴾)?\s*$"""
)
private val readerHeaderRegex = Regex("(?:^|\\n)(الأول|الثاني|الثالث|الرابع|الخامس|السادس|السابع|الثامن|التاسع|العاشر|الحادي عشر|الثاني عشر|الثالث عشر|الرابع عشر|الخامس عشر|أقول|روي|وعنه|فصل|دعاء|صلاة|اليوم|الليلة)[:\\s]")
private val readerBlessingsRegex = Regex(
    """\((?:(?:صلى|صلّى|صلوات|صلوت)\s+الله[^)\n]{1,45}|علي(?:ه|ها|هما|هم)\s+(?:ال)?سلام[^)\n]{0,25}|سلام\s+الله[^)\n]{0,35}|عجّل?\s+الله[^)\n]{0,35}|رضي\s+الله[^)\n]{0,25}|رضوان\s+الله[^)\n]{0,25}|رحم(?:ه|هم|ها)\s+الله[^)\n]{0,20}|قدّ?س\s+(?:سره|الله[^)\n]{0,25})|نور\s+الله[^)\n]{0,20}|عج|ص|ع|س|رض)\)"""
)

private val easternDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
private fun toEasternDigits(s: String): String = buildString(s.length) {
    for (ch in s) {
        if (ch in '0'..'9') append(easternDigits[ch - '0']) else append(ch)
    }
}

private fun normSearch(s: String): String =
    s.replace(diacriticsRegex, "")
        .replace(hamzaRegex, "ا")
        .replace('ة', 'ه')
        .replace('ى', 'ي')

/**
 * يبني صفحات الكتاب ونسختها المنسّقة [PreparedReaderPage] خارج الخيط الرئيسي (صفر Regex أثناء التمرير 120Hz).
 */
private fun buildPreparedPages(
    body: String,
    withDiacritics: Boolean,
    targetPageChars: Int,
    theme: ReaderThemeResolved,
    fontSize: Float,
    surah: Int = 0
): List<PreparedReaderPage> {
    val rendered = if (withDiacritics) body else body.replace(diacriticsRegex, "")
    // القرآن الكريم: صفحات حقيقية بترقيم مصحف المدينة (1..604) حسب موضع الآية، لا تقسيم تخميني.
    if (surah in 1..114) {
        buildQuranMushafPages(rendered, surah, theme, fontSize)?.let { return it }
    }
    val rawPages = splitIntoBookPages(rendered, targetPageChars = targetPageChars)
    return rawPages.map { page ->
        PreparedReaderPage(
            raw = page,
            annotated = buildReaderAnnotatedString(page, theme, fontSize)
        )
    }
}

/**
 * يقسّم نص سورة (الموسوم بـ ﴿رقم الآية﴾) إلى صفحات مطابقة تمامًا لترقيم مصحف المدينة:
 * كل آية تُنسب إلى صفحتها عبر [QuranPages.pageFor]، وتُجمَّع الآيات المتتالية ذات الصفحة نفسها
 * في ورقة واحدة تحمل رقم صفحتها الحقيقي (1..604). يعيد null إذا لم يحتوِ النص على وسوم آيات.
 */
private fun buildQuranMushafPages(
    text: String,
    surah: Int,
    theme: ReaderThemeResolved,
    fontSize: Float
): List<PreparedReaderPage>? {
    val matches = ayahPattern.findAll(text).toList()
    if (matches.isEmpty()) return null
    val pages = mutableListOf<PreparedReaderPage>()
    val current = StringBuilder()
    var currentPage = -1
    var cursor = 0

    fun flush() {
        if (currentPage > 0 && current.isNotBlank()) {
            val raw = current.toString().trim()
            pages.add(
                PreparedReaderPage(
                    raw = raw,
                    annotated = buildReaderAnnotatedString(raw, theme, fontSize),
                    mushafPage = currentPage
                )
            )
        }
        current.clear()
    }

    for (m in matches) {
        val ayah = m.groupValues[1].toIntOrNull() ?: continue
        val end = m.range.last + 1
        val page = com.karrar.amsakiah.core.quran.QuranPages.pageFor(surah, ayah)
        if (page != currentPage) {
            // إغلاق الصفحة السابقة قبل بدء الصفحة الجديدة (النص المتراكم كله ينتمي للصفحة السابقة).
            flush()
            currentPage = page
        }
        current.append(text, cursor, end)
        cursor = end
    }
    // أي ذيل بعد آخر علامة آية يبقى مع الصفحة الأخيرة.
    if (cursor < text.length) {
        current.append(text, cursor, text.length)
    }
    flush()
    return if (pages.isEmpty()) null else pages
}

/**
 * ينسّق نصوص القراءة بجمالية إسلامية وقارئية رفيعة:
 * - تحويل أرقام الآيات ﴿1﴾ إلى أرقام مشرقية ذهبية ﴿١﴾.
 * - إبراز الشروح والبدايات (الأول:، الثاني:، روي:، أقول:) بلون مميز وخط عريض.
 * - تمييز الصلوات والألقاب القدسية (ص، ع، عج) بلطف لعدم تشتيت تدفق الدعاء.
 */
private fun buildReaderAnnotatedString(
    content: String,
    theme: ReaderThemeResolved,
    fontSize: Float
): androidx.compose.ui.text.AnnotatedString {
    val normalized = ayahPattern.replace(content) { match ->
        "﴿" + toEasternDigits(match.groupValues[1]) + "﴾"
    }
    return androidx.compose.ui.text.buildAnnotatedString {
        append(normalized)
        // 0) توسيط جملة البسملة المنفردة بوسط الصفحة مع تمييز لوني راقٍ
        anyBismillahLineRegex.findAll(normalized).forEach { m ->
            addStyle(
                ParagraphStyle(textAlign = TextAlign.Center),
                m.range.first,
                m.range.last + 1
            )
            addStyle(
                androidx.compose.ui.text.SpanStyle(
                    color = theme.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = (fontSize * 1.06f).sp
                ),
                m.range.first,
                m.range.last + 1
            )
        }
        // 1) ترقيم الآيات المشرقية ﴿...﴾ بلون الذهب والخط العريض
        val goldColor = Color(0xFFD4AF37)
        easternAyahRegex.findAll(normalized).forEach { m ->
            addStyle(
                androidx.compose.ui.text.SpanStyle(
                    color = goldColor,
                    fontWeight = FontWeight.Bold
                ),
                m.range.first,
                m.range.last + 1
            )
        }
        // 2) علامات الفقرات والشروح (الأول:، الثاني:، روي:، أقول:، فصل:، دعاء:، صلاة:)
        readerHeaderRegex.findAll(normalized).forEach { m ->
            addStyle(
                androidx.compose.ui.text.SpanStyle(
                    color = theme.title,
                    fontWeight = FontWeight.Bold
                ),
                m.range.first,
                m.range.last + 1
            )
        }
        // 3) الصلوات والتحيات المباركة
        readerBlessingsRegex.findAll(normalized).forEach { m ->
            addStyle(
                androidx.compose.ui.text.SpanStyle(
                    color = theme.icon.copy(alpha = 0.85f),
                    fontSize = (fontSize * 0.92f).sp
                ),
                m.range.first,
                m.range.last + 1
            )
        }
    }
}

/** ورقة كتاب واحدة بمحاذاة تامة وترقيم يتبع أرقام النظام الأصلية وتدفق Edge-to-Edge كامل. */
@Composable
private fun ReaderBookPage(
    pageNumber: Int,
    totalPages: Int,
    mushafPage: Int? = null,
    content: PreparedReaderPage,
    theme: ReaderThemeResolved,
    activeFont: androidx.compose.ui.text.font.FontFamily,
    fontSize: Float,
    scrollable: Boolean = true,
    easternDigits: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val annotatedContent = content.annotated
    val baseModifier = if (scrollable) {
        modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
    } else {
        modifier
    }
    Column(
        modifier = baseModifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = annotatedContent,
            color = theme.text,
            fontFamily = activeFont,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.75f).sp,
            textAlign = TextAlign.Justify,
            modifier = Modifier.fillMaxWidth()
        )
        if (totalPages > 1 || mushafPage != null) {
            // للقرآن: رقم صفحة المصحف الحقيقي (1..604) كما في مصحف المدينة؛ لبقية النصوص: ترتيب الصفحة.
            val shownNumber = mushafPage ?: pageNumber
            val label = "— ${formatReaderNumber(shownNumber, easternDigits)} —"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = theme.icon.copy(alpha = 0.50f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = activeFont
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
