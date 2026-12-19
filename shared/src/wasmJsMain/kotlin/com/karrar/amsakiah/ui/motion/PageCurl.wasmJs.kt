package com.karrar.amsakiah.ui.motion

import androidx.compose.ui.Modifier

/** الويب (Wasm/JS): منظور graphicsLayer الكلاسيكي (لا AGSL خارج أندرويد). */
actual fun Modifier.pageCurl(progress: () -> Float): Modifier = legacyPageCurl(progress)
