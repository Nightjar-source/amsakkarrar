package com.karrar.amsakiah.core.state

import com.karrar.amsakiah.core.astronomy.CityDatabase
import com.karrar.amsakiah.core.astronomy.NearbyCity
import com.karrar.amsakiah.core.astronomy.OfflineCity
import com.karrar.amsakiah.core.location.createLocationProvider
import com.karrar.amsakiah.core.location.fetchIpLocation
import com.karrar.amsakiah.core.settings.AppSettings
import com.karrar.amsakiah.core.settings.SettingsStorage
import com.karrar.amsakiah.core.settings.ThemeMode
import com.karrar.amsakiah.core.state.SettingsChangeBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
// مواءمة 2026-12: typealias `kotlinx.datetime.Clock/Instant` في datetime 0.7.1 لا تُحلّ
// أعضاء `Clock.System` (يُثبت خطأ `Unresolved reference 'System'`) — نستورد من stdlib مباشرة.
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

/**
 * النواة التشغيلية للدولة والعمليات — BUSINESS LOGIC خالصة بلا أي اعتماديات UI.
 *
 * قواعد القطع (UI-Free Core):
 * - لا استورد `androidx.compose.*` ولا أي Compose runtime/foundation.
 * - لا يوجد هنا أي مرجع للألوان، الخطوط، الشاشات، Compose Icons.
 * - الأنواع والأساليب في هذا الملف قابلة للتعديل وقابلة للاختبار على كل
 *   المنصات (بما فيها iOS/Desktop) بناءً على kotlinx.coroutines لوحدها.
 * - الواجهة تقرأ الحالة فقط عبر [onStateChanged] (Callback بسيط) وترسل الأحداث؛
 *   هذا هو الحد الفاصل AL.
 *
 * حدث: ألزم الواجهة المشاهدة للحالة:
 *   kernel.onStateChanged = { sync() }
 *   وعند كل عدّة state→UI من داخل الـKernel يجمع [notifyStateChanged].
 */
class AppKernel {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    /** تُستدعى بعد أي تعديل داخلي على الحالة — تستخدمها طبقة Compose للربط (snapshot). */
    var onStateChanged: (() -> Unit)? = null

    var settings: AppSettings = loadSettings()
        private set

    var now: Instant = Clock.System.now()
        private set

    var nearby: NearbyCity? = null
        private set

    var cityCount: Int = 0
        private set

    var locatingGps: Boolean = false
        private set

    var locatingIp: Boolean = false
        private set

    val locating: Boolean
        get() = locatingGps || locatingIp

    var lastLocationError: String? = null
        private set

    var jinanReady: Boolean = false
        private set

    fun markJinanReady() {
        jinanReady = true
        notifyStateChanged()
    }

    /** خدمة الموقع معطّلة في إعدادات النظام — تُعرض معها زر «تشغيل الموقع». */
    var locationServiceDisabled: Boolean = false
        private set

    var toast: ToastMessage? = null
        private set

    private var toastSeq = 0L

    /** حدث: إظهار تنبيه عائم جديد (معرّف متسلسل يمنع التكرار بنفس المفتاح). */
    fun showToast(
        text: String,
        kind: ToastKind = ToastKind.INFO,
        actionLabel: String? = null,
        section: ToastSection = defaultSectionFor(kind)
    ) {
        if (text.isBlank()) return
        toastSeq += 1
        toast = ToastMessage(toastSeq, text.trim(), kind, actionLabel, section)
        notifyStateChanged()
    }

    private fun defaultSectionFor(kind: ToastKind): ToastSection = when (kind) {
        ToastKind.LOCATION -> ToastSection.LOCATION_GPS
        else -> ToastSection.GENERAL
    }

    /** حدث: إخفاء التنبيه الحالي. */
    fun dismissToast() {
        toast = null
        notifyStateChanged()
    }

    private val externalSync: () -> Unit = {
        val stored = loadSettings()
        if (stored != settings) {
            settings = stored
            notifyStateChanged()
        }
    }

    init {
        SettingsChangeBus.addListener(externalSync)
    }

    /** لا تستدعيها في الواجهة؛ تُحوَّل للدالة من الحاوية إن لزم. */
    fun dispose() {
        SettingsChangeBus.removeListener(externalSync)
    }

    private fun notifyStateChanged() {
        onStateChanged?.invoke()
    }

