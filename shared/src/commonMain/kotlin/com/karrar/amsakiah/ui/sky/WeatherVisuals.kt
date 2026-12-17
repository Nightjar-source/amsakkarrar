package com.karrar.amsakiah.ui.sky

import kotlin.math.roundToInt

/**
 * الحالة البصرية الموحّدة لأيقونة الطقس — نهارًا وليلًا.
 *
 * المصدر الوحيد لكل مكان يعرض أيقونة الطقس: شاشة «اليوم» في التطبيق،
 * ودجت المسار (RemoteViews)، والإشعار الحي، والسبلاش. لكل عائلة طقس
 * حالتان صريحتان (DAY / NIGHT) حتى يظهر القمر ليلًا والشمس نهارًا في
 * الحالات نفسها (صافٍ، غائم جزئياً، غائم، ضباب، رذاذ، مطر، زخات، رعد، ثلج، برد).
 */
enum class WeatherIconState(
    val family: WeatherFamily,
    val isNight: Boolean,
    /** تظهر الشمس في الخلفية (نهارًا فقط). */
    val hasSun: Boolean,
    /** يظهر القمر/الهلال في الخلفية (ليلًا فقط). */
    val hasMoon: Boolean,
    /** طبقة سحاب/غيوم. */
    val hasCloud: Boolean,
    /** قطرات مطر. */
    val hasRain: Boolean,
    /** حبيبات ثلج. */
    val hasSnow: Boolean,
    /** صاعقة رعدية. */
    val hasBolt: Boolean,
    /** خطوط ضباب. */
    val hasFog: Boolean,
    /** حبيبات برد. */
    val hasHail: Boolean
) {
    CLEAR_DAY(WeatherFamily.CLEAR, false, true, false, false, false, false, false, false, false),
    CLEAR_NIGHT(WeatherFamily.CLEAR, true, false, true, false, false, false, false, false, false),

    PARTLY_CLOUDY_DAY(WeatherFamily.PARTLY_CLOUDY, false, true, false, true, false, false, false, false, false),
    PARTLY_CLOUDY_NIGHT(WeatherFamily.PARTLY_CLOUDY, true, false, true, true, false, false, false, false, false),

    CLOUDY_DAY(WeatherFamily.CLOUDY, false, true, false, true, false, false, false, false, false),
    CLOUDY_NIGHT(WeatherFamily.CLOUDY, true, false, true, true, false, false, false, false, false),

    FOG_DAY(WeatherFamily.FOG, false, true, false, true, false, false, false, true, false),
    FOG_NIGHT(WeatherFamily.FOG, true, false, true, true, false, false, false, true, false),

    DRIZZLE_DAY(WeatherFamily.DRIZZLE, false, true, false, true, true, false, false, false, false),
    DRIZZLE_NIGHT(WeatherFamily.DRIZZLE, true, false, true, true, true, false, false, false, false),

    RAIN_DAY(WeatherFamily.RAIN, false, true, false, true, true, false, false, false, false),
    RAIN_NIGHT(WeatherFamily.RAIN, true, false, true, true, true, false, false, false, false),

    HEAVY_RAIN_DAY(WeatherFamily.HEAVY_RAIN, false, true, false, true, true, false, false, false, false),
    HEAVY_RAIN_NIGHT(WeatherFamily.HEAVY_RAIN, true, false, true, true, true, false, false, false, false),

    THUNDER_DAY(WeatherFamily.THUNDER, false, true, false, true, true, false, true, false, false),
    THUNDER_NIGHT(WeatherFamily.THUNDER, true, false, true, true, true, false, true, false, false),

    SNOW_DAY(WeatherFamily.SNOW, false, true, false, true, false, true, false, false, false),
    SNOW_NIGHT(WeatherFamily.SNOW, true, false, true, true, false, true, false, false, false),

    HAIL_DAY(WeatherFamily.HAIL, false, true, false, true, false, false, true, false, true),
    HAIL_NIGHT(WeatherFamily.HAIL, true, false, true, true, false, false, true, false, true);

    /** اسم الحالة كما يُستعمل في مفاتيح/رسم الودجت. */
    val key: String get() = "${family.name.lowercase()}_${if (isNight) "night" else "day"}"
}

/**
 * قواعد الطقس البصرية الموحّدة (نص الحالة + الأيقونة + التوقيت الليلي).
 * تعتمد حصريًا على [WeatherRules] حتى لا تختلف الودجت عن التطبيق أبدًا.
 */
object WeatherVisuals {

