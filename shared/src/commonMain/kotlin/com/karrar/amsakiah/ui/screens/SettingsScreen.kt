package com.karrar.amsakiah.ui.screens

import kotlin.math.roundToInt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.core.astronomy.CityDatabase
import com.karrar.amsakiah.core.astronomy.OfflineCities
import com.karrar.amsakiah.core.audio.SoundTestBridge
import com.karrar.amsakiah.ui.permissions.rememberPermissionController
import com.karrar.amsakiah.core.settings.AppSettings
import com.karrar.amsakiah.core.settings.ThemeMode
import com.karrar.amsakiah.ui.state.AppState
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.core.state.PrayerMeta
import com.karrar.amsakiah.ui.adaptive.ScreenHorizontalMargin
import com.karrar.amsakiah.ui.adaptive.contentEnd
import com.karrar.amsakiah.ui.adaptive.contentStart
import com.karrar.amsakiah.ui.components.GlassCard
import com.karrar.amsakiah.ui.components.SpringDialog
import com.karrar.amsakiah.ui.components.MergedAccordion
import com.karrar.amsakiah.ui.components.CityPickerSheet
import com.karrar.amsakiah.ui.motion.motionEffects
import com.karrar.amsakiah.ui.motion.effectsSpec
import com.karrar.amsakiah.ui.motion.motionSpatialFluid
import com.karrar.amsakiah.ui.motion.spatialFluidSpec
import com.karrar.amsakiah.ui.platform.rememberReduceMotion
import com.karrar.amsakiah.ui.motion.pressScale
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.KararTokens
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

/**
 * شاشة «الضبط والأوقات» — دمج ضبط الكفيل وV7 في أقسام منسدلة M3 Expressive.
 *
 * كل إعداد يُحفظ فورًا في `AppSettings`، فتنعكس قيمته مباشرة على شاشة اليوم
 * والتقويم والودجت والإشعار (عبر `visibleIds` / `liveIds`).
 */
