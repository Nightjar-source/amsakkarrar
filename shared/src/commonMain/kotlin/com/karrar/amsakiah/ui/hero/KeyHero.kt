package com.karrar.amsakiah.ui.hero

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.karrar.amsakiah.ui.navigation.AppRoute
import com.karrar.amsakiah.ui.theme.KararColors
import com.karrar.amsakiah.ui.theme.KararIcons

/**
 * نظام العنصر المشترك (Hero) بين شاشة «المفاتيح» والشاشات الوجهة:
 * - أيقونة بطاقة المفتاح (دائرة 54dp) تطير إلى شارة صغيرة في شريط العنوان
 *   عند فتح الشاشة، وتعكس الحركة عند الرجوع — بلا تغيير في تنقّل Nav3.
 * - المصدر الواحد لهوية كل مفتاح (العنوان + اللون) هو [keyHeroSpec] حتى يبقى
 *   اللون/الأيقونة متطابقين بين البطاقة والشارة تلقائيًا.
 */

/** بادئة مفاتيح العناصر المشتركة — تُستعمل في الطرفين (المصدر والهدف). */
const val HERO_KEY_PREFIX = "key-hero-"

/** بادئة عنصر عنوان القارئ المشترك بين قائمة/بطاقة الفتح وعنوان القارئ الموحّد. */
const val READER_TITLE_HERO_PREFIX = "reader-title-hero-"

/** مفتاح عنوان القارئ الموحّد المشتق من هوية المحتوى (سورة/دعاء/زيارة/مفتاح). */
fun readerTitleHeroKey(contentHeroKey: String): String = "$READER_TITLE_HERO_PREFIX$contentHeroKey"

/** نطاق الانتقال المشترك الذي يغلّف محتوى الشل (خلف NavDisplay والشريط العلوي معًا). */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalAppSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** نطاق AnimatedContent الخاص بمدخل Nav3 الحالي — يُمرَّر للمصدر (بطاقات المفاتيح) فقط. */
val LocalHeroAnimatedContentScope = staticCompositionLocalOf<AnimatedContentScope?> { null }

/** هوية المفتاح: المعرّف والعنوان واللون المميّز (والأيقونة تُشتق عبر `KararIcons.key(id)`). */
data class KeyHeroSpec(
    val id: String,
    val title: String,
    val accent: Color
)

/** هوية المفاتيح السبع — نفس ترتيب وألوان بطاقات [com.karrar.amsakiah.ui.screens.KeysScreen]. */
@Composable
@ReadOnlyComposable
fun keyHeroSpec(id: String): KeyHeroSpec? = when (id) {
    "quran" -> KeyHeroSpec("quran", "القرآن الكريم", KararColors.Mint)
    "jinan" -> KeyHeroSpec("jinan", "مفاتيح الجنان", KararColors.Gold)
    "dailydeeds" -> KeyHeroSpec("dailydeeds", "أعمال اليوم", KararColors.Amber)
    "duas" -> KeyHeroSpec("duas", "الأدعية والمناجاة", KararColors.Purple)
    "qibla" -> KeyHeroSpec("qibla", "البوصلة والمراقد", KararColors.Sky)
    "tasbih" -> KeyHeroSpec("tasbih", "المسبحة", KararColors.Violet)
    "tasks" -> KeyHeroSpec("tasks", "المهام والملاحظات", KararColors.Amber)
    else -> null
}

/** أي شاشة وجهة تستحق شارة Hero في شريط العنوان (وقارئ الجنان يرث هوية مفاتيح الجنان). */
@Composable
@ReadOnlyComposable
fun keyHeroForRoute(route: AppRoute): KeyHeroSpec? = when (route) {
    AppRoute.Quran -> keyHeroSpec("quran")
    AppRoute.Jinan, is AppRoute.JinanReader -> keyHeroSpec("jinan")
    AppRoute.DailyDeeds -> keyHeroSpec("dailydeeds")
    AppRoute.Duas -> keyHeroSpec("duas")
    AppRoute.Qibla -> keyHeroSpec("qibla")
    AppRoute.Tasbih -> keyHeroSpec("tasbih")
    AppRoute.Tasks -> keyHeroSpec("tasks")
    else -> null
}

/**
 * مُعدِّل عنوان القارئ المشترك (Shared-Transition): يربط عنوان البطاقة/الصف في الفهرس
 * بعنوان القارئ الموحّد في الشريط العلوي عبر `sharedBounds` مع إعادة القياس
 * (`RemeasureToBounds`) حتى يبقى النص حادًّا أثناء انتقال الحدود.
 *
 * يُرجع `Modifier` فارغًا حين لا يوجد نطاق مشترك (مثل المعاينات المستقلة).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun rememberReaderTitleHeroModifier(contentHeroKey: String): Modifier {
    val sharedScope = LocalAppSharedTransitionScope.current ?: return Modifier
    val animScope = LocalHeroAnimatedContentScope.current ?: return Modifier
    return with(sharedScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(readerTitleHeroKey(contentHeroKey)),
            animatedVisibilityScope = animScope,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
        )
    }
}

/**
 * شارة المفتاح في شريط العنوان — الوجهة المشتركة (Hero) لأيقونة بطاقة «المفاتيح».
 * تُستخدم نفس المفتاح ونفس اللون ليكمل العنصر رحلته من البطاقة إلى العنوان.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun KeyHeroBadge(
    spec: KeyHeroSpec,
    sharedScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedContentScope,
    modifier: Modifier = Modifier
) {
    val icon = remember(spec.id) { KararIcons.key(spec.id) }
    val sharedModifier = with(sharedScope) {
        Modifier.sharedBounds(
            rememberSharedContentState("$HERO_KEY_PREFIX${spec.id}"),
            animatedVisibilityScope
        )
    }
    Box(
        modifier = modifier
            .then(sharedModifier)
            .size(32.dp)
            .clip(CircleShape)
            .background(spec.accent.copy(alpha = 0.16f))
            .border(1.dp, spec.accent.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = spec.accent,
            modifier = Modifier.size(18.dp)
        )
    }
}
