package com.Nightjar.amsakkarrar.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.Nightjar.amsakkarrar.notifications.LiveNotificationManager
import com.Nightjar.amsakkarrar.notifications.SettingsLoader
import com.karrar.amsakiah.core.settings.AppDataStore
import com.karrar.amsakiah.core.weather.fetchWeather
import java.util.concurrent.TimeUnit

/**
 * عامل تحديث الطقس في الخلفية (WorkManager دوري بشرط توفر الشبكة).
 *
 * لماذا؟
 * - شاشة «اليوم» تجلب الطقس فقط وهي في المقدمة (RESUMED)، فإن لم يفتح المستخدم
 *   التطبيق تبقى الودجت تعرض طقسًا قديمًا/فارغًا.
 * - الودجت تقرأ `AppDataStore.readWeatherSummary/Code` — فهذا العامل يحدّث نفس
 *   المخزن دوريًا ثم يعيد بناء الودجت والإشعار الحي فورًا.
 * - يُشغَّل فقط عند وجود ودجت مثبّت أو إشعار حي مفعّل (`WidgetRefreshWorker.syncPeriodic`).
 * - يحدّث كل 30 دقيقة (أقل من دورة شاشة اليوم 20 دقيقة كحد مقبول للخلفية)،
 *   ويعتمد Open-Meteo بدون مفاتيح، ومع فشل الشبكة لا يمسح القيمة القديمة.
 */
class WeatherRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val settings = runCatching { SettingsLoader.load(context) }.getOrNull() ?: return Result.success()
        if (!settings.showWeather) return Result.success()

        val fresh = runCatching {
            fetchWeather(settings.latitude, settings.longitude)
        }.getOrNull() ?: return Result.success()

        runCatching {
            val summary = com.karrar.amsakiah.ui.sky.WeatherVisuals.summary(fresh.temperatureC, fresh.code)
            AppDataStore.writeWeather(summary, fresh.code)
        }
        // إعادة رسم الودجت والإشعار بالطقس الجديد فورًا.
        runCatching { WidgetUpdater.updateAllSuspending(context) }
        runCatching { LiveNotificationManager.update(context) }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC = "karar_weather_refresh_periodic"

        /** جدولة دورية كل 30 دقيقة بشرط وجود اتصال شبكي. */
        fun ensurePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(30, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            runCatching {
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }

        fun cancel(context: Context) {
            runCatching {
                WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC)
            }
        }
    }
}
