package com.karrar.amsakiah.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.ui.layout.onGloballyPositioned
import com.karrar.amsakiah.ui.motion.motionSpatialFluid
import com.karrar.amsakiah.ui.motion.pressScale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.core.settings.AppSettings
import com.karrar.amsakiah.ui.state.AppState
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.core.state.PrayerMeta
import com.karrar.amsakiah.core.state.PrayerSchedule
import com.karrar.amsakiah.core.arc.ArcPhase
import com.karrar.amsakiah.core.day.dayCycleAt
import com.karrar.amsakiah.core.weather.WeatherInfo
import com.karrar.amsakiah.core.astronomy.MoonRiseSet
import com.karrar.amsakiah.ui.components.KashidaHeader
import com.karrar.amsakiah.ui.components.PrayerHorizonArc
import com.karrar.amsakiah.ui.components.SKY_ARC_STAGE_ASPECT
import com.karrar.amsakiah.ui.components.SkyArc
import com.karrar.amsakiah.ui.motion.motionEffects
import com.karrar.amsakiah.ui.motion.motionSpatial
import com.karrar.amsakiah.ui.motion.spatialFluidSpec
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.theme.KararIcons
import com.karrar.amsakiah.ui.theme.KararTokens
import com.karrar.amsakiah.ui.theme.OnSky
import com.karrar.amsakiah.ui.theme.SkyTheme
import com.karrar.amsakiah.ui.theme.contrastingTextColor
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * شاشة «اليوم» — نسخة مطابقة لـ`amsak3d.tsx` (السطور 1638–2068):
 * هيدر (المدينة/الطقس يمينًا + الكشيدة والتاريخ يسارًا) ← القوس السماوي
 * ← العدّاد التنازلي (بالصلوات المختارة فقط) ← زر التقويم + شريط الصلوات الموسّط.
 *
 * لا يوجد شريط عنوان ولا زر إعدادات أسفل القوس؛ فتح الضبط من شريحة المدينة،
 * وفتح التقويم من الزر الوحيد تحت القوس.
 *
 * زر التقويم يفتح **شاشة «تقويم القوس» المستقلة** كما في `amsak3d.tsx`
 * (`arcShowCalendarModal`) — بطاقات الأيام بأوقاتها الحقيقية، لا نافذة سفلية.
 */
// ألوان الحبر فوق السماء — تُشتق من تباين لون السماء الحالي وفق WCAG/Material 3
// (أبيض فوق السماء الداكنة، داكن فوق السماء الفاتحة) بدل الأبيض الثابت.
private data class SkyInk(
    val primary: Color,
    val secondary: Color,
    val muted: Color,
    val accent: Color
)

private fun skyInkFor(top: Color, bottom: Color): SkyInk {
    val mid = androidx.compose.ui.graphics.lerp(top, bottom, 0.5f)
    val primary = contrastingTextColor(mid)
    val isLightInk = primary == Color.White
    return SkyInk(
        primary = primary,
        secondary = primary.copy(alpha = 0.82f),
        muted = primary.copy(alpha = 0.62f),
        accent = if (isLightInk) OnSky.gold else Color(0xFF6B4700)
    )
}

