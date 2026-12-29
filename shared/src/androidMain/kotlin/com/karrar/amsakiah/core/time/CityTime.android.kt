package com.karrar.amsakiah.core.time

// على أندرويد (JVM) تتوفر قاعدة IANA الكاملة عبر TimeZone.of، فلا حاجة لجسر منصّة.
actual fun platformZoneOffsetSeconds(timeZoneId: String, epochMillis: Long): Int? = null
