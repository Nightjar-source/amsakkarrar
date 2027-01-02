package com.karrar.amsakiah.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.datetime.toLocalDateTime
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.ui.state.AppState
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.core.state.PrayerMeta
import com.karrar.amsakiah.ui.motion.monthSlideTransition
import com.karrar.amsakiah.ui.motion.motionSpatialFluid
import com.karrar.amsakiah.ui.motion.pressScale
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.theme.KararIcons
import com.karrar.amsakiah.ui.theme.LocalKararPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.math.roundToInt

/**
 * أوقات الصلاة شهر — **شاشة مستقلة** (مطابقة لـ`amsak3d.tsx`: `arcShowCalendarModal`).
 * تُفتح من أيقونة التقويم في شاشة «اليوم» وتغطي الشاشة كاملة (لا نافذة ولا شبكة):
 *
 * - الرأس: زر رجوع + «أوقات الصلاة شهر X لعام Y هـ» + التاريخ الموحد تحت العنوان
 *   (نفس مصدر «اليوم»: `todayDate` + `zoneOf` ثم `hijriFor` بالإزاحة نفسها — بلا أي مصدر آخر).
 * - قائمة بطاقات الأيام (LazyColumn): كل يوم بطاقة واحدة — رقم اليوم + اسم اليوم
 *   وتاريخه الميلادي وريشة «اليوم» للحالية، وخلايا أوقات الصلاة الثلاثية/الثنائية
 *   حسب `visibleIds` نفسها في شاشة اليوم. الأيام المنقضية باهتة.
 * - التنقل بين الأشهر عائم فوق الخلفية بأسفل الشاشة («الشهر السابق» · «المنقضية N» ·
 *   «المتبقية M» · «الشهر التالي») بلا حاوية صلبة خلفه — ويرتفع فوق شريط التنقل
 *   السفلي متى ظهر الشريط، ويحل في منطقة إينست النظام عندما يكون مخفيًا.
 * - تمرير أولي: عند الفتح تقفز القائمة لبطاقة اليوم الحالي قبل أي رسمة
 *   (`LaunchedEffect(days)` مرة واحدة لكل (السنة، الشهر) — `scrollToItem` بلا حركة).
 */