@Composable
fun TodayScreen(
    state: AppState,
    weather: WeatherInfo?,
    onOpenArcCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
    contentPadding: PaddingValues
) {
    val settings = state.settings
    val zone = remember(settings.timeZoneId) { PrayerCalculator.zoneOf(settings) }
    val nowLdt: LocalDateTime = remember(state.now.toEpochMilliseconds(), zone) { state.now.toLocalDateTime(zone) }
    val nowSeconds = PrayerCalculator.secondsOfDay(nowLdt)
    val date: LocalDate = nowLdt.date

    val hijri = remember(settings, date) { PrayerCalculator.hijriFor(settings, date) }
    val tomorrowDate = remember(date) { date.plus(DatePeriod(days = 1)) }
    val tomorrowHijri = remember(settings, tomorrowDate) { PrayerCalculator.hijriFor(settings, tomorrowDate) }

    val todayTimes = remember(settings, date) {
        PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, date), settings)
    }
    val tomorrowTimes = remember(settings, tomorrowDate) {
        PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, tomorrowDate), settings)
    }
    // شروق/غروب القمر الحقيقيان ليوم المدينة المختارة (نفس مصدر البوصلة وتقويم القوس).
    val dayStartMs = remember(date, settings) {
        PrayerCalculator.dayStartEpochMs(settings, date)
    }
    val moonRiseSet = remember(dayStartMs, settings.latitude, settings.longitude) {
        com.karrar.amsakiah.core.astronomy.SkyBodyCalculator.moonRiseSet(
            dayStartMs,
            settings.latitude,
            settings.longitude
        )
    }

    val isShia = remember(settings.methodCode) {
        PrayerCalculator.methodFor(settings.methodCode).isShia
    }
    val visibleIds = remember(settings, date) { PrayerCalculator.visibleIds(settings, date) }
    val countdownIds = remember(settings, date) {
        // أوقات العدّاد = الخيارات المختارة ∩ الصلوات الفعلية (بلا شروق/غروب/إسفار)
        // — نفس قاعدة `PrayerSchedule` في الإشعار الحي والودجت وبطاقة الأذان.
        PrayerCalculator.liveIds(settings, date).filter { PrayerSchedule.isPrayer(it) }
    }

    // دورة اليوم الموحّدة (نفس المصدر للقوس والمسار والسماء والودجت):
    // اليوم الشرعي يبدأ عند الفجر، والنهار مسار واحد فجر→مغرب، والليل مغرب→فجر الغد،
    // مع مزج سلس بين القمر والشمس خلال انتظار الشروق وبعد المغرب.
    val cycle = remember(todayTimes, tomorrowTimes, nowSeconds, isShia, state.settings.use24Hour) {
        dayCycleAt(nowSeconds, todayTimes, tomorrowTimes, isShia, state.settings.use24Hour)
    }
    val phase = remember(cycle) {
        ArcPhase(cycle.progress, cycle.startLabel, cycle.startHour, cycle.endLabel, cycle.endHour, cycle.badge)
    }
    // الليل البصري للسماء والطقس ( النجوم): قبل الشروق أو بعد المغرب.
    val isNight = !cycle.isDaytime || cycle.waitingSunrise
    // الليل الشرعي للعدّاد/الشريط: مغرب → فجر الغد.
    val isNightTime = !cycle.isDaytime
    // اليوم الصلاتي يبدأ عند الفجر: قبل الفجر (بعد منتصف الليل) ما زلنا في ليلة
    // اليوم السابق، فتُعرض صلوات اليوم القادم بوسم «غداً» حتى يحين الفجر.
    val fajrTodaySec = ((todayTimes["fajr"] ?: 0.0) * 3600.0).roundToInt()
    val prayerDayDate = if (nowSeconds < fajrTodaySec) date.plus(DatePeriod(days = -1)) else date
    // طور القمر الفلكي الحقيقي من لحظة الجهاز (لا من رقم اليوم الهجري)
    val nowEpochMs = state.now.toEpochMilliseconds()
    val moonPhase = remember(nowEpochMs / 60_000L) {
        com.karrar.amsakiah.core.astronomy.moonDetailsAt(nowEpochMs).phase
    }
    val southernHemisphere = settings.latitude < 0.0

    val (skyTop, skyBottom, skyGlow) = SkyTheme.getDynamicSkyColors(nowSeconds.toFloat(), todayTimes)
    val skyInk = remember(skyTop, skyBottom) { skyInkFor(skyTop, skyBottom) }
    val clock = PrayerCalculator.formatHour(nowLdt.hour + nowLdt.minute / 60.0, state.settings.use24Hour)

    // ---- العدّاد: الصلاة التالية تلقائيًا، مع إمكانية اختيار صلاة أخرى باللمس ----
    // نفس الجدول الموحّد `PrayerSchedule` (طوابع UTC mس بتقريب الدقيقة المعروض)
    // الذي تستخدمه الإشعارات والودجت وشاشة المسار — فلا يختلف «القادم» ولا المتبقي.
    val nowMs = state.now.toEpochMilliseconds()
    val countdownOccurrences = remember(settings, date, countdownIds) {
        if (countdownIds.isEmpty()) emptyList() else {
            PrayerSchedule.occurrences(
                settings,
                date.plus(DatePeriod(days = -1)),
                date.plus(DatePeriod(days = 2))
            ).filter { it.id in countdownIds }
        }
    }
    val autoOcc = PrayerSchedule.nextAfter(countdownOccurrences, nowMs + 900L)
    val autoTargetId = autoOcc?.id ?: countdownIds.firstOrNull()
    val autoIndex = countdownIds.indexOf(autoTargetId).let { if (it < 0) 0 else it }
    var manualIndex by remember(countdownIds) { mutableIntStateOf(-1) }
    LaunchedEffect(autoTargetId) { manualIndex = -1 }

    val activeIndex = if (manualIndex in countdownIds.indices) manualIndex else autoIndex
    val targetId = countdownIds.getOrNull(activeIndex)
    // للمعرّف المختار: أول حدوث له بعد الآن (اليوم أو غدًا) من نفس الجدول الموحّد.
    val targetOcc = targetId?.let { id ->
        PrayerSchedule.nextAfter(countdownOccurrences, nowMs) { it.id == id }
    }
    val targetIsTomorrow = targetOcc != null && targetOcc.date != date
    val remainingSeconds = targetOcc
        ?.let { ((it.epochMs - nowMs).coerceAtLeast(0L) / 1000L).toInt() }
        ?: 0
    val (hoursLeft, minutesLeft, secondsLeft) = PrayerCalculator.countdownText(remainingSeconds)
    val targetLabel = targetId?.let { PrayerMeta.label(it) }.orEmpty()

    // وسم «غداً» يظهر لكل وقت يقع في اليوم الصلاتي التالي (بعد المغرب أو قبل الفجر)،
    // ويُحسب التاريخ المعروض من تاريخ الحدوث نفسه (targetOcc.date) لا من تاريخ اليوم المدني.
    val targetDate = targetOcc?.date
    val showTomorrowLabel = targetDate != null && targetDate > prayerDayDate

    // نص مختصر يضمن ظهور «غداً» كاملة بلا قصّ داخل كبسولة العدّاد (خصوصًا «الظهر»/«العصر»).
    val countdownLabel = if (targetId == null) "" else buildString {
        append("باقي على ").append(targetLabel)
        if (showTomorrowLabel) append(" غداً")
    }

    val layoutDirection = LocalLayoutDirection.current
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()
    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)

    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val windowPosture = adaptiveInfo.windowPosture
    val isTabletop = windowPosture.isTabletop
    val separatingHinge = remember(windowPosture) {
        windowPosture.hingeList.firstOrNull { it.isSeparating } ?: windowPosture.hingeList.firstOrNull()
    }
    var localHingeTopPx by remember { mutableStateOf<Float?>(null) }
    var localHingeBottomPx by remember { mutableStateOf<Float?>(null) }
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                if (isTabletop && separatingHinge != null) {
                    val b = separatingHinge.bounds
                    localHingeTopPx = coordinates.windowToLocal(Offset(0f, b.top.toFloat())).y
                    localHingeBottomPx = coordinates.windowToLocal(Offset(0f, b.bottom.toFloat())).y
                } else {
                    localHingeTopPx = null
                    localHingeBottomPx = null
                }
            }
    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val stageCompact = screenHeight < 620.dp
        val compact = stageCompact
        val scrollState = rememberScrollState()

        if (isTabletop) {
            // ---------- وضع الطاولة / Flex Mode في الأجهزة المطوية (Tabletop Posture) ----------
            // النصف العلوي (فوق المفصل): الهيدر + القوس الشمسي + العدّاد التنازلي
            // النصف السفلي (تحت المفصل): بطاقات الصلوات الست + زر التقويم بعيداً عن خط الطيّ
            val fallbackTop = screenHeight * 0.5f
            val hingeTopDp = with(density) {
                localHingeTopPx?.coerceIn(120f, constraints.maxHeight.toFloat())?.toDp() ?: fallbackTop
            }
            val hingeBottomDp = with(density) {
                localHingeBottomPx?.coerceIn(0f, constraints.maxHeight.toFloat())?.toDp() ?: fallbackTop
            }
            val hingeGapDp = (hingeBottomDp - hingeTopDp).coerceAtLeast(16.dp)
            val topPaneHeight = (hingeTopDp - topInset).coerceAtLeast(180.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = startInset, end = endInset),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(topInset))

                // الجزء العلوي فوق المفصل — القوس بعرض المسرح كاملًا (Edge-to-Edge)
                // بينما الرأس والعدّاد موسّطان بعرض مريح.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topPaneHeight)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = KararTokens.Size.todayStageMaxWidth)
                            .fillMaxWidth()
                    ) {
                        TodayHeader(
                            settings = settings,
                            weather = weather,
                            hijri = hijri,
                            date = date,
                            isNight = isNight,
                            onOpenSettings = onOpenSettings,
                            ink = skyInk
                        )
                    }
                    val availableW = (screenWidth - startInset - endInset)
                        .coerceAtLeast(1.dp)
                    val targetArcHeight = minOf(
                        availableW / SKY_ARC_STAGE_ASPECT,
                        (topPaneHeight * 0.46f).coerceAtLeast(120.dp)
                    )
                    val animatedArcHeight by animateDpAsState(
                        targetValue = targetArcHeight,
                        animationSpec = motionSpatialFluid(),
                        label = "tabletop-arc-height"
                    )
                    SkyArc(
                        progress = phase.progress,
                        isNight = isNight,
                        moonPhase = moonPhase,
                        sunMix = cycle.sunMix,
                        timeText = clock.first,
                        meridiem = clock.second,
                        leftLabel = phase.leftLabel,
                        leftTime = PrayerCalculator.formatHour(phase.leftHour, state.settings.use24Hour).first,
                        rightLabel = phase.rightLabel,
                        rightTime = PrayerCalculator.formatHour(phase.rightHour, state.settings.use24Hour).first,
                        subPhaseBadge = phase.badge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(animatedArcHeight),
                        southernHemisphere = southernHemisphere
                    )
                    if (countdownIds.isNotEmpty() && targetId != null) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = KararTokens.Size.todayStageMaxWidth)
                                .fillMaxWidth()
                        ) {
                            CountdownSection(
                                label = countdownLabel,
                                hours = hoursLeft,
                                minutes = minutesLeft,
                                seconds = secondsLeft,
                                dotsCount = countdownIds.size,
                                activeDot = activeIndex,
                                compact = true,
                                onDotClick = { manualIndex = it },
                                onSwipeNext = { manualIndex = (activeIndex + 1).mod(countdownIds.size) },
                                onSwipePrevious = { manualIndex = (activeIndex - 1 + countdownIds.size).mod(countdownIds.size) },
                                ink = skyInk
                            )
                        }
                    }
                }

                // فجوة المفصل (لا نضع أي محتوى أو أزرار فوق خط الطيّ)
                Spacer(Modifier.height(hingeGapDp))

                // الجزء السفلي تحت المفصل — سهل اللمس على السطح الأفقي
                Column(
                    modifier = Modifier
                        .widthIn(max = KararTokens.Size.todayStageMaxWidth)
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BottomArea(
                        visibleIds = visibleIds,
                        todayTimes = todayTimes,
                        tomorrowTimes = tomorrowTimes,
                        nowSeconds = nowSeconds,
                        targetId = targetId,
                        targetIsTomorrow = targetIsTomorrow,
                        isNightTime = isNightTime,
                        compact = true,
                        use24Hour = state.settings.use24Hour,
                        moonPhase = moonPhase,
                        moonRiseSet = moonRiseSet,
                        southernHemisphere = southernHemisphere,
                        todayDate = date,
                        tomorrowDate = tomorrowDate,
                        prayerDayDate = prayerDayDate,
                        onOpenCalendar = onOpenArcCalendar,
                        onPrayerClick = { id ->
                            if (countdownIds.isNotEmpty()) {
                                val index = countdownIds.indexOf(id)
                                if (index >= 0) manualIndex = index
                            }
                        },
                        ink = skyInk
                    )
                    Spacer(Modifier.height(bottomInset + 12.dp))
                }
            }
            return@BoxWithConstraints
        }

        // التمرير يمتد من الحافة للحافة كاملة الشاشة (Edge-to-Edge) وخلف أشرطة النظام
        // والشريط العائم بلا أي "حد تمرير" أو قص مستطيل
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // مسافة الأمان العلوية تحت شريط الحالة
            Spacer(Modifier.height(topInset))

            // المسرح الداخلي: الرأس والعدّاد وشريط الصلوات موسّطة بعرض مريح،
            // بينما القوس السماوي يمتدّ من الحافة إلى الحافة (مع احترام الإنسِتس فقط).
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = KararTokens.Size.todayStageMaxWidth)
                        .fillMaxWidth()
                        .padding(start = startInset, end = endInset)
                ) {
                    TodayHeader(
                        settings = settings,
                        weather = weather,
                        hijri = hijri,
                        date = date,
                        isNight = isNight,
                        onOpenSettings = onOpenSettings,
                        ink = skyInk
                    )
                }

                // ---- القوس السماوي التفاعلي: بعرض الشاشة كاملًا (Edge-to-Edge) ----
                // الارتفاع يشتق من العرض الفعلي بنسبة المسرح الرسمية، ويُحدّ فقط في الوضع
                // الأفقي حتى لا يدفع المحتوى خارج الشاشة؛ ويتكيف مائيًا مع الدوران والطيّ.
                val safeArcWidth = (screenWidth - startInset - endInset - 8.dp).coerceAtLeast(1.dp)
                val isLandscape = screenWidth > screenHeight
                val targetArcHeight = if (isLandscape) {
                    (safeArcWidth / SKY_ARC_STAGE_ASPECT)
                        .coerceAtMost((screenHeight * 0.55f).coerceAtLeast(120.dp))
                } else {
                    (safeArcWidth / SKY_ARC_STAGE_ASPECT)
                        .coerceAtMost((screenHeight * 0.62f).coerceAtLeast(140.dp))
                }
                val animatedArcHeight by animateDpAsState(
                    targetValue = targetArcHeight,
                    animationSpec = motionSpatialFluid(),
                    label = "sky-arc-height"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = startInset + 4.dp, end = endInset + 4.dp)
                        .height(animatedArcHeight + 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SkyArc(
                        progress = phase.progress,
                        isNight = isNight,
                        moonPhase = moonPhase,
                        sunMix = cycle.sunMix,
                        timeText = clock.first,
                        meridiem = clock.second,
                        leftLabel = phase.leftLabel,
                        leftTime = PrayerCalculator.formatHour(phase.leftHour, state.settings.use24Hour).first,
                        rightLabel = phase.rightLabel,
                        rightTime = PrayerCalculator.formatHour(phase.rightHour, state.settings.use24Hour).first,
                        subPhaseBadge = phase.badge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(animatedArcHeight),
                        southernHemisphere = southernHemisphere
                    )
                }

                Box(
                    modifier = Modifier
                        .widthIn(max = KararTokens.Size.todayStageMaxWidth)
                        .fillMaxWidth()
                        .padding(start = startInset, end = endInset)
                ) {
                    if (countdownIds.isEmpty() || targetId == null) {
                        // سلوك V7: عند إلغاء كل الصلوات يبقى فراغ ثابت دون عدّاد.
                        Spacer(Modifier.height(100.dp))
                    } else {
                        CountdownSection(
                            label = countdownLabel,
                            hours = hoursLeft,
                            minutes = minutesLeft,
                            seconds = secondsLeft,
                            dotsCount = countdownIds.size,
                            activeDot = activeIndex,
                            compact = compact,
                            onDotClick = { manualIndex = it },
                            onSwipeNext = {
                                manualIndex = (activeIndex + 1).mod(countdownIds.size)
                            },
                            onSwipePrevious = {
                                manualIndex = (activeIndex - 1 + countdownIds.size).mod(countdownIds.size)
                            },
                            ink = skyInk
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .widthIn(max = KararTokens.Size.todayStageMaxWidth)
                        .fillMaxWidth()
                        .padding(start = startInset, end = endInset)
                ) {
                    BottomArea(
                        visibleIds = visibleIds,
                        todayTimes = todayTimes,
                        tomorrowTimes = tomorrowTimes,
                        nowSeconds = nowSeconds,
                        targetId = targetId,
                        targetIsTomorrow = targetIsTomorrow,
                        isNightTime = isNightTime,
                        compact = compact,
                        use24Hour = state.settings.use24Hour,
                        moonPhase = moonPhase,
                        moonRiseSet = moonRiseSet,
                        southernHemisphere = southernHemisphere,
                        todayDate = date,
                        tomorrowDate = tomorrowDate,
                        prayerDayDate = prayerDayDate,
                        onOpenCalendar = onOpenArcCalendar,
                        onPrayerClick = { id ->
                            if (countdownIds.isNotEmpty()) {
                                val index = countdownIds.indexOf(id)
                                if (index >= 0) manualIndex = index
                            }
                        },
                        ink = skyInk
                    )
                }
            }

            // مسافة الأمان السفلية لضمان تدفق ومرور المحتوى كاملاً تحت شريط التنقل واستقراره فوقه بأريحية
            Spacer(Modifier.height(bottomInset + 20.dp))
        }
    }
}

