package com.Nightjar.amsakkarrar.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.Nightjar.amsakkarrar.MainActivity
import com.Nightjar.amsakkarrar.R
import com.Nightjar.amsakkarrar.widget.ArcBackground
import kotlinx.datetime.toLocalDateTime

/**
 * بناء الإشعارين بتصميم `widgetsnotifications.html` — RemoteViews مخصّص 100%.
 *
 * **القرار:** RemoteViews مخصّص 100% بخلفية سماء كاملة العرض من `ArcBackground`
 * — نفس خلفية شاشة «اليوم» والودجت في اللحظة نفسها. لا `BigTextStyle`.
 *
 * نستخدم `DecoratedCustomViewStyle` **عمدًا** (أُضيف في v1.3.15): يمنح رأس
 * البطاقة وزواياها وسهم التوسيع مظهر النظام الأصلي على كل واجهة شركة
 * (سامسونج One UI، شاومي HyperOS، أوبو ColorOS، هواوي EMUI، غوغل Pixel)
 * ويمنع قصّ الحواف على بعض الـOEM. وأُزيل `setColorized(true)` في الوقت نفسه
 * لأنه كان يصبغ البطاقة كلها ويُظهر حواف مقطوعة. الارتفاع يُشتق من المحتوى
 * فقط — لا ارتفاعات مثبّتة — والتوسيع/الطيّ يتبع تسلسل بطاقة النظام.
 *
 * 1) الإشعار الحي «رمضان مباشر» (`notification_live.xml`):
 *    - المحتوى فقط (لا رأس نظام): الصف العلوي «باقي على …» + الوقت المستهدف،
 *      والعمود الأيمن «متبقي» + Chronometer أصلي (`setChronometerCountDown`)
 *      — يعدّ بنفسه بلا خدمة أو بث.
 *    - شريط تقدم **بيضوي سميك 28dp** — يُرسم كصورة كاملة (تدرّج نهاري/ليلي)
 *      عبر [ArcBackground.progressBitmap]، لتفادي عطل `ProgressBar`/`layer-list`
 *      على Samsung One UI (كان يظهر كـ«حبة داكنة مصمتة» بلا تعبئة مرئية).
 * 2) إشعار الأذان (`notification_prayer.xml`): ناقوس + «حان الآن موعد …»
 *    + «تقبل الله طاعتكم» + مربعا «الوقت الحالي» و«الصلاة القادمة».
 *
 * في كلٍّ منهما: نسخة مكثّفة (قبل التوسيع) ونسخة كبيرة (بعد السحب) بنفس الهوية.
 * المحتوى والأوقات تتبع **ضبط المستخدم** — أي الصلاة بداخل عدّاده + الإشعار
 * يظهر فقط ضمن الصلوات المفعلة عنده (`liveIds` من `PrayerCalculator` — نفس ما
 * يظهر في شاشة «اليوم» والودجت).
 */
object NotificationDesign {

    const val LIVE_ID = 3100
    const val PRAYER_ID = 3101

