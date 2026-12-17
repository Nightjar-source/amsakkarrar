package com.Nightjar.amsakkarrar.appfunctions

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionAppUnknownException
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.Nightjar.amsakkarrar.MainActivity
import com.Nightjar.amsakkarrar.notifications.LiveNotificationManager
import com.Nightjar.amsakkarrar.notifications.PrayerAlarmScheduler
import com.Nightjar.amsakkarrar.notifications.SettingsLoader
import com.Nightjar.amsakkarrar.notifications.SettingsSaver
import com.Nightjar.amsakkarrar.widget.WidgetRefreshWorker
import com.Nightjar.amsakkarrar.widget.WidgetUpdater
import com.karrar.amsakiah.core.astronomy.CityDatabase
import com.karrar.amsakiah.core.astronomy.OfflineCities
import com.karrar.amsakiah.core.astronomy.OfflineCity
import com.karrar.amsakiah.core.settings.AppSettings
import com.karrar.amsakiah.core.settings.SettingsStorage
import com.karrar.amsakiah.core.settings.ThemeMode
import com.karrar.amsakiah.core.state.PrayerCalculator
import com.karrar.amsakiah.core.state.PrayerMeta
import com.karrar.amsakiah.core.state.SettingsChangeBus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.math.roundToInt

// ============================================================================
//  أنواع قابلة للتسلسل (AppFunctionSerializable) — توثيق KDoc سطري لكل خاصية
// ============================================================================

/** إعداد المدينة/الموقع الحالي أو نتيجة تعديلها. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PrayerAppSettings(
    /** اسم المدينة أو الموقع المحفوظ في التطبيق. */
    val city: String,
    /** اسم الدولة المحفوظة مع المدينة. */
    val country: String,
    /** خط العرض بالدرجات. */
    val latitude: Double,
    /** خط الطول بالدرجات. */
    val longitude: Double,
    /** معرف المنطقة الزمنية للمدينة (مثل Asia/Baghdad). */
    val timeZoneId: String,
    /** تاريخ اليوم الميلادي بصيغة yyyy-MM-dd. */
    val gregorianDate: String,
    /** تاريخ اليوم الهجري كنص عربي. */
    val hijriDate: String,
    /** كود طريقة الحساب الفلكي المفعّلة (مثل alkafeel). */
    val methodCode: String,
    /** الاسم العربي الكامل لطريقة الحساب المفعّلة. */
    val methodName: String,
    /** طريقة حساب وقت العصر: shafii أو hanafi. */
    val asrMethod: String,
    /** قاعدة خطوط العرض العليا المفعّلة (مثل aqrab_48). */
    val highLatRule: String,
    /** إزاحة التاريخ الهجري بالأيام، بين -3 و+3. */
    val hijriOffset: Int,
    /** تعديلات دقائق الأوقات المطبّقة حالياً (القيم غير الصفرية فقط). */
    val timeOffsets: List<PrayerTimeOffsetItem>,
    /** هل بطاقة الأذان عند دخول الوقت مفعّلة. */
    val adhanEnabled: Boolean,
    /** هل الإشعار الحي للعدّاد التنازلي مفعّل. */
    val liveNotification: Boolean,
    /** هل الاهتزاز مفعّل مع التنبيهات. */
    val vibration: Boolean,
    /** عدد الدقائق قبل الصلاة لإظهار الإشعار الحي. */
    val liveLeadMinutes: Int,
    /** هل تنسيق الوقت 24 ساعة (false يعني 12 ساعة ص/م). */
    val use24Hour: Boolean,
    /** وضع المظهر: system (تلقائي) أو light (فاتح) أو dark (مظلم). */
    val themeMode: String,
    /** هل عرض الطقس الاختياري مفعّل. */
    val showWeather: Boolean,
    /** معرّفات الأوقات الظاهرة في الواجهة والودجت. */
    val visiblePrayers: List<String>
)

/** تعديل يدوي بدقائق لوقت صلاة واحد. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PrayerTimeOffsetItem(
    /** معرّف الوقت (imsak, fajr, sunrise, dhuhr, asr, sunset, maghrib, isha, midnight). */
    val prayerId: String,
    /** الاسم العربي للوقت. */
    val prayerName: String,
    /** مقدار التعديل بالدقائق (سالب للتقديم، موجب للتأخير). */
    val offsetMinutes: Int
)

