package com.Nightjar.amsakkarrar.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.core.astronomy.moonDetailsAt
import com.karrar.amsakiah.core.settings.readPersistedSettings
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.ui.components.GlassCard
import com.karrar.amsakiah.ui.components.MoonPhaseIcon
import com.karrar.amsakiah.ui.components.SunGlyph
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.KararTheme
import com.karrar.amsakiah.ui.theme.SkyTheme
import kotlinx.coroutines.delay

/**
 * شاشة إعدادات خلفية الودجتات.
 *
 * تُفتح من:
 * - زر «⚙ الخلفية» داخل كل ودجت.
 * - الضغط المطوّل على الودجت ثم «تعديل/إعادة ضبط» (widgetFeatures=reconfigurable).
 * - زر «الخلفية» في شاشة الودجتات داخل التطبيق.
 *
 * Edge-to-edge حقيقي: الخلفية تمتد تحت شريط الحالة وشريط التنقل، والمحتوى وحده
 * يُزاح بـsafeDrawing. كل خيار يعرض معاينة حية حقيقية بنفس خلفية الودجت الفعلية.
 */
class WidgetConfigActivity : ComponentActivity() {

    private val appWidgetId: Int by lazy {
        intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            KararTheme {
                WidgetConfigScreen(
                    initialStyle = WidgetStyleStore.current(this, appWidgetId),
                    onApply = { style ->
                        WidgetStyleStore.set(this, style, appWidgetId)
                        WidgetUpdater.updateAllAsync(this) {
                            runOnUiThread { finishWithResult() }
                        }
                    },
                    onCancel = { finishWithResult(cancelled = true) }
                )
            }
        }
    }

    private fun finishWithResult(cancelled: Boolean = false) {
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            if (cancelled) {
                setResult(RESULT_CANCELED)
            } else {
                setResult(
                    RESULT_OK,
                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                )
            }
        }
        finish()
    }
}

private data class StyleOption(
    val key: String,
    val title: String,
    val description: String
)

