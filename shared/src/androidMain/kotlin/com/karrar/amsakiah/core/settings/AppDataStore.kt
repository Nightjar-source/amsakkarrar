package com.karrar.amsakiah.core.settings

import android.content.Context
import android.content.Intent
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.karrar.amsakiah.core.AndroidAppContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.concurrent.ConcurrentHashMap

/**
 * **AppDataStore** — النظام الرسمي الموحّد للتخزين (Jetpack DataStore 1.3.0 المستقر،
 *创始人836-11-17).
 *
 * - ملف واحد `app_settings.preferences_pb` لكل مفاتيح التطبيق.
 * - **كاش ذاكرة فوري** عبر [ConcurrentHashMap] — القراءة `O(1)` بلا أي تعليق للواجهة.
 * - **ترحيل تلقائي** لكل بيانات SharedPreferences القديمة عند أول تشغيل (مرة واحدة).
 * - الكتابة تُطبَّق في الكاش فورًا ثم تُرسل إلى DataStore على [Dispatchers.IO].
 *
 * يخدم: الإعدادات · نمط الودجت · حالة إشعار العدّاد · علامة صلاحية الموقع.
 */
val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

object AppDataStore {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = ConcurrentHashMap<String, Any>()
    private const val MIGRATED = "__karar_datastore_migrated_v1"
    private const val LIVE_PREFS = "karar_live_state"
    private const val SP_DISMISSED_UNTIL = "dismissed_until"

    @Volatile
    private var initialized = false

    // مفاتيح DataStore الرسمية
    private val KEY_SETTINGS = stringPreferencesKey("app_settings_json")
    private val KEY_WIDGET_STYLE = stringPreferencesKey("widget_style")
    private val KEY_DISMISSED_UNTIL = longPreferencesKey("live_dismissed_until")
    private val KEY_LOCATION_ASKED = booleanPreferencesKey("location_asked")

