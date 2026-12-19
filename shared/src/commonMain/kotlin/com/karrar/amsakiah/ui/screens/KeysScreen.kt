package com.karrar.amsakiah.ui.screens

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.ui.adaptive.adaptiveCardColumns
import com.karrar.amsakiah.ui.adaptive.adaptiveHorizontalMargin
import com.karrar.amsakiah.ui.adaptive.contentEnd
import com.karrar.amsakiah.ui.adaptive.contentStart
import com.karrar.amsakiah.ui.components.GlassCard
import com.karrar.amsakiah.ui.hero.HERO_KEY_PREFIX
import com.karrar.amsakiah.ui.hero.LocalAppSharedTransitionScope
import com.karrar.amsakiah.ui.hero.LocalHeroAnimatedContentScope
import com.karrar.amsakiah.ui.hero.keyHeroSpec
import com.karrar.amsakiah.ui.motion.pressScale
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.KararIcons
import com.karrar.amsakiah.ui.theme.KararTokens

/**
 * نافذة «المفاتيح» — بوابة كل المحتوى الإيماني:
 * الأدعية والمناجاة، القرآن الكريم، البوصلة والمراقد، المسبحة، أعمال اليوم.
 *
 * كل بطاقة تفتح شاشة فرعية في الـback stack (اليوم ← المفاتيح ← الشاشة)،
 * واستجابة اللمس تلائم شكل البطاقة (ripple مقصوص بنفس نصف القطر).
 * أيقونة البطاقة عنصر مشترك (Hero) يطير إلى شارة شريط العنوان في الشاشة الوجهة.
 */
@Composable
fun KeysScreen(
    contentPadding: PaddingValues,
    onOpenDuas: () -> Unit,
    onOpenQuran: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenJinan: () -> Unit,
    onOpenDailyDeeds: () -> Unit
) {
    // ترتيب الظهور: القرآن ← مفاتيح الجنان ← أعمال اليوم ← الأدعية ← البوصلة ← المسبحة ← المهام.
    // العنوان/الأيقونة/اللون تُقرأ من هوية المفتاح المشتركة [keyHeroSpec] لتطابق شارة العنوان.
    val tiles = listOf(
        KeyTile(
            id = "quran",
            subtitle = "المصحف الشريف — السور والصفحات والقراءة",
            onClick = onOpenQuran
        ),
        KeyTile(
            id = "jinan",
            subtitle = "أدعية وزيارات وأعمال الأيام والأشهر",
            onClick = onOpenJinan
        ),
        KeyTile(
            id = "dailydeeds",
            subtitle = "أعمال الليلة واليوم من «مفاتيح الجنان»",
            onClick = onOpenDailyDeeds
        ),
        KeyTile(
            id = "duas",
            subtitle = "أدعية الحجة وكربلاء وقم والبقيع · تعقيبات الصباح والمساء",
            onClick = onOpenDuas
        ),
        KeyTile(
            id = "qibla",
            subtitle = "القبلة الحية والمراقد المقدسة من مكة إلى سامراء",
            onClick = onOpenQibla
        ),
        KeyTile(
            id = "tasbih",
            subtitle = "مسبحة الزهراء (ع) · أذكارك المفضلة · تتبّع الجولات",
            onClick = onOpenTasbih
        ),
        KeyTile(
            id = "tasks",
            subtitle = "محفوظاتك المفضلة وملاحظاتك اليومية",
            onClick = onOpenTasks
        )
    )

    val margin = adaptiveHorizontalMargin()
    val columns = adaptiveCardColumns()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = contentPadding.contentStart(margin),
                end = contentPadding.contentEnd(margin),
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tiles, key = { it.id }) { tile ->
                KeyTileCard(tile)
            }
        }
    }
}

private data class KeyTile(
    val id: String,
    val subtitle: String,
    val onClick: () -> Unit
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun KeyTileCard(tile: KeyTile) {
    val spec = keyHeroSpec(tile.id) ?: return
    val tileSource = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(22.dp)
    val icon = remember(tile.id) { KararIcons.key(tile.id) }
    val sharedScope = LocalAppSharedTransitionScope.current
    val animScope = LocalHeroAnimatedContentScope.current
    val heroModifier = if (sharedScope != null && animScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                rememberSharedContentState("$HERO_KEY_PREFIX${tile.id}"),
                animScope
            )
        }
    } else {
        Modifier
    }
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .pressScale(tileSource, 0.95f)
            .clickable(
                interactionSource = tileSource,
                indication = null,
                onClick = { tile.onClick() }
            ),
        corner = 22.dp,
        color = KararColors.CardSoft,
        borderColor = KararColors.Border,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // الأيقونة داخل دائرة بلون الوحدة — نفس لغة بطاقات المفاتيح في البرنامج.
            // هي عنصر Hero المشترك مع شارة العنوان في الشاشة الوجهة.
            Box(
                modifier = heroModifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(spec.accent.copy(alpha = 0.16f))
                    .border(1.dp, spec.accent.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = spec.accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = spec.title,
                    color = KararColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = tile.subtitle,
                    color = KararColors.TextMuted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
            Text("‹", color = KararColors.TextMuted, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
