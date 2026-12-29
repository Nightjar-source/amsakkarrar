package com.karrar.amsakiah.core.settings

import kotlinx.serialization.json.Json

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

private val persistedSettingsJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
}

/** قراءة الإعدادات المحفوظة من أي شاشة/نشاط خارج شجرة الحالة (مثل إعداد ودجت أندرويد). */
fun readPersistedSettings(): AppSettings = runCatching {
    val raw = SettingsStorage.read() ?: return@runCatching null
    persistedSettingsJson.decodeFromString<AppSettings>(raw)
}.getOrNull() ?: AppSettings()