    fun contentIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        900,
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /**
     * يُستدعى عند سحب الإشعار الحي أو إخفائه من النظام.
     * بدونه يعيد التحديث الدوري نشره كل 15 دقيقة — وهو ما يزعج المستخدم.
     */
    private fun liveDismissIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        901,
        Intent(context, LiveDismissReceiver::class.java).apply {
            action = LiveDismissReceiver.ACTION_DISMISS
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // ---------------------------------------------------------------
    //  الإشعار الحي
    // ---------------------------------------------------------------
    fun buildLive(
        context: Context,
        snapshot: PrayerSnapshot,
        alertNow: Boolean = false
    ): Notification {
        val remaining = snapshot.remainingSeconds.coerceAtLeast(0)
        val dominant = ArcBackground.dominantColorArgb(snapshot.nowSeconds, snapshot.skyTimes)

        // على أندرويد 16+ (API 36+) وعند تفعيل صلاحية الإشعارات الحية المرقّاة (Promoted Ongoing):
        // يشترط أندرويد عدم إرفاق RemoteViews كي يظهر الإشعار في شاشة القفل، شريط الحالة، وأعلى اللوحة / Now Bar!
        if (android.os.Build.VERSION.SDK_INT >= 36) {
            val nm = context.getSystemService(android.app.NotificationManager::class.java)
            val canPromote = runCatching { nm?.canPostPromotedNotifications() == true }.getOrDefault(false)
            if (canPromote) {
                val promoted = buildPromotedLiveApi36(context, snapshot, remaining, dominant, alertNow)
                if (promoted != null) return promoted
            }
        }

        // للإصدارات الأقدم أو عند تعطيل الترقية من النظام: بطاقة مخصصة بخلفية القوس الزمنية المستديرة المتطابقة مع المنسدلة
        val compactViews = liveViews(context, snapshot, compact = true)
        val fullViews = liveViews(context, snapshot, compact = false)

        val builder = NotificationCompat.Builder(context, NotificationChannels.LIVE)
            .setSmallIcon(R.drawable.ic_notif_small)
            .setContentTitle("باقي على ${snapshot.nextLabel}")
            .setContentText("الموعد ${snapshot.nextTime} · ${snapshot.city}")
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactViews)
            .setCustomBigContentView(fullViews)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            // قابل للسحب والإخفاء من قبل المستخدم (وليس Ongoing) حتى لا يعلق في الخلفية؛
            // و`deleteIntent` يسجّل الإخفاء فيمنع إعادة نشره. شرط الترقية على API 36 وحده يفرض Ongoing.
            .setOngoing(false)
            // ينطق بصوت إشعارات الهاتف العادي عند أول ظهور (أو تجربة/نافذة جديدة)، ويصمت عند تحديثات التقدم اللاحقة.
            .setOnlyAlertOnce(!alertNow)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(dominant)
            .setContentIntent(contentIntent(context))
            .setDeleteIntent(liveDismissIntent(context))

        if (android.os.Build.VERSION.SDK_INT >= 36) {
            runCatching { builder.setRequestPromotedOngoing(true) }
        }
        return builder.build()
    }

    @androidx.annotation.RequiresApi(36)
    private fun buildPromotedLiveApi36(
        context: Context,
        snapshot: PrayerSnapshot,
        remainingSeconds: Int,
        dominantColor: Int,
        alertNow: Boolean
    ): Notification? = runCatching {
        val nowWallMs = System.currentTimeMillis()
        val targetMs = if (snapshot.nextTargetEpochMs > nowWallMs) {
            snapshot.nextTargetEpochMs
        } else {
            nowWallMs + snapshot.remainingMillis.coerceAtLeast(1_000L)
        }
        val liveProgress = if (snapshot.periodStartEpochMs > 0L && snapshot.nextTargetEpochMs > snapshot.periodStartEpochMs) {
            ((nowWallMs - snapshot.periodStartEpochMs).toDouble() /
                (snapshot.nextTargetEpochMs - snapshot.periodStartEpochMs).toDouble()).toFloat()
        } else {
            snapshot.periodProgress
        }
        val elapsedPct = (liveProgress * 100f).toInt().coerceIn(0, 100)
        val remainingPct = (100 - elapsedPct).coerceIn(1, 100)
        val trackDoneColor = if (snapshot.isDaytime) 0xFFFFCA28.toInt() else 0xFF80A1D4.toInt()
        val trackRestColor = 0x38FFFFFF

        val segments = ArrayList<Notification.ProgressStyle.Segment>(2).apply {
            if (elapsedPct > 0) {
                add(Notification.ProgressStyle.Segment(elapsedPct).setColor(trackDoneColor))
            }
            add(Notification.ProgressStyle.Segment(remainingPct).setColor(trackRestColor))
        }
        val progressStyle = Notification.ProgressStyle()
            .setStyledByProgress(true)
            .setProgress(elapsedPct)
            .setProgressSegments(segments)
            .setProgressTrackerIcon(
                android.graphics.drawable.Icon.createWithResource(
                    context,
                    if (snapshot.isDaytime) R.drawable.ic_notif_flame else R.drawable.ic_notif_moon
                )
            )

        val hrs = remainingSeconds / 3600
        val mins = (remainingSeconds % 3600) / 60
        val shortChip = if (hrs > 0) {
            "${snapshot.nextLabel} ${hrs}س ${mins}د"
        } else {
            "${snapshot.nextLabel} ${mins.coerceAtLeast(1)}د"
        }

        Notification.Builder(context, NotificationChannels.LIVE)
            .setSmallIcon(R.drawable.ic_notif_small)
            .setContentTitle("باقي على ${snapshot.nextLabel}")
            .setContentText("الموعد ${snapshot.nextTime} · ${snapshot.city}")
            .setSubText(snapshot.periodStartLabel)
            .setShortCriticalText(shortChip)
            .setStyle(progressStyle)
            .setWhen(targetMs)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setRequestPromotedOngoing(true)
            .setOnlyAlertOnce(!alertNow)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setColor(dominantColor)
            .setContentIntent(contentIntent(context))
            .setDeleteIntent(liveDismissIntent(context))
            .build()
    }.getOrNull()

