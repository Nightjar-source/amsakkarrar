package com.karrar.amsakiah.core.jinan

object JinanNormalizer {

    private val sectionHeaderPattern = Regex(
        """(الفصل\s+(الأول|الثاني|الثالث|الرابع|الخامس|السادس|السابع|الثامن|التاسع|العاشر|الحادي|الثاني\s+عشر|الثالث\s+عشر|الرابع\s+عشر|الخامس\s+عشر|\d+))"""
            + """|(القسم\s+(الأول|الثاني|الثالث|الرابع|الخامس|\d+))"""
            + """|(المطلب\s+(الأول|الثاني|الثالث|\d+))"""
            + """|(الليلة\s+(الأولى|الثانية|الثالثة|الرابعة|الخامسة|السادسة|السابعة|الثامنة|التاسعة|العاشرة|\d+))"""
            + """|(اليوم\s+(الأول|الثاني|الثالث|الرابع|الخامس|\d+))"""
            + """|(الباب\s+(الأول|الثاني|الثالث|الرابع|الخامس|\d+))"""
            + """|^(أقول\s*:?)"""
            + """|^(تنبيه\s*:?)"""
            + """|^(واعلم\s*)"""
            + """|^(اعلم\s*)"""
            + """|^(فائدة\s*:?)"""
            + """|^(تتمة\s*:?)""",
        RegexOption.MULTILINE
    )

    private val arabicFootnotePattern = Regex(
        """[\(（]\d+[\)）]\s*""",
    )

    private val footnoteDividerPattern = Regex(
        """_{3,}""",
    )

    private val numberingPrefixPattern = Regex(
        """^[\d\u06F0-\u06F9]+[-\s.ـ—]+""",
    )

    // كلمات التقديس والتحيات (كل الصيغ من موقع السراج: (صلى الله عليه وآله)، (عليه السلام)، (عليهم السلام)،
    // (عجل الله فرجه)، (سلام الله عليه)، (رضي الله عنه)، (قدس سره)، إلخ) — تُعاد لنفس السطر دائماً.
    private val inlineHonorificLinePattern = Regex(
        """([^\n]*?)[ \t\u064B-\u065F]*\n+[ \t]*[:َُِ]*([\(（]\s*(?:(?:صلى|صلّى|صلوات|صلوت)\s+الله[^\n)）]{1,50}|علي(?:ه|ها|هما|هم)\s+(?:ال|الصلاة\s+و)?سلام[^\n)）]{0,30}|سلام\s+الله[^\n)）]{0,40}|عجل\s+الله[^\n)）]{0,40}|عجّل\s+الله[^\n)）]{0,40}|رضي\s+الله[^\n)）]{0,30}|رضوان\s+الله[^\n)）]{0,30}|رحم(?:ه|هم|ها)\s+الله[^\n)）]{0,25}|قدّ?س\s+(?:سره|الله[^\n)）]{0,30})|نور\s+الله[^\n)）]{0,25}|أعلى\s+الله[^\n)）]{0,25}|دام\s+ظله[^\n)）]{0,20}|روحي\s+فداه|أرواحنا\s+فداه|عز\s+وجل|جل\s+جلاله|تبارك\s+وتعالى|سبحانه\s+وتعالى|قدس|عج|ص|ع|س|رض)\s*[\)）][.:،؛»]*|(?:و?علي(?:ه|ها|هما|هم)\s+(?:ال|الصلاة\s+و)?سلام|صلى\s+الله\s+عليه(?:\s+وآله(?:\s+وسلم)?)?|عجّل?\s+الله(?:\s+تعالى)?\s+فرجه(?:\s+الشريف)?|صلوات\s+الله\s+وسلامه\s+عليه[^\n]{0,20}|رضي\s+الله\s+عنهم?)[.:،؛»\s]*)[ \t]*(?:\n+[ \t]*([^\n]*))?"""
    )

    fun normalize(text: String): String {
        if (text.isBlank()) return text

        var result = text

        result = joinInlineHonorifics(result)

        result = ensureNewlineBeforeSectionHeaders(result)

        result = ensureNewlineBeforeArabicNumberedSections(result)

        result = ensureNewlineBeforeFootnoteDividers(result)

        result = ensureNewlineBeforePrefixNumberedItems(result)

        result = collapseExcessiveNewlines(result)

        return result.trim()
    }

    private fun joinInlineHonorifics(text: String): String {
        var current = text
        // قد تتجاور عدة عبارات تقديس متتابعة — نكرر التمرير حتى يستقر النص تماماً.
        repeat(4) {
            val updated = inlineHonorificLinePattern.replace(current) { match ->
                val before = match.groupValues[1].trimEnd()
                val honorific = match.groupValues[2].trim()
                val after = match.groupValues[3].trimStart()
                val head = if (before.isEmpty()) honorific else "$before $honorific"
                when {
                    after.isEmpty() -> head
                    after[0] in listOf(':', '.', '،', '؛', '»', '!', '؟') -> "$head$after"
                    else -> "$head $after"
                }
            }
            if (updated == current) return updated
            current = updated
        }
        return current
    }

    private fun ensureNewlineBeforeSectionHeaders(text: String): String {
        return sectionHeaderPattern.replace(text) { match ->
            val prefix = if (match.value.startsWith("أقول") ||
                match.value.startsWith("تنبيه") ||
                match.value.startsWith("واعلم") ||
                match.value.startsWith("اعلم") ||
                match.value.startsWith("فائدة") ||
                match.value.startsWith("تتمة")
            ) "\n\n" else "\n\n"
            "$prefix${match.value}"
        }
    }

    private fun ensureNewlineBeforeArabicNumberedSections(text: String): String {
        return text.replace(Regex("""([.،!؟])\s*(\d+\s*[-\s.ـ—]+\s*)""")) { match ->
            "${match.groupValues[1]}\n${match.groupValues[2]}"
        }
    }

    private fun ensureNewlineBeforeFootnoteDividers(text: String): String {
        return text.replace(footnoteDividerPattern) { "\n${it.value}" }
    }

    private fun ensureNewlineBeforePrefixNumberedItems(text: String): String {
        return text.replace(Regex("""([.،!؟])\s*(الأول\s*:|الثاني\s*:|الثالث\s*:|الرابع\s*:|الخامس\s*:|السادس\s*:|السابع\s*:|الثامن\s*:|التاسع\s*:|العاشر\s*:)""")) { match ->
            "${match.groupValues[1]}\n${match.groupValues[2]}"
        }
    }

    private fun collapseExcessiveNewlines(text: String): String {
        return text.replace(Regex("""\n{3,}"""), "\n\n")
    }

    private val persianDigits = mapOf(
        '\u06F0' to '0', '\u06F1' to '1', '\u06F2' to '2', '\u06F3' to '3',
        '\u06F4' to '4', '\u06F5' to '5', '\u06F6' to '6', '\u06F7' to '7',
        '\u06F8' to '8', '\u06F9' to '9'
    )

    fun toAsciiDigits(text: String): String {
        return text.map { persianDigits[it] ?: it }.joinToString("")
    }

    fun splitIntoParagraphs(text: String): List<String> {
        val normalized = normalize(text)
        return normalized.split(Regex("""\n\n+""")).map { it.trim() }.filter { it.isNotBlank() }
    }
}
