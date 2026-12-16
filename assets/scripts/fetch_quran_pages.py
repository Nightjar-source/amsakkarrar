#!/usr/bin/env python3
"""يبني جدول صفحات المصحف (ترقيم مصحف المدينة 1..604) من Quran.com API v4.

يُنتج:
  - shared/src/commonMain/kotlin/com/karrar/amsakiah/core/quran/QuranPages.kt
      كائن QuranPages: صفحة بداية كل صفحة (بترقيم الآية العام 1..6236) + صفحة بداية كل سورة.
  - assets/quran/quran-pages.json (للتوثيق والاختبار)

يُشغَّل من جذر المستودع: python assets/scripts/fetch_quran_pages.py
"""
import json
import time
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT_KT = ROOT / "shared/src/commonMain/kotlin/com/karrar/amsakiah/core/quran/QuranPages.kt"
OUT_JSON = ROOT / "assets/quran/quran-pages.json"
API = "https://api.quran.com/api/v4/verses/by_chapter/{chapter}?fields=page_number&per_page=400"

HEADERS = {"User-Agent": "amsakiah-karar/1.3.27 (+local build script)", "Accept": "application/json"}


def fetch_chapter(ch: int) -> list:
    req = urllib.request.Request(API.format(chapter=ch), headers=HEADERS)
    with urllib.request.urlopen(req, timeout=30) as r:
        data = json.loads(r.read().decode("utf-8"))
    return data["verses"]


def main():
    verses = []
    for ch in range(1, 115):
        for attempt in range(3):
            try:
                verses.extend(fetch_chapter(ch))
                break
            except Exception as e:
                if attempt == 2:
                    raise
                time.sleep(1.5)
        if ch % 10 == 0:
            print(f"fetched chapter {ch} ({len(verses)} verses)")
        time.sleep(0.15)

    verses.sort(key=lambda v: int(v["id"]))
    assert len(verses) == 6236, f"expected 6236 verses, got {len(verses)}"
    max_page = max(int(v["page_number"]) for v in verses)
    assert max_page == 604, f"expected 604 pages, got {max_page}"

    # صفحة → أول آية عامة عليها
    page_starts = [0] * (max_page + 2)
    for v in verses:
        p = int(v["page_number"])
        aid = int(v["id"])
        if page_starts[p] == 0 or aid < page_starts[p]:
            page_starts[p] = aid
    assert all(page_starts[p] for p in range(1, max_page + 1)), "صفحة بلا بداية"
    page_starts[max_page + 1] = 6237  # نهاية وهمية

    # سورة → صفحة بدايتها وأول آية عامة فيها
    surah_start = {}
    surah_first_ayah = {}
    for v in verses:
        s, a = map(int, v["verse_key"].split(":"))
        if s not in surah_start:
            surah_start[s] = int(v["page_number"])
            surah_first_ayah[s] = int(v["id"])
    assert len(surah_start) == 114

    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(json.dumps({
        "mushaf": "Madinah (Quran.com API v4)",
        "totalPages": max_page,
        "pageStartAyah": page_starts[1:max_page + 2],
        "surahStartPage": [surah_start[s] for s in range(1, 115)],
        "surahFirstAyah": [surah_first_ayah[s] for s in range(1, 115)],
    }, ensure_ascii=False, indent=1), encoding="utf-8")

    starts = ", ".join(str(page_starts[p]) for p in range(1, max_page + 2))
    s_pages = ", ".join(str(surah_start[s]) for s in range(1, 115))
    s_ayahs = ", ".join(str(surah_first_ayah[s]) for s in range(1, 115))
    kt = f"""package com.karrar.amsakiah.core.quran

/**
 * أرقام صفحات المصحف الشريف — ترقيم مصحف المدينة النبوية المعروف (1..604).
 *
 * مولَّد آليًا من Quran.com API v4 بواسطة `assets/scripts/fetch_quran_pages.py`
 * (النسخة التوثيقية في `assets/quran/quran-pages.json`). لا تُعدّل الأرقام يدويًا.
 *
 * - [PAGE_START_AYAH]: بداية كل صفحة بترقيم الآية العام (1..6236)؛ العنصر i هو أول آية
 *   في الصفحة i+1، والعنصر الأخير 6237 يمثل نهاية المصحف.
 * - [SURAH_START_PAGE]: صفحة بداية كل سورة (1..114).
 * - [SURAH_FIRST_AYAH]: أول آية عامة في كل سورة (1..114).
 */
object QuranPages {{
    const val TOTAL_PAGES = {max_page}
    const val TOTAL_AYAHS = 6236

    private val PAGE_START_AYAH: IntArray = intArrayOf({starts})

    private val SURAH_START_PAGE: IntArray = intArrayOf({s_pages})

    private val SURAH_FIRST_AYAH: IntArray = intArrayOf({s_ayahs})

    /** رقم الصفحة (1..604) لآية عامة (1..6236). */
    fun pageForGlobalAyah(globalAyah: Int): Int {{
        val a = globalAyah.coerceIn(1, TOTAL_AYAHS)
        var lo = 0
        var hi = TOTAL_PAGES - 1
        while (lo < hi) {{
            val mid = (lo + hi + 1) / 2
            if (PAGE_START_AYAH[mid] <= a) lo = mid else hi = mid - 1
        }}
        return lo + 1
    }}

    /** رقم الصفحة لآية من سورة (1..114) برقم آية (1..286). */
    fun pageFor(surah: Int, ayah: Int): Int {{
        val s = surah.coerceIn(1, 114)
        val global = SURAH_FIRST_AYAH[s - 1] + ayah.coerceAtLeast(1) - 1
        return pageForGlobalAyah(global)
    }}

    /** صفحة بداية السورة. */
    fun surahStartPage(surah: Int): Int = SURAH_START_PAGE[surah.coerceIn(1, 114) - 1]

    /** أول آية عامة في السورة. */
    fun surahFirstAyah(surah: Int): Int = SURAH_FIRST_AYAH[surah.coerceIn(1, 114) - 1]

    /** آخر آية عامة في السورة (ضمن المقطع [first, last]). */
    fun surahLastAyah(surah: Int): Int {{
        val s = surah.coerceIn(1, 114)
        return if (s == 114) TOTAL_AYAHS else SURAH_FIRST_AYAH[s] - 1
    }}

    /** آخر صفحة تقع ضمنها السورة. */
    fun surahEndPage(surah: Int): Int = pageForGlobalAyah(surahLastAyah(surah))

    /** هل الآية العامة أول آية في صفحة جديدة؟ */
    fun startsPage(globalAyah: Int): Boolean {{
        val p = pageForGlobalAyah(globalAyah)
        return PAGE_START_AYAH[p - 1] == globalAyah
    }}
}}
"""
    OUT_KT.parent.mkdir(parents=True, exist_ok=True)
    OUT_KT.write_text(kt, encoding="utf-8")
    print(f"wrote {OUT_KT.relative_to(ROOT)} and {OUT_JSON.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
