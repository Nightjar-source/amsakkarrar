package com.karrar.amsakiah.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells

import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karrar.amsakiah.ui.adaptive.adaptiveCardColumns
import com.karrar.amsakiah.ui.adaptive.adaptiveHorizontalMargin
import com.karrar.amsakiah.ui.adaptive.contentEnd
import com.karrar.amsakiah.ui.adaptive.contentStart
import com.karrar.amsakiah.ui.components.GlassCard
import com.karrar.amsakiah.ui.motion.pressScale
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.KararTokens

/**
 * نافذة «المفاتيح» — بوابة كل المحتوى الإيماني:
 * الأدعية والمناجاة، القرآن الكريم، البوصلة والمراقد، المسبحة، أعمال اليوم.
 *
 * كل بطاقة تفتح شاشة فرعية في الـback stack (اليوم ← المفاتيح ← الشاشة)،
 * واستجابة اللمس تلائم شكل البطاقة (ripple مقصوص بنفس نصف القطر).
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
    // ترتيب الظهور: القرآن ← مفاتيح الجنان ← أعمال اليوم ← الأدعية ← البوصلة ← المسبحة ← أعمال اليوم (المهام).
    // كلها منسقة بنفس البناء (كشيدة شفافة + أيقونة دائرية + عنوان) لتوحيد الشكل.
    val tiles = listOf(
        KeyTile(
            id = "quran",
            title = "القرآن الكريم",
            subtitle = "المصحف الشريف — فهرس سورة آية آية",
            icon = com.karrar.amsakiah.ui.theme.KararIcons.key("quran"),
            accent = KararColors.Mint,
            onClick = onOpenQuran
        ),
        KeyTile(
            id = "jinan",
            title = "مفاتيح الجنان",
            subtitle = "مصباح المتهجّد — أدعية وأعمال أيام وأشهر وزيارات أوفلاين",
            icon = com.karrar.amsakiah.ui.theme.KararIcons.key("jinan"),
            accent = KararColors.Gold,
            onClick = onOpenJinan
        ),
        KeyTile(
            id = "dailydeeds",
            title = "أعمال اليوم",
            subtitle = "الليلة واليوم ويوم الأسبوع من «مفاتيح الجنان» — تُحدَّث تلقائيًا",
            icon = com.karrar.amsakiah.ui.theme.KararIcons.key("dailydeeds"),
            accent = KararColors.Amber,
            onClick = onOpenDailyDeeds
        ),
        KeyTile(
            id = "duas",
            title = "الأدعية والمناجاة",
            subtitle = "أدعية الحجة وكربلاء وقم والبقيع · تعقيبات الصباح والمساء",
            icon = com.karrar.amsakiah.ui.theme.KararIcons.key("duas"),
            accent = KararColors.Purple,
            onClick = onOpenDuas
        ),
        KeyTile(
            id = "qibla",
            title = "البوصلة والمراقد",
            subtitle = "القبلة الحية · المراقد من مكة إلى سامراء",
            icon = com.karrar.amsakiah.ui.theme.KararIcons.key("qibla"),
            accent = KararColors.Sky,
            onClick = onOpenQibla
        ),
        KeyTile(
            id = "tasbih",
            title = "المسبحة",
            subtitle = "مسبحة الزهراء (ع) · أذكارك المفضلة · تتبّع الجولات",
            icon = com.karrar.amsakiah.ui.theme.KararIcons.key("tasbih"),
            accent = KararColors.Violet,
            onClick = onOpenTasbih
        ),
        KeyTile(
            id = "tasks",
            title = "المهام والملاحظات",
            subtitle = "⭐ محفوظاتي من «مفاتيح الجنان» + ملاحظاتي بين إيديك",
            icon = com.karrar.amsakiah.ui.theme.KararIcons.key("tasks"),
            accent = KararColors.Amber,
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
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
private fun KeyTileCard(tile: KeyTile) {
    val tileSource = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    val cardShape = RoundedCornerShape(22.dp)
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
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(tile.accent.copy(alpha = 0.16f))
                    .border(1.dp, tile.accent.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = null,
                    tint = tile.accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = tile.title,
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