/** وقت صلاة واحد ضمن جدول يوم كامل. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PrayerTimeEntry(
    /** معرّف الوقت (imsak, fajr, sunrise, dhuhr, asr, sunset, maghrib, isha, midnight). */
    val id: String,
    /** الاسم العربي للوقت (مثل الفجر). */
    val label: String,
    /** الوقت بتنسيق 12 ساعة مع ص/م (مثل 5:10 صباحاً). */
    val time12: String,
    /** الوقت بتنسيق 24 ساعة (مثل 05:10). */
    val time24: String,
    /** هل هذا هو الوقت القادم من الآن (يكون false لتواريخ غير اليوم). */
    val isNext: Boolean
)

/** جدول أوقات الصلاة ليوم محدد. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class PrayerTimesResult(
    /** اسم المدينة المحفوظة. */
    val city: String,
    /** اسم الدولة المحفوظة. */
    val country: String,
    /** تاريخ الجدول الميلادي بصيغة yyyy-MM-dd. */
    val dateIso: String,
    /** التاريخ الميلادي منسّقاً بالعربية. */
    val gregorianDate: String,
    /** التاريخ الهجري المقابل منسّقاً بالعربية. */
    val hijriDate: String,
    /** كود طريقة الحساب المستخدمة. */
    val methodCode: String,
    /** الاسم العربي لطريقة الحساب المستخدمة. */
    val methodName: String,
    /** هل الجدول لتاريخ اليوم المحلي. */
    val isToday: Boolean,
    /** قائمة الأوقات بترتيبها المعتاد مع التعديلات اليدوية مطبّقة. */
    val entries: List<PrayerTimeEntry>
)

/** الصلاة القادمة والوقت المتبقي لها. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class NextPrayerResult(
    /** معرّف الصلاة القادمة (مثل fajr أو maghrib). */
    val id: String,
    /** الاسم العربي للصلاة القادمة. */
    val label: String,
    /** وقت الصلاة القادمة بتنسيق 12 ساعة (مثل 6:02 مساءً). */
    val time12: String,
    /** وقت الصلاة القادمة بتنسيق 24 ساعة (مثل 18:02). */
    val time24: String,
    /** هل الصلاة القادمة في يوم غد. */
    val isTomorrow: Boolean,
    /** الثواني المتبقية حتى دخول وقت الصلاة. */
    val remainingSeconds: Int,
    /** وصف عربي مختصر للوقت المتبقي (مثل ساعة و15 دقيقة). */
    val remainingText: String,
    /** اسم المدينة المحفوظة. */
    val city: String,
    /** التاريخ الهجري الحالي منسّقاً بالعربية. */
    val hijriDate: String
)

/** معلومة عن طريقة حساب فلكية متاحة في التطبيق. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class CalculationMethodInfo(
    /** كود طريقة الحساب الذي يُمرَّر إلى setCalculationMethod. */
    val code: String,
    /** الاسم العربي الكامل لطريقة الحساب. */
    val name: String,
    /** هل الطريقة تتبع المذهب الشيعي (تظهر فيها أوقات الغروب والإمساك). */
    val isShia: Boolean
)

/** غلاف اختياري لإعداد منطقي: عدم تمرير الغلاف يعني عدم التغيير. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class BooleanSetting(
    /** القيمة الجديدة (true للتفعيل، false للتعطيل). */
    val value: Boolean
)

/** غلاف اختياري لإعداد عددي: عدم تمرير الغلاف يعني عدم التغيير. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class IntSetting(
    /** القيمة الجديدة للإعداد. */
    val value: Int
)

// ============================================================================
//  خدمة AppFunctions — نقطة الدخول الوحيدة (KSP يولّد الصنف والـ XML)
// ============================================================================

/**
 * خدمة AppFunctions الرسمية لتطبيق إمساكية كرار.
 *
 * تُتيح للمساعدات الصوتية ووكلاء الذكاء الاصطناعي على Android 16+ قراءة أوقات
 * الصلاة والتاريخ الهجري وضبط المدينة وطريقة الحساب وتعديلات الأوقات
 * وإعدادات الإشعارات والمظهر وفتح شاشات التطبيق — دون فتح واجهة التطبيق.
 */
@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "PrayerAppFunctionService",
    appFunctionXmlFileName = "prayer_app_function_service"
)
abstract class BasePrayerAppFunctionService : AppFunctionService() {