@Composable
fun SettingsScreen(
    state: AppState,
    contentPadding: PaddingValues,
    onOpenWidgets: () -> Unit = {}
) {
    val settings = state.settings
    val scope = rememberCoroutineScope()
    // مواقيت اليوم — تُستخدم في الشبكة اليومية للمعاينة وتنبيه خطوط العرض العليا.
    val today = remember(settings) { PrayerCalculator.todayDate(settings) }
    val times = remember(settings, today) { PrayerCalculator.timesFor(settings, today) }
    val permissions = rememberPermissionController()
    // لا إشعار حي ولا أذان بلا إذن النظام: الأزرار تظهر مطفأة ويطلب النقر الإذن.
    val notifGranted = permissions.status.notifications
    // عندما يعود المستخدم من إعدادات النظام نحدّث حالة الصلاحيات فورًا —
    // فتعرف الشاشة إن كانت الصلاحيات صارت مكتملة دون النقر على «تحديث».
    LifecycleResumeEffect(Unit) {
        permissions.refresh()
        onPauseOrDispose {}
    }
    var showCityPicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = contentPadding.contentStart(ScreenHorizontalMargin),
            end = contentPadding.contentEnd(ScreenHorizontalMargin),
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 8.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        // ==================== تنبيه خطوط العرض العليا (مرصد الكفيل) ====================
        if (times.isHighLatAnomaly) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    corner = 22.dp,
                    color = KararColors.Amber.copy(alpha = 0.16f),
                    borderColor = KararColors.Amber.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Filled.Info,
                            contentDescription = null,
                            tint = KararColors.Amber,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "تنبيه فلكي: خطوط العرض العليا (زاوية استثنائية صيفية)",
                                color = KararColors.Amber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "منطقتك (${kotlin.math.abs(settings.latitude).toInt()}°) فوق خط عرض 47.5° في فصل الصيف الفلكي (تداخل الشفق). تم تفعيل قانون «${PrayerCalculator.highLatFor(settings.highLatRule).titleAr}» لضبط الصلوات والحد من اضطراب أوقات الفجر والعشاء.",
                                color = KararColors.TextPrimary,
                                fontSize = 10.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        // ==================== ترويسة الضبط ====================
        item {
            SettingsHero(
                state = state,
                onSearchCity = { showCityPicker = true },
                onGps = {
                    if (permissions.status.location) {
                        scope.launch { state.detectLocation() }
                    } else {
                        // إظهار نافذة إذن الموقع الموحّدة والأصلية
                        state.showLocationPrompt = true
                    }
                },
                onIp = { scope.launch { state.detectLocationByIp() } },
                onSelectMethod = { code ->
                    state.update {
                        it.copy(methodCode = code, highLatRule = PrayerCalculator.autoHighLatForMethod(code))
                    }
                }
            )
        }

        // (حُذف قسم «الموقع والمدينة» المكرر — كل محتواه صار داخل كارت «مرصد الكفيل».)

        // ==================== مواقيت اليوم ====================
        item {
            SettingsAccordion(
                title = "مواقيت الصلاة اليومية",
                icon = Icons.Filled.AccessTime,
                initiallyOpen = true
            ) {
                DailyTimesGrid(settings = settings)
            }
        }

        // (انتقلت «طريقة الحساب» كاملة إلى كارت «مرصد الكفيل» — بلا تكرار.)

        // ==================== التاريخ الهجري ====================
        item {
            SettingsAccordion(title = "التاريخ الهجري", icon = Icons.Filled.DateRange) {
                StepperRow(
                    title = "تقديم/تأخير الشهر",
                    value = settings.hijriOffset,
                    onChange = { state.update { s -> s.copy(hijriOffset = it.coerceIn(-3, 3)) } }
                )
            }
        }

        // ==================== تعديل الأوقات ====================
        item {
            SettingsAccordion(title = "تعديل أوقات الصلاة (±60 دقيقة)", icon = Icons.Filled.Tune) {
                OffsetsGrid(
                    settings = settings,
                    onChange = { id, value ->
                        state.update { s ->
                            s.copy(offsets = s.offsets + (id to value.coerceIn(-60, 60)))
                        }
                    }
                )
            }
        }

        // ==================== الأوقات الظاهرة ====================
        item {
            SettingsAccordion(title = "الأوقات الظاهرة ومربعات الصلوات", icon = Icons.Filled.SettingsSuggest) {
                PrayerSelectionCard(
                    title = "مربعات الصلوات في الشاشة السفلية والتقويم",
                    subtitle = "العصر والعشاء اختياريان، والغروب يظهر في المعيار الشيعي فقط.",
                    selected = settings.visiblePrayers,
                    accent = KararColors.Gold,
                    onToggle = { id ->
                        state.update { s ->
                            s.copy(visiblePrayers = s.visiblePrayers.togglePrayer(id, PrayerMeta.order))
                        }
                    },
                    onAll = { state.update { it.copy(visiblePrayers = PrayerMeta.order) } },
                    onNone = { state.update { it.copy(visiblePrayers = emptyList()) } }
                )
                ImsakModeSelector(
                    current = settings.imsakMode,
                    onChange = { mode -> state.update { it.copy(imsakMode = mode) } }
                )
            }
        }

        // ==================== العدّاد ====================
        item {
            SettingsAccordion(title = "الإشعار الحي للعدّاد", icon = Icons.Filled.Notifications) {
                ToggleRow(
                    title = "الإشعار الحي (العدّاد)",
                    subtitle = if (notifGranted) {
                        "عدّاد حي بشريط تقدم في شريط الإشعارات، يتحدّث تلقائيًا"
                    } else {
                        "معطّل — امنح إذن الإشعارات لتشغيل العدّاد الحي"
                    },
                    checked = notifGranted && settings.liveNotification,
                    onChange = { c ->
                        if (!notifGranted) {
                            permissions.requestNotifications()
                        } else {
                            state.update { it.copy(liveNotification = c) }
                        }
                    }
                )
                GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "تذكير قبل الوقت (دقيقة)",
                            color = KararColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "متى ينطلق الإشعار الحي قبل الصلاة المختارة (أو «دائماً» للبقاء مستمراً):",
                            color = KararColors.TextMuted,
                            fontSize = 10.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "دائماً", 15 to "15 د", 30 to "30 د", 60 to "ساعة").forEach { (mins, label) ->
                                val selected = settings.liveLeadMinutes == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) KararColors.Teal.copy(alpha = 0.25f) else KararColors.CardSoft)
                                        .border(1.dp, if (selected) KararColors.Teal else KararColors.Border, RoundedCornerShape(10.dp))
                                        .clickable { state.update { it.copy(liveLeadMinutes = mins) } }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) KararColors.Teal else KararColors.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تحديد يدوي (دقائق):",
                                color = KararColors.TextMuted,
                                fontSize = 11.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(KararColors.CardSoft)
                                        .border(1.dp, KararColors.Border, CircleShape)
                                        .clickable {
                                            state.update { it.copy(liveLeadMinutes = (it.liveLeadMinutes - 1).coerceAtLeast(0)) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("−", color = KararColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = if (settings.liveLeadMinutes == 0) "دائماً" else "${settings.liveLeadMinutes} د",
                                    color = KararColors.Gold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(KararColors.CardSoft)
                                        .border(1.dp, KararColors.Border, CircleShape)
                                        .clickable {
                                            state.update { it.copy(liveLeadMinutes = (it.liveLeadMinutes + 1).coerceAtMost(240)) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+", color = KararColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                PrayerSelectionCard(
                    title = "أوقات العدّاد",
                    subtitle = "يدور العدّاد والإشعار الحي حول هذه الأوقات — إلغاء الكل يفرغ العدّاد.",
                    selected = settings.livePrayers,
                    accent = KararColors.Teal,
                    onToggle = { id ->
                        state.update { s ->
                            s.copy(livePrayers = s.livePrayers.togglePrayer(id, PrayerMeta.order))
                        }
                    },
                    onAll = { state.update { it.copy(livePrayers = PrayerMeta.order) } },
                    onNone = { state.update { it.copy(livePrayers = emptyList()) } }
                )
            }
        }

        // ==================== الإشعارات (اثنان فقط، وكلاهما اختياري) ====================
        item {
            SettingsAccordion(title = "إشعار الأذان", icon = Icons.Filled.Notifications) {
                ToggleRow(
                    title = "بطاقة الأذان عند دخول الوقت",
                    subtitle = if (notifGranted) {
                        "اختياري — بطاقة واحدة لكل صلاة، وصوت الأذان مرة واحدة"
                    } else {
                        "معطّل — امنح إذن الإشعارات ليعمل الأذان"
                    },
                    checked = notifGranted && settings.adhanEnabled,
                    onChange = { c ->
                        if (!notifGranted) {
                            permissions.requestNotifications()
                        } else {
                            state.update { it.copy(adhanEnabled = c) }
                        }
                    }
                )
                PrayerSelectionCard(
                    title = "أوقات الأذان",
                    subtitle = "اختر الصلوات التي يُرفع لها الأذان — أو الكل.",
                    selected = settings.adhanPrayers,
                    accent = KararColors.Gold,
                    onToggle = { id ->
                        state.update { s ->
                            s.copy(adhanPrayers = s.adhanPrayers.togglePrayer(id, PrayerMeta.order))
                        }
                    },
                    onAll = { state.update { it.copy(adhanPrayers = PrayerMeta.order) } },
                    onNone = { state.update { it.copy(adhanPrayers = emptyList()) } }
                )
                ToggleRow(
                    title = "الاهتزاز مع الأذان",
                    checked = settings.vibration,
                    onChange = { c -> state.update { it.copy(vibration = c) } }
                )
                GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("التشخيص والمعاينة", color = KararColors.TextPrimary, fontSize = 13.sp)
                            Text(
                                if (SoundTestBridge.supported) {
                                    "تشغيل معاينة الأذان ومعاينة الإشعار الحي — تُحاكي ما يصلك ساعة التنبيه"
                                } else {
                                    "المعاينة متاحة على أندرويد فقط"
                                },
                                color = KararColors.TextMuted,
                                fontSize = 9.sp,
                                lineHeight = 14.sp
                            )
                        }
                        if (SoundTestBridge.supported) {
                            SmallAction("معاينة الأذان") { SoundTestBridge.playAdhan() }
                            Spacer(Modifier.width(6.dp))
                            SmallAction("معاينة الإشعار") { SoundTestBridge.showLiveNotification() }
                        }
                    }
                }
            }
        }

        // ==================== الودجتات ====================
        item {
            SettingsAccordion(title = "الودجتات", icon = Icons.Filled.Widgets) {
                GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Widgets,
                            contentDescription = null,
                            tint = KararColors.Gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("ودجتات الشاشة الرئيسية", color = KararColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "سبعة أشكال متكيّفة: اليوم، المواقيت، العدّاد، الهجري، المسبحة…",
                                color = KararColors.TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x2E38BDF8), RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenWidgets)
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Widgets,
                            contentDescription = null,
                            tint = KararColors.Teal,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "إضافة ودجت للشاشة",
                            color = KararColors.Teal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // ==================== الطقس والمظهر ====================
        item {
            SettingsAccordion(title = "الطقس والمظهر", icon = Icons.Filled.WbSunny) {
                ThemeModeRow(
                    current = settings.themeMode,
                    onChange = { mode -> state.update { it.copy(themeMode = mode) } }
                )
                ToggleRow(
                    title = "الطقس (يتطلب إنترنت)",
                    subtitle = "تأثيرات خفيفة خلف القوس، ولا تؤثر على المواقيت",
                    checked = settings.showWeather,
                    onChange = { c -> state.update { it.copy(showWeather = c) } }
                )
                StepperRow(
                    title = "حجم الخط (${(settings.fontScale * 100f).roundToInt().coerceIn(80, 140)}%)",
                    value = (settings.fontScale * 100f).roundToInt(),
                    step = 5,
                    onChange = { v -> state.update { it.copy(fontScale = (v.coerceIn(80, 140)) / 100f) } }
                )
            }
        }

        // ==================== الصلاحيات ====================
        item {
            val caps = permissions.capabilities
            SettingsAccordion(title = "الصلاحيات", icon = Icons.Filled.Lock) {
                if (caps.supportsNotifications) {
                    PermissionRow("الإشعارات", permissions.status.notifications) { permissions.requestNotifications() }
                }
                if (caps.supportsLocation) {
                    PermissionRow("الموقع (للقبلة والمدن)", permissions.status.location) {
                        if (permissions.status.location) {
                            scope.launch { state.detectLocation() }
                        } else {
                            state.showLocationPrompt = true
                        }
                    }
                }
                if (caps.supportsExactAlarm) {
                    PermissionRow("المنبهات الدقيقة", permissions.status.exactAlarm) { permissions.requestExactAlarm() }
                }
                if (caps.supportsBatteryExemption) {
                    PermissionRow("استثناء البطارية", permissions.status.batteryOptimized) { permissions.requestBatteryExemption() }
                }
                if (caps.supportsAutostart) {
                    // إرشاد Xiaomi/POCO (MIUI/HyperOS): البدء التلقائي + استثناء البطارية لإشعار الأذان بعد الإغلاق
                    GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Xiaomi / POCO (MIUI / HyperOS): فعّل «البدء التلقائي» و«بلا قيود على البطارية» حتى يعمل الأذان والإشعار بعد إغلاق التطبيق وإعادة التشغيل.",
                                color = KararColors.TextMuted,
                                fontSize = 11.sp
                            )
                            SmallAction("فتح إعدادات البدء التلقائي") { permissions.openAutostartSettings() }
                        }
                    }
                }
                caps.platformNote?.let { note ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(12.dp)) {
                        Text(
                            note,
                            color = KararColors.TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
                if (caps.supportsAppSettings) {
                    val settingsLinkSource = remember { MutableInteractionSource() }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .pressScale(settingsLinkSource, 0.97f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = settingsLinkSource,
                                indication = null
                            ) { permissions.openAppSettings() }
                            .padding(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = KararColors.Gold, modifier = Modifier.size(14.dp))
                            Text("فتح إعدادات التطبيق في النظام", color = KararColors.Gold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // ==================== أخرى ====================
        item {
            SettingsAccordion(title = "أخرى", icon = Icons.Filled.Info) {
                GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(12.dp)) {
                    Text(
                        "قاعدة المدن الأوفلاين: ${state.cityCount} مدينة حول العالم",
                        color = KararColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "المصدر GeoNames (CC BY 4.0) — تعمل بدون إنترنت، ويتم مطابقة موقعك عبر GPS مع أقرب مدينة تلقائيًا.",
                        color = KararColors.TextMuted,
                        fontSize = 10.sp
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x1AEF5350))
                        .clickable { showResetConfirm = true }
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = KararColors.Danger, modifier = Modifier.size(18.dp))
                        Text("إعادة تعيين كل الإعدادات", color = KararColors.Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("إمساكية كرار", color = KararColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("الإصدار ${com.karrar.amsakiah.core.AppVersion.NAME} — أوفلاين بالكامل", color = KararColors.TextMuted, fontSize = 10.sp)
                    Text("تطوير: كرار", color = KararColors.TextMuted, fontSize = 10.sp)
                }
            }
        }
    }

    CityPickerSheet(visible = showCityPicker, state = state, onDismiss = { showCityPicker = false })

    SpringDialog(
        visible = showResetConfirm,
        onDismissRequest = { showResetConfirm = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(KararColors.Card)
                .border(1.dp, KararColors.Border, RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = KararColors.Danger, modifier = Modifier.size(22.dp))
                Text("إعادة تعيين كل الإعدادات", color = KararColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "سيتم إرجاع كل إعدادات التطبيق إلى الوضع الافتراضي (الموقع، طريقة الحساب، التنبيهات، المظهر، المسبحة). هل تريد المتابعة؟",
                color = KararColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(KararColors.CardSoft)
                        .border(1.dp, KararColors.Border, RoundedCornerShape(14.dp))
                        .clickable { showResetConfirm = false }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("إلغاء", color = KararColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x1AEF5350))
                        .border(1.dp, KararColors.Danger.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .clickable {
                            state.reset()
                            showResetConfirm = false
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("تأكيد الإعادة", color = KararColors.Danger, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

}

// =====================================================================
// ترويسة الضبط — كارت «مرصد الكفيل» (المدينة + الساعة + طريقة الحساب + التوقيت الصيفي)
// =====================================================================

@Composable
private fun SettingsHero(
    state: AppState,
    onSearchCity: () -> Unit,
    onGps: () -> Unit,
    onIp: () -> Unit,
    onSelectMethod: (String) -> Unit
) {
    val settings = state.settings
    val today = PrayerCalculator.todayDate(settings)
    val hijri = remember(settings, today) { PrayerCalculator.hijriFor(settings, today) }

    // ساعة حيّة بمنطقة المدينة المختارة تحترم ضبط 12/24 — تُعرض بجانب المدينة (لا «pill» مزدوج).
    // تحدَّث المنطقة كل ساعة مع تغيّر اللحظة فلا تبقى عالقة على إزاحة منتصف يوم سابق.
    val zone = remember(settings.timeZoneId, settings.longitude, state.now.toEpochMilliseconds() / 3_600_000L) {
        PrayerCalculator.zoneOf(settings)
    }
    val offsetHours = remember(settings, today) { PrayerCalculator.offsetHours(settings, today) }
    val is24 = settings.use24Hour
    val (clockText, apSuffix) = remember(state.now.toEpochMilliseconds(), zone, is24) {
        val local = state.now.toLocalDateTime(zone)
        fun two(v: Int) = v.toString().padStart(2, '0')
        if (is24) {
            "${two(local.hour)}:${two(local.minute)}:${two(local.second)}" to ""
        } else {
            val h12 = (local.hour % 12).let { if (it == 0) 12 else it }
            "$h12:${two(local.minute)}:${two(local.second)}" to if (local.hour < 12) " ص" else " م"
        }
    }
    val whole = offsetHours.toInt()
    val utcLabel = if (offsetHours == whole.toDouble()) {
        "UTC${if (whole >= 0) "+" else ""}$whole"
    } else {
        "UTC${if (offsetHours >= 0) "+" else ""}${(offsetHours * 10).roundToInt() / 10.0}"
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        corner = 28.dp,
        color = Color(0x08FFFFFF),
        borderColor = Color(0x0DFFFFFF),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = KararTokens.Accent.teal,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "مرصد الكفيل",
                        style = TextStyle(
                            brush = Brush.linearGradient(
                                listOf(KararColors.Teal, KararColors.Violet)
                            ),
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 30.sp
                        )
                    )
                }
                Text(
                    text = "نظام الحسابات الفلكية الشرعية المتكامل للمناطق العادية وخطوط العرض المرتفعة صيفاً — أوفلاين بالكامل",
                    color = KararColors.TextMuted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${hijri.day} ${hijri.monthName} ${hijri.year} هـ",
                    color = KararColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.End
                )
                Text(
                    text = "${today.dayOfMonth} - ${today.monthNumber} - ${today.year} م",
                    color = KararColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    style = TextStyle(textDirection = TextDirection.Ltr)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // سطر واحد — «التاريخ والوقت بجانب»: المدينة+المصدر يمينًا، والساعة الحية يسارًا.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = KararTokens.Accent.teal,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${settings.cityName}، ${settings.countryName}",
                        color = KararColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        when {
                            settings.useGps -> CityDatabase.proximityLabel(state.nearby).ifBlank { "محدّد عبر GPS" }
                            settings.locationSource == "ip" -> "استشعار تلقائي عبر IP — ${settings.latitude.round1()} , ${settings.longitude.round1()}"
                            settings.locationSource == "tz_sim" -> "افتراضي من المنطقة الزمنية — ${settings.latitude.round1()} , ${settings.longitude.round1()}"
                            else -> "اختيار يدوي — ${settings.latitude.round1()} , ${settings.longitude.round1()}"
                        },
                        color = KararColors.TextMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = clockText + apSuffix,
                    color = KararColors.Teal,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    style = TextStyle(textDirection = TextDirection.Ltr)
                )
                Text(
                    utcLabel,
                    color = KararColors.TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
        if (state.lastLocationError != null) {
            Spacer(Modifier.height(6.dp))
            Text(state.lastLocationError ?: "", color = KararColors.Danger, fontSize = 10.sp)
        }
        if (state.locationServiceDisabled) {
            Spacer(Modifier.height(6.dp))
            SmallAction("تشغيل خدمة الموقع") { state.openSystemLocationSettings() }
        }

        Spacer(Modifier.height(12.dp))

        // صندوق بحث يشبه حقل المرجع، يفتح منتقي المدن الأوفلاين.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(KararColors.SurfaceHigh.copy(alpha = 0.72f))
                .border(1.dp, KararColors.Border, RoundedCornerShape(22.dp))
                .clickable(onClick = onSearchCity)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = KararColors.TextMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "ابحث عن مدينة (كربلاء، النجف، لندن…)",
                color = KararColors.TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroAction(
                text = if (state.locatingGps) "جارٍ…" else "موقعي",
                icon = Icons.Filled.MyLocation,
                color = KararColors.Mint,
                container = Color(0x1A34D399),
                border = Color(0x3334D399),
                modifier = Modifier.weight(1f),
                onClick = onGps
            )
            HeroAction(
                text = if (state.locatingIp) "جارٍ…" else "مدينتي (IP)",
                icon = Icons.Filled.Public,
                color = KararColors.Violet,
                container = Color(0x1A6366F1),
                border = Color(0x336366F1),
                modifier = Modifier.weight(1f),
                onClick = onIp
            )
            HeroAction(
                text = if (settings.use24Hour) "24 ساعة" else "12 ساعة",
                icon = Icons.Filled.AccessTime,
                color = KararColors.Gold,
                container = KararColors.Gold.copy(alpha = 0.12f),
                border = KararColors.Gold.copy(alpha = 0.30f),
                onClick = { state.update { it.copy(use24Hour = !it.use24Hour) } }
            )
        }

        Spacer(Modifier.height(14.dp))

        // ---------- طريقة الحساب — مدمجة داخل المرصد (لا قسم مستقل بعد اليوم) ----------
        val activeMethodSpec = OfflineCities.methodsMatrix.firstOrNull { it.code == settings.methodCode }
        val isShiaMethod = activeMethodSpec?.isShia ?: true
        Text(
            "طريقة الحساب ومصدر البيانات",
            color = KararColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            activeMethodSpec?.name ?: settings.methodCode,
            color = KararColors.Gold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        if (activeMethodSpec != null) {
            val maghribDesc = if (activeMethodSpec.maghribType == 0) "${activeMethodSpec.maghribVal}°" else "${activeMethodSpec.maghribVal.toInt()} د"
            val ishaDesc = if (activeMethodSpec.ishaType == 0) "${activeMethodSpec.ishaVal}°" else "${activeMethodSpec.ishaVal.toInt()} د"
            Text(
                "الفجر ${activeMethodSpec.fajr}° • المغرب $maghribDesc • العشاء $ishaDesc",
                color = KararColors.TextMuted,
                fontSize = 9.sp
            )
        }
        Spacer(Modifier.height(6.dp))

        // التبديل بين المحرك الفلكي أوفلاين وطريقة الأونلاين (API) من ملف الكفيل
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "offline" to "المحرك الفلكي أوفلاين",
                "api" to "مزامنة أونلاين (API)"
            ).forEach { (sourceCode, sourceLabel) ->
                val isSourceSelected = settings.dataSource == sourceCode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSourceSelected) KararColors.Teal.copy(alpha = 0.20f) else KararColors.CardSoft)
                        .border(
                            1.dp,
                            if (isSourceSelected) KararColors.Teal.copy(alpha = 0.65f) else KararColors.Border,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            state.update { it.copy(dataSource = sourceCode) }
                            // المزامنة الفعلية تتم في App.kt (LaunchedEffect) لتكون مصدر حقيقة واحد وتُظهر توست نجاح/فشل.
                        }
                        .padding(vertical = 8.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        sourceLabel,
                        color = if (isSourceSelected) KararColors.Teal else KararColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        MethodSelector(
            selected = settings.methodCode,
            onSelect = onSelectMethod
        )
        Spacer(Modifier.height(10.dp))

        // فرعيات المعيار (قواعد خطوط العرض الصيفية من ملف الكفيل) — المتقدمة:
        // تظهر فقط للمدن ذات خطوط العرض العليا/حالات الشفق الخاصة وفق ملف الكفيل،
        // ولا تُعرض افتراضيًا لبقية المدن العالمية.
        val isHighLatRegion = remember(settings.latitude, settings.longitude, settings.methodCode) {
            kotlin.math.abs(settings.latitude) >= 47.5 || runCatching {
                PrayerCalculator.timesFor(settings, today).isHighLatAnomaly
            }.getOrDefault(false)
        }
        if (isHighLatRegion) {
        Text(
            "المتقدمة: الزوايا وخطوط العرض العليا",
            color = KararColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "المدينة/الأقرب: ${settings.cityName} • ${((settings.latitude * 10000).toInt() / 10000.0)}, ${((settings.longitude * 10000).toInt() / 10000.0)}",
            color = KararColors.TextSecondary,
            fontSize = 9.sp
        )
        if (activeMethodSpec != null) {
            val maghribDesc = if (activeMethodSpec.maghribType == 0) "${activeMethodSpec.maghribVal}°" else "${activeMethodSpec.maghribVal.toInt()} د"
            val ishaDesc = if (activeMethodSpec.ishaType == 0) "${activeMethodSpec.ishaVal}°" else "${activeMethodSpec.ishaVal.toInt()} د"
            Text(
                "الزوايا: الفجر ${activeMethodSpec.fajr}° • المغرب $maghribDesc • العشاء $ishaDesc",
                color = KararColors.TextSecondary,
                fontSize = 9.sp
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "ملاحظة: تُستخدم قواعد خطوط العرض العليا للمدن ذات العرض العالي/حالات الشفق الخاصة فقط، وليست لكل المدن.",
            color = KararColors.TextMuted,
            fontSize = 9.sp,
            lineHeight = 13.sp
        )
        Spacer(Modifier.height(6.dp))
        val subRules = if (isShiaMethod) {
            listOf(
                "sayegh" to "تقويم الصائغ",
                "aqrab_48" to "أقرب بلد 48° (لندن)",
                "aqrab_45" to "أقرب بلد 45° (قم)",
                "none" to "بدون تعديل"
            )
        } else {
            listOf(
                "fixed_90" to "الفاصل الثابت 90 د",
                "sab_ul_layl" to "قاعدة سُبع الليل",
                "angle_based" to "النسبة الزاوية 60°",
                "night_middle" to "نصف الليل",
                "none" to "بدون تعديل"
            )
        }
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = 2
        ) {
            subRules.forEach { (ruleCode, ruleLabel) ->
                val isRuleSelected = settings.highLatRule == ruleCode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isRuleSelected) KararColors.Amber.copy(alpha = 0.20f) else KararColors.CardSoft
                        )
                        .border(
                            1.dp,
                            if (isRuleSelected) KararColors.Amber.copy(alpha = 0.65f) else KararColors.Border,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { state.update { it.copy(highLatRule = ruleCode) } }
                        .padding(vertical = 7.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        ruleLabel,
                        color = if (isRuleSelected) KararColors.Amber else KararColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (isRuleSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
        } // if (isHighLatRegion)

        // مذهب حساب العصر (يظهر بنعومة للمعايير غير الشيعية)
        AnimatedVisibility(
            visible = !isShiaMethod,
            enter = expandVertically(motionSpatialFluid()) + fadeIn(motionEffects()),
            exit = shrinkVertically(motionSpatialFluid()) + fadeOut(motionEffects())
        ) {
            Column(Modifier.padding(top = 8.dp)) {
                Text(
                    "مذهب حساب العصر",
                    color = KararColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "shafii" to "الجمهور (مثل القامة)",
                        "hanafi" to "الحنفي (مثلا القامة)"
                    ).forEach { (asrCode, asrLabel) ->
                        val isAsrSelected = settings.asrMethod == asrCode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isAsrSelected) KararColors.Gold.copy(alpha = 0.20f) else KararColors.CardSoft)
                                .border(
                                    1.dp,
                                    if (isAsrSelected) KararColors.Gold.copy(alpha = 0.65f) else KararColors.Border,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { state.update { it.copy(asrMethod = asrCode) } }
                                .padding(vertical = 7.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                asrLabel,
                                color = if (isAsrSelected) KararColors.Gold else KararColors.TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // ---------- التوقيت الصيفي — مدمج داخل المرصد (لا قسم مستقل) ----------
        Text(
            "التوقيت الصيفي",
            color = KararColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "تلقائي يتبع قاعدة ${settings.timeZoneId} لكل تاريخ على حدة؛ «صيفي/شتوي» يثبّت الإزاحة طوال السنة.",
            color = KararColors.TextMuted,
            fontSize = 9.sp,
            lineHeight = 14.sp
        )
        Spacer(Modifier.height(8.dp))
        DstSegmentedRow(
            current = settings.dstMode,
            onChange = { mode -> state.update { it.copy(dstMode = mode) } }
        )
    }
}

@Composable
private fun HeroAction(
    text: String,
    icon: ImageVector,
    color: Color,
    container: Color,
    border: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val reduceMotion = rememberReduceMotion()
    Row(
        modifier = modifier
            .heightIn(min = 38.dp)
            .pressScale(interactionSource, 0.94f)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (
                    slideInVertically(animationSpec = spatialFluidSpec(reduceMotion)) { it / 2 } +
                        fadeIn(animationSpec = effectsSpec(reduceMotion))
                    ).togetherWith(
                    slideOutVertically(animationSpec = spatialFluidSpec(reduceMotion)) { -it / 2 } +
                        fadeOut(animationSpec = effectsSpec(reduceMotion))
                ).using(SizeTransform(clip = false))
            },
            label = "hero-action-label"
        ) { current ->
            Text(
                text = current,
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// =====================================================================
// الأقسام المنسدلة
// =====================================================================

/**
 * قسم منسدل في الضبط.
 *
 * الآن هو **نافذة واحدة**: العنوان داخل الإطار نفسه، والمحتوى يُطوى داخلها
 * فتتقلّص النافذة وتتوسّع ككتلة واحدة (بدل بطاقة عنوان منفصلة فوق محتوى
 * عائم). المنطق كله في [MergedAccordion] المشترك مع الفقه والتسبيح.
 */
@Composable
private fun SettingsAccordion(
    title: String,
    icon: ImageVector,
    initiallyOpen: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    MergedAccordion(
        title = title,
        icon = icon,
        initiallyOpen = initiallyOpen,
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp),
        content = content
    )
}

// =====================================================================
// شبكة مواقيت اليوم
// =====================================================================

@Composable
private fun DailyTimesGrid(settings: AppSettings) {
    val date = PrayerCalculator.todayDate(settings)
    val times = remember(settings, date) {
        PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, date), settings)
    }
    val ids = remember(settings, date) { PrayerCalculator.visibleIds(settings, date) }

    if (ids.isEmpty()) {
        GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(14.dp)) {
            Text(
                "لا توجد أوقات ظاهرة — اختر وقتًا واحدًا على الأقل من قسم «الأوقات الظاهرة».",
                color = KararColors.TextMuted,
                fontSize = 11.sp
            )
        }
        return
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 600.dp -> 4
            maxWidth >= 420.dp -> 3
            else -> 2
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ids.chunked(columns).forEach { rowIds ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowIds.forEach { id ->
                        DailyTimeCell(
                            id = id,
                            time = PrayerCalculator.formatHour(times[id] ?: 0.0, settings.use24Hour),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowIds.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun DailyTimeCell(
    id: String,
    time: Triple<String, String, String>,
    modifier: Modifier = Modifier
) {
    val highlight = id == "fajr" || id == "maghrib"
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (highlight) KararColors.Teal.copy(alpha = 0.12f) else KararColors.CardSoft)
            .border(
                1.dp,
                if (highlight) KararColors.Teal.copy(alpha = 0.30f) else KararColors.Border,
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            PrayerMeta.label(id),
            color = if (highlight) KararTokens.Accent.teal else KararColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        Text(
            time.first,
            color = KararColors.TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
        Text(
            time.second,
            color = KararColors.TextMuted,
            fontSize = 8.sp
        )
    }
}

// =====================================================================
// اختيار الطريقة
// =====================================================================

/** الطرق السريعة — تُعرض دائمًا في الضبط (من amsak3d.tsx). */
private val SETTINGS_METHODS_QUICK = listOf(
    "alkafeel" to "الكفيل (السيستاني)",
    "leufa" to "معهد ليفا - قم",
    "tehran" to "طهران",
    "ummalqura" to "أم القرى (مكة)"
)

/** بقية المعاهد العالمية — تُعرض بعد النقر على «متقدمة» (نفس ترتيب المرجع). */
private val SETTINGS_METHODS_ADVANCED = listOf(
    "london_shia" to "مؤسسة لندن (شيعي)",
    "mwl" to "رابطة العالم الإسلامي",
    "egypt" to "الهيئة المصرية العامة للمساحة",
    "isna" to "رابطة أمريكا الشمالية (ISNA)",
    "karachi" to "جامعة كراتشي (18°)",
    "france_12" to "فرنسا 12°",
    "european_council" to "المجلس الأوروبي للإفتاء",
    "mwl_custom" to "المعيار الموحد (18°)",
    "gulf_shia" to "معيار زاوية 4.1°"
)

@Composable
private fun MethodSelector(selected: String, onSelect: (String) -> Unit) {
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MethodChipsGrid(SETTINGS_METHODS_QUICK, selected, onSelect, columns = 2)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(KararColors.CardSoft)
                .border(1.dp, KararColors.Border, RoundedCornerShape(12.dp))
                .clickable { showAdvanced = !showAdvanced }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showAdvanced) "إخفاء الطرق المتقدمة" else "عرض الطرق المتقدمة (9 معايير)",
                color = KararColors.Gold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (showAdvanced) "−" else "+",
                color = KararColors.Gold,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        AnimatedVisibility(
            visible = showAdvanced,
            enter = expandVertically(
                animationSpec = motionSpatialFluid()
            ) + fadeIn(animationSpec = motionEffects()),
            exit = shrinkVertically(
                animationSpec = motionSpatialFluid()
            ) + fadeOut(animationSpec = motionEffects())
        ) {
            MethodChipsGrid(SETTINGS_METHODS_ADVANCED, selected, onSelect, columns = 2)
        }
    }
}

@Composable
private fun MethodChipsGrid(
    methods: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    columns: Int
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 420.dp) 3 else columns
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            methods.chunked(cols).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (code, label) ->
                        val isSelected = selected == code
                        val chipSource = remember(code) { MutableInteractionSource() }
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) KararColors.Gold else KararColors.CardSoft,
                            animationSpec = motionEffects(),
                            label = "method-chip-bg"
                        )
                        val chipBorder by animateColorAsState(
                            targetValue = if (isSelected) Color.Transparent else KararColors.Border,
                            animationSpec = motionEffects(),
                            label = "method-chip-border"
                        )
                        val chipText by animateColorAsState(
                            targetValue = if (isSelected) KararColors.OnGold else KararColors.TextSecondary,
                            animationSpec = motionEffects(),
                            label = "method-chip-text"
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 34.dp)
                                .pressScale(chipSource, 0.94f)
                                .clip(RoundedCornerShape(50))
                                .background(chipBg)
                                .border(1.dp, chipBorder, RoundedCornerShape(50))
                                .clickable(
                                    interactionSource = chipSource,
                                    indication = null
                                ) { onSelect(code) }
                                .padding(horizontal = 6.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = chipText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                softWrap = true
                            )
                        }
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// =====================================================================
// وضع الإمساك
// =====================================================================

private val IMSAK_MODES = listOf(
    "ramadan_auto" to "تلقائي (رمضان)",
    "always" to "دائمًا",
    "hidden" to "مخفي"
)

@Composable
private fun ImsakModeSelector(current: String, onChange: (String) -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(10.dp)) {
        Text(
            "ظهور مربع وقت الإمساك",
            color = KararColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "الافتراضي في V7: يظهر في شهر رمضان فقط.",
            color = KararColors.TextMuted,
            fontSize = 9.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x1A000000))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            IMSAK_MODES.forEach { (id, label) ->
                val selected = current == id
                val imsakSource = remember(id) { MutableInteractionSource() }
                val imsakBg by animateColorAsState(
                    targetValue = if (selected) KararColors.Gold else Color.Transparent,
                    animationSpec = motionEffects(),
                    label = "imsak-mode-bg"
                )
                val imsakText by animateColorAsState(
                    targetValue = if (selected) Color(0xFF241A00) else KararColors.TextSecondary,
                    animationSpec = motionEffects(),
                    label = "imsak-mode-text"
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .pressScale(imsakSource, 0.94f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(imsakBg)
                        .clickable(
                            interactionSource = imsakSource,
                            indication = null
                        ) { onChange(id) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        color = imsakText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// =====================================================================
// التوقيت الصيفي — صف تجزيئي مدمج داخل كارت «مرصد الكفيل» (بلا بطاقة داخلية)
// =====================================================================

private val DST_MODES = listOf(
    "auto" to "تلقائي",
    "summer" to "صيفي",
    "winter" to "شتوي"
)

@Composable
private fun DstSegmentedRow(current: String, onChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x1A000000))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        DST_MODES.forEach { (id, label) ->
            val selected = current == id
            val dstSource = remember(id) { MutableInteractionSource() }
            val dstBg by animateColorAsState(
                targetValue = if (selected) Color(0xFF7DD3FC) else Color.Transparent,
                animationSpec = motionEffects(),
                label = "dst-mode-bg"
            )
            val dstText by animateColorAsState(
                targetValue = if (selected) Color(0xFF062033) else KararColors.TextSecondary,
                animationSpec = motionEffects(),
                label = "dst-mode-text"
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(32.dp)
                    .pressScale(dstSource, 0.94f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(dstBg)
                    .clickable(
                        interactionSource = dstSource,
                        indication = null
                    ) { onChange(id) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = dstText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

// =====================================================================
// شبكة تعديل الأوقات
// =====================================================================

@Composable
private fun OffsetsGrid(settings: AppSettings, onChange: (String, Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 480.dp) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrayerMeta.order.chunked(columns).forEach { rowIds ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowIds.forEach { id ->
                        OffsetCell(
                            id = id,
                            value = settings.offsets[id] ?: 0,
                            onChange = { onChange(id, it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowIds.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun OffsetCell(
    id: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(KararColors.CardSoft)
            .border(1.dp, KararColors.Border, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            PrayerMeta.label(id),
            color = KararColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepChip("−") { onChange(value - 1) }
            Text(
                if (value > 0) "+$value" else value.toString(),
                color = KararColors.Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            StepChip("+") { onChange(value + 1) }
        }
    }
}

// =====================================================================
// عناصر مساعدة
// =====================================================================

/** يضيف/يزيل وقتًا من مجموعة الاختيار ويحافظ على الترتيب الزمني */
private fun List<String>.togglePrayer(id: String, order: List<String>): List<String> {
    val set = toMutableSet()
    if (!set.add(id)) set.remove(id)
    return order.filter { it in set }
}

/** بطاقة اختيار أوقات الصلاة لمجموعة معيّنة (تذكير / عدّاد / أذان / ظهور) */
@Composable
private fun PrayerSelectionCard(
    title: String,
    subtitle: String,
    selected: List<String>,
    accent: Color,
    onToggle: (String) -> Unit,
    onAll: () -> Unit,
    onNone: () -> Unit
) {
    val allSelected = selected.containsAll(PrayerMeta.order)
    val allSource = remember { MutableInteractionSource() }
    GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = KararColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = KararColors.TextMuted, fontSize = 9.sp, lineHeight = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            val allBg by animateColorAsState(
                targetValue = if (allSelected) accent.copy(alpha = 0.16f) else KararColors.CardSoft,
                animationSpec = motionEffects(),
                label = "prayer-all-bg"
            )
            val allBorder by animateColorAsState(
                targetValue = if (allSelected) accent.copy(alpha = 0.6f) else KararColors.Border,
                animationSpec = motionEffects(),
                label = "prayer-all-border"
            )
            val allText by animateColorAsState(
                targetValue = if (allSelected) accent else KararColors.TextSecondary,
                animationSpec = motionEffects(),
                label = "prayer-all-text"
            )
            Box(
                Modifier
                    .height(28.dp)
                    .pressScale(allSource, 0.92f)
                    .clip(RoundedCornerShape(50))
                    .background(allBg, RoundedCornerShape(50))
                    .border(1.dp, allBorder, RoundedCornerShape(50))
                    .clickable(
                        interactionSource = allSource,
                        indication = null
                    ) { if (allSelected) onNone() else onAll() }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (allSelected) "مسح" else "الكل",
                    color = allText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = 3
        ) {
            PrayerMeta.order.forEach { id ->
                val on = id in selected
                val chipSource = remember(id) { MutableInteractionSource() }
                val chipBg by animateColorAsState(
                    targetValue = if (on) accent.copy(alpha = 0.18f) else KararColors.CardSoft,
                    animationSpec = motionEffects(),
                    label = "prayer-chip-bg"
                )
                val chipBorder by animateColorAsState(
                    targetValue = if (on) accent.copy(alpha = 0.55f) else KararColors.Border,
                    animationSpec = motionEffects(),
                    label = "prayer-chip-border"
                )
                val chipText by animateColorAsState(
                    targetValue = if (on) accent else KararColors.TextSecondary,
                    animationSpec = motionEffects(),
                    label = "prayer-chip-text"
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .pressScale(chipSource, 0.93f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(chipBg, RoundedCornerShape(10.dp))
                        .border(1.dp, chipBorder, RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = chipSource,
                            indication = null
                        ) { onToggle(id) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        PrayerMeta.label(id),
                        color = chipText,
                        fontSize = 10.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeModeRow(
    current: String,
    onChange: (String) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("المظهر", color = KararColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    "يتغيّر التطبيق كاملًا فورًا — بلا إعادة تشغيل",
                    color = KararColors.TextMuted,
                    fontSize = 9.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeMode.all.forEach { mode ->
                    val selected = current == mode
                    val modeSource = remember(mode) { MutableInteractionSource() }
                    val icon = when (mode) {
                        ThemeMode.LIGHT -> Icons.Filled.WbSunny
                        ThemeMode.DARK -> Icons.Filled.DarkMode
                        else -> Icons.Filled.BrightnessAuto
                    }
                    val bg by animateColorAsState(
                        targetValue = if (selected) KararColors.Gold else KararColors.CardSoft,
                        animationSpec = motionEffects(),
                        label = "theme-mode-bg"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) KararColors.OnGold else KararColors.TextSecondary,
                        animationSpec = motionEffects(),
                        label = "theme-mode-tint"
                    )
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .pressScale(modeSource, 0.93f)
                            .clip(RoundedCornerShape(50))
                            .background(bg)
                            .clickable(
                                interactionSource = modeSource,
                                indication = null
                            ) { onChange(mode) }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            icon,
                            contentDescription = ThemeMode.label(mode),
                            tint = tint,
                            modifier = Modifier.size(14.dp)
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter = expandHorizontally(
                                animationSpec = motionSpatialFluid(),
                                expandFrom = Alignment.Start,
                                clip = true
                            ) + fadeIn(motionEffects()),
                            exit = shrinkHorizontally(
                                animationSpec = motionSpatialFluid(),
                                shrinkTowards = Alignment.Start,
                                clip = true
                            ) + fadeOut(motionEffects())
                        ) {
                            Box(
                                modifier = Modifier.fillMaxHeight(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    ThemeMode.label(mode),
                                    color = tint,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(start = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = KararColors.TextPrimary, fontSize = 13.sp)
                if (subtitle != null) Text(subtitle, color = KararColors.TextMuted, fontSize = 10.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = KararColors.OnGold,
                    checkedTrackColor = KararColors.Gold
                )
            )
        }
    }
}

@Composable
private fun StepperRow(
    title: String,
    value: Int,
    step: Int = 1,
    onChange: (Int) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = KararColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
            StepChip("−") { onChange(value - step) }
            Text(
                text = if (value > 0) "+$value" else value.toString(),
                color = KararColors.Gold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(48.dp),
                textAlign = TextAlign.Center
            )
            StepChip("+") { onChange(value + step) }
        }
    }
}

@Composable
private fun StepChip(label: String, onClick: () -> Unit) {
    val stepSource = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .pressScale(stepSource, 0.88f)
            .background(KararColors.CardSoft, CircleShape)
            .border(1.dp, KararColors.Border, CircleShape)
            .clickable(
                interactionSource = stepSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = KararColors.Gold,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            // بلا حشو إضافي من الخط — الرمز يتوسّط بصريًا داخل الكبسولة (lineHeight=fontSize).
            lineHeight = 16.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SmallAction(label: String, icon: Boolean = false, onClick: () -> Unit) {
    val actionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .pressScale(actionSource, 0.92f)
            .background(Color(0x1AFFD700), CircleShape)
            .clickable(
                interactionSource = actionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon) Icon(Icons.Filled.MyLocation, contentDescription = null, tint = KararColors.Gold, modifier = Modifier.size(13.dp))
        Text(label, color = KararColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, onRequest: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp, contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (granted) "✅" else "⭕", fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Text(title, color = KararColors.TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
            if (!granted) {
                SmallAction("سماح", onClick = onRequest)
            } else {
                Text("ممنوح", color = KararColors.Success, fontSize = 10.sp)
            }
        }
    }
}

private fun Double.round1(): String = (kotlin.math.round(this * 100) / 100.0).toString()
