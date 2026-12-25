package com.karrar.amsakiah.core.platform

actual inline fun <R> platformSync(lock: Any, block: () -> R): R = block()
