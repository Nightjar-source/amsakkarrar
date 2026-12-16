package com.karrar.amsakiah.ui.sky

/**
 * حالة السماء حسب الوقت الحقيقي (شروق/غروب/شفق من خريطة المواقيت أو الساعة المحلية).
 * كل حالة في ملف مستقل داخل `ui/sky/states/` وتُستهلك في السبلاش والودجت.
 */
data class SkyPhaseSpec(
    val id: String,
    val label: String,
    val topArgb: Long,
    val bottomArgb: Long,
    /** شدة ظهور النجوم 0f..1f. */
    val starVisibility: Float,
    /** لون توهج الأفق عند الشروق/الغروب (ARGB). */
    val glowArgb: Long,
    val glowAlpha: Float
)