@Composable
private fun WidgetConfigScreen(
    initialStyle: String,
    onApply: (String) -> Unit,
    onCancel: () -> Unit
) {
    var selected by remember { mutableStateOf(initialStyle) }
    val options = listOf(
        StyleOption(
            WidgetStyleStore.ARC,
            "الافتراضي — قوس السماء الحيّ",
            "السماء الحية حسب الوقت (فجر/نهار/غروب/ليل) مع نجومها وطقسها المتحرك المتزامن مع القوس — نفس خلفية شاشة اليوم"
        ),
        StyleOption(
            WidgetStyleStore.MATERIAL,
            "مادة صمّاء",
            "خلفية داكنة صلبة — أوضح قراءة وأقل شفافية"
        ),
        StyleOption(
            WidgetStyleStore.GLASS,
            "زجاجي",
            "زجاج داكن شبه شفاف بحدود لامعة — أنيق ومقروء"
        ),
        StyleOption(
            WidgetStyleStore.BLUR,
            "ضبابي (Blur)",
            "سماء اليوم مموّهة بضباب بكسل حقيقي + طبقة زجاج مصنفر عمليًا على كل الأجهزة"
        ),
        StyleOption(
            WidgetStyleStore.TRANSPARENT,
            "شفاف",
            "شفافية عالية تُظهر خلفية الشاشة الرئيسية"
        ),
        StyleOption(
            WidgetStyleStore.DEEP,
            "ليلي متدرّج",
            "خلفية كرار الليلية الأصلية"
        )
    )

    Box(Modifier.fillMaxSize()) {
        // الخلفية full-bleed تحت شريط الحالة وشريط التنقل (edge-to-edge).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(KararColors.BackgroundTop, KararColors.BackgroundBottom)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(KararColors.Gold.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⚙", color = KararColors.Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.size(12.dp))
                Column {
                    Text("خلفية الودجتات", color = KararColors.Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("تُطبَّق على كل الودجتات فورًا", color = KararColors.TextMuted, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "اختر النمط المناسب لشاشتك. يمكنك الرجوع هنا في أي وقت من شاشة «الودجتات» داخل التطبيق أو بالضغط المطوّل على الودجت ثم «تعديل».",
                color = KararColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(14.dp))

            options.forEach { option ->
                StyleOptionCard(
                    option = option,
                    selected = option.key == selected,
                    onClick = { selected = option.key }
                )
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x14FFFFFF))
                        .clickable(onClick = onCancel)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("إلغاء", color = KararColors.TextSecondary, fontSize = 13.sp)
                }
                Row(
                    modifier = Modifier
                        .weight(1.4f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(KararColors.Gold)
                        .clickable { onApply(selected) }
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✓", color = Color(0xFF241A00), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.size(6.dp))
                    Text("تطبيق", color = Color(0xFF241A00), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "ملاحظة: بعض إصدارات One UI تسمح بالضغط المطوّل ← «تعديل» مباشرةً، وبعض المشغّلات تفتح هذه الشاشة من قائمة إعدادات الودجت.",
                color = KararColors.TextMuted,
                fontSize = 9.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StyleOptionCard(option: StyleOption, selected: Boolean, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (selected) KararColors.Gold else Color.Transparent,
                RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick),
        corner = 22.dp,
        color = if (selected) Color(0x1FFFD700) else KararColors.CardSoft,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    option.title,
                    color = if (selected) KararColors.Gold else KararColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(option.description, color = KararColors.TextMuted, fontSize = 9.sp, lineHeight = 14.sp)
            }
            if (selected) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(50))
                        .background(KararColors.Gold),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✓", color = Color(0xFF241A00), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        StylePreview(style = option.key)
    }
}

/** ساعة/دقيقة حية للمعاينة بوقت المدينة المختارة (لا توقيت الجهاز) — تُحدَّث كل ثانية. */
@Composable
private fun rememberLiveClock(): Triple<String, String, Int> {
    val state by produceState(
        initialValue = currentClockSnapshot(readPersistedSettings())
    ) {
        val settings = readPersistedSettings()
        while (true) {
            value = currentClockSnapshot(settings)
            delay(1000L)
        }
    }
    return state
}

private fun currentClockSnapshot(settings: com.karrar.amsakiah.core.settings.AppSettings): Triple<String, String, Int> {
    val clock = PrayerCalculator.cityClockNow(settings)
    val h = clock.hour
    val m = clock.minute
    val s = clock.second
    val countdown = String.format(
        "%02d:%02d:%02d",
        3 - (h % 4).coerceAtLeast(0).coerceAtMost(3),
        59 - m,
        59 - s
    )
    val now = String.format("%02d:%02d:%02d", h, m, s)
    return Triple(countdown, now, clock.secondsOfDay)
}

/**
 * معاينة حية حقيقية لكل نمط خلفية — بنفس ألوان/تدرجات الودجت الفعلي:
 * خلفية «شاشة رئيسية» مصغّرة خلف اللوحة كي يظهر الفرق بين الشفاف والزجاجي والضبابي،
 * وARC يرسم سماء اليوم الحقيقية (SkyTheme) بقوس وشمس/هلال حيّين.
 */
@Composable
private fun StylePreview(style: String) {
    val (countdown, clock, secondsOfDay) = rememberLiveClock()
    // شمس/قمر المعاينة بنفس الرسم والطور الفلكي الحقيقي المستخدم في الودجت الرئيسي والقوس.
    val previewContext = LocalContext.current
    val previewMoonPhase = remember(System.currentTimeMillis() / 60_000L) {
        runCatching { moonDetailsAt(System.currentTimeMillis()).phase }.getOrDefault(0.25)
    }
    val previewSouthern = remember {
        runCatching {
            com.Nightjar.amsakkarrar.notifications.SettingsLoader.load(previewContext).latitude < 0.0
        }.getOrDefault(false)
    }
    val pulse by rememberInfiniteTransition(label = "preview-pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "preview-glow"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0A1220))
    ) {
        // «شاشة رئيسية» ملوّنة خلف المعاينة تُظهر مدى شفافية كل نمط فعليًا.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(102.dp)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF2A3F7A),
                            Color(0xFF3D5A9E),
                            Color(0xFF6B4E9B),
                            Color(0xFF22325F)
                        )
                    )
                )
        )

        val (skyTop, skyBottom, glow) = SkyTheme.getDynamicSkyColors(
            secondsOfDay.toFloat(),
            null
        )
        val isNight = secondsOfDay < 5 * 3600 || secondsOfDay >= 18 * 3600 + 1800

        // لوحة الودجت حسب النمط
        val cardModifier = when (style) {
            WidgetStyleStore.ARC -> Modifier.drawBehind {
                drawRect(Brush.verticalGradient(listOf(skyTop, skyBottom)))
                if (isNight) {
                    SkyTheme.celestialStars.take(26).forEach { star ->
                        drawCircle(
                            color = Color.White.copy(alpha = star.maxAlpha),
                            radius = star.radius * 0.7f,
                            center = Offset(
                                star.xPercent / 100f * size.width,
                                star.yPercent / 100f * size.height
                            )
                        )
                    }
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glow.copy(alpha = glow.alpha * pulse), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.85f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.5f, size.height * 0.85f)
                )
                // قوس الصلوات
                val arcRectSize = size.width * 0.78f
                val topLeft = Offset((size.width - arcRectSize) / 2f, size.height * 0.16f)
                drawArc(
                    color = Color(0x55FFFFFF),
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = androidx.compose.ui.geometry.Size(arcRectSize, arcRectSize),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFFFFD700),
                    startAngle = 200f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = androidx.compose.ui.geometry.Size(arcRectSize, arcRectSize),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            WidgetStyleStore.MATERIAL -> Modifier.background(Color(0xFF0E1626))
            WidgetStyleStore.GLASS -> Modifier.background(
                Brush.verticalGradient(listOf(Color(0xCC141C2E), Color(0xB30D1525)))
            )
            WidgetStyleStore.BLUR -> Modifier.background(
                Brush.verticalGradient(listOf(Color(0xD91B2438), Color(0xC0141D30)))
            )
            WidgetStyleStore.TRANSPARENT -> Modifier.background(Color(0x26000000))
            else -> Modifier.drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xF2050A15), Color(0xE60F1524))))
                for (i in 0 until 14) {
                    val x = ((i * 37) % 100) / 100f * size.width
                    val y = ((i * 53) % 70) / 100f * size.height
                    drawCircle(Color(0x88FFFFFF), radius = 0.9.dp.toPx(), center = Offset(x, y))
                }
            }
        }

        val borderColor = when (style) {
            WidgetStyleStore.ARC -> Color(0x88FFD700)
            WidgetStyleStore.GLASS -> Color(0x66FFFFFF)
            WidgetStyleStore.BLUR -> Color(0x40FFFFFF)
            WidgetStyleStore.TRANSPARENT -> Color(0x22FFFFFF)
            else -> Color(0x1AFFD700)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .clip(RoundedCornerShape(13.dp))
                .then(cardModifier)
                .border(1.dp, borderColor, RoundedCornerShape(13.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SunGlyph(modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(1.dp))
                MoonPhaseIcon(
                    phase = previewMoonPhase,
                    modifier = Modifier.size(16.dp),
                    southernHemisphere = previewSouthern
                )
                Spacer(Modifier.width(3.dp))
                Text("رمضـ", color = if (style == WidgetStyleStore.ARC) Color.White else KararColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(" 16 ", color = if (style == WidgetStyleStore.ARC) Color(0xFFFFD700) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("ـان", color = if (style == WidgetStyleStore.ARC) Color.White else KararColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(clock, color = Color(0xCCFFFFFF), fontSize = 8.sp)
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "باقي على الفجر $countdown",
                    color = if (style == WidgetStyleStore.ARC) Color(0xFFFFD700) else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                if (style != WidgetStyleStore.ARC) {
                    Text("بغداد", color = Color(0xB3E2E8F0), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x55000000))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.62f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(KararColors.Gold, Color(0xFFFF9F1C))))
                )
            }
        }
    }
}
