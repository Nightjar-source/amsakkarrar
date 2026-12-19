package com.karrar.amsakiah.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import platform.Foundation.currentLocale

actual fun platformDialogProperties(
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean
): DialogProperties = DialogProperties(
    usePlatformDefaultWidth = false,
    dismissOnBackPress = dismissOnBackPress,
    dismissOnClickOutside = dismissOnClickOutside
)

actual fun Modifier.platformImeNestedScroll(): Modifier = this

actual inline fun <R> platformSync(lock: Any, block: () -> R): R = block()

actual fun systemPrefersEasternDigits(): Boolean {
    val formatter = platform.Foundation.NSNumberFormatter()
    formatter.locale = platform.Foundation.NSLocale.currentLocale
    return formatter.stringFromNumber(platform.Foundation.NSNumber(0))?.firstOrNull() == '\u0660'
}
