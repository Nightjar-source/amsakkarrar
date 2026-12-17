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

fun weatherDescription(code: Int): Pair<String, String> = run {
    val known = code == 0 || code in 1..3 || code in 45..48 || code in 51..67 ||
        code in 71..77 || code in 80..86 || code in 87..99
    if (!known) "غير معروف" to "🌡️"
    else com.karrar.amsakiah.ui.sky.WeatherVisuals.label(code) to
        com.karrar.amsakiah.ui.sky.WeatherVisuals.emoji(code)
}
