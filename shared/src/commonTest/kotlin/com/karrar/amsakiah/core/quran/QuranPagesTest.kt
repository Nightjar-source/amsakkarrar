package com.karrar.amsakiah.core.quran

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * يثبّت أن أرقام صفحات القرآن تطابق ترقيم مصحف المدينة المعروف (1..604)
 * وليست تخمينية — مصدرها Quran.com API v4 عبر assets/scripts/fetch_quran_pages.py.
 */
class QuranPagesTest {

    @Test
    fun totals_matchMadinahMushaf() {
        assertEquals(604, QuranPages.TOTAL_PAGES)
        assertEquals(6236, QuranPages.TOTAL_AYAHS)
    }

    @Test
    fun knownSurahStartPages() {
        assertEquals(1, QuranPages.surahStartPage(1))     // الفاتحة
        assertEquals(2, QuranPages.surahStartPage(2))     // البقرة
        assertEquals(50, QuranPages.surahStartPage(3))    // آل عمران
        assertEquals(293, QuranPages.surahStartPage(18))  // الكهف
        assertEquals(440, QuranPages.surahStartPage(36))  // يس
        assertEquals(562, QuranPages.surahStartPage(67))  // الملك
        assertEquals(604, QuranPages.surahStartPage(112)) // الإخلاص
        assertEquals(604, QuranPages.surahStartPage(114)) // الناس
    }

    @Test
    fun knownAyahPages() {
        assertEquals(42, QuranPages.pageFor(2, 255))      // آية الكرسي — صفحة 42
        assertEquals(1, QuranPages.pageFor(1, 1))         // الفاتحة كلها صفحة 1
        assertEquals(1, QuranPages.pageFor(1, 7))
        assertEquals(49, QuranPages.pageFor(2, 286))      // خاتمة البقرة
        assertEquals(604, QuranPages.pageFor(114, 6))     // خاتمة الناس
        assertEquals(1, QuranPages.pageForGlobalAyah(1))
        assertEquals(604, QuranPages.pageForGlobalAyah(6236))
    }

    @Test
    fun surahPagesAreMonotonicAndInRange() {
        var prevStart = 0
        for (surah in 1..114) {
            val start = QuranPages.surahStartPage(surah)
            assertTrue(start in 1..604, "سورة $surah صفحة بدايتها خارج النطاق: $start")
            assertTrue(start >= prevStart, "صفحات بدايات السور يجب أن تكون غير تنازلية")
            val end = QuranPages.surahEndPage(surah)
            assertTrue(end >= start && end <= 604, "سورة $surah نهاية صفحتها غير صالحة: $end")
            prevStart = start
        }
        // كل السور تنتهي عند آخر آية قبل بداية السورة التالية (بلا فجوات)
        assertEquals(6236, QuranPages.surahLastAyah(114))
        assertEquals(QuranPages.surahStartPage(2), QuranPages.pageForGlobalAyah(QuranPages.surahLastAyah(1) + 1))
    }
}
