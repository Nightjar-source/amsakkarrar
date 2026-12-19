package com.karrar.amsakiah.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.core.astronomy.SkyBodyCalculator
import com.karrar.amsakiah.core.astronomy.moonDetailsByHijriDay
import com.karrar.amsakiah.core.data.HolySite
import com.karrar.amsakiah.core.data.HolySites
import com.karrar.amsakiah.core.data.SiteKind
import com.karrar.amsakiah.ui.permissions.rememberPermissionController
import com.karrar.amsakiah.core.sensors.createCompassProvider
import com.karrar.amsakiah.ui.state.AppState
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.ui.adaptive.ScreenHorizontalMargin
import com.karrar.amsakiah.ui.adaptive.contentEnd
import com.karrar.amsakiah.ui.adaptive.contentStart
import com.karrar.amsakiah.ui.components.GlassCard
import com.karrar.amsakiah.ui.components.InfoChip
import com.karrar.amsakiah.ui.components.MoonPhaseIcon
import com.karrar.amsakiah.ui.components.SectionTitle
import com.karrar.amsakiah.ui.components.drawRealisticMoon
import com.karrar.amsakiah.ui.theme.KararColors
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ShrinesQiblaScreen(state: AppState, contentPadding: PaddingValues) {
    val settings = state.settings
    val scope = rememberCoroutineScope()
    val permissions = rememberPermissionController()
    var heading by remember { mutableStateOf<Float?>(null) }
    val compass = remember { createCompassProvider() }
    val available = remember { compass.isAvailable() }

    // المرقد/المكان المختار — الافتراضي الكعبة المشرفة
    var selected by remember { mutableStateOf(HolySites.all.first()) }

    // طلب صلاحية الموقع من النظام أولًا، ثم المتابعة تلقائيًا بعد الموافقة
    var gpsAfterGrant by remember { mutableStateOf(false) }
    LaunchedEffect(gpsAfterGrant, permissions.status.location) {
        if (gpsAfterGrant && permissions.status.location) {
            gpsAfterGrant = false
            state.detectLocation()
        }
    }

    // البوصلة تعمل في المقدمة فقط: عند الخلفية/إطفاء الشاشة يتوقف المستشعر
    // فورًا، فلا تستهلك بطارية في الخلفية.
    LifecycleResumeEffect(available) {
        if (available) compass.start { heading = it }
        onPauseOrDispose { compass.stop() }
    }

    val kaabaBearing = remember(settings.latitude, settings.longitude) {
        HolySites.qiblaBearing(settings.latitude, settings.longitude)
    }
    val kaabaDistance = remember(settings.latitude, settings.longitude) {
        HolySites.qiblaDistance(settings.latitude, settings.longitude)
    }
    val sites = remember(settings.latitude, settings.longitude) {
        HolySites.sortedByDistance(settings.latitude, settings.longitude)
    }
    val selectedDistance = remember(sites, selected) {
        sites.firstOrNull { it.first.name == selected.name }?.second ?: 0.0
    }
    val selectedBearing = remember(settings.latitude, settings.longitude, selected) {
        HolySites.bearingFrom(settings.latitude, settings.longitude, selected)
    }
    val accent = Color(HolySites.accentOf(selected))

    val zone = remember(settings.timeZoneId) { PrayerCalculator.zoneOf(settings) }
    val nowLdt: LocalDateTime = remember(state.now.toEpochMilliseconds(), zone) { state.now.toLocalDateTime(zone) }
    val date: LocalDate = nowLdt.date
    val todayHijri = remember(settings, date) { PrayerCalculator.hijriFor(settings, date) }
    // مواضع الشمس والقمر الحقيقية في السماء (سمت + ارتفاع) للراصد الحالي —
    // تتحدث كل ثانية مع ساعة التطبيق في البوصلة (إضاءة/شروق/غروب واقعية).
    val epochMillis = state.now.toEpochMilliseconds()
    val sunPos = remember(epochMillis, settings.latitude, settings.longitude) {
        com.karrar.amsakiah.core.astronomy.SkyBodyCalculator.sunPosition(
            epochMillis, settings.latitude, settings.longitude
        )
    }
    val moonPos = remember(epochMillis, settings.latitude, settings.longitude) {
        com.karrar.amsakiah.core.astronomy.SkyBodyCalculator.moonPosition(
            epochMillis, settings.latitude, settings.longitude
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = contentPadding.contentStart(ScreenHorizontalMargin),
            end = contentPadding.contentEnd(ScreenHorizontalMargin),
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 8.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InfoChip("${settings.cityName}، ${settings.countryName}", icon = Icons.Filled.MyLocation)
                when (settings.locationSource) {
                    "gps" -> InfoChip("GPS", container = Color(0x334CAF50), textColor = Color(0xFF81C784))
                    "ip" -> InfoChip("IP", container = Color(0x3338BDF8), textColor = Color(0xFF7DD3FC))
                }
            }
        }

        // ---------- البوصلة الموحّدة: القبلة + كل المراقد بألوانها ----------
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), corner = 30.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "بوصلة المراقد والقبلة",
                        color = KararColors.Gold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "اضغط أي مكان من القائمة ليتحول السهم إليه بلونه",
                        color = KararColors.TextMuted,
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))

                    // شارة المكان المختار
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.2f))
                                .border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(selected.emoji, fontSize = 16.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                selected.name,
                                color = accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${selected.city}، ${selected.country}",
                                color = KararColors.TextMuted,
                                fontSize = 10.sp
                            )
                            if (selected.imams.isNotBlank()) {
                                Text(
                                    selected.imams,
                                    color = KararColors.TextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    CompassRose(
                        heading = heading ?: 0f,
                        targetBearing = selectedBearing,
                        accent = accent,
                        sites = HolySites.all,
                        userLat = settings.latitude,
                        userLon = settings.longitude,
                        selected = selected,
                        hijriDay = todayHijri.day,
                        sunPos = sunPos,
                        moonPos = moonPos,
                        modifier = Modifier.size(292.dp)
                    )
                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "الاتجاه إلى ${selected.name}",
                        color = KararColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${selectedBearing.toInt()}°  •  ${HolySites.compassLabel(selectedBearing)}",
                        color = accent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (selectedDistance < 1.0) "المسافة: أقل من كم" else "المسافة: ${selectedDistance.toInt()} كم",
                        color = KararColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    if (selected.kind != SiteKind.KAABA) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "القبلة (الكعبة): ${kaabaBearing.toInt()}° • ${kaabaDistance} كم",
                            color = KararColors.Gold.copy(alpha = 0.8f),
                            fontSize = 10.sp
                        )
                    }
                    if (heading != null) {
                        Text(
                            text = "اتجاه جهازك الآن: ${heading!!.toInt()}°",
                            color = KararColors.TextMuted,
                            fontSize = 9.sp
                        )
                    }
                    if (!available) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "حساس البوصلة غير متوفر — الأرقام أعلاه كافية للاتجاه",
                            color = KararColors.Danger,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    if (permissions.status.location) {
                        scope.launch { state.detectLocation() }
                    } else {
                        state.showLocationPrompt = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KararColors.Gold.copy(alpha = 0.15f),
                    contentColor = KararColors.Gold
                )
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.locatingGps) "جارٍ تحديد الموقع..." else "تحديد موقعي عبر GPS (أوفلاين)",
                    fontSize = 13.sp
                )
            }
        }

        // ---------- طور القمر الفلكي الواقعي — بطاقة متكاملة مع سماء نجمية وتفاصيل فيزيائية ----------
        item {
            val settings = state.settings
            val today = remember(settings.hijriOffset, date) { date }
            val hijri = remember(today, settings.hijriOffset) { PrayerCalculator.hijriFor(settings, today) }
            val moon = remember(hijri.day) { moonDetailsByHijriDay(hijri.day) }
            val moonAgeDays = remember(hijri.day) {
                val age = ((hijri.day - 0.5).coerceAtLeast(0.5) * 10).toInt() / 10.0
                age.toString()
            }
            val dayStartMs = remember(today, zone) {
                LocalDateTime(today.year, today.monthNumber, today.dayOfMonth, 0, 0)
                    .toInstant(zone)
                    .toEpochMilliseconds()
            }
            val moonRiseSet = remember(dayStartMs, settings.latitude, settings.longitude) {
                SkyBodyCalculator.moonRiseSet(dayStartMs, settings.latitude, settings.longitude)
            }
            fun formatMoonHour(hour: Double?): String {
                if (hour == null) return "لا يوجد اليوم"
                val (time, period, _) = PrayerCalculator.formatHour(hour, settings.use24Hour)
                return if (period.isBlank()) time else "$time $period"
            }
            GlassCard(modifier = Modifier.fillMaxWidth(), corner = 24.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // سماء ليلية كروية عميقة مع نجوم متلألئة خلف القمر
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFF1E293B), Color(0xFF090D16), Color(0xFF020617))
                                    )
                                )
                                .border(1.2.dp, KararColors.Gold.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            // نجوم سماوية ثابتة ناعمة
                            Canvas(modifier = Modifier.size(96.dp)) {
                                val stars = listOf(
                                    Offset(0.18f * size.width, 0.22f * size.height) to 1.1f,
                                    Offset(0.78f * size.width, 0.18f * size.height) to 1.3f,
                                    Offset(0.85f * size.width, 0.72f * size.height) to 0.9f,
                                    Offset(0.15f * size.width, 0.78f * size.height) to 1.2f,
                                    Offset(0.50f * size.width, 0.12f * size.height) to 0.8f
                                )
                                for ((pos, r) in stars) {
                                    drawCircle(Color.White.copy(alpha = 0.65f), radius = r.dp.toPx(), center = pos)
                                }
                            }
                            MoonPhaseIcon(
                                hijriDay = hijri.day,
                                modifier = Modifier.size(80.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "طور القمر الفلكي",
                                    color = KararColors.TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(KararColors.Gold.copy(alpha = 0.15f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "$moonAgeDays يوم",
                                        color = KararColors.Gold,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = moon.phaseName,
                                color = KararColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "ليلة ${hijri.day} ${hijri.monthName} ${hijri.year} هـ",
                                color = KararColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // النسبة كرقم كبير داخل كبسولة ذهبية مصمتة
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(KararColors.Card)
                                .background(KararColors.GoldSoft)
                                .border(
                                    1.dp,
                                    KararColors.Gold.copy(alpha = 0.45f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${moon.illumination}%",
                                color = KararColors.Gold,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "مضاءة",
                                color = KararColors.TextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    // شريط الإضاءة — تعبئة من اليمين (RTL) بتدرّج ذهبي
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(KararColors.Border)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(moon.illumination / 100f)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            KararColors.GoldDeep.copy(alpha = 0.75f),
                                            KararColors.Gold
                                        )
                                    )
                                )
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            "🌑 محاق (0%)",
                            color = KararColors.TextMuted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "🌓 تربيع",
                            color = KararColors.TextMuted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "🌕 بدر (100%)",
                            color = KararColors.TextMuted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    // أوقات شروق وغروب القمر — أيقونة الهلال فوق الأفق / الهابط نحو الأفق
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MoonHorizonTimeChip(
                            label = "وقت شروق القمر",
                            timeText = formatMoonHour(moonRiseSet.moonriseHour),
                            rising = true,
                            modifier = Modifier.weight(1f)
                        )
                        MoonHorizonTimeChip(
                            label = "وقت غروب القمر",
                            timeText = formatMoonHour(moonRiseSet.moonsetHour),
                            rising = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (state.settings.useGps && state.nearby != null) {
            item {
                Text(
                    text = com.karrar.amsakiah.core.astronomy.CityDatabase.proximityLabel(state.nearby),
                    color = KararColors.TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        item { SectionTitle("المراقد والأماكن المقدسة (${sites.size})", icon = Icons.Filled.MyLocation) }

        items(sites, key = { it.first.name }) { (site, distance) ->
            val bearing = HolySites.bearingFrom(settings.latitude, settings.longitude, site)
            val siteColor = Color(HolySites.accentOf(site))
            val isSelected = site.name == selected.name
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) siteColor.copy(alpha = 0.13f) else KararColors.CardSoft)
                    .border(
                        1.dp,
                        if (isSelected) siteColor.copy(alpha = 0.65f) else KararColors.Border,
                        RoundedCornerShape(18.dp)
                    )
                    .clickable { selected = site }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(siteColor.copy(alpha = 0.18f))
                        .border(1.dp, siteColor.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(site.emoji, fontSize = 18.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        site.name,
                        color = if (isSelected) siteColor else KararColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${site.city}، ${site.country}", color = KararColors.TextMuted, fontSize = 11.sp)
                        if (isSelected) {
                            Spacer(Modifier.width(6.dp))
                            Text("• على البوصلة", color = siteColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (site.imams.isNotBlank()) {
                        Text(site.imams, color = KararColors.TextMuted, fontSize = 9.sp)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (distance < 1.0) "أقل من كم" else "${distance.toInt()} كم",
                        color = siteColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${bearing.toInt()}° ${HolySites.compassLabel(bearing)}",
                        color = KararColors.TextMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

/**
 * بوصلة تفاعلية:
 * - تدور مع حساس الجهاز (heading).
 * - تعرض كل المراقد كنقاط ملوّنة على محيطها.
 * - السهم الكبير يتجه إلى المكان المختار بلونه الخاص.
 */
@Composable
private fun CompassRose(
    heading: Float,
    targetBearing: Double,
    accent: Color,
    sites: List<HolySite>,
    userLat: Double,
    userLon: Double,
    selected: HolySite,
    hijriDay: Int,
    sunPos: com.karrar.amsakiah.core.astronomy.SkyBodyPosition,
    moonPos: com.karrar.amsakiah.core.astronomy.SkyBodyPosition,
    modifier: Modifier = Modifier
) {
    // الألوان تُقرأ خارج نطاق الرسم (Canvas) — لا وصول إلى اللوحة داخله.
    val ringColor = KararColors.Border
    val softSurface = KararColors.CardSoft
    val strongGold = KararColors.Gold
    val onAccentStroke = KararColors.TextPrimary
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 4.dp.toPx()

        // خلفية متوهجة بلون المكان المختار
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.16f), softSurface),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
        drawCircle(ringColor, radius = radius, center = center, style = Stroke(2.dp.toPx()))

        // مدار الأجرام السماوية الفلكي (مسار الشمس والقمر على البوصلة)
        val celestialOrbitRadius = radius - 28.dp.toPx()
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.14f),
            radius = celestialOrbitRadius,
            center = center,
            style = Stroke(
                width = 1.2.dp.toPx(),
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)
            )
        )

        rotate(-heading, pivot = center) {
            // علامات الدرجات
            for (i in 0 until 72) {
                val angle = (i * 5.0) * PI / 180.0
                val long = i % 9 == 0
                val inner = radius - if (long) 18.dp.toPx() else 8.dp.toPx()
                val start = Offset(
                    (center.x + inner * cos(angle)).toFloat(),
                    (center.y + inner * sin(angle)).toFloat()
                )
                val end = Offset(
                    (center.x + radius * cos(angle)).toFloat(),
                    (center.y + radius * sin(angle)).toFloat()
                )
                drawLine(
                    color = if (long) strongGold.copy(alpha = 0.40f) else ringColor,
                    start = start,
                    end = end,
                    strokeWidth = if (long) 2.dp.toPx() else 1.dp.toPx()
                )
            }

            // مؤشر الشمال
            drawCircle(strongGold, radius = 4.dp.toPx(), center = Offset(center.x, center.y - radius + 4.dp.toPx()))

            // نقاط المراقد على المحيط — كلٌّ بلونه
            sites.forEachIndexed { index, site ->
                val bearing = HolySites.bearingFrom(userLat, userLon, site)
                val rad = bearing * PI / 180.0
                val ringRadius = radius - (14 + (index % 3) * 9).dp.toPx()
                val pos = Offset(
                    (center.x + ringRadius * sin(rad)).toFloat(),
                    (center.y - ringRadius * cos(rad)).toFloat()
                )
                val siteColor = Color(HolySites.accentOf(site))
                val isSelected = site.name == selected.name
                if (isSelected) {
                    drawCircle(siteColor.copy(alpha = 0.28f), radius = 11.dp.toPx(), center = pos)
                    drawCircle(onAccentStroke, radius = 5.5.dp.toPx(), center = pos, style = Stroke(1.5.dp.toPx()))
                }
                drawCircle(siteColor, radius = if (isSelected) 4.5.dp.toPx() else 3.dp.toPx(), center = pos)
            }

            // ---------- الشمس والقمر على سمتيهما الفلكيين الحقيقيين ----------
            // الموضع على المحيط = السمت الحقيقي للجرم من الراصد، وشدة التوهج تتبع ارتفاعه
            // عن الأفق (شرق/غرب/وسط السماء) — والقمر يُرسم بطوره الواقعي ثلاثي الأبعاد.
            if (sunPos.altitudeDeg > -6.0) {
                val sunRad = sunPos.azimuthDeg * PI / 180.0
                val sunCenter = Offset(
                    (center.x + celestialOrbitRadius * sin(sunRad)).toFloat(),
                    (center.y - celestialOrbitRadius * cos(sunRad)).toFloat()
                )
                // شدة الإضاءة ترتفع كلما ارتفعت الشمس فوق الأفق
                val glow = ((sunPos.altitudeDeg + 6.0) / 66.0).coerceIn(0.18, 1.0).toFloat()
                drawCircle(Color(0x33F59E0B).copy(alpha = 0.22f * glow), radius = 13.dp.toPx(), center = sunCenter)
                drawCircle(Color(0x55FDBA74).copy(alpha = 0.30f * glow), radius = 8.dp.toPx(), center = sunCenter)
                // أشعة قصيرة
                for (deg in 0 until 360 step 45) {
                    val a = deg * PI / 180.0
                    val dx = cos(a).toFloat()
                    val dy = sin(a).toFloat()
                    drawLine(
                        color = Color(0xFFFDE047).copy(alpha = 0.55f * glow),
                        start = Offset(sunCenter.x + dx * 6.dp.toPx(), sunCenter.y + dy * 6.dp.toPx()),
                        end = Offset(sunCenter.x + dx * 9.dp.toPx(), sunCenter.y + dy * 9.dp.toPx()),
                        strokeWidth = 1.1.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFEA580C)),
                        center = Offset(sunCenter.x - 1.5.dp.toPx(), sunCenter.y - 1.5.dp.toPx()),
                        radius = 6.dp.toPx()
                    ),
                    radius = 6.dp.toPx(),
                    center = sunCenter
                )
            }
            if (moonPos.altitudeDeg > -2.0) {
                val moonRad = moonPos.azimuthDeg * PI / 180.0
                val moonCenter = Offset(
                    (center.x + celestialOrbitRadius * sin(moonRad)).toFloat(),
                    (center.y - celestialOrbitRadius * cos(moonRad)).toFloat()
                )
                drawCircle(Color(0x2238BDF8), radius = 11.dp.toPx(), center = moonCenter)
                drawRealisticMoon(
                    center = moonCenter,
                    radius = 8.dp.toPx(),
                    hijriDay = hijriDay,
                    showHalo = true
                )
            }

            // سهم المكان المختار
            rotate(targetBearing.toFloat(), pivot = center) {
                val tip = Offset(center.x, center.y - radius + 30.dp.toPx())
                val left = Offset(center.x - 13.dp.toPx(), center.y + 22.dp.toPx())
                val right = Offset(center.x + 13.dp.toPx(), center.y + 22.dp.toPx())
                val path = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(left.x, left.y)
                    lineTo(center.x, center.y + 4.dp.toPx())
                    lineTo(right.x, right.y)
                    close()
                }
                drawPath(
                    path,
                    brush = Brush.linearGradient(
                        listOf(accent, accent.copy(alpha = 0.55f)),
                        start = tip,
                        end = Offset(center.x, center.y)
                    )
                )
                drawCircle(accent.copy(alpha = 0.28f), radius = 20.dp.toPx(), center = tip)
                drawCircle(accent, radius = 5.dp.toPx(), center = tip)
            }
        }

        // مركز البوصلة
        drawCircle(Color(0xFF0B1220), radius = 26.dp.toPx(), center = center)
        drawCircle(accent, radius = 6.dp.toPx(), center = center)
    }
}

/**
 * بطاقة صغيرة داخل بطاقة «طور القمر» تعرض وقت شروق أو غروب القمر
 * مع أيقونة هلال مرسومة بدقة فوق خط الأفق (شروق) أو هابطة نحوه (غروب).
 */
@Composable
private fun MoonHorizonTimeChip(
    label: String,
    timeText: String,
    rising: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x18FFFFFF))
            .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Canvas(modifier = Modifier.size(30.dp)) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.72f
            val accent = if (rising) Color(0xFFE0E7FF) else Color(0xFFFCD34D)
            val glow = if (rising) Color(0x4093C5FD) else Color(0x40F59E0B)

            // خط الأفق
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(w * 0.08f, horizonY),
                end = Offset(w * 0.92f, horizonY),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )

            // هالة القمر خلف الهلال
            val moonCenterY = if (rising) h * 0.40f else h * 0.56f
            val moonCenter = Offset(w * 0.50f, moonCenterY)
            val moonR = w * 0.24f
            drawCircle(color = glow, radius = moonR * 1.45f, center = moonCenter)

            // هلال نقي عبر طرح دائرة داخلية من الخارجية
            val outer = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        moonCenter.x - moonR,
                        moonCenter.y - moonR,
                        moonCenter.x + moonR,
                        moonCenter.y + moonR
                    )
                )
            }
            val inner = Path().apply {
                val shiftX = if (rising) moonR * 0.44f else -moonR * 0.44f
                val shiftY = if (rising) -moonR * 0.16f else moonR * 0.10f
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        moonCenter.x + shiftX - moonR * 0.86f,
                        moonCenter.y + shiftY - moonR * 0.86f,
                        moonCenter.x + shiftX + moonR * 0.86f,
                        moonCenter.y + shiftY + moonR * 0.86f
                    )
                )
            }
            val crescent = Path().apply { op(outer, inner, PathOperation.Difference) }
            drawPath(path = crescent, color = accent)

            // سهم صغير يدل على الاتجاه (صعود للشروق / هبوط نحو الأفق للغروب)
            val arrowColor = if (rising) Color(0xFF93C5FD) else Color(0xFFFBBF24)
            val arrow = Path().apply {
                if (rising) {
                    val tipY = h * 0.11f
                    moveTo(w * 0.50f, tipY)
                    lineTo(w * 0.39f, tipY + h * 0.10f)
                    moveTo(w * 0.50f, tipY)
                    lineTo(w * 0.61f, tipY + h * 0.10f)
                } else {
                    val tipY = h * 0.90f
                    moveTo(w * 0.50f, tipY)
                    lineTo(w * 0.39f, tipY - h * 0.09f)
                    moveTo(w * 0.50f, tipY)
                    lineTo(w * 0.61f, tipY - h * 0.09f)
                }
            }
            drawPath(
                path = arrow,
                color = arrowColor,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = KararColors.TextMuted,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = timeText,
                color = KararColors.TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
