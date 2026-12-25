package com.karrar.amsakiah.core.platform

/**
 * قفل متوافق مع كل المنصات (بما فيها WasmJS) لحماية الخرائط المؤقتة في الذاكرة.
 * يعيش في النواة (`core`) كي لا تستورد `core` شيئًا من طبقة الواجهة (`ui`).
 */
expect inline fun <R> platformSync(lock: Any, block: () -> R): R
