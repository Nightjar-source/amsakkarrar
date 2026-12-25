package com.karrar.amsakiah.ui.state

import androidx.compose.runtime.mutableStateOf

/**
 * طلبات فتح المسارات القادمة من خارج الواجهة (مثل إشعار/ودجت يفتح شاشة معينة).
 * تعيش حالة Compose هنا في طبقة الواجهة كي تبقى `core/state/SettingsChangeBus` بلا Compose.
 */
object AppNavigationRequests {

    private val _pendingOpenRoute = mutableStateOf<String?>(null)

    val pendingOpenRoute: String? get() = _pendingOpenRoute.value

    fun setPendingOpenRoute(route: String?) {
        _pendingOpenRoute.value = route
    }

    fun consumePendingOpenRoute(): String? {
        val current = _pendingOpenRoute.value
        _pendingOpenRoute.value = null
        return current
    }
}
