package com.karrar.amsakiah.core.jinan

import com.karrar.amsakiah.core.astronomy.HijriDate
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * اختبار عبور «أعمال اليوم ↔ مفاتيح الجنان»: كل عمل موقوتٍ في الجنان يظهر في يومه
 * الهجري فقط ولا يتسرب إلى غيره. جميع العناوين المستخدمة هنا عناوين حقيقية من
 * ملف «مفاتيح الجنان» المدمج في التطبيق.
 */
class DailyDeedsMatchTest {

    private fun hijri(month: Int, day: Int) =
        HijriDate(day = day, monthName = "", year = 1448, monthNum = month)

    // أي يوم أربعاء عشوائي — اليوم غير معتمد في المطابقة الهجرية، ولا المطابقة يومية الأسبوع.
    private val anyDate = LocalDate(2026, 11, 11)

    private fun titlesOn(month: Int, day: Int) =
        dailyDeeds(anyDate, hijri(month, day)).map { it.item.title }

    @Test
    fun `الليلة الأولى واليوم الأول من رجب يظهران فقط في 1 رجب`() {
        val first = titlesOn(7, 1)
        assertTrue(first.any { it.contains("اليوم الأول من رجب") }, "غاب «اليوم الأول من رجب» في يومه")
        assertTrue(first.any { it.contains("الليلة الأولى من رجب") }, "غاب «الليلة الأولى من رجب» في يومه")

        val thirteenth = titlesOn(7, 13)
        assertFalse(thirteenth.contains("اليوم الأول من رجب"), "«اليوم الأول من رجب» تسرب إلى 13 رجب")
        assertFalse(thirteenth.contains("الليلة الأولى من رجب"), "«الليلة الأولى من رجب» تسرب إلى 13 رجب")
    }

    @Test
    fun `الثالث عشر والنصف من رجب بالضبط في أيامهما`() {
        val thirteenth = titlesOn(7, 13)
        assertTrue(thirteenth.any { it.contains("الليلة الثالثة عشرة من رجب") })
        assertTrue(thirteenth.any { it.contains("اليوم الثالث عشر من رجب") })

        val half = titlesOn(7, 15)
        assertTrue(half.any { it.contains("ليلة النصف من رجب") })
        assertTrue(half.any { it.contains("يوم النصف من رجب") })
    }

    @Test
    fun `السّابع والعشرون من رجب — المبعث — يظهر فقط في 27 رجب`() {
        val twentySeventh = titlesOn(7, 27)
        assertTrue(twentySeventh.any { it.contains("الليلة السابعة والعشرون من رجب") })
        assertTrue(twentySeventh.any { it.contains("اليوم السابع والعشرون من رجب") })

        val twentySixth = titlesOn(7, 26)
        assertFalse(twentySixth.any { it.contains("المبعث") }, "«المبعث» تسرب إلى 26 رجب")
    }

    @Test
    fun `الليلة الخامسة عشرة بلا اسم شهر تظهر في شهرها فقط (سياق القسم)`() {
        // العنوان الحقيقي «الليلة الخامسة عشرة» داخل قسم «أعمال شهر ذي القعدة»
        // في «مفاتيح الجنان» — تُنسب إليه بسياق القسم، ولا تتسرب إلى شعبان/رمضان/رجب.
        assertTrue(
            titlesOn(11, 15).any { it.contains("الليلة الخامسة عشرة") },
            "غاب «الليلة الخامسة عشرة» في ذي القعدة — يجب أن تُنسب بسياق القسم"
        )
        listOf(9, 8, 7).forEach { month ->
            assertFalse(
                titlesOn(month, 15).any { it.contains("الليلة الخامسة عشرة") },
                "«الليلة الخامسة عشرة» (قسم ذي القعدة) تسربت إلى $month/15"
            )
        }
    }