@Composable
fun ArcCalendarScreen(
    state: AppState,
    onBack: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val palette = LocalKararPalette.current
    val settings = state.settings
    // نفس مصدر «اليوم» حرفيًا: التاريخ يُشتق من منطقة المدينة (zoneOf) لا من توقيت النظام
    val today = PrayerCalculator.todayDate(settings)
    // الـhijri مشتق من settings.hijriOffset نفسه — أي تغيير في الإزاحة ينعكس فورًا
    val todayHijri = remember(settings, today) { PrayerCalculator.hijriFor(settings, today) }

    var year by rememberSaveable { mutableIntStateOf(todayHijri.year) }
    var month by rememberSaveable { mutableIntStateOf(todayHijri.monthNum) }
    // اتجاه تقليب الشهر لانتقال «السلايد الطبقي»: +1 للتالي، -1 للسابق.
    var monthFlipDirection by remember { mutableIntStateOf(1) }
    val reduceMotion = rememberReduceMotion()

    // بناء الشهر (30 يوماً × حساب فلكي) خارج خيط الواجهة: أول إطار للانتقال
    // يظهر فوراً بلا تجمّد، ثم تصل البطاقات من الخلفية — ويُخزَّن كل شهر مرة واحدة.
    // الخريطة حالة سنابشوت فتبقى الصفحة السابقة حيّة أثناء انتقال السلايد الطبقي.
    val monthCache = remember { mutableStateMapOf<String, List<ArcCalendarDay>>() }
    val currentMonthPage = remember(year, month, settings.hashCode(), today) {
        ArcCalendarMonthPage(
            key = "${settings.hashCode()}-$year-$month-$today",
            year = year,
            month = month
        )
    }
    LaunchedEffect(currentMonthPage) {
        if (monthCache.containsKey(currentMonthPage.key)) return@LaunchedEffect
        val computed = withContext(Dispatchers.Default) {
            buildMonth(settings, currentMonthPage.year, currentMonthPage.month, today)
        }
        monthCache[currentMonthPage.key] = computed
        // حد أعلى للكاش حتى لا تتضخّم الذاكرة بتقليب شهور كثيرة.
        if (monthCache.size > 24) {
            monthCache.keys.firstOrNull { it != currentMonthPage.key }?.let { monthCache.remove(it) }
        }
    }

    // سطر التاريخ الموحد تحت العنوان — اشتقاق واحد من PrayerCalculator (اليوم + zoneOf)
    val weekdayName = PrayerCalculator.weekDays[today.dayOfWeek.ordinal]
    val todayLine = "$weekdayName، ${today.dayOfMonth} " +
        "${PrayerCalculator.gregorianMonths[today.monthNumber - 1]} ${today.year} م · " +
        "${todayHijri.day} ${todayHijri.monthName} ${todayHijri.year} هـ"


    // الخلفية تأتي من AppBackdrop الموحّد في AppShell (نفس التدرّج والتوهجات) —
    // لا نرسم نسخة ثانية فوقه لتخفيف إطارات الرسم أثناء الانزلاق والتمرير.
    Box(modifier = Modifier.fillMaxSize()) {
        val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
        val topInset = contentPadding.calculateTopPadding()
        val bottomInset = contentPadding.calculateBottomPadding()
        val startInset = contentPadding.calculateStartPadding(layoutDirection)
        val endInset = contentPadding.calculateEndPadding(layoutDirection)

        // ---------- بطاقات الأيام المتكيفة: عمود في الهاتف وأعمدة متعددة في الشاشات الكبيرة ----------
        val zone = remember(settings.timeZoneId) { PrayerCalculator.zoneOf(settings) }
        val nowLdt = remember(state.now.toEpochMilliseconds(), zone) { state.now.toLocalDateTime(zone) }
        val nowSeconds = PrayerCalculator.secondsOfDay(nowLdt)
        val nowMillis = state.now.toEpochMilliseconds()
        // طور القمر الفلكي الحقيقي لهذه اللحظة (لا رقم اليوم الهجري)
        val moonPhase = remember(nowMillis / 60_000L) {
            com.karrar.amsakiah.core.astronomy.moonDetailsAt(nowMillis).phase
        }
        val todayTimes = remember(settings, today) {
            PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, today), settings)
        }
        // أوقات شروق/غروب القمر لتاريخ اليوم بتوقيت المدينة المختارة (لا الجهاز)
        val dayStartMs = remember(today, settings) {
            PrayerCalculator.dayStartEpochMs(settings, today)
        }
        val moonRiseSet = remember(dayStartMs, settings.latitude, settings.longitude) {
            com.karrar.amsakiah.core.astronomy.SkyBodyCalculator.moonRiseSet(
                dayStartMs,
                settings.latitude,
                settings.longitude
            )
        }
        val visibleTodayIds = remember(settings, today) { PrayerCalculator.visibleIds(settings, today) }
        val nextPrayerId = remember(settings, today, nowSeconds / 60) {
            // نفس منطق «الصلاة القادمة» الموحّد (PrayerSchedule) المستخدم في الإشعارات والودجت.
            // المفتاح بالدقيقة لأن كل مواعيد الجدول المقرّبة على حدود الدقائق.
            PrayerCalculator.nextPrayerId(settings, today, nowSeconds)?.first
        }

        var headerHeightPx by remember { mutableIntStateOf(0) }
        val density = androidx.compose.ui.platform.LocalDensity.current
        val dynamicHeaderDp = with(density) { headerHeightPx.toDp() }
        val animatedTopReserve by androidx.compose.animation.core.animateDpAsState(
            targetValue = topInset + (if (headerHeightPx > 0) dynamicHeaderDp + 12.dp else 94.dp),
            animationSpec = com.karrar.amsakiah.ui.motion.motionSpatialFluid(),
            label = "arc-cal-top-pad"
        )

        // تقليب الشهر «سلايد انزلاقي طبقات»: شبكة الشهر الجديد تنزلق بعرضها الكامل فوق
        // شبكة الشهر السابق التي تتراجع لثلث الشاشة للجهة المقابلة (بلا تلاشٍ).
        val rtl = layoutDirection == LayoutDirection.Rtl
        AnimatedContent(
            targetState = currentMonthPage,
            transitionSpec = { monthSlideTransition(monthFlipDirection, rtl, reduceMotion) },
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
            label = "arc-calendar-month"
        ) { page ->
            val pageDays = monthCache[page.key].orEmpty()
            val pagePassed = pageDays.count { it.date < today }
            val pageRemaining = pageDays.size - pagePassed
            val pageTitle = PrayerCalculator.hijriMonths[page.month - 1]
            val pageTodayIndex = pageDays.indexOfFirst { it.date == today }
            // تمرير أولي قابل للحفظ عبر تغير التوجيه والطيّ (Step 6.2 من adaptive)
            // العنصر 0 في الشبكة هو قوس الصلوات؛ لذا فبطاقة اليوم تقع عند الفهرس (pageTodayIndex + 1)
            val pageGridState = rememberLazyGridState(
                initialFirstVisibleItemIndex = if (pageTodayIndex >= 0) (pageTodayIndex + 1) else 0
            )
            LaunchedEffect(pageDays) {
                if (pageDays.isEmpty()) return@LaunchedEffect
                val idx = pageDays.indexOfFirst { it.date == today }
                pageGridState.scrollToItem(if (idx >= 0) (idx + 1) else 0)
            }
            LazyVerticalGrid(
                // أعمدة محدّدة حسب فئة العرض الرسمية (لا تمدّد/مطّ للبطاقات على الشاشات العريضة)
                columns = com.karrar.amsakiah.ui.adaptive.adaptiveCardColumns(),
                state = pageGridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp + startInset,
                    end = 14.dp + endInset,
                    top = animatedTopReserve,
                    bottom = bottomInset + 24.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // شريط مسار الصلوات الخفيف + الشارتان العائمتان (منقضية / متبقية) أعلى القائمة بدون تداخل
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.karrar.amsakiah.ui.components.PrayerHorizonArc(
                            visibleIds = visibleTodayIds,
                            todayTimes = todayTimes,
                            nowSeconds = nowSeconds,
                            targetId = nextPrayerId,
                            moonPhase = moonPhase,
                            use24Hour = settings.use24Hour,
                            compact = true,
                            southernHemisphere = settings.latitude < 0.0,
                            tomorrowTimes = remember(settings, today) {
                                PrayerCalculator.adjustedTimes(
                                    PrayerCalculator.timesFor(settings, today.plus(DatePeriod(days = 1))),
                                    settings
                                )
                            },
                            sunriseHour = todayTimes["sunrise"],
                            sunsetHour = todayTimes["sunset"],
                            moonRiseSet = moonRiseSet
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$pageTitle ${page.year} هـ",
                                color = palette.gold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.surfaceHigh.copy(alpha = 0.85f))
                                        .border(1.dp, palette.border, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (pageDays.isEmpty()) "منقضية: …" else "منقضية: $pagePassed",
                                        color = palette.textMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.surfaceHigh.copy(alpha = 0.85f))
                                        .border(1.dp, palette.gold.copy(alpha = 0.45f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (pageDays.isEmpty()) "متبقية: …" else "متبقية: $pageRemaining",
                                        color = palette.gold,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                items(pageDays, key = { it.date.toString() }) { day ->
                    DayCard(
                        day = day,
                        isToday = day.date == today,
                        isPassed = day.date < today,
                        weekday = PrayerCalculator.weekDays.getOrNull(day.date.dayOfWeek.ordinal).orEmpty(),
                        visibleIds = PrayerCalculator.visibleIds(settings, day.date),
                        use24Hour = settings.use24Hour,
                        onSelect = null
                    )
                }
            }
        }

        // ---------- رأس ثابت عائم بثلاثة عناصر M3 Expressive منفصلة ----------
        // (زر الرجوع) + (شكل العنوان والتاريخ) + (كبسولة التنقل بين الشهرين) — كلٌّ
        // بشكل مستقل عائم فوق الخلفية بدل صندوق واحد جامع لكل الأزرار والعنوان.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(
                    start = 12.dp + startInset,
                    end = 12.dp + endInset,
                    top = topInset + 6.dp
                )
                .onSizeChanged { size -> headerHeightPx = size.height },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalendarHeaderIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                description = "رجوع",
                onClick = onBack
            )
            // شكل العنوان — عنصر مستقل بزوايا ناعمة وعنوان + سطر التاريخ الموحد.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surfaceHigh.copy(alpha = 0.95f))
                    .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "تقويم مواقيت الصلاة",
                    color = palette.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = todayLine,
                    color = palette.textMuted,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // كبسولة تنقل الشهرين — سطح مستقل يجمع السهمين بفاصل رفيع.
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surfaceHigh.copy(alpha = 0.95f))
                    .border(1.dp, palette.border, RoundedCornerShape(22.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarHeaderNavButton(
                    icon = Icons.Filled.KeyboardArrowRight,
                    description = "الشهر السابق",
                    onClick = {
                        monthFlipDirection = -1
                        if (month == 1) { month = 12; year -= 1 } else month -= 1
                    }
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(palette.border)
                )
                CalendarHeaderNavButton(
                    icon = Icons.Filled.KeyboardArrowLeft,
                    description = "الشهر التالي",
                    onClick = {
                        monthFlipDirection = 1
                        if (month == 12) { month = 1; year += 1 } else month += 1
                    }
                )
            }
        }
    }
}