    /**
     * يعيد جدول أوقات الصلاة ليوم محدد (الإمساك، الفجر، الشروق، الظهر، العصر،
     * الغروب، المغرب، العشاء، منتصف الليل) مع التاريخ الهجري وطريقة الحساب.
     *
     * @param dateIso تاريخ بصيغة yyyy-MM-dd، أو null/فارغ لجدول اليوم المحلي.
     * @return جدول الأوقات ليوم محدد مع التاريخ الهجري وطريقة الحساب.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getPrayerTimes(dateIso: String? = null): PrayerTimesResult = guarded {
        val settings = currentSettings()
        val today = PrayerCalculator.todayDate(settings)
        val date = if (dateIso.isNullOrBlank()) today else parseIsoDate(dateIso)
        val isToday = date == today
        val adjusted = PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, date), settings)
        val nextId = if (isToday) {
            val nowSeconds = PrayerCalculator.secondsOfDay(PrayerCalculator.nowLocal(settings))
            PrayerCalculator.nextPrayerId(settings, date, nowSeconds)?.first
        } else null
        val entries = buildList {
            for (id in PrayerMeta.order) {
                val raw = adjusted[id] ?: continue
                val (t12, amPm, t24) = PrayerCalculator.formatHour(raw, settings.use24Hour)
                add(
                    PrayerTimeEntry(
                        id = id,
                        label = PrayerMeta.label(id),
                        time12 = if (amPm.isBlank()) t12 else "$t12 $amPm",
                        time24 = t24,
                        isNext = id == nextId
                    )
                )
            }
        }
        val method = PrayerCalculator.methodFor(settings.methodCode)
        PrayerTimesResult(
            city = settings.cityName,
            country = settings.countryName,
            dateIso = date.toString(),
            gregorianDate = PrayerCalculator.formattedGregorian(date),
            hijriDate = PrayerCalculator.hijriText(PrayerCalculator.hijriFor(settings, date)),
            methodCode = method.code,
            methodName = method.name,
            isToday = isToday,
            entries = entries
        )
    }

    /**
     * يعيد الصلاة القادمة من الآن (أو الصلاة الأولى من الغد بعد منتصف الليل)
     * مع الوقت المتبقي لها ونص العدّاد.
     *
     * @return الصلاة القادمة ووقتها والثواني المتبقية لها.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getNextPrayer(): NextPrayerResult = guarded {
        val settings = currentSettings()
        val now = PrayerCalculator.nowLocal(settings)
        val today = now.date
        val nowSeconds = PrayerCalculator.secondsOfDay(now)
        // نفس قاعدة الصلاة القادمة في التطبيق: الأوقات الحيّة المختارة ثم الظاهرة،
        // دون الشروق/الغروب/الإسفار (ليست صلوات تُعدّ للقادم).
        fun prayerOnly(list: List<String>) = list.filter {
            it != "sunrise" && it != "sunset" && it != "isfar"
        }
        val ids = prayerOnly(PrayerCalculator.liveIds(settings, today)).ifEmpty {
            prayerOnly(PrayerCalculator.visibleIds(settings, today))
        }.ifEmpty {
            listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        }
        val times = PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, today), settings)
        val nextToday = ids.firstOrNull { id ->
            val sec = ((times[id] ?: 0.0) * 3600.0).roundToInt()
            sec > nowSeconds
        }
        val nextId = nextToday ?: ids.first()
        val isTomorrow = nextToday == null
        val rawHour: Double
        val remainingSeconds: Int
        if (isTomorrow) {
            val tomorrow = today.plus(DatePeriod(days = 1))
            val tomorrowTimes = PrayerCalculator.adjustedTimes(PrayerCalculator.timesFor(settings, tomorrow), settings)
            rawHour = tomorrowTimes[nextId] ?: times[nextId] ?: 0.0
            val sec = (rawHour * 3600.0).roundToInt()
            remainingSeconds = ((86400 - nowSeconds) + sec).coerceAtLeast(0)
        } else {
            rawHour = times[nextId] ?: 0.0
            val sec = (rawHour * 3600.0).roundToInt()
            remainingSeconds = (sec - nowSeconds).coerceAtLeast(0)
        }
        val (t12, amPm, t24) = PrayerCalculator.formatHour(rawHour, settings.use24Hour)
        NextPrayerResult(
            id = nextId,
            label = PrayerMeta.label(nextId),
            time12 = if (amPm.isBlank()) t12 else "$t12 $amPm",
            time24 = t24,
            isTomorrow = isTomorrow,
            remainingSeconds = remainingSeconds,
            remainingText = remainingText(remainingSeconds),
            city = settings.cityName,
            hijriDate = PrayerCalculator.hijriText(PrayerCalculator.hijriFor(settings, today))
        )
    }

    /**
     * يعيد الإعدادات الحالية للتطبيق: المدينة وطريقة الحساب والتعديلات
     * وإعدادات الإشعارات والتنسيق والمظهر وحالة عرض الطقس.
     *
     * @return الإعدادات الحالية كاملة.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getCurrentSettings(): PrayerAppSettings = guarded {
        toAppSettings(currentSettings())
    }

    /**
     * يعيد قائمة طرق الحساب الفلكية المتاحة مع أكوادها وأسمائها العربية.
     *
     * @return قائمة طرق الحساب المتاحة.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun listCalculationMethods(): List<CalculationMethodInfo> = guarded {
        OfflineCities.methodsMatrix.map { method ->
            CalculationMethodInfo(
                code = method.code,
                name = method.name,
                isShia = method.isShia
            )
        }
    }

    /**
     * يضبط مدينة الموقع في التطبيق بالبحث في قاعدة المدن المحلية (أوفلاين)
     * ويحدّث الإحداثيات والمنطقة الزمنية ثم يعيد بناء الودجت والإشعارات.
     *
     * @param cityQuery اسم المدينة بالعربية أو الإنجليزية (مثل كربلاء أو London)، حرفان على الأقل.
     * @return الإعدادات المحدّثة بعد ضبط المدينة.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setLocationCity(cityQuery: String): PrayerAppSettings = guarded {
        val query = cityQuery.trim()
        if (query.length < 2) {
            throw AppFunctionInvalidArgumentException("اسم المدينة يجب أن يتكون من حرفين على الأقل.")
        }
        val matches = CityDatabase.search(query, limit = 5)
        val city: OfflineCity = matches.firstOrNull()
            ?: throw AppFunctionElementNotFoundException("لا توجد مدينة مطابقة لـ \"$query\" في قاعدة المدن المحلية.")
        val current = currentSettings()
        val updated = current.copy(
            cityName = city.name,
            countryName = city.country,
            latitude = city.lat,
            longitude = city.lon,
            timeZoneId = city.timeZoneId,
            locationSource = "manual",
            locationResolved = true,
            useGps = false,
            weatherCityOverride = ""
        )
        applySettings(updated)
        toAppSettings(updated)
    }

    /**
     * يغيّر طريقة الحساب الفلكي المفعّلة (مثل معيار الكفيل أو أم القرى) ويطبّق
     * قاعدة خطوط العرض التلقائية المناسبة للطريقة.
     *
     * @param methodCode كود طريقة الحساب من listCalculationMethods (مثل alkafeel).
     * @return الإعدادات المحدّثة بعد تغيير الطريقة.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setCalculationMethod(methodCode: String): PrayerAppSettings = guarded {
        val normalized = methodCode.trim().lowercase()
        val method = OfflineCities.methodsMatrix.firstOrNull { it.code == normalized }
            ?: throw AppFunctionInvalidArgumentException(
                "طريقة الحساب \"$methodCode\" غير معروفة. الأكواد المتاحة: " +
                    OfflineCities.methodsMatrix.joinToString(", ") { it.code }
            )
        val current = currentSettings()
        val updated = current.copy(
            methodCode = method.code,
            highLatRule = PrayerCalculator.autoHighLatForMethod(method.code)
        )
        applySettings(updated)
        toAppSettings(updated)
    }

    /**
     * يضبط تعديلاً يدوياً بالدقائق على وقت واحد (الإمساك، الفجر، الشروق،
     * الظهر، العصر، الغروب، المغرب، العشاء، منتصف الليل). القيمة 0 تلغي التعديل.
     *
     * @param prayerId معرّف الوقت (imsak, fajr, sunrise, dhuhr, asr, sunset, maghrib, isha, midnight).
     * @param offsetMinutes مقدار التعديل بالدقائق، بين -60 و+60.
     * @return الإعدادات المحدّثة بعد التعديل.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setPrayerTimeOffset(prayerId: String, offsetMinutes: Int): PrayerAppSettings = guarded {
        val id = prayerId.trim().lowercase()
        val allowed = listOf("imsak", "fajr", "sunrise", "dhuhr", "asr", "sunset", "maghrib", "isha", "midnight")
        if (id !in allowed) {
            throw AppFunctionInvalidArgumentException(
                "معرّف الوقت \"$prayerId\" غير صالح. المعرّفات المتاحة: ${allowed.joinToString(", ")}."
            )
        }
        if (offsetMinutes !in -60..60) {
            throw AppFunctionInvalidArgumentException("تعديل الدقائق يجب أن يكون بين -60 و+60 دقيقة.")
        }
        val current = currentSettings()
        val offsets = current.offsets.toMutableMap()
        if (offsetMinutes == 0) offsets.remove(id) else offsets[id] = offsetMinutes
        val updated = current.copy(offsets = offsets)
        applySettings(updated)
        toAppSettings(updated)
    }

    /**
     * يضبط إزاحة التاريخ الهجري بالأيام (لتفادي اختلاف الرؤية بين البلدان).
     *
     * @param offsetDays الإزاحة بالأيام بين -3 و+3.
     * @return الإعدادات المحدّثة بعد تغيير إزاحة التاريخ الهجري.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setHijriOffset(offsetDays: Int): PrayerAppSettings = guarded {
        if (offsetDays !in -3..3) {
            throw AppFunctionInvalidArgumentException("إزاحة التاريخ الهجري يجب أن تكون بين -3 و+3 أيام.")
        }
        val current = currentSettings()
        val updated = current.copy(hijriOffset = offsetDays)
        applySettings(updated)
        toAppSettings(updated)
    }

    /**
     * يعدّل إعدادات الإشعارات: تفعيل/تعطيل بطاقة الأذان، الإشعار الحي،
     * الاهتزاز، أو مدة التقديم قبل الصلاة. المعاملات الاختيارية غير الممرّرة تبقى كما هي.
     *
     * @param adhanEnabled تفعيل أو تعطيل بطاقة الأذان، أو null لعدم التغيير.
     * @param liveNotification تفعيل أو تعطيل الإشعار الحي، أو null لعدم التغيير.
     * @param vibration تفعيل أو تعطيل الاهتزاز، أو null لعدم التغيير.
     * @param liveLeadMinutes عدد دقائق التقديم للإشعار الحي (0 إلى 120)، أو null لعدم التغيير.
     * @return الإعدادات المحدّثة بعد تعديل الإشعارات.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setNotificationPreferences(
        adhanEnabled: BooleanSetting? = null,
        liveNotification: BooleanSetting? = null,
        vibration: BooleanSetting? = null,
        liveLeadMinutes: IntSetting? = null
    ): PrayerAppSettings = guarded {
        if (adhanEnabled == null && liveNotification == null && vibration == null && liveLeadMinutes == null) {
            throw AppFunctionInvalidArgumentException("حدّد إعداداً واحداً على الأقل لتعديله.")
        }
        val lead = liveLeadMinutes?.value
        if (lead != null && lead !in 0..120) {
            throw AppFunctionInvalidArgumentException("مدة التقديم يجب أن تكون بين 0 و120 دقيقة.")
        }
        val current = currentSettings()
        val updated = current.copy(
            adhanEnabled = adhanEnabled?.value ?: current.adhanEnabled,
            liveNotification = liveNotification?.value ?: current.liveNotification,
            vibration = vibration?.value ?: current.vibration,
            liveLeadMinutes = lead ?: current.liveLeadMinutes
        )
        applySettings(updated)
        toAppSettings(updated)
    }

    /**
     * يضبط تنسيق عرض الوقت في التطبيق والودجت والإشعار إلى 24 ساعة أو 12 ساعة.
     *
     * @param use24Hour true لتنسيق 24 ساعة، false لتنسيق 12 ساعة ص/م.
     * @return الإعدادات المحدّثة بعد تغيير تنسيق الوقت.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setTimeFormat(use24Hour: Boolean): PrayerAppSettings = guarded {
        val current = currentSettings()
        val updated = current.copy(use24Hour = use24Hour)
        applySettings(updated)
        toAppSettings(updated)
    }

    /**
     * يضبط وضع مظهر التطبيق: تلقائي حسب النظام، فاتح دائماً، أو مظلم دائماً.
     *
     * @param themeMode وضع المظهر: system أو light أو dark.
     * @return الإعدادات المحدّثة بعد تغيير المظهر.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setThemeMode(themeMode: String): PrayerAppSettings = guarded {
        val mode = themeMode.trim().lowercase()
        if (mode !in ThemeMode.all) {
            throw AppFunctionInvalidArgumentException(
                "وضع المظهر \"$themeMode\" غير صالح. القيم المتاحة: ${ThemeMode.all.joinToString(", ")}."
            )
        }
        val current = currentSettings()
        val updated = current.copy(themeMode = mode)
        applySettings(updated)
        toAppSettings(updated)
    }

    /**
     * يفعّل أو يعطّل عرض حالة الطقس الاختياري في التطبيق والودجت.
     *
     * @param showWeather true لعرض الطقس، false لإخفائه ومسح آخر حالة محفوظة.
     * @return الإعدادات المحدّثة بعد تغيير حالة عرض الطقس.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setWeatherVisibility(showWeather: Boolean): PrayerAppSettings = guarded {
        val current = currentSettings()
        val updated = current.copy(showWeather = showWeather)
        if (!showWeather) {
            runCatching { SettingsStorage.writeWeather("", -1) }
        }
        applySettings(updated)
        toAppSettings(updated)
    }

    /**
     * ينشئ نية (PendingIntent) آمنة لفتح شاشة محددة داخل التطبيق.
     *
     * @param screen اسم الشاشة: today, calendar, keys, fiqh, settings, duas, quran, tasbih, qibla, tasks, widgets, jinan, daily_deeds, arc_calendar.
     * @return PendingIntent يفتح الشاشة المطلوبة في التطبيق.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun openAppScreen(screen: String): PendingIntent = guarded {
        val canonical = canonicalRoute(screen)
            ?: throw AppFunctionInvalidArgumentException(
                "الشاشة \"$screen\" غير معروفة. الشاشات المتاحة: " +
                    "today, calendar, keys, fiqh, settings, duas, quran, tasbih, qibla, tasks, " +
                    "widgets, jinan, daily_deeds, arc_calendar."
            )
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open_route", canonical)
        }
        PendingIntent.getActivity(
            applicationContext,
            canonical.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    // ========================================================================
    //  مساعدات داخلية (ليست AppFunctions)
    // ========================================================================

    /**
     * تنفيذ العملية على خيط الخلفية مع تحويل أي خطأ غير متوقع إلى استثناء
     * AppFunctions معروف حتى لا يفقد الوكيل سبب الفشل.
     */
    private suspend fun <T> guarded(block: suspend () -> T): T = try {
        withContext(Dispatchers.IO) { block() }
    } catch (e: androidx.appfunctions.AppFunctionException) {
        throw e
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        throw AppFunctionAppUnknownException(e.message ?: "تعذّر تنفيذ العملية في التطبيق.")
    }