    private fun loadSettings(): AppSettings = runCatching {
        val raw = SettingsStorage.read() ?: return@runCatching null
        val decoded = json.decodeFromString<AppSettings>(raw)
        val hasThemeMode = runCatching {
            json.parseToJsonElement(raw).jsonObject.containsKey("themeMode")
        }.getOrDefault(false)
        val migrated = if (hasThemeMode) {
            decoded
        } else {
            val wasDark = Regex("\"darkTheme\"\\s*:\\s*(true|false)")
                .find(raw)?.groupValues?.get(1) != "false"
            decoded.copy(themeMode = if (wasDark) ThemeMode.DARK else ThemeMode.SYSTEM)
        }
        val legacyKeys = listOf("reminderEnabled", "reminderPrayers", "reminderMinutes", "darkTheme")
        if (legacyKeys.any { raw.contains("\"$it\"") }) {
            runCatching { SettingsStorage.write(json.encodeToString(AppSettings.serializer(), migrated)) }
        }
        migrated
    }.getOrNull() ?: AppSettings()

    fun tick(now: Instant = Clock.System.now()) {
        this.now = now
        notifyStateChanged()
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        settings = transform(settings)
        persist()
        SettingsChangeBus.notifyChanged()
        notifyStateChanged()
    }

    fun reset() {
        settings = AppSettings()
        persist()
        SettingsChangeBus.notifyChanged()
        notifyStateChanged()
    }

    private fun persist() {
        runCatching { SettingsStorage.write(json.encodeToString(AppSettings.serializer(), settings)) }
    }

    /** تهيئة قاعدة المدن (أوفلاين) */
    suspend fun prepareCities() {
        val cities = CityDatabase.load()
        cityCount = cities.size
        notifyStateChanged()
    }

    /** اختيار مدينة يدويًا من القاعدة */
    fun selectCity(city: OfflineCity) {
        update {
            it.copy(
                cityName = city.name,
                countryName = city.country,
                latitude = city.lat,
                longitude = city.lon,
                timeZoneId = city.timeZoneId,
                useGps = false,
                locationSource = "manual",
                locationResolved = true
            )
        }
    }

    /** تحديد الموقع عبر GPS ثم مطابقة أقرب مدينة من القاعدة الأوفلاين */
    suspend fun detectLocation() {
        if (locatingGps) return
        locatingGps = true
        lastLocationError = null
        locationServiceDisabled = false
        notifyStateChanged()
        try {
            val provider = createLocationProvider()
            if (!provider.isAvailable()) {
                reportLocationError("خدمة الموقع غير متوفرة على هذا الجهاز")
                return
            }
            if (!provider.isLocationEnabled()) {
                locationServiceDisabled = true
                reportLocationError("خدمة الموقع معطّلة — شغّلها من إعدادات الجهاز", "تشغيل الموقع")
                return
            }
            if (!provider.hasPermission()) {
                reportLocationError("لم يُمنح إذن الموقع", "الإعدادات")
                return
            }
            val point = provider.currentLocation()
            if (point == null) {
                reportLocationError("تعذّر الحصول على إحداثيات الجهاز")
                return
            }
            val nearest = CityDatabase.nearest(point.lat, point.lon)
            nearby = nearest
            if (nearest != null) {
                update {
                    it.copy(
                        cityName = nearest.city.name,
                        countryName = nearest.city.country,
                        latitude = point.lat,
                        longitude = point.lon,
                        timeZoneId = nearest.city.timeZoneId,
                        useGps = true,
                        locationSource = "gps",
                        locationResolved = true
                    )
                }
                showToast("تم تحديد الموقع: ${nearest.city.name}", ToastKind.LOCATION, section = ToastSection.LOCATION_GPS)
            } else {
                reportLocationError("لم تُطابَق المدينة من القاعدة الأوفلاين")
            }
        } finally {
            locatingGps = false
            notifyStateChanged()
        }
    }

    /**
     * استشعار الموقع عبر الشبكة (IP) — مستقل تماماً عن GPS.
     */
    suspend fun detectLocationByIp() {
        if (locatingIp) return
        locatingIp = true
        lastLocationError = null
        notifyStateChanged()
        try {
            val ip = fetchIpLocation()
            if (ip == null) {
                reportLocationError("تعذّر استشعار الموقع عبر IP — تحقق من اتصال الإنترنت", section = ToastSection.LOCATION_IP)
                return
            }
            val nearest = CityDatabase.nearest(ip.latitude, ip.longitude)
            nearby = nearest
            val close = nearest?.takeIf { it.distanceKm <= 80.0 }
            val cityName = close?.city?.name ?: ip.city.ifBlank { settings.cityName }
            val countryName = close?.city?.country ?: ip.country.ifBlank { settings.countryName }
            val zone = ip.timeZoneId ?: close?.city?.timeZoneId ?: settings.timeZoneId
            update {
                it.copy(
                    cityName = cityName,
                    countryName = countryName,
                    latitude = ip.latitude,
                    longitude = ip.longitude,
                    timeZoneId = zone,
                    useGps = false,
                    locationSource = "ip",
                    locationResolved = true
                )
            }
            showToast("تم تحديد الموقع عبر IP: $cityName", ToastKind.LOCATION, section = ToastSection.LOCATION_IP)
        } finally {
            locatingIp = false
            notifyStateChanged()
        }
    }

