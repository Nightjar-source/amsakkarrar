package com.karrar.amsakiah.ui.motion

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/**
 * تقليب الصفحة الشبكي الحقيقي على أندرويد 13+ (AGSL RuntimeShader):
 * - الشيدر يعيد إسقاط ورقة منحنية حول كعب الصفحة (أسطوانة + منظور) عبر
 *   بحث ثنائي على منحنى الإسقاط، ويلوّن الانحناء بإضاءة/لمعة حسب ميل الورقة.
 * - أي فشل في إنشاء الشيدر يعيدنا تلقائيًا إلى [legacyPageCurl] بدل الكراش.
 */
actual fun Modifier.pageCurl(progress: () -> Float): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return legacyPageCurl(progress)
    }
    return composed { meshCurlLayer(progress) }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.meshCurlLayer(progress: () -> Float): Modifier {
    val shader = remember {
        runCatching { RuntimeShader(AGSL_MESH_PAGE_CURL) }.getOrNull()
    }
    if (shader == null) return legacyPageCurl(progress)
    return graphicsLayer {
        val pageOffset = progress().coerceIn(-1f, 1f)
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("progress", pageOffset)
        // نُعيد إنشاء الغلاف لكل تغيّر حالة (إطار التقليب) حتى يقرأ الـRenderNode
        // قيم uniforms المحدَّثة للشيدر نفسه؛ الغلاف خفيف ولا يحمل تخصيص رسوم ثقيل.
        renderEffect = runCatching {
            RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        }.getOrNull()
    }
}

private const val AGSL_MESH_PAGE_CURL = """
uniform shader content;
uniform float2 size;
uniform float progress;

float projectX(float t, float a0, float k, float d) {
    float a = a0 + k * t;
    float x = t * cos(a0);
    float z = t * sin(a0);
    if (abs(k) > 0.0001) {
        x = (sin(a) - sin(a0)) / k;
        z = (cos(a0) - cos(a)) / k;
    }
    return x * (d / (d - z));
}

half4 main(float2 coord) {
    float p = clamp(progress, -1.0, 1.0);
    float ap = abs(p);
    if (ap < 0.001) {
        return content.eval(coord);
    }
    float u = coord.x / size.x;
    float v = coord.y / size.y;
    bool forward = p > 0.0;
    float h = forward ? u : 1.0 - u;
    float a0 = ap * 0.82 + (v - 0.5) * ap * 0.12;
    float k = ap * 0.55;
    float d = 2.4;
    float maxX = projectX(1.0, a0, k, d);
    if (h < 0.0 || h > maxX) {
        return half4(0.0);
    }
    float lo = 0.0;
    float hi = 1.0;
    for (int i = 0; i < 8; i++) {
        float mid = (lo + hi) * 0.5;
        if (projectX(mid, a0, k, d) < h) {
            lo = mid;
        } else {
            hi = mid;
        }
    }
    float t = (lo + hi) * 0.5;
    float srcX = (forward ? t : 1.0 - t) * size.x;
    float4 c = float4(content.eval(float2(srcX, coord.y)));
    float a = a0 + k * t;
    float nx = -sin(a);
    float nz = cos(a);
    float ndl = clamp(nx * (-0.32) + nz * 0.95, 0.0, 1.0);
    float shade = mix(0.62, 1.08, ndl);
    shade *= mix(1.0, 0.86, t * ap);
    float spec = pow(clamp(1.0 - abs(a - 0.95), 0.0, 1.0), 3.0) * ap * 0.35;
    float aa = clamp((maxX - h) * size.x / 1.5, 0.0, 1.0);
    float3 rgb = c.rgb * shade + float3(1.0, 0.96, 0.82) * (spec * 0.12 * c.a);
    float3 outRgb = clamp(rgb * aa, 0.0, 1.0);
    float outA = clamp(c.a * aa, 0.0, 1.0);
    return half4(half3(outRgb), half(outA));
}
"""