    private fun currentSettings(): AppSettings = SettingsLoader.load(applicationContext)

    private suspend fun applySettings(updated: AppSettings) {
        val context = applicationContext
        SettingsSaver.save(context, updated)
        // إشعار واجهة Compose إن كانت مفتوحة (يُقرأ على الخيط الرئيسي).
        withContext(Dispatchers.Main.immediate) {
            runCatching { SettingsChangeBus.notifyChanged() }
        }
        // مزامنة الودجت والإشعار الحي والمنبهات فوراً حتى لو كان التطبيق مغلقاً.
        runCatching { WidgetUpdater.updateAll(context) }
        runCatching { LiveNotificationManager.update(context) }
        runCatching { PrayerAlarmScheduler(context).rescheduleAll() }
        runCatching { WidgetRefreshWorker.syncPeriodic(context) }
    }

    private fun toAppSettings(settings: AppSettings): PrayerAppSettings {
        val today = PrayerCalculator.todayDate(settings)
        val method = PrayerCalculator.methodFor(settings.methodCode)
        val order = PrayerMeta.order
        val offsets = settings.offsets
            .filterValues { it != 0 }
            .toList()
            .sortedBy { (id, _) -> order.indexOf(id).let { if (it < 0) Int.MAX_VALUE else it } }
            .map { (id, minutes) -> PrayerTimeOffsetItem(id, PrayerMeta.label(id), minutes) }
        return PrayerAppSettings(
            city = settings.cityName,
            country = settings.countryName,
            latitude = settings.latitude,
            longitude = settings.longitude,
            timeZoneId = settings.timeZoneId,
            gregorianDate = today.toString(),
            hijriDate = PrayerCalculator.hijriText(PrayerCalculator.hijriFor(settings, today)),
            methodCode = method.code,
            methodName = method.name,
            asrMethod = settings.asrMethod,
            highLatRule = settings.highLatRule,
            hijriOffset = settings.hijriOffset,
            timeOffsets = offsets,
            adhanEnabled = settings.adhanEnabled,
            liveNotification = settings.liveNotification,
            vibration = settings.vibration,
            liveLeadMinutes = settings.liveLeadMinutes,
            use24Hour = settings.use24Hour,
            themeMode = settings.themeMode,
            showWeather = settings.showWeather,
            visiblePrayers = settings.visiblePrayers
        )
    }

