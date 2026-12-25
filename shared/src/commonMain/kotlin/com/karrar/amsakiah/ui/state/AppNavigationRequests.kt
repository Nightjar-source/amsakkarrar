package com.karrar.amsakiah.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * طلبات فتح المسارات القادمة من خارج الواجهة (مثل إشعار/ودجت يفتح شاشة معينة).
 * تعيش حالة Compose هنا في طبقة الواجهة كي تبقى `core/state/SettingsChangeBus` بلا Compose.
 */
object AppNavigationRequests {

    var pendingOpenRoute: String? by mutableStateOf(null)
        private set

    fun setPendingOpenRoute(route: String?) {
        pendingOpenRoute = route
    }

    fun consumePendingOpenRoute(): String? {
        val current = pendingOpenRoute
        pendingOpenRoute = null
        return current
    }
}