    /** تحويل رمز WMO إلى حالة الأيقونة الموحّدة مع تمييز الليل/النهار. */
    fun iconStateFor(code: Int?, isNight: Boolean): WeatherIconState {
        val family = WeatherRules.specFor(code).family
        return when (family) {
            WeatherFamily.CLEAR -> if (isNight) WeatherIconState.CLEAR_NIGHT else WeatherIconState.CLEAR_DAY
            WeatherFamily.PARTLY_CLOUDY -> if (isNight) WeatherIconState.PARTLY_CLOUDY_NIGHT else WeatherIconState.PARTLY_CLOUDY_DAY
            WeatherFamily.CLOUDY -> if (isNight) WeatherIconState.CLOUDY_NIGHT else WeatherIconState.CLOUDY_DAY
            WeatherFamily.FOG -> if (isNight) WeatherIconState.FOG_NIGHT else WeatherIconState.FOG_DAY
            WeatherFamily.DRIZZLE -> if (isNight) WeatherIconState.DRIZZLE_NIGHT else WeatherIconState.DRIZZLE_DAY
            WeatherFamily.RAIN -> if (isNight) WeatherIconState.RAIN_NIGHT else WeatherIconState.RAIN_DAY
            WeatherFamily.HEAVY_RAIN -> if (isNight) WeatherIconState.HEAVY_RAIN_NIGHT else WeatherIconState.HEAVY_RAIN_DAY
            WeatherFamily.THUNDER -> if (isNight) WeatherIconState.THUNDER_NIGHT else WeatherIconState.THUNDER_DAY
            WeatherFamily.SNOW -> if (isNight) WeatherIconState.SNOW_NIGHT else WeatherIconState.SNOW_DAY
            WeatherFamily.HAIL -> if (isNight) WeatherIconState.HAIL_NIGHT else WeatherIconState.HAIL_DAY
        }
    }

    /** هل الوقت الحالي ليلٌ بحسب شروق/غروب المدينة (نفس قاعدة شاشة اليوم). */
    fun isNight(nowSeconds: Int, sunriseHour: Double, sunsetHour: Double): Boolean {
        val sunrise = (sunriseHour * 3600.0).roundToInt()
        val sunset = (sunsetHour * 3600.0).roundToInt()
        return !(nowSeconds >= sunrise && nowSeconds < sunset)
    }

    /** اسم حالة الطقس الموحّد بالعربية (يُستعمل في التطبيق والودجت والإشعار). */
    fun label(code: Int?, isNight: Boolean = false): String {
        val family = WeatherRules.specFor(code).family
        return when (family) {
            WeatherFamily.CLEAR -> "سماء صافية"
            WeatherFamily.PARTLY_CLOUDY -> if (isNight) "غائم جزئياً ليلاً" else "غائم جزئياً"
            WeatherFamily.CLOUDY -> if (isNight) "غائم ليلاً" else "غائم كلياً"
            WeatherFamily.FOG -> "ضباب"
            WeatherFamily.DRIZZLE -> "رذاذ مطر"
            WeatherFamily.RAIN -> "ممطر"
            WeatherFamily.HEAVY_RAIN -> "زخات مطر غزيرة"
            WeatherFamily.THUNDER -> "عاصفة رعدية"
            WeatherFamily.SNOW -> "ثلوج"
            WeatherFamily.HAIL -> "عاصفة برد"
        }
    }

    /** رمز تعبيري احتياطي موحّد (يُستخدم في السبلاش/النصوص فقط، لا بديل عن الأيقونة المرسومة). */
    fun emoji(code: Int?, isNight: Boolean = false): String = when (iconStateFor(code, isNight)) {
        WeatherIconState.CLEAR_DAY -> "☀️"
        WeatherIconState.CLEAR_NIGHT -> "🌙"
        WeatherIconState.PARTLY_CLOUDY_DAY -> "🌤️"
        WeatherIconState.PARTLY_CLOUDY_NIGHT -> "☁️🌙"
        WeatherIconState.CLOUDY_DAY -> "☁️"
        WeatherIconState.CLOUDY_NIGHT -> "☁️🌙"
        WeatherIconState.FOG_DAY -> "🌫️"
        WeatherIconState.FOG_NIGHT -> "🌫️"
        WeatherIconState.DRIZZLE_DAY -> "🌦️"
        WeatherIconState.DRIZZLE_NIGHT -> "🌧️🌙"
        WeatherIconState.RAIN_DAY -> "🌧️"
        WeatherIconState.RAIN_NIGHT -> "🌧️🌙"
        WeatherIconState.HEAVY_RAIN_DAY -> "🌧️"
        WeatherIconState.HEAVY_RAIN_NIGHT -> "🌧️🌙"
        WeatherIconState.THUNDER_DAY -> "⛈️"
        WeatherIconState.THUNDER_NIGHT -> "⛈️🌙"
        WeatherIconState.SNOW_DAY -> "🌨️"
        WeatherIconState.SNOW_NIGHT -> "🌨️🌙"
        WeatherIconState.HAIL_DAY -> "🌨️"
        WeatherIconState.HAIL_NIGHT -> "🌨️🌙"
    }

    /**
     * ملخص الطقس المخزَّن للودجت — بلا رمز تعبيري لأن الودجت ترسم الأيقونة
     * الموحّدة (نهار/ليل) بنفسها لحظة العرض.
     */
    fun summary(temperatureC: Int, code: Int?): String = "$temperatureC° • ${label(code)}"

    /** ملخص كامل مع الرمز التعبيري (اختياري للاستخدام النصي). */
    fun richSummary(temperatureC: Int, code: Int?, isNight: Boolean = false): String =
        "${emoji(code, isNight)} $temperatureC° • ${label(code, isNight)}"
}
