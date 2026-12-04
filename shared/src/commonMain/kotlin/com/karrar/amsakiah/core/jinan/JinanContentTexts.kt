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
 * مستودع نصوص «مفاتيح الجنان» — محسّن لصفر ثقل واستهلاك رام منخفض:
 * - يفك JSON مرة واحدة على [Dispatchers.Default] دون مضاعفة النصوص في الذاكرة.
 * - التطبيع يجري عند الطلب فقط مع كاش LRU صغير (8 عناصر)، فلا يحتجز عشرات الميغابايت عند الإقلاع.
 */
object JinanContentTexts {
    private val lock = Any()
    @kotlin.concurrent.Volatile
    private var data: Map<Int, String>? = null
    private val processedCache = LinkedHashMap<Int, String>()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    suspend fun load(bytes: ByteArray) {
        if (data != null) return
        val mapData = withContext(Dispatchers.Default) {
            runCatching {
                var jsonStr = bytes.decodeToString()
                if (jsonStr.startsWith("\uFEFF")) {
                    jsonStr = jsonStr.substring(1)
                }
                val json = Json.parseToJsonElement(jsonStr).jsonObject
                json.mapKeys { it.key.toInt() }.mapValues { it.value.jsonPrimitive.content }
            }.getOrNull()
        }
        if (mapData != null) {
            platformSync(lock) {
                if (data == null) data = mapData
            }
        } else {
            platformSync(lock) {
                if (data == null) data = emptyMap()
            }
        }
        _isLoaded.value = true
    }

    fun getContent(id: Int): String {
        val fromData = platformSync(lock) { data?.get(id) }
        if (!fromData.isNullOrBlank()) return fromData
        val embedded = JinanContentData.findItemById(id)?.arabicText
        if (!embedded.isNullOrBlank()) return embedded
        if (id in 901..1014) {
            val surahNum = id - 900
            com.karrar.amsakiah.core.quran.QuranTexts.formattedCached(surahNum)?.let { return it }
            val raw = com.karrar.amsakiah.core.quran.QuranTexts.bySurah(surahNum)
            if (!raw.isNullOrBlank()) {
                return com.karrar.amsakiah.core.quran.QuranTexts.formatSurah(surahNum, raw)
            }
        }
        return ""
    }

    fun getProcessed(id: Int): String {
        platformSync(lock) { processedCache[id] }?.let { return it }
        val raw = getContent(id)
        if (raw.isBlank()) return ""
        val normalized = if (id in 901..1014 || id in 1001..1114) raw else JinanNormalizer.normalize(raw)
        platformSync(lock) {
            if (processedCache.size >= 8) {
                processedCache.keys.firstOrNull()?.let { processedCache.remove(it) }
            }
            processedCache[id] = normalized
        }
        return normalized
    }

    suspend fun getProcessedAsync(id: Int): String {
        platformSync(lock) { processedCache[id] }?.let { return it }
        return withContext(Dispatchers.Default) {
            getProcessed(id)
        }
    }

    fun getAllEntries(): Map<Int, String> = platformSync(lock) { data?.toMap().orEmpty() }
}
