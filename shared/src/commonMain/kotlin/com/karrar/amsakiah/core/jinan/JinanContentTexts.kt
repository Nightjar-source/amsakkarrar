package com.karrar.amsakiah.core.jinan

import com.karrar.amsakiah.ui.components.platformSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * مستودع نصوص «مفاتيح الجنان»:
 * كل فك JSON والتطبيع النصي يعملان على [Dispatchers.Default] مع قفل متوافق متعدد المنصات
 * لعدم حجز الخيط الرئيسي أثناء التصفح السريع.
 */
object JinanContentTexts {
    private val lock = Any()
    @kotlin.concurrent.Volatile
    private var data: Map<Int, String>? = null
    private val processed = mutableMapOf<Int, String>()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    suspend fun load(bytes: ByteArray) {
        if (data != null) return
        val result = withContext(Dispatchers.Default) {
            runCatching {
                var jsonStr = bytes.decodeToString()
                if (jsonStr.startsWith("\uFEFF")) {
                    jsonStr = jsonStr.substring(1)
                }
                val json = Json.parseToJsonElement(jsonStr).jsonObject
                val mapData = json.mapKeys { it.key.toInt() }.mapValues { it.value.jsonPrimitive.content }
                val normalized = HashMap<Int, String>(mapData.size)
                for ((id, text) in mapData) {
                    if (text.isNotBlank()) {
                        normalized[id] = JinanNormalizer.normalize(text)
                    }
                }
                mapData to normalized
            }.getOrNull()
        }
        if (result != null) {
            platformSync(lock) {
                data = result.first
                processed.clear()
                processed.putAll(result.second)
            }
            _isLoaded.value = true
        } else {
            platformSync(lock) {
                if (data == null) data = emptyMap()
            }
            _isLoaded.value = true
        }
    }

    fun getContent(id: Int): String {
        val fromData = platformSync(lock) { data?.get(id) }
        if (!fromData.isNullOrBlank()) return fromData
        val embedded = JinanContentData.findItemById(id)?.arabicText
        if (!embedded.isNullOrBlank()) return embedded
        if (id in 901..1014) {
            val surahNum = id - 900
            val raw = com.karrar.amsakiah.core.quran.QuranTexts.bySurah(surahNum)
            if (!raw.isNullOrBlank()) return raw
        }
        return ""
    }

    fun getProcessed(id: Int): String =
        platformSync(lock) { processed[id] } ?: getContent(id)

    fun getAllEntries(): Map<Int, String> = platformSync(lock) { processed.toMap() }
}