    /**
     * الاكتشاف الذكي التلقائي للمدينة عند التشغيل — **GPS أولًا وبلا إنترنت**.
     *
     * الترتيب (طلب المالك 2026-12: «GPS الجهاز فورًا بدون أي إنترنت»):
     * 1) موقع الجهاز نفسه (آخر موقع معروف أو تحديث واحد) — يعمل في وضع الطيران تماماً.
     * 2) IP — احتياطي لا يعمل إلا عند توفر الإنترنت.
     * 3) تلميحات الجهاز الأوفلاين (المنطقة الزمنية/رمز الدولة) — بلا أي صلاحيات.
     *
     * القواعد:
     * - الاختيار اليدوي الصريح (`manual`) لا يُعاد فحصه أبداً.
     * - لا قفل دائم عند الفشل: إن لم يتحدد شيء يبقى `locationResolved = false`
     *   فيُعاد الاختبار في الإقلاع القادم (كما في الوصف أدناه)، لا تثبيت
     *   القيمة الافتراضية للأبد كما كان سابقاً.
     * - لا كبسولات إنذار في هذا المسار؛ الفشل الصامت لا يزعج المستخدم.
     */
    suspend fun autoDetectLocationOnStartup() {
        // المدينة اليدوية مقدَّسة — لا نعيد الفحص أبداً.
        if (settings.locationResolved && settings.locationSource == "manual") return

        // (1) GPS أولًا — فوري وبلا أي إنترنت.
        // يُجرَّب حتى لو كانت هناك مدينة IP سابقة، لأن طلب المالك «GPS الجهاز
        // فورًا» يعني ترقية التحديد التقريبي إلى موقع فعلي عند توفره.
        if (tryGpsSilently()) return

        // GPS غير متاح (إذن مرفوض/خدمة مغلقة/لا إشارة): نحترم المدينة المحفوظة
        // (IP أو تلميح الجهاز) ولا نكرّر طلب IP في كل إقلاع. الاستثناء tz_sim
        // لأنه تخمين خام يستحق الترقية عبر IP عند توفر الشبكة.
        if (settings.locationResolved && settings.locationSource != "tz_sim") return

        // (2) احتياطي: IP عند توفر الإنترنت.
        val ip = runCatching { fetchIpLocation() }.getOrNull()
        if (ip != null && (!settings.locationResolved || settings.locationSource == "tz_sim")) {
            val nearest = CityDatabase.nearest(ip.latitude, ip.longitude)
            nearby = nearest
            val close = nearest?.takeIf { it.distanceKm <= 80.0 }
            val cityName = close?.city?.name ?: ip.city.ifBlank { settings.cityName }
            val countryName = close?.city?.country ?: ip.country.ifBlank { settings.countryName }
            val zone = ip.timeZoneId ?: close?.city?.timeZoneId ?: settings.timeZoneId
            update {
                it.copy(
                    cityName = cityName,
                    countryName = countryName,
                    latitude = ip.latitude,
                    longitude = ip.longitude,
                    timeZoneId = zone,
                    useGps = false,
                    locationSource = "ip",
                    locationResolved = true
                )
            }
            showToast("تم تحديد مدينتك تلقائياً عبر IP: $cityName، $countryName", ToastKind.LOCATION, section = ToastSection.LOCATION_IP)
            return
        }

        val hints = runCatching {
            com.karrar.amsakiah.core.location.readOfflineLocationHints()
        }.getOrNull()
        if (hints != null && (hints.countryIso.isNotBlank() || hints.timeZoneId.isNotBlank()) && !settings.locationResolved) {
            val matchedCity = CityDatabase.findDefaultByTimeZoneOrCountry(hints.countryIso, hints.timeZoneId)
            val recMethod = CityDatabase.recommendedMethodForCountry(hints.countryIso, hints.timeZoneId)
            if (matchedCity != null) {
                update {
                    it.copy(
                        cityName = matchedCity.name,
                        countryName = matchedCity.country,
                        latitude = matchedCity.lat,
                        longitude = matchedCity.lon,
                        timeZoneId = matchedCity.timeZoneId,
                        methodCode = recMethod,
                        highLatRule = PrayerCalculator.autoHighLatForMethod(recMethod),
                        useGps = false,
                        locationSource = "tz_sim",
                        locationResolved = true
                    )
                }
                showToast(
                    "توقيت افتراضي (${matchedCity.name}، ${matchedCity.country}) — يمكنك اختيار محافظتك لاحقاً",
                    ToastKind.INFO,
                    section = ToastSection.SETTINGS
                )
                return
            }
        }
        // إن تعذّر كلاهما: لا نثبّت أي شيء — يبقى `locationResolved = false`
        // فيُعاد اختبار GPS ثم IP في الإقلاع القادم تلقائياً (لا قفل دائم).
    }

