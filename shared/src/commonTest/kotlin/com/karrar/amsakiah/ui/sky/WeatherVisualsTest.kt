package com.karrar.amsakiah.ui.sky

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * اختبار توحيد حالات أيقونات الطقس (نهار/ليل) بين التطبيق والودجت:
 * لكل عائلة طقس حالتان، النهار بشمس والليل بقمر، مع بقاء طبقة السحاب/المطر/الثلج.
 */
class WeatherVisualsTest {

    @Test
    fun `كل عائلة طقس لها حالة نهارية وحالة ليلية مميزة`() {
        val families = WeatherFamily.entries
        val dayStates = families.map { family ->
            val code = codeFor(family)
            WeatherVisuals.iconStateFor(code, isNight = false).also {
                assertEquals(family, it.family, "عائلة غير متوقعة للنهار: $family")
                assertFalse(it.isNight)
                assertTrue(it.hasSun, "النهار يجب أن يعرض الشمس: $family")
                assertFalse(it.hasMoon, "النهار لا يعرض القمر: $family")
            }
        }
        val nightStates = families.map { family ->
            val code = codeFor(family)
            WeatherVisuals.iconStateFor(code, isNight = true).also {
                assertEquals(family, it.family, "عائلة غير متوقعة لليل: $family")
                assertTrue(it.isNight)
                assertFalse(it.hasSun, "الليل لا يعرض الشمس: $family")
                assertTrue(it.hasMoon, "الليل يجب أن يعرض القمر/الهلال: $family")
            }
        }
        assertEquals(families.size, dayStates.distinct().size)
        assertEquals(families.size, nightStates.distinct().size)
        dayStates.zip(nightStates).forEach { (day, night) ->
            assertNotEquals(day, night, "يجب أن تختلف حالة النهار عن الليل: ${day.family}")
            assertNotEquals(day.key, night.key)
            // طبقات الطقس غير الشمس/القمر تبقى متطابقة بين النهار والليل.
            assertEquals(day.hasCloud, night.hasCloud)
            assertEquals(day.hasRain, night.hasRain)
            assertEquals(day.hasSnow, night.hasSnow)
            assertEquals(day.hasBolt, night.hasBolt)
            assertEquals(day.hasHail, night.hasHail)
            assertEquals(day.hasFog, night.hasFog)
        }
    }

    @Test
    fun `رموز WMO تُصنَّف إلى العائلات الصحيحة بما فيها الغائم جزئياً والبرد`() {
        assertEquals(WeatherFamily.CLEAR, WeatherRules.specFor(0).family)
        assertEquals(WeatherFamily.PARTLY_CLOUDY, WeatherRules.specFor(1).family)
        assertEquals(WeatherFamily.PARTLY_CLOUDY, WeatherRules.specFor(2).family)
        assertEquals(WeatherFamily.CLOUDY, WeatherRules.specFor(3).family)
        assertEquals(WeatherFamily.FOG, WeatherRules.specFor(45).family)
        assertEquals(WeatherFamily.FOG, WeatherRules.specFor(48).family)
        assertEquals(WeatherFamily.DRIZZLE, WeatherRules.specFor(53).family)
        assertEquals(WeatherFamily.RAIN, WeatherRules.specFor(61).family)
        assertEquals(WeatherFamily.SNOW, WeatherRules.specFor(73).family)
        assertEquals(WeatherFamily.HEAVY_RAIN, WeatherRules.specFor(80).family)
        assertEquals(WeatherFamily.THUNDER, WeatherRules.specFor(95).family)
        assertEquals(WeatherFamily.HAIL, WeatherRules.specFor(96).family)
        assertEquals(WeatherFamily.HAIL, WeatherRules.specFor(99).family)
    }

    @Test
    fun `قرار الليل والنهار يطابق الشروق والمغرب`() {
        // الشروق 06:00 والمغرب 18:00
        assertFalse(WeatherVisuals.isNight(5 * 3600 + 59 * 60, 6.0, 18.0))
        assertFalse(WeatherVisuals.isNight(6 * 3600, 6.0, 18.0))
        assertFalse(WeatherVisuals.isNight(12 * 3600, 6.0, 18.0))
        assertFalse(WeatherVisuals.isNight(17 * 3600 + 59 * 60, 6.0, 18.0))
        assertTrue(WeatherVisuals.isNight(18 * 3600, 6.0, 18.0))
        assertTrue(WeatherVisuals.isNight(23 * 3600, 6.0, 18.0))
        assertTrue(WeatherVisuals.isNight(3 * 3600, 6.0, 18.0))
    }

    @Test
    fun `التسميات والملخص موحّدة بين التطبيق والودجت`() {
        val clear = WeatherVisuals.label(0, isNight = false)
        assertEquals("سماء صافية", clear)
        // كل عائلة لها تسمية عربية غير فارغة، وتختلف التسمية ليلًا/نهارًا حيث تدعو الحاجة.
        WeatherFamily.entries.forEach { family ->
            assertTrue(WeatherVisuals.label(codeFor(family), false).isNotBlank(), "تسمية ناقصة: $family")
        }
        assertNotEquals(
            WeatherVisuals.label(1, isNight = false),
            WeatherVisuals.label(1, isNight = true)
        )
        assertEquals("25° • سماء صافية", WeatherVisuals.summary(25, 0))
        assertTrue(WeatherVisuals.emoji(0, isNight = false).contains("☀"))
        assertTrue(WeatherVisuals.emoji(0, isNight = true).contains("🌙"))
        assertTrue(WeatherVisuals.emoji(61, isNight = true).contains("🌙"))
        assertTrue(WeatherVisuals.emoji(96, isNight = true).contains("🌙"))
    }

    private fun codeFor(family: WeatherFamily): Int = when (family) {
        WeatherFamily.CLEAR -> 0
        WeatherFamily.PARTLY_CLOUDY -> 1
        WeatherFamily.CLOUDY -> 3
        WeatherFamily.FOG -> 45
        WeatherFamily.DRIZZLE -> 51
        WeatherFamily.RAIN -> 61
        WeatherFamily.HEAVY_RAIN -> 80
        WeatherFamily.THUNDER -> 95
        WeatherFamily.SNOW -> 71
        WeatherFamily.HAIL -> 96
    }
}