    @Test
    fun `أعمال رمضان لا تظهر في غير رمضان ولا موقعًا آخر`() {
        (1..12).filter { it != 9 }.forEach { month ->
            assertFalse(
                titlesOn(month, 15).any { it.contains("رمضان") },
                "ظهر «شهر رمضان» خارج رمضان في $month/15"
            )
        }
        val ramadanThirteenth = titlesOn(9, 13)
        assertTrue(
            ramadanThirteenth.any { it.contains("الثالثة عشرة من شهر رمضان") },
            "غاب عمل رمضان الموقوت في 13 رمضان"
        )
    }

    @Test
    fun `يوم عيد الفطر يظهر في 1 شوال فقط`() {
        val eid = titlesOn(10, 1)
        assertTrue(eid.any { it.contains("عيد الفطر") }, "غاب «اليوم الأول (يوم عيد الفطر)» في 1 شوال")
        assertFalse(titlesOn(10, 2).any { it.contains("عيد الفطر") }, "«عيد الفطر» تسرب إلى 2 شوال")
    }

    @Test
    fun `الغدير يظهر في 18 ذو الحجة فقط`() {
        assertTrue(titlesOn(12, 18).any { it.contains("الغدير") }, "غاب الغدير في 18 ذو الحجة")
        assertFalse(titlesOn(12, 17).any { it.contains("الغدير") }, "الغدير تسرب إلى 17 ذو الحجة")
        assertFalse(titlesOn(11, 18).any { it.contains("الغدير") }, "الغدير تسرب إلى 18 ذي القعدة")
    }

    @Test
    fun `أعمال عامّة شهر رمضان تظهر في كل أيام رمضان فقط`() {
        // «ما يعمّ ليالي وأيام شهر رمضان» — عمل عام للشهر: يُعرض في كل أيام رمضان فقط.
        listOf(1, 13, 27, 29).forEach { day ->
            assertTrue(
                titlesOn(9, day).any { it.contains("ما يعم") },
                "عامة رمضان غاب في $day/9"
            )
        }
        assertFalse(titlesOn(2, 15).any { it.contains("ما يعم") }, "عامة رمضان تسربت إلى صفر")
    }

    @Test
    fun `ليلة عرفة يومها التاسع من ذي الحجة فقط`() {
        assertTrue(titlesOn(12, 9).any { it.contains("عرفة") }, "غاب عرفة في 9 ذي الحجة")
        assertFalse(titlesOn(12, 10).any { it.contains("عرفة") }, "عرفة تسربت إلى الأضحى")
        assertFalse(titlesOn(1, 9).any { it.contains("عرفة") }, "عرفة تسربت إلى محرم")
    }

    @Test
    fun `أعمال ذي القعدة تظهر يومها ولا تسرّب لغيره`() {
        // «الليلة الخامسة عشرة» و«اليوم الثالث والعشرون» — بلا شهر في العنوان،
        // تحديدهما من سياق القسم («شهر ذي القعدة») فقط.
        assertTrue(titlesOn(11, 15).any { it.contains("الليلة الخامسة عشرة") })
        assertTrue(titlesOn(11, 23).any { it.contains("اليوم الثالث والعشرون") })
        assertFalse(titlesOn(6, 15).any { it.contains("الليلة الخامسة عشرة") })
        assertFalse(titlesOn(6, 23).any { it.contains("اليوم الثالث والعشرون") })
    }

    @Test
    fun `اليوم الأخير من الشهر يظهر في نهاية الشهر لا في بدايته`() {
        // العنوان حقيقي: «اليوم الأخير من شهر رجب» — يطابق نهائي الشهر سواء كان 29 أو 30 يومًا.
        assertTrue(titlesOn(7, 30).any { it.contains("اليوم الأخير من شهر رجب") })
        assertTrue(titlesOn(7, 29).any { it.contains("اليوم الأخير من شهر رجب") })
        assertFalse(titlesOn(7, 5).any { it.contains("اليوم الأخير من شهر رجب") })
    }

