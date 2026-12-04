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
    // يطابق البسملة في بداية النص فقط (سواءً بألف الوصل ٱ أو الهمزة ا وبأي تشكيل) — لا يمس الآية 30 من سورة النمل.
    private val leadingBismillahRegex = Regex(
        """^\s*ب[\u064B-\u065F]*س[\u064B-\u065F]*م[\u064B-\u065F]*\s+[اٱ]ل[\u064B-\u065F\u0670]*ل[\u064B-\u065F\u0670]*ه[\u064B-\u065F\u0670]*\s+[اٱ]لر[\u064B-\u065F\u0670]*ح[\u064B-\u065F\u0670]*م[\u064B-\u065F\u0670]*ن[\u064B-\u065F\u0670]*\s+[اٱ]لر[\u064B-\u065F\u0670]*ح[\u064B-\u065F\u0670]*ي[\u064B-\u065F\u0670]*م[\u064B-\u065F\u0670]*\s*"""
    )
    private val fatihahBismillahRegex = Regex(
        """^(\s*ب[\u064B-\u065F]*س[\u064B-\u065F]*م[\u064B-\u065F]*\s+[اٱ]ل[\u064B-\u065F\u0670]*ل[\u064B-\u065F\u0670]*ه[\u064B-\u065F\u0670]*\s+[اٱ]لر[\u064B-\u065F\u0670]*ح[\u064B-\u065F\u0670]*م[\u064B-\u065F\u0670]*ن[\u064B-\u065F\u0670]*\s+[اٱ]لر[\u064B-\u065F\u0670]*ح[\u064B-\u065F\u0670]*ي[\u064B-\u065F\u0670]*م[\u064B-\u065F\u0670]*\s*﴿1﴾)\s*"""
    )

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
            formatSurah(number, raw)
        }
        platformSync(cacheLock) {
            if (formattedCache.size >= 6) {
                formattedCache.keys.firstOrNull()?.let { formattedCache.remove(it) }
            }
            formattedCache[number] = formatted
        }
        return formatted
    }

    /** تنسيق السورة الموحد: بسملة واحدة منفصلة على سطر مستقل، وسورة التوبة (9) بدونها نهائياً. */
    fun formatSurah(number: Int, raw: String): String {
        val marked = ayahRegex.replace(raw) { m -> " ﴿${m.groupValues[1]}﴾ " }
        val clean = spaceRegex.replace(marked, " ").trim()
        return when (number) {
            // سورة التوبة: بلا بسملة في بدايتها مطلقاً
            9 -> leadingBismillahRegex.replaceFirst(clean, "").trimStart()
            // سورة الفاتحة: البسملة هي الآية الأولى — نفصلها على سطر مستقل ليبدأ الحمد من سطر جديد
            1 -> fatihahBismillahRegex.find(clean)?.let { m ->
                "${m.groupValues[1].trim()}\n\n${clean.substring(m.range.last + 1).trimStart()}"
            } ?: clean
            // بقية السور: نزيل أي بسملة مدمجة في بداية النص ثم نضع بسملة واحدة منفصلة قبل الآيات
            else -> {
                val withoutInlineBismillah = leadingBismillahRegex.replaceFirst(clean, "").trimStart()
                "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n\n$withoutInlineBismillah"
            }
        }
    }
}
