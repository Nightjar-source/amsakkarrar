package com.karrar.amsakiah.core.day

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * بوابة النواة الموحّدة لدورة اليوم:
 * - اليوم الشرعي يبدأ عند الفجر (المسار 0 عند الفجر لا «عالقًا» في نهاية الليل).
 * - الشروق مجرد علامة داخل النهار ⇒ لا قفزة في التقدّم.
 * - الليل مغرب → فجر الغد، ومزج الشمس/القمر متصل وسلس.
 */
class DayCycleTest {

    // فجر 5:00، شروق 6:00، غروب 18:00، مغرب 18:15، فجر الغد 5:03
    private val today = mapOf(
        "fajr" to 5.0,
        "sunrise" to 6.0,
        "dhuhr" to 12.0,
        "asr" to 15.5,
        "sunset" to 18.0,
        "maghrib" to 18.25,
        "isha" to 19.6
    )
    private val tomorrow = mapOf("fajr" to 5.05, "sunrise" to 6.0, "maghrib" to 18.27)

    @Test
    fun afterFajr_startsFromZeroAndWaitsForSunrise() {
        val c = dayCycleAt(5 * 3600 + 5 * 60, today, tomorrow)
        assertTrue(c.isDaytime)
        assertTrue(c.waitingSunrise)
        assertEquals(0.0, c.progress.toDouble(), absoluteTolerance = 0.001)
        assertEquals(0.02, c.sunMix.toDouble(), absoluteTolerance = 0.005)
        assertEquals("الفجر", c.startLabel)
        assertEquals("المغرب", c.endLabel)
    }

    @Test
    fun afterSunrise_continuesWithoutJump() {
        val before = dayCycleAt(6 * 3600 - 1, today, tomorrow)
        val at = dayCycleAt(6 * 3600, today, tomorrow)
        val after = dayCycleAt(6 * 3600 + 60, today, tomorrow)
        assertFalse(after.waitingSunrise)
        assertEquals(1f, after.sunMix, absoluteTolerance = 0.0001f)
        // لا قفزة عند الشروق: الفرق بين ثانية قبل الشروق وبعده ضئيل جدًا.
        assertEquals(before.progress.toDouble(), at.progress.toDouble(), absoluteTolerance = 0.0001)
        assertTrue(after.progress > at.progress)
        // والمسار ليس في نهايته بل في بدايته (إصلاح «القمر العالق»).
        assertTrue(after.progress < 0.1f)
    }

    @Test
    fun afterMaghrib_isNightAndMoonReturnsGradually() {
        val atMaghrib = dayCycleAt(18 * 3600 + 15 * 60, today, tomorrow)
        assertFalse(atMaghrib.isDaytime)
        assertEquals(1f, atMaghrib.sunMix, absoluteTolerance = 0.01f)
        assertEquals("المغرب", atMaghrib.startLabel)
        assertEquals("الفجر", atMaghrib.endLabel)

        val afterDusk = dayCycleAt(18 * 3600 + 15 * 60 + 45 * 60, today, tomorrow)
        assertFalse(afterDusk.isDaytime)
        assertEquals(0f, afterDusk.sunMix, absoluteTolerance = 0.0001f)
        assertTrue(afterDusk.progress > atMaghrib.progress)
    }

    @Test
    fun justBeforeFajr_endsNightThenResetsToNewDay() {
        val before = dayCycleAt(5 * 3600 - 60, today, tomorrow)
        assertFalse(before.isDaytime)
        assertTrue(before.progress > 0.99f)

        val atFajr = dayCycleAt(5 * 3600, today, tomorrow)
        assertTrue(atFajr.isDaytime)
        assertEquals(0f, atFajr.progress, absoluteTolerance = 0.0001f)
    }
}
