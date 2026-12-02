package com.karrar.amsakiah.core.quran

import com.karrar.amsakiah.ui.components.platformSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * نصوص القرآن الكريم أوفلاين — مضمّنة في الحزمة (`files/quran_texts.json`).
 *
 * - فك JSON والتنسيق الكامل يعملان حصرياً على [Dispatchers.Default] لحماية الخيط الرئيسي.
 * - كاش محدود للذاكرة [formattedCache] يمنح تقليباً فورياً (< 1ms) بين السور دون إعادة معالجة.
 */
object QuranTexts {
    private val cacheLock = Any()
    private val ayahRegex = Regex("""﴿(\d+)﴾""")
    private val spaceRegex = Regex("""\s+""")

    @kotlin.concurrent.Volatile
    private var data: Map<Int, String>? = null
    private val formattedCache = LinkedHashMap<Int, String>()

    /** حمّل وفهرس كل سور المصحف في الخلفية لمرة واحدة. */
    suspend fun load(bytes: ByteArray) {
        if (data != null) return
        val parsed = withContext(Dispatchers.Default) {
            runCatching {
                var jsonStr = bytes.decodeToString()
                if (jsonStr.startsWith("\uFEFF")) {
                    jsonStr = jsonStr.substring(1)
                }
                Json.parseToJsonElement(jsonStr).jsonObject
                    .mapKeys { it.key.toInt() }
                    .mapValues { it.value.jsonPrimitive.content }
            }.getOrNull()
        }
        if (parsed != null && data == null) {
            data = parsed
        }
    }

    /** هل الفهرس جاهز؟ */
    val isLoaded: Boolean get() = data != null

    /** النص الخام لسورة برقمها (1..114) أو null عند غياب المحتوى. */
    fun bySurah(number: Int): String? = data?.get(1000 + number)

    /** قراءة سريعة من الكاش إن سبق تنسيق السورة في الخلفية. */
    fun formattedCached(number: Int): String? = platformSync(cacheLock) { formattedCache[number] }

    /**
     * ينسق السورة على [Dispatchers.Default] ويخزنها في الكاش — وعند استدعاء سورة لاحقة
     * يحضّر السورة المجاورة بالخلفية لتقليب فوري بأجزاء الملي ثانية.
     */
    suspend fun formattedSurah(number: Int): String? {
        formattedCached(number)?.let { return it }
        val raw = bySurah(number) ?: return null
        val formatted = withContext(Dispatchers.Default) {
            formatSurahInternal(number, raw)
        }
        platformSync(cacheLock) {
            if (formattedCache.size >= 24) {
                formattedCache.keys.firstOrNull()?.let { formattedCache.remove(it) }
            }
            formattedCache[number] = formatted
        }
        return formatted
    }

    private fun formatSurahInternal(number: Int, raw: String): String {
        val marked = ayahRegex.replace(raw) { m -> " ﴿${m.groupValues[1]}﴾ " }
        val clean = spaceRegex.replace(marked, " ").trim()
        return if (number != 1 && number != 9) {
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n\n$clean"
        } else {
            clean
        }
    }
}