    /**
     * محاولة GPS **صامتة** عند الإقلاع — بلا إنترنت وبلا كبسولات إنذار.
     *
     * لماذا صامتة؟ عند الإقلاع قد لا يكون إذن الموقع ممنوحًا بعد أو تكون
     * خدمة الموقع معطّلة؛ رسالة خطأ في هذه اللحظة إزعاج بلا فائدة، والاحتياطي
     * (IP ثم تلميحات الجهاز) يتكفّل بالمتابعة.
     *
     * تُعيد true فقط عند نجاح مطابقة مدينة فعلية؛ والمهلة 10 ثوانٍ تمنع
     * تعليق الإقلاع إن لم يصل تحديث الموقع (آخر موقع معروف يعود فوراً عادةً).
     */
    private suspend fun tryGpsSilently(): Boolean {
        if (locatingGps) return false
        locatingGps = true
        try {
            // لا نبتلع `CancellationException` — إلغاء الجلسة يجب أن يمرّ كما هو.
            val maybePoint = try {
                val provider = createLocationProvider()
                if (!provider.isAvailable() || !provider.isLocationEnabled() || !provider.hasPermission()) {
                    null
                } else {
                    withTimeoutOrNull(10_000L) { provider.currentLocation() }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            val point = maybePoint ?: return false

            val maybeNearest = try {
                CityDatabase.nearest(point.lat, point.lon)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            val nearest = maybeNearest ?: return false

            nearby = nearest
            update {
                it.copy(
                    cityName = nearest.city.name,
                    countryName = nearest.city.country,
                    latitude = point.lat,
                    longitude = point.lon,
                    timeZoneId = nearest.city.timeZoneId,
                    useGps = true,
                    locationSource = "gps",
                    locationResolved = true
                )
            }
            showToast(
                "تم تحديد الموقع: ${nearest.city.name}",
                ToastKind.LOCATION,
                section = ToastSection.LOCATION_GPS
            )
            return true
        } finally {
            locatingGps = false
        }
    }

    /** يُسجّل الخطأ في الحالة ويُظهره ككبسولة عائمة — لا إغلاق للتطبيق أبدًا. */
    private fun reportLocationError(
        message: String,
        actionLabel: String? = null,
        section: ToastSection = ToastSection.LOCATION_GPS
    ) {
        lastLocationError = message
        showToast(message, ToastKind.ERROR, actionLabel, section)
    }

    /**
     * مزامنة صامتة لحالتبل الموقع في النظام — بلا واجهة وبلا toast:
     * تُستدعى عند عودة التطبيق للمقدمة، فإن صار الموقع مفعّلًا تزيل العلامة
     * والتنبيه القديم حتى لا تبقى كبسولة «خدمة الموقع معطّلة» معلقة بعد تفعيله.
     * تعيد true إن كان الموقع مفعّلًا الآن.
     */
    fun syncLocationSystemState(): Boolean {
        val provider = runCatching { createLocationProvider() }.getOrNull() ?: return false
        val enabled = provider.isLocationEnabled()
        if (enabled && locationServiceDisabled) {
            locationServiceDisabled = false
            lastLocationError = null
            if (toast?.kind == ToastKind.ERROR) toast = null
            notifyStateChanged()
        }
        return enabled
    }

    /** يفتح إعدادات خدمة الموقع في النظام (أندرويد) عقب كشف تعطيلها. */
    fun openSystemLocationSettings() {
        runCatching { createLocationProvider().openLocationSettings() }
    }

    fun clearLocationError() {
        lastLocationError = null
        locationServiceDisabled = false
        notifyStateChanged()
    }

    /** تهيئة محتوى مفاتيح الجنان — تُستدعى مرة واحدة من شاشة «المفاتيح». */
    private val jinanMutex = Mutex()

    suspend fun prepareJinanContent() {
        if (jinanReady) return
        // Single-flight على خيط خلفي: كل قراءة وتفكيك JSON لكتب مفاتيح الجنان والقرآن خارج الخيط الرئيسي.
        jinanMutex.withLock {
            if (jinanReady) return
            withContext(Dispatchers.Default) {
                runCatching {
                    val bytes = com.karrar.amsakiah.resources.Res.readBytes("files/content_texts.json")
                    com.karrar.amsakiah.core.jinan.JinanContentTexts.load(bytes)
                    val quranBytes = com.karrar.amsakiah.resources.Res.readBytes("files/quran_texts.json")
                    com.karrar.amsakiah.core.quran.QuranTexts.load(quranBytes)
                    markJinanReady()
                }
            }
        }
    }
}