    private fun parseIsoDate(value: String): LocalDate {
        val parts = value.trim().split("-")
        if (parts.size != 3) {
            throw AppFunctionInvalidArgumentException("التاريخ \"$value\" يجب أن يكون بصيغة yyyy-MM-dd.")
        }
        val year = parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        val day = parts[2].toIntOrNull()
        if (year == null || month == null || day == null) {
            throw AppFunctionInvalidArgumentException("التاريخ \"$value\" يجب أن يكون بصيغة yyyy-MM-dd.")
        }
        return runCatching { LocalDate(year, month, day) }.getOrElse {
            throw AppFunctionInvalidArgumentException("التاريخ \"$value\" غير صالح.")
        }
    }

    private fun remainingText(totalSeconds: Int): String {
        val seconds = totalSeconds.coerceAtLeast(0)
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return buildString {
            if (hours > 0) append("$hours ساعة")
            if (minutes > 0) {
                if (isNotEmpty()) append(" و")
                append("$minutes دقيقة")
            }
            if (hours == 0 && minutes == 0) {
                if (isNotEmpty()) append(" و")
                append("$secs ثانية")
            }
        }.ifEmpty { "0 ثانية" }
    }

    private fun canonicalRoute(screen: String): String? {
        val key = screen.trim().lowercase()
        return when (key) {
            "today", "\u0627\u0644\u064a\u0648\u0645" -> "today"
            "calendar", "\u0627\u0644\u062a\u0642\u0648\u064a\u0645" -> "calendar"
            "keys", "\u0627\u0644\u0645\u0641\u0627\u062a\u064a\u062d" -> "keys"
            "fiqh", "\u0627\u0644\u0641\u0642\u0647" -> "fiqh"
            "settings", "\u0627\u0644\u0636\u0628\u0637", "\u0627\u0644\u0625\u0639\u062f\u0627\u062f\u0627\u062a" -> "settings"
            "duas", "\u0627\u0644\u0623\u062f\u0639\u064a\u0629" -> "duas"
            "quran", "\u0627\u0644\u0642\u0631\u0622\u0646" -> "quran"
            "tasbih", "\u0627\u0644\u0645\u0633\u0628\u062d\u0629" -> "tasbih"
            "qibla", "\u0627\u0644\u0642\u0628\u0644\u0629" -> "qibla"
            "tasks", "\u0627\u0644\u0645\u0647\u0627\u0645" -> "tasks"
            "widgets", "\u0627\u0644\u0648\u062f\u062c\u062a" -> "widgets"
            "jinan", "\u0645\u0641\u0627\u062a\u064a\u062d \u0627\u0644\u062c\u0646\u0627\u0646", "\u0627\u0644\u062c\u0646\u0627\u0646" -> "jinan"
            "daily_deeds", "\u0623\u0639\u0645\u0627\u0644 \u0627\u0644\u064a\u0648\u0645", "\u0627\u0639\u0645\u0627\u0644 \u0627\u0644\u064a\u0648\u0645" -> "daily_deeds"
            "arc_calendar", "\u0642\u0648\u0633 \u0627\u0644\u062a\u0642\u0648\u064a\u0645", "\u062a\u0642\u0648\u064a\u0645 \u0627\u0644\u0642\u0648\u0633" -> "arc_calendar"
            else -> null
        }
    }
}
