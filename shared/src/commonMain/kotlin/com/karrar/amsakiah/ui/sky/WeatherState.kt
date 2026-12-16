package com.karrar.amsakiah.ui.sky

/**
 * عائلة حالة الطقس — تصنيف واحد تتشاركه شاشة القوس والودجت والإشعار والسبلاش.
 */
enum class WeatherFamily {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    HEAVY_RAIN,
    THUNDER,
    SNOW,
    HAIL
}

/**
 * مواصفات حالة طقس واحدة (قاعدة القواعد المشتركة).
 *
 * كل حالة تعيش في ملف مستقل داخل `ui/sky/weather/`، وهذه الحقول هي العقد الوحيد
 * الذي يستهلكه الرسم في Compose (WeatherEffects) وفي أندرويد Bitmap (ArcBackground).
 */
data class WeatherStateSpec(
    val id: String,
    val family: WeatherFamily,
    val label: String,
    /** هل ترسم طبقة غيوم/ضباب؟ */
    val hasClouds: Boolean,
    /** هل ترسم قطرات مطر؟ */
    val hasRain: Boolean,
    /** هل ترسم حبيبات ثلج؟ */
    val hasSnow: Boolean,
    /** شدة المطر 0f..1f (تتحكم بكثافة/سرعة القطرات). */
    val intensity: Float,
    /** فاصل تبديل الإطارات في الودجت بالمللي ثانية (0 = بلا طبقة متحركة). */
    val frameIntervalMs: Int,
    /** مسحة لونية للسبلاش/الطبقات (ARGB). */
    val tintArgb: Long,
    val tintAlpha: Float,
    /** الدورة الزمنية الكاملة للجزيئات (مطر/ثلج) أو السحاب (ms) — مصدر تزامن القوس والودجت. */
    val cycleMs: Int,
    /** دورة انجراف السحاب البطيء (ms) — ثابتة في كل الحالات الغائمة. */
    val cloudCycleMs: Int = 85_000
) {
    val isActive: Boolean get() = hasClouds || hasRain || hasSnow
}