    @Test
    fun `اليوم بلا شهر لا يمكن أن يطابق أعمالًا باسم شهر آخر`() {
        // «اليوم الأول من شهر ذي الحجة» — 12/1 فقط، ولو كنا في 1 من أي شهر آخر.
        assertTrue(titlesOn(12, 1).any { it.contains("ذي الحجة") })
        (1..11).forEach { month ->
            assertFalse(titlesOn(month, 1).any { it.contains("ذي الحجة") }, "ذي الحجة تسرب إلى $month/1")
        }
    }

    // ── العبارات الترتيبية: لا تُختزل الأعداد المركبة إلى مفردها ────────────────

    @Test
    fun `الخامس والعشرون ليس الخامس والثاني عشر ليس الثاني`() {
        // الأكثر خطرًا: "الخامس والعشرون" كان يُحسب 25 و5 معًا؛ و"الثاني عشر" 12 و2.
        assertEquals(setOf(7 to 25), impliedHijriDates("اليوم الخامس والعشرون من شهر رجب", null))
        assertEquals(setOf(7 to 25), impliedHijriDates("الليلة الخامسة والعشرين من رجب", null))
        assertEquals(setOf(7 to 12), impliedHijriDates("اليوم الثاني عشر من رجب", null))
        assertEquals(setOf(7 to 12), impliedHijriDates("الليلة الثانية عشرة من رجب", null))
        assertEquals(setOf(7 to 15), impliedHijriDates("اليوم الخامس عشر من رجب", null))
        assertEquals(setOf(7 to 15), impliedHijriDates("ليلة النصف من رجب", null))
    }

    @Test
    fun `المفردات والأرقام الهندية والأخير تُطابق صحيحًا`() {
        assertEquals(setOf(7 to 5), impliedHijriDates("اليوم الخامس من رجب", null))
        assertEquals(setOf(7 to 10), impliedHijriDates("اليوم العاشر من رجب", null))
        assertEquals(setOf(7 to 21), impliedHijriDates("اليوم الحادي والعشرين من رجب", null))
        assertEquals(setOf(7 to 23), impliedHijriDates("اليوم الثالث والعشرون من رجب", null))
        assertEquals(setOf(7 to 25), impliedHijriDates("اليوم ٢٥ من رجب", null))
        assertEquals(setOf(7 to 99), impliedHijriDates("اليوم الأخير من شهر رجب", null))
        assertEquals(setOf(7 to 99), impliedHijriDates("الليلة الأخيرة من رجب", null))
    }

    @Test
    fun `مسح كل عناوين مفاتيح الجنان — لا عدد مركب يُختزل إلى مفرده`() {
        // كل عنوان فيه عبارة عدد مركّب يجب أن يحتوي يومها الصحيح ولا يحتوي مفردها.
        data class Phrase(val text: String, val day: Int, val single: Int?)
        val phrases = listOf(
            Phrase("الخامس والعشرون", 25, 5), Phrase("الخامسة والعشرون", 25, 5),
            Phrase("الخامس والعشرين", 25, 5), Phrase("الخامسة والعشرين", 25, 5),
            Phrase("السادس والعشرون", 26, 6), Phrase("السابعة والعشرون", 27, 7),
            Phrase("الثامن والعشرون", 28, 8), Phrase("التاسع والعشرون", 29, 9),
            Phrase("الحادي والعشرون", 21, 1), Phrase("الحادية والعشرون", 21, 1),
            Phrase("الثاني والعشرون", 22, 2), Phrase("الثالث والعشرون", 23, 3),
            Phrase("الرابع والعشرون", 24, 4),
            Phrase("الثاني عشر", 12, 2), Phrase("الثانية عشر", 12, 2),
            Phrase("الثالث عشر", 13, 3), Phrase("الثالثة عشر", 13, 3),
            Phrase("الثاني عشرة", 12, 2), Phrase("الثالثة عشرة", 13, 3),
            Phrase("الرابع عشر", 14, 4), Phrase("الرابعة عشر", 14, 4),
            Phrase("الخامس عشر", 15, 5), Phrase("الخامسة عشر", 15, 5),
            Phrase("السادس عشر", 16, 6), Phrase("السابعة عشر", 17, 7),
            Phrase("الثامن عشر", 18, 8), Phrase("التاسع عشر", 19, 9)
        )
        var scanned = 0
        for (indexed in jinanIndexed) {
            val title = indexed.item.title
            for (p in phrases) {
                if (!title.contains(p.text)) continue
                scanned++
                val days = impliedHijriDates(title, indexed.contextMonth).map { it.second }.toSet()
                val expected = if (p.day == 99) 99 else p.day
                assertTrue(
                    days.contains(expected),
                    "«$title» يحوي «${p.text}» لكن تاريخه المستنتج $days لا يحتوي $expected"
                )
                val single = p.single
                if (single != null && single != p.day) {
                    assertFalse(
                        days.contains(single),
                        "«$title» يحوي «${p.text}» فاختُزل خطأً إلى اليوم $single: $days"
                    )
                }
            }
        }
        // sanity: العناوين الحقيقية تحتوي عشرات العبارات المركبة — ليس مسحًا فارغًا.
        assertTrue(scanned > 20, "المسح لم يجد عناوين حقيقية كافية ($scanned)")
    }

