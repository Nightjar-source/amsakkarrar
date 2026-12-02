package com.karrar.amsakiah.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties

/**
 * خصائص الحوار المتعددة المنصات (تُفعّل `decorFitsSystemWindows = false` على أندرويد فقط).
 */
expect fun platformDialogProperties(
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean
): DialogProperties

/**
 * تمرير متداخل مع لوحة المفاتيح على أندرويد (imeNestedScroll)، ولا يؤثر على بقية المنصات.
 */
expect fun Modifier.platformImeNestedScroll(): Modifier

/**
 * قفل متوافق مع كل المنصات (بما فيها WasmJS) لحماية الخرائط المؤقتة في الذاكرة.
 */
expect inline fun <R> platformSync(lock: Any, block: () -> R): R

/**
 * يتحقق مما إذا كانت لغة/إعدادات أرقام النظام الأصلية تستخدم الأرقام العربية الشرقية (٠١٢٣…).
 */
expect fun systemPrefersEasternDigits(): Boolean

private val READER_EASTERN_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

/** تنسيق الأرقام (كأرقام الصفحات) حسب تفضيل أرقام النظام الأصلية (عربي شرقي أو غربي). */
fun formatReaderNumber(number: Int, eastern: Boolean = systemPrefersEasternDigits()): String {
    val raw = number.toString()
    if (!eastern) return raw
    return buildString(raw.length) {
        for (ch in raw) {
            append(if (ch in '0'..'9') READER_EASTERN_DIGITS[ch - '0'] else ch)
        }
    }
}