    private fun notifInk(snapshotNowSeconds: Int, skyTimes: Map<String, Double>): Triple<Int, Int, Int> {
        val (top, bottom, _) = com.karrar.amsakiah.ui.theme.SkyTheme.getDynamicSkyColors(
            snapshotNowSeconds.toFloat(), skyTimes
        )
        // مطابق حرفيًا للمزج الفعلي في ArcBackground.renderNotifBackground (72% سماء أعلى + 64% أسفل فوق داكن).
        val blendedTop = com.karrar.amsakiah.ui.theme.blendOver(
            top, androidx.compose.ui.graphics.Color(0xFF0E1424), 0.72f
        )
        val blendedBottom = com.karrar.amsakiah.ui.theme.blendOver(
            bottom, androidx.compose.ui.graphics.Color(0xFF090D18), 0.64f
        )
        val mid = androidx.compose.ui.graphics.lerp(blendedTop, blendedBottom, 0.5f)
        val palette = com.karrar.amsakiah.ui.theme.resolveSkyInk(mid)
        val toArgb: (androidx.compose.ui.graphics.Color) -> Int = { c ->
            android.graphics.Color.argb(
                (c.alpha * 255).toInt().coerceIn(0, 255),
                (c.red * 255).toInt().coerceIn(0, 255),
                (c.green * 255).toInt().coerceIn(0, 255),
                (c.blue * 255).toInt().coerceIn(0, 255)
            )
        }
        return Triple(toArgb(palette.primary), toArgb(palette.secondary), toArgb(palette.accent))
    }

    private fun liveViews(
        context: Context,
        snapshot: PrayerSnapshot,
        compact: Boolean
    ): RemoteViews {
        val isDay = snapshot.isDaytime
        val remaining = snapshot.remainingSeconds.coerceAtLeast(0)
        val layout = if (compact) R.layout.notification_live_compact else R.layout.notification_live
        val (primary, secondary, accent) = notifInk(snapshot.nowSeconds, snapshot.skyTimes)

        return RemoteViews(context.packageName, layout).apply {
            val notifBmp = if (compact) {
                ArcBackground.renderNotifBackground(snapshot.nowSeconds, widthPx = 720, heightPx = 180, cornerRadiusPx = 36f, skyTimes = snapshot.skyTimes)
            } else {
                ArcBackground.renderNotifBackground(snapshot.nowSeconds, widthPx = 720, heightPx = 360, cornerRadiusPx = 44f, skyTimes = snapshot.skyTimes)
            }
            setViewVisibility(R.id.notif_bg_image, android.view.View.VISIBLE)
            setImageViewBitmap(R.id.notif_bg_image, notifBmp)
            if (compact) {
                setTextViewText(R.id.live_label, "باقي على ${snapshot.nextLabel} · ${snapshot.nextTime}")
                setTextColor(R.id.live_label, primary)
            } else {
                setTextViewText(R.id.live_label, "باقي على ${snapshot.nextLabel}")
                setTextViewText(R.id.live_target, snapshot.nextTime)
                setTextColor(R.id.live_label, secondary)
                setTextColor(R.id.live_target, primary)
                runCatching { setTextColor(R.id.live_remaining_label, secondary) }
            }
            // عدّاد تنازلي متزامن بالمللي ثانية مع شريط التقدم لحظة بناء البطاقة.
            val nowWallMs = System.currentTimeMillis()
            val liveRemainingMs = if (snapshot.nextTargetEpochMs > nowWallMs) {
                (snapshot.nextTargetEpochMs - nowWallMs).coerceAtLeast(1_000L)
            } else {
                snapshot.remainingMillis.coerceAtLeast(1_000L)
            }
            val liveProgress = if (snapshot.periodStartEpochMs > 0L && snapshot.nextTargetEpochMs > snapshot.periodStartEpochMs) {
                ((nowWallMs - snapshot.periodStartEpochMs).toDouble() /
                    (snapshot.nextTargetEpochMs - snapshot.periodStartEpochMs).toDouble()).toFloat()
            } else {
                snapshot.periodProgress
            }
            setChronometerCountDown(R.id.live_chrono, true)
            setChronometer(
                R.id.live_chrono,
                SystemClock.elapsedRealtime() + liveRemainingMs,
                null,
                true
            )
            setTextColor(R.id.live_chrono, accent)
            // شريط التقدم — صورة تُرسم كاملة (المسار + التعبئة + الأطراف المستديرة)
            val progressPct = (liveProgress * 100f).coerceIn(0f, 100f)
            val progressBmp = if (compact) {
                ArcBackground.progressBitmap(isDay, progressPct, 330, 28)
            } else {
                ArcBackground.progressBitmap(isDay, progressPct, 660, 54)
            }
            setImageViewBitmap(R.id.live_progress, progressBmp)
        }
    }