    @Test
    fun `أعمال ليلة الجمعة تظهر في يوم الخميس شرعاً وتبدأ من عصر ومساء الخميس`() {
        // يوم الخميس: 2026-11-12 هو يوم خميس
        val thursday = LocalDate(2026, 11, 12)
        val thursdayDeeds = dailyDeeds(thursday, hijri(6, 6)).map { it.item.title }

        // يجب أن تشتمل أعمال الخميس على دعاء الخميس وأعمال ليلة الجمعة
        assertTrue(thursdayDeeds.any { it.contains("الخميس") }, "غاب دعاء/عمل يوم الخميس في يوم الخميس")
        assertTrue(thursdayDeeds.any { it.contains("ليلة الجُمعة") || it.contains("ليلة الجمعة") }, "غابت أعمال ليلة الجمعة عن يوم الخميس")
        assertTrue(thursdayDeeds.any { it.contains("فضل ليلة الجمعة ونهارها وأعمالها") }, "غاب فضل ليلة الجمعة عن يوم الخميس")
    }

    @Test
    fun `نهار الخميس منفصل عن ليلة الجمعة للقلب بعد المغرب`() {
        val thursdayDay = weekdayDayDeeds("الخميس").map { it.item.title }
        val thursdayNight = upcomingWeekdayNightDeeds("الخميس").map { it.item.title }

        // نهار الخميس: دعاء/صلاة يوم الخميس بلا عمل ليلة الجمعة
        assertTrue(thursdayDay.any { it.contains("الخميس") }, "غاب نهار الخميس")
        assertFalse(thursdayDay.any { it.contains("ليلة الجمعة") }, "تسرّب عمل ليلة الجمعة إلى نهار الخميس")

        // ليلة الخميس القادمة: عمل ليلة الجمعة فقط
        assertTrue(thursdayNight.any { it.contains("ليلة الجمعة") }, "غابت ليلة الجمعة عن مساء الخميس")
        assertTrue(thursdayNight.none { it.contains("يوم الخميس") }, "تسرّب نهار الخميس إلى الليلة القادمة")

        // يوم الجمعة: يبقى «فضل ليلة الجمعة ونهارها» ضمن نهار الجمعة
        val fridayDay = weekdayDayDeeds("الجمعة").map { it.item.title }
        assertTrue(fridayDay.any { it.contains("الجمعة") }, "غاب نهار الجمعة")
        assertTrue(weekdayDeeds("الجمعة").any { it.contains("ليلة الجمعة") }, "غابت ليلة الجمعة عن دلو الجمعة")
    }
}
