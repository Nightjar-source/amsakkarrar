package com.karrar.amsakiah.core.settings

/**
 * تخزين نصي بسيط (JSON) — SharedPreferences على أندرويد و NSUserDefaults على iOS.
 */
expect object SettingsStorage {
    fun read(): String?
    fun write(value: String)
    fun writeWeather(summary: String, code: Int)
    /** آخر رمز طقس محفوظ (WMO) لعرض حالته في شاشة البداية، أو null إن لم يتوفر. */
    fun readWeatherCode(): Int?
}