    // ---------------------------------------------------------------
    //  إشعار الأذان
    // ---------------------------------------------------------------
    fun buildPrayer(
        context: Context,
        prayerLabel: String,
        currentTime: String,
        nextLabel: String,
        nextTime: String,
        channel: String = NotificationChannels.ADHAN,
        timeoutAfterMs: Long = 2 * 60 * 60 * 1000L
    ): Notification {
        val compactViews = prayerViews(context, prayerLabel, currentTime, nextLabel, nextTime, compact = true)
        val fullViews = prayerViews(context, prayerLabel, currentTime, nextLabel, nextTime, compact = false)
        val dominant = ArcBackground.dominantColorArgb(currentDaySeconds(context), skyTimesOf(context))

        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notif_small)
            .setContentTitle("حان الآن موعد $prayerLabel ($currentTime)")
            .setContentText(
                if (nextLabel.isBlank()) "تقبل الله طاعتكم"
                else "القادمة: $nextLabel $nextTime · تقبل الله طاعتكم"
            )
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactViews)
            .setCustomBigContentView(fullViews)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setTimeoutAfter(timeoutAfterMs)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(dominant)
            .setContentIntent(contentIntent(context))
            .build()
    }

    /**
     * بطاقة **التشغيل** أثناء الأذان — نفس تصميم بطاقة الوصول، لكن على قناة
     * صامتة (الصوت يعزفه `AdhanService` نفسه) ومعها زر «إيقاف الأذان».
     * تستخدم [PRAYER_ID] نفسها، فتكافئ بطاقة الوصول بدل أن تتكدّس معها.
     */
    fun buildPlaying(
        context: Context,
        prayerLabel: String,
        currentTime: String,
        nextLabel: String,
        nextTime: String,
        preview: Boolean = false
    ): Notification {
        val compactViews = prayerViews(context, prayerLabel, currentTime, nextLabel, nextTime, compact = true)
        val fullViews = prayerViews(context, prayerLabel, currentTime, nextLabel, nextTime, compact = false)
        val stopIntent = stopIntent(context)
        val dominant = ArcBackground.dominantColorArgb(currentDaySeconds(context), skyTimesOf(context))

        return NotificationCompat.Builder(context, NotificationChannels.ADHAN)
            .setSmallIcon(R.drawable.ic_notif_small)
            .setContentTitle("حان الآن موعد $prayerLabel ($currentTime)")
            .setContentText(
                if (nextLabel.isBlank()) "تقبل الله طاعتكم"
                else "القادمة: $nextLabel $nextTime · تقبل الله طاعتكم"
            )
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactViews)
            .setCustomBigContentView(fullViews)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(dominant)
            .setContentIntent(contentIntent(context))
            // سحب البطاقة يوقف الصوت والخدمة معًا — لا يبقى إشعار عالق.
            .setDeleteIntent(stopIntent)
            .addAction(R.drawable.ic_notif_small, "إيقاف الأذان", stopIntent)
            .build()
    }

    private fun prayerViews(
        context: Context,
        prayerLabel: String,
        currentTime: String,
        nextLabel: String,
        nextTime: String,
        compact: Boolean
    ): RemoteViews {
        val seconds = currentDaySeconds(context)
        val skyTimes = skyTimesOf(context)
        val (primary, secondary, accent) = notifInk(seconds, skyTimes)
        val layout = if (compact) R.layout.notification_prayer_compact else R.layout.notification_prayer
        return RemoteViews(context.packageName, layout).apply {
            val notifBmp = if (compact) {
                ArcBackground.renderNotifBackground(seconds, widthPx = 720, heightPx = 180, cornerRadiusPx = 36f, skyTimes = skyTimes)
            } else {
                ArcBackground.renderNotifBackground(seconds, widthPx = 720, heightPx = 360, cornerRadiusPx = 44f, skyTimes = skyTimes)
            }
            setViewVisibility(R.id.notif_bg_image, android.view.View.VISIBLE)
            setImageViewBitmap(R.id.notif_bg_image, notifBmp)
            if (compact) {
                setTextViewText(R.id.prayer_compact_title, "حان الآن موعد $prayerLabel")
                setTextViewText(R.id.prayer_compact_time, currentTime)
                setTextViewText(
                    R.id.prayer_compact_sub,
                    if (nextLabel.isBlank()) "تقبل الله طاعتكم"
                    else "القادمة: $nextLabel ($nextTime) · تقبل الله طاعتكم"
                )
                setTextColor(R.id.prayer_compact_title, primary)
                setTextColor(R.id.prayer_compact_time, accent)
                setTextColor(R.id.prayer_compact_sub, secondary)
                runCatching { setInt(R.id.prayer_compact_bell, "setColorFilter", accent) }
                return@apply
            }
            setTextViewText(R.id.prayer_name, prayerLabel)
            setTextViewText(R.id.prayer_current, currentTime)
            setTextViewText(
                R.id.prayer_next_label,
                if (nextLabel.isBlank()) "الصلاة القادمة" else "الصلاة القادمة ($nextLabel)"
            )
            setTextViewText(R.id.prayer_next_time, nextTime)
            runCatching { setTextColor(R.id.prayer_title_prefix, primary) }
            runCatching { setTextColor(R.id.prayer_sub, secondary) }
            runCatching { setTextColor(R.id.prayer_current_label, secondary) }
            runCatching { setInt(R.id.prayer_bell, "setColorFilter", accent) }
            setTextColor(R.id.prayer_name, accent)
            setTextColor(R.id.prayer_current, primary)
            setTextColor(R.id.prayer_next_label, secondary)
            setTextColor(R.id.prayer_next_time, accent)
        }
    }

    private fun stopIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        902,
        Intent(context, AdhanStopReceiver::class.java).apply {
            action = AdhanStopReceiver.ACTION_STOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /**
     * أوقات الصلاة الفلكية لليوم من قاعدة التطبيق الأصلية — تُمرَّر إلى
     * [ArcBackground] لتطابق لون الإشعار حرفيًا مع شاشة «اليوم» والودجت
     * (وقوع الشروق والغروب الحقيقي بحسب الموسم والخط الجغرافي).
     * قراءة خفيفة (ملف ضبط واحد + حساب فلكي) تُجرى عند بناء الإشعار فقط.
     */
    private fun skyTimesOf(context: Context): Map<String, Double> =
        runCatching { PrayerSnapshotLoader.load(context).skyTimes }.getOrDefault(emptyMap())

    /** ثواني اليوم بتوقيت **المدينة** (وليس جهاز الاتصال) — لاختيار خلفية الإشعار بحسب القوس. */
    private fun currentDaySeconds(context: Context): Int {
        val settings = SettingsLoader.load(context)
        val zone = com.karrar.amsakiah.core.state.PrayerCalculator.zoneOf(settings)
        val now = kotlin.time.Clock.System.now().toLocalDateTime(zone)
        return now.hour * 3600 + now.minute * 60 + now.second
    }
}
