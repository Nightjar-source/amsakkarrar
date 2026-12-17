package com.karrar.amsakiah.core.astronomy

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * اختبار مواضع الشمس والقمر الحقيقية المستخدمة في البوصلة والقوس:
 * النهار فوق الأفق والليل تحته (بغداد 33.3N 44.4E).
 */
class SkyBodyPositionTest {

    // 2026-06-21 09:00 UTC = ظهر بغداد تقريبًا (12:00 محلي UTC+3)
    private val noonBaghdadUtc = 1782032400000L
    // 2026-06-21 21:00 UTC = منتصف الليل بغداد تقريبًا (00:00 محلي)
    private val midnightBaghdadUtc = 1782075600000L

    @Test
    fun `الشمس فوق الأفق نهارًا وتحته ليلًا`() {
        val noon = SkyBodyCalculator.sunPosition(noonBaghdadUtc, 33.3, 44.4)
        val midnight = SkyBodyCalculator.sunPosition(midnightBaghdadUtc, 33.3, 44.4)
        println("noon=$noon midnight=$midnight")
        assertTrue(noon.altitudeDeg > 60.0, "الشمس في الظهيرة يجب أن تكون مرتفعة: ${noon.altitudeDeg}")
        assertTrue(noon.azimuthDeg in 150.0..210.0, "سمت الشمس ظهرًا جنوبي: ${noon.azimuthDeg}")
        assertTrue(midnight.altitudeDeg < -10.0, "الشمس ليلًا تحت الأفق: ${midnight.altitudeDeg}")
    }

    @Test
    fun `القمر يتحرك على سمت وارتفاع صالحين`() {
        val p1 = SkyBodyCalculator.moonPosition(noonBaghdadUtc, 33.3, 44.4)
        val p2 = SkyBodyCalculator.moonPosition(midnightBaghdadUtc, 33.3, 44.4)
        assertTrue(p1.altitudeDeg in -90.0..90.0)
        assertTrue(p1.azimuthDeg in 0.0..360.0)
        assertTrue(p2.azimuthDeg in 0.0..360.0)
        // بعد 12 ساعة يتغير موضع القمر السمت/الارتفاع
        assertTrue(kotlin.math.abs(p1.azimuthDeg - p2.azimuthDeg) > 5.0 || kotlin.math.abs(p1.altitudeDeg - p2.altitudeDeg) > 5.0)
    }
}
