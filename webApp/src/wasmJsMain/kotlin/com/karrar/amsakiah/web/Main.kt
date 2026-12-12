package com.karrar.amsakiah.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.karrar.amsakiah.App
import kotlinx.browser.document

/**
 * جسر بسيط إلى صفحة index.html:
 * - يطبع مراحل الإقلاع في console لتشخيص أي فشل بسرعة.
 * - يعرض رسالة خطأ مرئية بدل الشاشة الفارغة عند تعثّر التهيئة.
 *   (شبكة الأمان الزمنية موجودة في index.html نفسها.)
 */
private fun logStage(stage: String) {
    js("if (window.__amsakiahLog) window.__amsakiahLog(stage)")
}

private fun reportFailure(message: String) {
    js("if (typeof window.__amsakiahFail === 'function') window.__amsakiahFail(message)")
}

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    logStage("module loaded")
    try {
        ComposeViewport(document.body!!) {
            App()
        }
        logStage("viewport created")
    } catch (t: Throwable) {
        val details = t.message ?: t.toString()
        logStage("startup failed: " + details)
        reportFailure(details)
    }
}