/** صفحة شهر في تقويم القوس — مفتاح التخزين المؤقت والسنة/الشهر لانتقال السلايد الطبقي. */
private data class ArcCalendarMonthPage(
    val key: String,
    val year: Int,
    val month: Int
)

/**
 * زر أيقوني موحّد لرأس تقويم القوس: هدف لمس 44dp، خلفية/حد بلوحة الشاشة،
 * وتحوّل زاوية M3 Expressive عند الضغط مع نابض Spatial السريع.
 */
@Composable
private fun CalendarHeaderIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val palette = LocalKararPalette.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 14.dp else 22.dp,
        animationSpec = motionSpatialFluid(),
        label = "arc-cal-header-corner"
    )
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(shape)
            .pressScale(source, 0.90f)
            .background(palette.surface, shape)
            .border(1.dp, palette.border, shape)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = palette.textPrimary,
            modifier = Modifier.size(22.dp)
        )
    }
}

/** زر سهم داخلي شفاف داخل كبسولة التنقل بين الأشهر (الخلفية للسطح الأب). */
@Composable
private fun CalendarHeaderNavButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val palette = LocalKararPalette.current
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(44.dp)
            .pressScale(source, 0.90f)
            .clip(CircleShape)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = palette.textPrimary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun DayCard(
    day: ArcCalendarDay,
    isToday: Boolean,
    isPassed: Boolean,
    weekday: String,
    visibleIds: List<String>,
    use24Hour: Boolean,
    onSelect: (() -> Unit)?
) {
    val palette = LocalKararPalette.current
    val cardShape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isPassed) 0.45f else 1f)
            .clip(cardShape)
            .background(
                if (isToday) {
                    Brush.verticalGradient(
                        listOf(palette.gold.copy(alpha = 0.22f), palette.gold.copy(alpha = 0.07f))
                    )
                } else {
                    Brush.verticalGradient(listOf(palette.surfaceSoft, palette.surfaceSoft))
                }
            )
            .border(
                if (isToday) 1.5.dp else 1.dp,
                if (isToday) palette.gold else palette.border,
                cardShape
            )
            .then(if (onSelect != null) Modifier.clickable(onClick = onSelect) else Modifier)
            .padding(12.dp)
    ) {
        // ---- رأس البطاقة: رقم اليوم + اليوم + التاريخ الميلادي ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isToday) palette.gold else palette.surfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    day.hijri.day.toString(),
                    color = if (isToday) palette.onGold else palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                weekday,
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            if (isToday) {
                Spacer(Modifier.width(6.dp))
                Text(
                    "اليوم",
                    color = palette.gold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${day.date.dayOfMonth} - ${day.date.monthNumber} - ${day.date.year} م",
                color = palette.textMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                style = androidx.compose.ui.text.TextStyle(textDirection = TextDirection.Ltr)
            )
        }

        Spacer(Modifier.height(10.dp))

        // ---- خلايا الأوقات بـ FlowRow المرن المتكيف مع عرض البطاقة ----
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = 3
        ) {
            visibleIds.forEach { id ->
                val raw = day.times[id] ?: 0.0
                val formatted = PrayerCalculator.formatHour(raw, use24Hour)
                PrayerCell(
                    id = id,
                    label = PrayerMeta.label(id),
                    time = formatted.first,
                    amPm = formatted.second,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PrayerCell(
    id: String,
    label: String,
    time: String,
    amPm: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalKararPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.highlight)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp)
    ) {
        Icon(
            imageVector = KararIcons.prayer(id),
            contentDescription = null,
            tint = palette.gold.copy(alpha = 0.045f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 6.dp, y = 6.dp)
                .size(28.dp)
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = KararIcons.prayer(id),
                    contentDescription = null,
                    tint = palette.gold.copy(alpha = 0.95f),
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    label,
                    color = palette.textPrimary.copy(alpha = 0.82f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    time,
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    style = androidx.compose.ui.text.TextStyle(textDirection = TextDirection.Ltr)
                )
                if (amPm.isNotBlank()) {
                    Text(
                        " $amPm",
                        color = palette.textMuted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthNavChip(label: String, next: Boolean, onClick: () -> Unit) {
    val palette = LocalKararPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceSoft, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            // chevron متجهي موجه: السابق = لليمين (RTL)، التالي = لليسار
            imageVector = if (next) Icons.Filled.KeyboardArrowLeft else Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.gold,
            modifier = Modifier.size(16.dp)
        )
        Text(label, color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatChip(label: String, value: Int, highlight: Boolean = false) {
    val palette = LocalKararPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (highlight) Color(0xFF2A2008) else palette.surfaceSoft,
                RoundedCornerShape(16.dp)
            )
            .border(
                1.dp,
                if (highlight) palette.gold.copy(alpha = 0.55f) else palette.border,
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            label,
            color = if (highlight) palette.gold else palette.textMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            value.toString(),
            color = if (highlight) palette.gold else palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black
        )
    }
}

private data class ArcCalendarDay(
    val date: LocalDate,
    val times: Map<String, Double>,
    val hijri: com.karrar.amsakiah.core.astronomy.HijriDate
)

/** أول أيام الشهر الهجري — تقدير ثم مسح نافذة صغيرة حوله. */
private fun buildMonth(
    settings: com.karrar.amsakiah.core.settings.AppSettings,
    year: Int,
    month: Int,
    today: LocalDate
): List<ArcCalendarDay> {
    val current = PrayerCalculator.hijriFor(settings, today)
    val estimate = (
        (year - current.year) * 354.367 +
            (month - current.monthNum) * 29.53
        ).roundToInt()
    var probe = today.plus(DatePeriod(days = estimate - 40))
    var start = today.plus(DatePeriod(days = -(current.day - 1)))
    repeat(90) {
        val h = PrayerCalculator.hijriFor(settings, probe)
        if (h.year == year && h.monthNum == month && h.day == 1) {
            start = probe
            return@repeat
        }
        probe = probe.plus(DatePeriod(days = 1))
    }

    return buildList {
        var date = start
        repeat(31) {
            val h = PrayerCalculator.hijriFor(settings, date)
            if (h.year != year || h.monthNum != month) return@buildList
            val times = PrayerCalculator.adjustedTimes(
                PrayerCalculator.timesFor(settings, date),
                settings
            )
            add(ArcCalendarDay(date, times, h))
            date = date.plus(DatePeriod(days = 1))
        }
    }
}
