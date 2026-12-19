package com.karrar.amsakiah.ui.motion

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer

/**
 * تقليب الصفحة في القارئ:
 * - أندرويد 13+ (API 33): صفحة شبكية حقيقية عبر RuntimeShader/AGSL
 *   (انحناء أسطواني + منظور + إضاءة) تُطبَّق كطبقة RenderEffect.
 * - بقية المنصات/الإصدارات الأقدم: منظور graphicsLayer الكلاسيكي + ظل الانحناء.
 *
 * [progress] إزاحة الصفحة الموقّعة في الـPager (سالب/موجب): تحدد جهة الكعب والاتجاه.
 */
expect fun Modifier.pageCurl(progress: () -> Float): Modifier

/**
 * التنفيذ الاحتياطي العام لتقليب الصفحة (دوران حول الكعب + انكماش منظوري + ظل انحناء).
 * يُستخدم على كل المنصات غير المدعومة بـAGSL وكذلك كخطة بديلة إن تعذّر إنشاء الشيدر.
 */
fun Modifier.legacyPageCurl(progress: () -> Float): Modifier = this
    .graphicsLayer {
        val pageOffset = progress()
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
        val pageOffset = progress()
        val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
        if (absOffset > 0.004f) {
            val shade = absOffset * 0.58f
            drawRect(
                brush = Brush.horizontalGradient(
                    if (pageOffset > 0f) {
                        listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.White.copy(alpha = shade * 0.20f),
                            Color.Black.copy(alpha = shade)
                        )
                    } else {
                        listOf(
                            Color.Black.copy(alpha = shade),
                            Color.White.copy(alpha = shade * 0.20f),
                            Color.Transparent,
                            Color.Transparent
                        )
                    }
                )
            )
        }
    }