    /** تحميل مسبق متزامن + ترحيل لمرة واحدة — يُستدعى من MainActivity قبل setContent. */
    fun initialize(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appContext = context.applicationContext
            runBlocking(Dispatchers.IO) {
                runCatching {
                    val prefs = appContext.appDataStore.data.first()
                    prefs[KEY_SETTINGS]?.let { cache[KEY_SETTINGS.name] = it }
                    prefs[KEY_WIDGET_STYLE]?.let { cache[KEY_WIDGET_STYLE.name] = it }
                    prefs[KEY_DISMISSED_UNTIL]?.let { cache[KEY_DISMISSED_UNTIL.name] = it }
                    prefs[KEY_LOCATION_ASKED]?.let { cache[KEY_LOCATION_ASKED.name] = it }
                    if (prefs[booleanPreferencesKey(MIGRATED)] != true) {
                        migrateLegacy(appContext)
                        appContext.appDataStore.edit { it[booleanPreferencesKey(MIGRATED)] = true }
                    }
                }
            }
            // SharedPreferences هو مصدر الحقيقة لوقت إخفاء الإشعار الحي: يُكتب
            // متزامنًا من مستقبل السحب في الخلفية حتى لا يضيع عند قتل العملية قبل
            // اكتمال كتابة DataStore غير المتزامنة.
            runCatching {
                val sp = appContext.getSharedPreferences(LIVE_PREFS, Context.MODE_PRIVATE)
                if (sp.contains(SP_DISMISSED_UNTIL)) {
                    val spValue = sp.getLong(SP_DISMISSED_UNTIL, 0L)
                    val dsValue = cache[KEY_DISMISSED_UNTIL.name] as? Long ?: 0L
                    val value = if (spValue != dsValue) spValue else dsValue
                    cache[KEY_DISMISSED_UNTIL.name] = value
                    if (spValue != dsValue) {
                        runBlocking(Dispatchers.IO) {
                            runCatching { appContext.appDataStore.edit { it[KEY_DISMISSED_UNTIL] = value } }
                        }
                    }
                } else {
                    (cache[KEY_DISMISSED_UNTIL.name] as? Long)?.takeIf { it != 0L }?.let {
                        sp.edit().putLong(SP_DISMISSED_UNTIL, it).commit()
                    }
                }
            }
            initialized = true
        }
    }

    /** ترحيل كل SharedPreferences القديمة دون فقد أي بيانات. */
    private suspend fun migrateLegacy(context: Context) {
        runCatching {
            context.getSharedPreferences("karar_settings", Context.MODE_PRIVATE)
                .getString("app_settings_json", null)?.let {
                    cache[KEY_SETTINGS.name] = it
                    context.appDataStore.edit { p -> p[KEY_SETTINGS] = it }
                }
        }
        runCatching {
            context.getSharedPreferences("karar_widget_style", Context.MODE_PRIVATE).all.forEach { (k, v) ->
                if (v is String) {
                    val key = if (k == "style") KEY_WIDGET_STYLE else stringPreferencesKey(k)
                    cache[key.name] = v
                    context.appDataStore.edit { p -> p[key] = v }
                }
            }
        }
        runCatching {
            context.getSharedPreferences("karar_live_state", Context.MODE_PRIVATE)
                .getLong("dismissed_until", 0L).takeIf { it != 0L }?.let {
                    cache[KEY_DISMISSED_UNTIL.name] = it
                    context.appDataStore.edit { p -> p[KEY_DISMISSED_UNTIL] = it }
                }
        }
        runCatching {
            context.getSharedPreferences("karar_permissions", Context.MODE_PRIVATE)
                .getBoolean("location_asked", false).takeIf { it }?.let {
                    cache[KEY_LOCATION_ASKED.name] = it
                    context.appDataStore.edit { p -> p[KEY_LOCATION_ASKED] = true }
                }
        }
    }

    // ---- إعدادات التطبيق (قراءة مباشرة من SharedPreferences بلا كاش قديم) ----
    fun readSettings(): String? {
        val context = AndroidAppContext.optional() ?: return cache[KEY_SETTINGS.name] as? String
        // قراءة مباشرة من SharedPreferences المحدّثة فوراً في الذاكرة لتزامن فوري مع الودجت والإشعارات
        val spValue = runCatching {
            context.getSharedPreferences("karar_settings", Context.MODE_PRIVATE)
                .getString("app_settings_json", null)
        }.getOrNull()
        if (!spValue.isNullOrBlank()) {
            cache[KEY_SETTINGS.name] = spValue
            return spValue
        }
        val cached = cache[KEY_SETTINGS.name] as? String
        if (cached != null) return cached
        return runCatching {
            runBlocking(Dispatchers.IO) {
                context.appDataStore.data.first()[KEY_SETTINGS]
            }?.also { cache[KEY_SETTINGS.name] = it }
        }.getOrNull()
    }

    fun writeSettings(value: String) {
        cache[KEY_SETTINGS.name] = value
        val ctx = AndroidAppContext.optional()
        runCatching {
            ctx?.getSharedPreferences("karar_settings", Context.MODE_PRIVATE)
                ?.edit()?.putString("app_settings_json", value)?.apply()
        }
        writeString(KEY_SETTINGS, value)
        notifySettingsChanged(ctx)
    }

    // ---- مزامنة الطقس للودجت فوراً (مفاتيح مستقلة بلا كاش مشترك مع النمط) ----
    fun writeWeather(summary: String, code: Int) {
        val ctx = AndroidAppContext.optional() ?: return
        val sp = ctx.getSharedPreferences("karar_weather_cache", Context.MODE_PRIVATE)
        val oldSummary = sp.getString("summary", "") ?: ""
        val oldCode = sp.getInt("code", -1)
        if (oldSummary == summary && oldCode == code) return
        sp.edit()
            .putString("summary", summary)
            .putInt("code", code)
            .apply()
        notifySettingsChanged(ctx)
    }

    fun readWeatherSummary(): String {
        val ctx = AndroidAppContext.optional() ?: return ""
        return runCatching {
            ctx.getSharedPreferences("karar_weather_cache", Context.MODE_PRIVATE)
                .getString("summary", "") ?: ""
        }.getOrDefault("")
    }

    fun readWeatherCode(): Int? {
        val ctx = AndroidAppContext.optional() ?: return null
        val code = runCatching {
            ctx.getSharedPreferences("karar_weather_cache", Context.MODE_PRIVATE)
                .getInt("code", -1)
        }.getOrDefault(-1)
        return if (code >= 0) code else null
    }

    private fun notifySettingsChanged(ctx: Context?) {
        runCatching {
            ctx?.let { appContext ->
                val intent = Intent("com.Nightjar.amsakkarrar.ACTION_SETTINGS_CHANGED")
                    .setPackage(appContext.packageName)
                    .setClassName(appContext.packageName, "com.Nightjar.amsakkarrar.widget.SettingsChangeReceiver")
                appContext.sendBroadcast(intent)
            }
        }
    }

    // ---- نمط الودجت (عام + لكل appWidgetId) ----
    fun readWidgetStyle(key: String): String? {
        val cached = cache[key] as? String ?: cache[KEY_WIDGET_STYLE.name] as? String
        if (cached != null) return cached
        val context = AndroidAppContext.optional() ?: return null
        val spValue = runCatching {
            val sp = context.getSharedPreferences("karar_widget_style", Context.MODE_PRIVATE)
            sp.getString(key, null) ?: sp.getString("style", null)
        }.getOrNull()
        if (!spValue.isNullOrBlank()) {
            cache[key] = spValue
            return spValue
        }
        return runCatching {
            val prefKey = if (key == "style") KEY_WIDGET_STYLE else stringPreferencesKey(key)
            runBlocking(Dispatchers.IO) {
                val prefs = context.appDataStore.data.first()
                prefs[prefKey]?.also { cache[prefKey.name] = it }
                    ?: prefs[KEY_WIDGET_STYLE]?.also { cache[KEY_WIDGET_STYLE.name] = it }
            }
        }.getOrNull()
    }

    fun writeWidgetStyle(key: String, value: String) {
        val prefKey = if (key == "style") KEY_WIDGET_STYLE else stringPreferencesKey(key)
        val changed = (cache[prefKey.name] as? String) != value
        cache[prefKey.name] = value
        cache[key] = value
        val ctx = AndroidAppContext.optional()
        runCatching {
            ctx?.getSharedPreferences("karar_widget_style", Context.MODE_PRIVATE)
                ?.edit()?.putString(key, value)?.apply()
        }
        writeString(prefKey, value)
        // تزامن فوري: تغيير نمط الودجت يُحدّث الودجتات والإشعار لحظيًا.
        // المفاتيح الداخلية (__live_was_enabled) لا تُطلق البث حتى لا تتكرر الدورة مع
        // مستقبل تغيير الإعدادات الذي يستدعي الإشعار الحي بدوره.
        if (changed && !key.startsWith("__")) notifySettingsChanged(ctx)
    }

    // ---- حالة إخفاء الإشعار ----
    fun readDismissedUntil(): Long {
        cache[KEY_DISMISSED_UNTIL.name]?.let { return it as Long }
        val ctx = AndroidAppContext.optional() ?: return 0L
        // قراءة متزامنة من SharedPreferences عند بدء عملية جديدة (مستقبل/عامل خلفية)
        // حتى لا ينسى التطبيق أن المستخدم سحب الإشعار فيعيد نشره.
        val spValue = runCatching {
            ctx.getSharedPreferences(LIVE_PREFS, Context.MODE_PRIVATE)
                .getLong(SP_DISMISSED_UNTIL, 0L)
        }.getOrDefault(0L)
        cache[KEY_DISMISSED_UNTIL.name] = spValue
        if (spValue != 0L) return spValue
        return runCatching {
            runBlocking(Dispatchers.IO) {
                ctx.appDataStore.data.first()[KEY_DISMISSED_UNTIL] ?: 0L
            }
        }.getOrDefault(0L).also { cache[KEY_DISMISSED_UNTIL.name] = it }
    }

    fun writeDismissedUntil(value: Long) {
        cache[KEY_DISMISSED_UNTIL.name] = value
        val ctx = AndroidAppContext.optional()
        // كتابة متزامنة مضمونة قبل انتهاء onReceive (حتى لو قُتلت العملية فورًا).
        runCatching {
            ctx?.getSharedPreferences(LIVE_PREFS, Context.MODE_PRIVATE)
                ?.edit()?.putLong(SP_DISMISSED_UNTIL, value)?.commit()
        }
        if (ctx == null) return
        scope.launch { runCatching { ctx.appDataStore.edit { it[KEY_DISMISSED_UNTIL] = value } } }
    }

    // ---- علامة سؤال الموقع ----
    fun locationAsked(): Boolean = cache[KEY_LOCATION_ASKED.name] as? Boolean ?: false
    fun markLocationAsked() {
        cache[KEY_LOCATION_ASKED.name] = true
        scope.launch { runCatching { AndroidAppContext.require().appDataStore.edit { it[KEY_LOCATION_ASKED] = true } } }
    }

    private fun writeString(key: androidx.datastore.preferences.core.Preferences.Key<String>, value: String) {
        cache[key.name] = value
        scope.launch { runCatching { AndroidAppContext.require().appDataStore.edit { it[key] = value } } }
    }
}
