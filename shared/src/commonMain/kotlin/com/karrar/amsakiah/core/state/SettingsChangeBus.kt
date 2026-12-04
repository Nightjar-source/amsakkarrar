package com.karrar.amsakiah.core.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * ناقل تغييرات الإعدادات داخل وحدة shared.
 *
 * يسمح لوحدة androidApp (الودجت + الإشعارات) بالتسجيل كمستمع دون أن تعتمد
 * shared على androidApp، فيتم تحديث الودجت الأربعة والإشعار الحي فور أي تغيير
 * في الإعدادات أو الموقع داخل التطبيق.
 */
object SettingsChangeBus {

    private val listeners = mutableListOf<() -> Unit>()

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

    fun addListener(listener: () -> Unit) {
        if (!listeners.contains(listener)) listeners += listener
    }

    fun removeListener(listener: () -> Unit) {
        listeners -= listener
    }

    fun notifyChanged() {
        listeners.toList().forEach { listener -> runCatching { listener() } }
    }
}
