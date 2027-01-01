package com.Nightjar.amsakkarrar.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.Nightjar.amsakkarrar.notifications.LiveNotificationManager
import com.Nightjar.amsakkarrar.notifications.SettingsLoader
import com.karrar.amsakiah.ui.theme.SkyTheme
import java.util.concurrent.TimeUnit

/**
 * عامل WorkManager أصلي لتحديث الودجت والإشعار الحي في الخلفية.
 *
 * لماذا WorkManager؟
 * - أندرويد يمنع تحديث الودجت أكثر من مرة كل 15 دقيقة عبر updatePeriodMillis،
 *   لذلك لا يمكن الاعتماد عليه للعدّاد التنازلي.
 * - العدّاد نفسه (الثواني) يعمل داخل الودجت عبر Chronometer أصلي مرتبط
 *   بـ SystemClock.elapsedRealtime وجهاز المستخدم، فلا يتوقف بين التحديثات.
 * - WorkManager يضمن تحديث النصوص (الصلاة القادمة، الهجري، شريط التقدم)
 *   بشكل دوري، ويكمل بعد إعادة التشغيل لأن مهامه محفوظة على القرص.
 */
class WidgetRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        runCatching { WidgetUpdater.updateAllSuspending(context) }
        runCatching { LiveNotificationManager.update(context) }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC = "karar_widget_refresh_periodic"
        private const val UNIQUE_NEXT_BOUNDARY = "karar_widget_refresh_boundary"

        /**
         * الاستباق الزمني لإنذار الودجت قبل موعد الصلاة: يُعاد البناء ‎2 ثانية‎ قبل
         * الصفر فتكون الصلاة التالية معروفة ومبنية مسبقًا — انتقال سلس بلا ومضة صفر/سالب.
         */
        const val PRE_SWITCH_LEAD_MS = 2_000L

        /** جدولة دورية كل 15 دقيقة (أقل مدة يسمح بها أندرويد) */
        fun ensurePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(false)
                .build()
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            runCatching {
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC,
                    // KEEP: لا تُعِد جدولة العمل كل تحديث (UPDATE كانت تصفّر
                    // موعده باستمرار فتمنع تنفيذه بانتظام).
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }

        /**
         * لا تُبقِ عاملًا دوريًا يعمل كل 15 دقيقة إن لم يكن هناك ودجت
         * مثبّت ولا إشعار حي مفعّل — وإلا استهلك بطارية بلا فائدة.
         */
        fun syncPeriodic(context: Context) {
            val appContext = context.applicationContext
            val needed = hasAnyWidget(appContext) ||
                runCatching { SettingsLoader.load(appContext).liveNotification }.getOrDefault(false)
            if (needed) {
                ensurePeriodic(appContext)
                // تحديث الطقس دوريًا في الخلفية حتى لا تبقى الودجت على طقس قديم.
                WeatherRefreshWorker.ensurePeriodic(appContext)
            } else {
                runCatching {
                    WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_PERIODIC)
                }
                WeatherRefreshWorker.cancel(appContext)
            }
        }

        /** هل هناك ودجت واحد على الأقل مثبّت على الشاشة؟ */
        fun hasAnyWidget(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return WIDGET_RECEIVERS.any { receiver ->
                manager.getAppWidgetIds(ComponentName(context, receiver)).isNotEmpty()
            }
        }

        /**
         * هل يعرض أي عنصر `Chronometer` يعدّ للحظة الصفر؟ (ودجت مثبّت أو إشعار حي)
         * — عليه يعتمد الإنذار الدقيق لمنع أي إطار سالب على العدّاد المعروض.
         */
        private fun hasCountdownDisplay(context: Context): Boolean =
            hasAnyWidget(context) ||
                runCatching { SettingsLoader.load(context).liveNotification }.getOrDefault(false)

        private val WIDGET_RECEIVERS = listOf(
            TodayWidgetReceiver::class.java,
            TimesWidgetReceiver::class.java,
            CountdownWidgetReceiver::class.java,
            HijriWidgetReceiver::class.java,
            ClockWidgetReceiver::class.java,
            JourneyWidgetReceiver::class.java,
            DailyDeedsWidgetReceiver::class.java,
        )

        /**
         * تحديث ما قبل انتهاء العدّاد (‎2 ثانية‎ قبل موعد الصلاة): إنذار دقيق أولًا
         * + شبكة أمان عبر WorkManager.
         *
         * لماذا؟ `Chronometer` في أندرويد لا يتوقف عند الصفر — بعد تجاوز الأساس
         * يعرض `-MM:SS` (‎`R.string.negative_duration`‎). وحتى لو أُعيد البناء عند
         * الصفر فقد تظهر ومضة `00:00` أو يبقى اسم الصلاة السابقة/الصلاة نفسها معلّقًا.
         * لذلك يُرسل الإنذار ‎2 ثانية‎ قبل الموعد، واللقطة (بهامش [PrayerSnapshotLoader.LEAD_CUTOFF_MS])
         * تكون قد انتقلت للصلاة التالية وبنَت هدف العدّاد الجديد — انتقال مبكر سلس
         * بلا صفر/سالب. وإن فشل الإنذار الدقيق (أو رُفض الإذن) تتولّى شبكة WorkManager
         * التنفيذ بأقرب وقت، وكل استدعاء لاحق لـ[scheduleBoundary] يستبدل الموعد القديم.
         *
         * @param delayMillis المدة من الآن حتى لحظة ما قبل الصلاة (المستدعي يحسبها من
         *   `nextTargetEpochMs - PRE_SWITCH_LEAD_MS` مع مهلة التموضع).
         */
        fun scheduleBoundary(context: Context, delayMillis: Long) {
            val appContext = context.applicationContext
            // حماية من أي حساب متبقّر: لا نجدول أبدًا أقل من ثانية.
            val delay = delayMillis.coerceAtLeast(1_000L)

            // إنذار دقيق عند وجود ودجت مثبّت **أو إشعار حي مفعّل** — كلاهما يعرض
            // Chronometer يعدّ للحظة الصفر، ولكلٍّ نافذة سالب لو تأخّر التحديث؛
            // وإلا لا نوقظ الجهاز من السكون بلا داعٍ ونكتفي بشبكة WorkManager.
            val exact = if (hasCountdownDisplay(appContext)) {
                runCatching { WidgetBoundaryAlarm.schedule(appContext, delay) }
                    .getOrDefault(false)
            } else {
                runCatching { WidgetBoundaryAlarm.cancel(appContext) }
                false
            }

            // عند نجاح الإنذار تكون الشبكة مجرد تأمين تُلغى بعد التحديث الناجح؛
            // وعند فشله تكون هي المسار الأساسي فتُقرَّب من الحد قدر الإمكان.
            val fallbackDelay = if (exact) {
                delay + BOUNDARY_FALLBACK_SLACK
            } else {
                delay + BOUNDARY_FALLBACK_SLACK_SOFT
            }

            val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                .setInitialDelay(fallbackDelay.coerceAtLeast(1_000L), TimeUnit.MILLISECONDS)
                .build()
            runCatching {
                WorkManager.getInstance(appContext).enqueueUniqueWork(
                    UNIQUE_NEXT_BOUNDARY,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }

        /**
         * جدولة تحديث عند التحوّل اللوني **التالي** (فجر/شروق/زوال/عصر/غروب/مغرب/شفق).
         *
         * لماذا إنذارًا منفصلًا عن حد العدّاد؟ ألوان الودجت والإشعار تُشتق من
         * الأوقات الفلكية الحقيقية، وانتقالاتها لا تقع بالضرورة عند حدّ صلاة
         * (الشروق، الشفق بعد المغرب +40د، ما قبل الفجر −45د). الاعتماد على
         * العامل الدوري وحده يُظهر اللون متغيّرًا حتى 15 دقيقة عن موعده،
         * وهو خلاف طلب «التغيير في موعده تمامًا». المسار مستقل عن إنذار
         * العدّاد فتبقى الجدولة مضبوطة لكليهما معًا.
         *
         * @param nowSeconds الثواني داخل اليوم بتوقيت المدينة (من اللقطة).
         * @param skyTimes خريطة أوقات اليوم الفلكية من قاعدة التطبيق الأصلية.
         */
        fun scheduleSkyTransition(
            context: Context,
            nowSeconds: Int,
            skyTimes: Map<String, Double>
        ) {
            if (skyTimes.isEmpty()) return
            val appContext = context.applicationContext
            // بلا ودجت ولا إشعار حي: لا داعي لوقظ الجهاز عند التحوّل.
            val needed = hasCountdownDisplay(appContext)
            if (!needed) {
                runCatching { WidgetBoundaryAlarm.cancelSky(appContext) }
                return
            }

            val next = SkyTheme.nextTransitionSecond(skyTimes, nowSeconds)
            // +250ms كي يبدأ البناء بعد لحظة التحوّل لا قبلها (لا لون مبكّر أبدًا).
            val delay = ((next - nowSeconds).coerceAtLeast(1) * 1000L) + 250L

            val exact = runCatching { WidgetBoundaryAlarm.scheduleSky(appContext, delay) }
                .getOrDefault(false)
            if (exact) return

            // بلا إنذار دقيق (رُفض الإذن): شبكة WorkManager كمسار احتياطي قريب.
            val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                .setInitialDelay((delay + SKY_FALLBACK_SLACK).coerceAtLeast(1_000L), TimeUnit.MILLISECONDS)
                .build()
            runCatching {
                WorkManager.getInstance(appContext).enqueueUniqueWork(
                    UNIQUE_NEXT_SKY,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }

        /**
         * جدولة مزامنة خفيفة لشريط التقدم ليتحرك تدريجيًا متزامنًا مع العد التنازلي
         * (نسبة 1% لكل خطوة بحد أدنى دقيقتين وأقصى 10 دقائق حفاظًا على البطارية).
         */
        fun scheduleProgressSync(
            context: Context,
            periodMillis: Long,
            remainingMillis: Long
        ) {
            val appContext = context.applicationContext
            if (!hasCountdownDisplay(appContext)) {
                runCatching { WidgetBoundaryAlarm.cancelProgress(appContext) }
                return
            }
            val stepMs = (periodMillis / 100L).coerceIn(120_000L, 600_000L)
            // إذا كان موعد الصلاة أقرب من الخطوة القادمة نترك إنذار الحدّ الدقيق يتولّى الأمر.
            if (stepMs >= remainingMillis - 20_000L) {
                runCatching { WidgetBoundaryAlarm.cancelProgress(appContext) }
                return
            }
            runCatching { WidgetBoundaryAlarm.scheduleProgress(appContext, stepMs) }
        }

        /**
         * مهلة شبكة الأمان بعد الحد. ‎0.8 ثانية‎ لتقليل نافذة السالب عند تعذّر الإنذار الدقيق.
         */
        private const val BOUNDARY_FALLBACK_SLACK = 800L

        /** نفس المهلة حين لا توفّر دقّة — هنا تكون الشبكة هي المسار الأساسي. */
        private const val BOUNDARY_FALLBACK_SLACK_SOFT = 400L

        /** مهلة شبكة الأمان بعد تحوّل اللون (هنا لا يوجد عدّاد يعرض السالب). */
        private const val SKY_FALLBACK_SLACK = 2_000L

        private const val UNIQUE_NEXT_SKY = "karar_widget_refresh_sky"
    }
}
