package com.karrar.amsakiah.core.weather

data class WeatherInfo(
    val temperatureC: Int,
    val code: Int,
    val description: String,
    val icon: String
)

/**
 * طقس اختياري عبر الإنترنت — لا يعمل إلا عند توفر الشبكة، ولا يؤثر على المواقيت.
 */
expect suspend fun fetchWeather(lat: Double, lon: Double): WeatherInfo?

/**
 * وصف وأيقونة احتياطيان من رمز WMO — مطابقان لقواعد `WeatherRules`/`WeatherVisuals`
 * (نهارًا) لكن داخل النواة بلا أي استيراد من طبقة الواجهة.
 */
fun weatherDescription(code: Int): Pair<String, String> = when (code) {
    0 -> "سماء صافية" to "☀️"
    1, 2 -> "غائم جزئياً" to "🌤️"
    3 -> "غائم كلياً" to "☁️"
    in 4..44 -> unknownWeather()
    45, 48 -> "ضباب" to "🌫️"
    46, 47 -> "سماء صافية" to "☀️"
    in 51..57 -> "رذاذ مطر" to "🌦️"
    in 58..67 -> "ممطر" to "🌧️"
    in 71..77, 85, 86 -> "ثلوج" to "🌨️"
    in 80..82 -> "زخات مطر غزيرة" to "🌧️"
    in 83..84 -> "ممطر" to "🌧️"
    in 87..90 -> "ثلوج" to "🌨️"
    in 91..94 -> "زخات مطر غزيرة" to "🌧️"
    95, 97, 98 -> "عاصفة رعدية" to "⛈️"
    96, 99 -> "عاصفة برد" to "🌨️"
    else -> unknownWeather()
}

private fun unknownWeather(): Pair<String, String> = "غير معروف" to "🌡️"