// =====================================================================
// الرأس: المدينة/الطقس + الكشيدة والتاريخ
// =====================================================================

@Composable
private fun TodayHeader(
    settings: AppSettings,
    weather: WeatherInfo?,
    hijri: com.karrar.amsakiah.core.astronomy.HijriDate,
    date: LocalDate,
    isNight: Boolean,
    onOpenSettings: () -> Unit,
    ink: SkyInk
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val tiny = maxWidth < 360.dp
        // الكشيدة عنوان تصميمي ثابت: لا يتضخم مع حجم خط المستخدم حتى يبقى في سطر واحد.
        val userFontScale = LocalDensity.current.fontScale.coerceAtLeast(0.1f)
        val kashidaSize = (maxWidth.value * 0.052f / userFontScale).coerceIn(18.4f, 28f).sp
        val dateSize = if (maxWidth < 420.dp) 8.5.sp else 10.5.sp
        val chipTextSize = when {
            maxWidth < 360.dp -> 9.5.sp
            maxWidth < 600.dp -> 11.sp
            else -> 13.sp
        }
        val horizontalPadding = if (tiny) 8.dp else 16.dp
        val showWeatherCondition = maxWidth >= 380.dp

        Row(
            modifier = Modifier
                .fillMaxWidth()
                // ارتفاع أدنى فقط، بلا قصّ: مربع الطقس/المدينة ينمو مع حجم الخط
                // وعرض النافذة بدل أن تُقطع حروفه (كان height + clipToBounds).
                .heightIn(min = if (maxWidth < 600.dp) 66.dp else 84.dp)
                .padding(start = horizontalPadding, end = horizontalPadding, top = if (maxWidth < 600.dp) 6.dp else 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // يمين الشاشة (أول عنصر في RTL): المدينة + الطقس
            Column(
                modifier = Modifier.weight(0.44f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val citySource = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .pressScale(citySource, 0.93f)
                        .background(OnSky.glassDeep)
                        .border(1.dp, OnSky.borderStrong, CircleShape)
                        .clickable(
                            interactionSource = citySource,
                            indication = LocalIndication.current,
                            onClick = onOpenSettings
                        )
                        .padding(
                            horizontal = if (tiny) 8.dp else 12.dp,
                            vertical = if (tiny) 4.dp else 6.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = ink.accent,
                        modifier = Modifier.size(if (tiny) 10.dp else 12.dp)
                    )
                    Text(
                        text = "${settings.cityName.substringBefore(" (")}، ${settings.countryName}",
                        color = ink.primary,
                        fontSize = chipTextSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (settings.showWeather) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(OnSky.glassDeep)
                            .border(1.dp, OnSky.borderStrong, CircleShape)
                            .padding(
                                horizontal = if (tiny) 8.dp else 10.dp,
                                vertical = if (tiny) 4.dp else 5.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (weather != null) {
                            com.karrar.amsakiah.ui.components.WeatherGlyphIcon(
                                code = weather.code,
                                isNight = isNight,
                                modifier = Modifier.size(if (tiny) 17.dp else 21.dp)
                            )
                            Text(
                                text = "${weather.temperatureC}°C",
                                color = ink.primary,
                                fontSize = chipTextSize,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                style = androidx.compose.ui.text.TextStyle(textDirection = TextDirection.Ltr)
                            )
                            if (showWeatherCondition) {
                                Text(
                                    text = "• ${com.karrar.amsakiah.ui.sky.WeatherVisuals.label(weather.code, isNight)}",
                                    color = ink.secondary,
                                    fontSize = if (tiny) 8.5.sp else 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = seasonBadge(date, settings.latitude),
                                color = ink.secondary,
                                fontSize = if (tiny) 8.5.sp else 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // يسار الشاشة (آخر عنصر في RTL): الكشيدة + التاريخ
            Column(
                modifier = Modifier.weight(0.56f),
                horizontalAlignment = Alignment.End
            ) {
                KashidaHeader(
                    hijriDay = hijri.day,
                    monthName = hijri.monthName,
                    fontSize = kashidaSize,
                    inkColor = ink.primary,
                    dayColor = ink.accent
                )
                Spacer(Modifier.height(if (tiny) 5.dp else 7.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = PrayerCalculator.formattedGregorian(date),
                        color = ink.primary,
                        fontSize = dateSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = " (${hijri.year} هـ)",
                        color = ink.muted,
                        fontSize = dateSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private fun seasonBadge(date: LocalDate, latitude: Double): String {
    val north = latitude >= 0.0
    return when (date.monthNumber) {
        3, 4, 5 -> if (north) "فصل الربيع المعتدل" else "فصل الخريف"
        6, 7, 8 -> if (north) "فصل الصيف" else "فصل الشتاء"
        9, 10, 11 -> if (north) "فصل الخريف" else "فصل الربيع"
        else -> if (north) "فصل الشتاء" else "فصل الصيف"
    }
}

// =====================================================================
// العدّاد التنازلي
// =====================================================================

@Composable
private fun CountdownSection(
    label: String,
    hours: String,
    minutes: String,
    seconds: String,
    dotsCount: Int,
    activeDot: Int,
    compact: Boolean,
    onDotClick: (Int) -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    ink: SkyInk
) {
    val currentActive by rememberUpdatedState(activeDot)
    val currentNext by rememberUpdatedState(onSwipeNext)
    val currentPrevious by rememberUpdatedState(onSwipePrevious)

    var dragOffsetPx by remember { mutableStateOf(0f) }
    val animatedDragX by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = motionSpatialFluid(),
        label = "countdown-drag-x"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // ارتفاع ثابت: العدّاد لا يرفع القوس/يخفضه أبدًا مهما تغيّر المحتوى.
            .height(if (compact) 118.dp else 132.dp)
            .graphicsLayer {
                translationX = animatedDragX * 0.45f
                alpha = (1f - kotlin.math.abs(animatedDragX) / 480f).coerceIn(0.65f, 1f)
            }
            .pointerInput(dotsCount) {
                if (dotsCount <= 1) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragOffsetPx = 0f },
                    onDragCancel = { dragOffsetPx = 0f },
                    onDragEnd = {
                        val threshold = 42.dp.toPx()
                        if (dragOffsetPx < -threshold) currentNext()
                        else if (dragOffsetPx > threshold) currentPrevious()
                        dragOffsetPx = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-120.dp.toPx(), 120.dp.toPx())
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        val reduceMotion = rememberReduceMotion()
        AnimatedContent(
            targetState = currentActive,
            transitionSpec = {
                val isForward = targetState > initialState
                // انسيابية تقليب الصلوات أفقياً بفيزياء الزنبرك المائية بلا قفزات
                // وبلا تراكب: الخارجة تخرج بعرضها الكامل والواردة تدخل بعرضها الكامل
                // فلا يجتمع اسمان فوق بعضهما في أي إطار (سلايد متتابع نقي).
                val dir = if (isForward) -1 else 1
                (slideInHorizontally(animationSpec = spatialFluidSpec(reduceMotion)) { width -> dir * width }
                    .togetherWith(
                        slideOutHorizontally(animationSpec = spatialFluidSpec(reduceMotion)) { width -> -dir * width }
                    )).using(SizeTransform(clip = false))
            },
            label = "prayer-countdown-flip",
            modifier = Modifier.fillMaxWidth()
        ) { _ ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clip(CircleShape)
                        .background(ink.primary.copy(alpha = 0.06f))
                        .border(1.dp, ink.primary.copy(alpha = 0.12f), CircleShape)
                        .padding(
                            horizontal = if (compact) 16.dp else 24.dp,
                            vertical = 4.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = ink.accent,
                        fontSize = if (compact) 10.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(Modifier.height(8.dp))

                // الترتيب الرسمي للعدّاد: الساعات يسارًا ← الدقائق وسطًا ← الثواني يمينًا.
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides
                        androidx.compose.ui.unit.LayoutDirection.Ltr
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                    ) {
                        CountdownDigit(hours, compact, ink.primary)
                        CountdownColon(compact, ink.muted)
                        CountdownDigit(minutes, compact, ink.primary)
                        CountdownColon(compact, ink.muted)
                        CountdownDigit(seconds, compact, ink.primary)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(dotsCount) { index ->
                val active = index == currentActive
                val width by animateDpAsState(
                    targetValue = if (active) 28.dp else 8.dp,
                    animationSpec = motionSpatial(),
                    label = "countdown-dot-width"
                )
                val color by animateColorAsState(
                    targetValue = if (active) ink.accent else ink.primary.copy(alpha = 0.22f),
                    animationSpec = motionEffects(),
                    label = "countdown-dot-color"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(color)
                        .clickable { onDotClick(index) }
                )
            }
        }
    }
}

@Composable
private fun CountdownDigit(value: String, compact: Boolean, color: Color) {
    // كل خانة رقمان مستقلان: يتغيّر الرقم المتغيّر وحده (الآحاد مثلًا 59→58)
    // بينما يبقى العشرات ثابتًا بلا حركة — تسلسل سلس لكل رقم كما في الودجت.
    val padded = value.padStart(2, '0').takeLast(2)
    Row(verticalAlignment = Alignment.CenterVertically) {
        CountdownSingleDigit(padded[0], compact, color)
        CountdownSingleDigit(padded[1], compact, color)
    }
}

@Composable
private fun CountdownSingleDigit(digit: Char, compact: Boolean, color: Color) {
    val reduceMotion = rememberReduceMotion()
    Box(
        modifier = Modifier
            .size(
                width = if (compact) 23.dp else 29.dp,
                height = if (compact) 46.dp else 56.dp
            )
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = digit,
            transitionSpec = {
                // دحرجة عدّاد كاملة: الوارد يدخل من أسفل بكامل الارتفاع والخارج
                // يخرج من أعلى بكامل الارتفاع داخل صندوق مقصوص — لا يظهر رقمان
                // فوق بعضهما أبداً (نفس إحساس العدّاد الميكانيكي في الودجت).
                val incoming = slideInVertically(animationSpec = spatialFluidSpec(reduceMotion)) { it }
                val outgoing = slideOutVertically(animationSpec = spatialFluidSpec(reduceMotion)) { -it }
                incoming.togetherWith(outgoing) using SizeTransform(clip = false)
            },
            label = "countdown-single-digit"
        ) { text ->
            Text(
                text = text.toString(),
                color = color,
                fontSize = if (compact) 40.sp else 54.sp,
                fontWeight = FontWeight.Light,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CountdownColon(compact: Boolean, color: Color = Color.White.copy(alpha = 0.30f)) {
    Text(
        text = ":",
        color = color,
        fontSize = if (compact) 24.sp else 30.sp,
        fontWeight = FontWeight.Light,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

// =====================================================================
// زر التقويم + شريط الصلوات
// =====================================================================

@Composable
private fun BottomArea(
    visibleIds: List<String>,
    todayTimes: Map<String, Double>,
    tomorrowTimes: Map<String, Double>,
    nowSeconds: Int,
    targetId: String?,
    targetIsTomorrow: Boolean,
    isNightTime: Boolean,
    compact: Boolean,
    use24Hour: Boolean,
    moonPhase: Double,
    moonRiseSet: MoonRiseSet?,
    southernHemisphere: Boolean,
    todayDate: LocalDate,
    tomorrowDate: LocalDate,
    prayerDayDate: LocalDate,
    onOpenCalendar: () -> Unit,
    onPrayerClick: (String) -> Unit,
    ink: SkyInk
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 12.dp else 24.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            val calendarSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .pressScale(calendarSource, 0.90f)
                    .background(ink.primary.copy(alpha = 0.06f))
                    .border(1.dp, ink.primary.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                    .clickable(
                        interactionSource = calendarSource,
                        indication = LocalIndication.current,
                        onClick = onOpenCalendar
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = "أوقات الصلاة شهر — قائمة أوقات الصلاة طوال الشهر الهجري",
                    tint = ink.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(if (compact) 4.dp else 6.dp))

        // مسار الصلوات الكامل مع خط الأفق وشروق/غروب القمر الحقيقيين وقرص طور القمر —
        // أعيد هنا بعد أن كان محذوفًا من الرئيسية، مطابقًا للمرجع البصري.
        PrayerHorizonArc(
            visibleIds = visibleIds,
            todayTimes = todayTimes,
            nowSeconds = nowSeconds,
            targetId = targetId,
            moonPhase = moonPhase,
            use24Hour = use24Hour,
            compact = compact,
            southernHemisphere = southernHemisphere,
            tomorrowTimes = tomorrowTimes,
            sunriseHour = todayTimes["sunrise"],
            sunsetHour = todayTimes["sunset"],
            moonRiseSet = moonRiseSet
        )

        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))

        PrayerStrip(
            visibleIds = visibleIds,
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            nowSeconds = nowSeconds,
            targetId = targetId,
            targetIsTomorrow = targetIsTomorrow,
            compact = compact,
            use24Hour = use24Hour,
            todayDate = todayDate,
            tomorrowDate = tomorrowDate,
            prayerDayDate = prayerDayDate,
            onPrayerClick = onPrayerClick,
            ink = ink
        )
    }
}

@Composable
private fun PrayerStrip(
    visibleIds: List<String>,
    todayTimes: Map<String, Double>,
    tomorrowTimes: Map<String, Double>,
    nowSeconds: Int,
    targetId: String?,
    targetIsTomorrow: Boolean,
    compact: Boolean,
    use24Hour: Boolean,
    todayDate: LocalDate,
    tomorrowDate: LocalDate,
    prayerDayDate: LocalDate,
    onPrayerClick: (String) -> Unit,
    ink: SkyInk
) {
    val cardWidth = if (compact) 104.dp else 118.dp
    val spacing = if (compact) 10.dp else 14.dp
    val activeIndex = visibleIds.indexOf(targetId).coerceAtLeast(0)
    val midIndex = (visibleIds.size - 1) / 2f
    // نشاط العنصر النشط في منتصف الشاشة تمامًا في كل الاتجاهات (RTL/LTR) وكل الصلوات
    // (الظهر/العصر/العشاء...) بدل الاعتماد على LazyRow الذي كان يزيح البطاقات الطرفية.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dirSign = if (rtl) -1f else 1f
    val stepDp = (cardWidth + spacing).value
    val targetShiftDp = dirSign * -(activeIndex - midIndex) * stepDp
    val shiftDp by animateDpAsState(
        targetValue = targetShiftDp.dp,
        animationSpec = motionSpatialFluid(),
        label = "prayer-strip-center"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            // ارتفاع ثابت لشريط الصلوات: يبقى القوس بموضعه ولا يرتفع/ينخفض.
            .height(if (compact) 146.dp else 164.dp)
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // قناع تلاشي الحواف كما في المرجع (mask-image linear-gradient).
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.06f to Color.Black,
                            0.94f to Color.Black,
                            1f to Color.Transparent
                        )
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { translationX = shiftDp.toPx() },
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleIds.forEach { id ->
                val todayHour = todayTimes[id] ?: 0.0
                // عند انتهاء وقت الصلاة اليوم ينتقل عرضها لوقت اليوم التالي.
                val isPast = nowSeconds >= (todayHour * 3600).roundToInt()
                val useTomorrowTime = isPast || (id == targetId && targetIsTomorrow)
                val rawHour = if (useTomorrowTime) tomorrowTimes[id] ?: todayHour else todayHour
                val formatted = PrayerCalculator.formatHour(rawHour, use24Hour)
                val effectiveDate = if (useTomorrowTime) tomorrowDate else todayDate
                // وسم «غداً»:
                // - البطاقات المنقضية تعرض وقت الغد فتُوسم «غداً» دائمًا.
                // - البطاقة النشطة تُوسم «غداً» إذا كان وقتها في اليوم الصلاتي التالي
                //   (قبل الفجر: فجر اليوم يُعرض «غداً»؛ بعد المغرب: فجر الغد «غداً»).
                val isNextPrayerDay = effectiveDate > prayerDayDate
                val displayTomorrowLabel = isNextPrayerDay && (useTomorrowTime || id == targetId)
                PrayerCard(
                    id = id,
                    label = PrayerMeta.label(id),
                    time12 = formatted.first,
                    amPm = formatted.second,
                    active = id == targetId,
                    tomorrow = displayTomorrowLabel,
                    compact = compact,
                    onClick = { onPrayerClick(id) },
                    ink = ink,
                    modifier = Modifier.width(cardWidth)
                )
            }
        }
    }
}

@Composable
private fun PrayerCard(
    id: String,
    label: String,
    time12: String,
    amPm: String,
    active: Boolean,
    tomorrow: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    ink: SkyInk,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(if (compact) 20.dp else 24.dp)
    val pressSource = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        targetValue = if (active) 1.06f else 1f,
        animationSpec = motionSpatialFluid(),
        label = "prayer-card-scale"
    )
    val lift by animateDpAsState(
        targetValue = if (active) (-6).dp else 0.dp,
        animationSpec = motionSpatialFluid(),
        label = "prayer-card-lift"
    )
    // خلفية البطاقة النشطة: تدرّج كهرماني داكن مصمت — لا مستطيل فاتح شفاف
    // فوق الزجاج (كان يبدو كمربع باهت بداخله دائرة).
    val activeFill = Brush.verticalGradient(
        listOf(Color(0xFF4A3410), Color(0xFF241A08))
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) Color(0xFFFFC832) else ink.primary.copy(alpha = 0.18f),
        animationSpec = motionEffects(),
        label = "prayer-card-border"
    )
    val captionColor by animateColorAsState(
        targetValue = if (active) OnSky.gold else ink.muted,
        animationSpec = motionEffects(),
        label = "prayer-card-caption"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = lift.toPx()
            }
            .clip(shape)
            .pressScale(pressSource, 0.94f)
            // نشط: تعبئة كهرمانية مصمتة + حد ذهبي واضح. غير نشط: زجاج السماء.
            .background(if (active) activeFill else SolidColor(OnSky.glass))
            .border(if (active) 1.5.dp else 1.dp, borderColor, shape)
            .clickable(
                interactionSource = pressSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(if (compact) 10.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // شارة أيقونة احترافية متناسقة (قرص 28/32dp بأيقونة 18/20dp) — واضحة
        // دون تضخّم يكسر تناسب البطاقة، وكل وقت صلاة له مشهده الفلكي المميز.
        Box(
            modifier = Modifier
                .size(if (compact) 28.dp else 32.dp)
                .clip(CircleShape)
                .background(
                    if (active) OnSky.gold.copy(alpha = 0.20f)
                    else ink.primary.copy(alpha = 0.10f)
                )
                .border(
                    1.dp,
                    if (active) OnSky.gold.copy(alpha = 0.55f)
                    else ink.primary.copy(alpha = 0.16f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = KararIcons.prayer(id),
                contentDescription = null,
                tint = if (active) OnSky.gold else ink.primary.copy(alpha = 0.92f),
                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
            )
        }
        Spacer(Modifier.height(if (compact) 5.dp else 7.dp))
        Text(
            text = label,
            color = if (active) OnSky.gold else ink.primary.copy(alpha = 0.86f),
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.height(3.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = time12,
                color = if (active) OnSky.text else ink.primary,
                fontSize = if (compact) 13.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                style = androidx.compose.ui.text.TextStyle(textDirection = TextDirection.Ltr)
            )
            Text(
                text = amPm,
                color = if (active) OnSky.textSecondary else ink.secondary,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        if (tomorrow) {
            Text(
                text = "(غداً)",
                color = if (active) OnSky.gold else ink.accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
