package com.muslimtimekeeper.app.service

import com.muslimtimekeeper.app.core.Strings

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.AlarmManager
import android.app.KeyguardManager
import android.media.AudioAttributes
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.media.MediaPlayer
import android.media.AudioManager
import android.net.TrafficStats
import android.net.VpnService
import android.graphics.BitmapFactory
import android.graphics.Color
import android.content.pm.ServiceInfo
import android.os.Build
import java.util.Locale
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.RemoteViews
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.telecom.TelecomManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.muslimtimekeeper.app.R
import com.muslimtimekeeper.app.core.PrayerCalculator
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.ui.LockOverlayActivity
import com.muslimtimekeeper.app.ui.MainActivity
import java.util.Calendar

class GuardianService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var store: PrefsStore
    private lateinit var overlay: SystemOverlayBlocker
    private var lastBlockedPkg: String? = null
    private var lastDetectedPkg: String? = null
    private var prayerUnlockedUntil: Long = 0L
    private var bedtimeUnlockedUntil: Long = 0L
    private var lastActivePrayerKey: String = ""
    private var tickCounter = 0
    private val sentAlerts = HashSet<String>()
    private var adhanPlayer: MediaPlayer? = null
    private var lastAdhanPlayedKey: String = ""

    private var audioStartedAtMs: Long = 0L

    private val hwSilenceReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val act = intent?.action ?: return
            // Ignore spurious system volume broadcasts during the first 1.8s of audio start
            if (System.currentTimeMillis() - audioStartedAtMs < 1800L) return
            if (act == Intent.ACTION_SCREEN_OFF || act == "android.media.VOLUME_CHANGED_ACTION") {
                if (adhanPlayer != null || overlay.isShowing) {
                    stopAdhanAudio()
                    overlay.stopAdhan()
                }
            }
        }
    }

    private var lastIqamaPlayedKey: String = ""
    private var iqamaAudioStartedAt: Long = 0L

    private fun playRawWithAlarmChannel(rawResId: Int) {
        try {
            stopAdhanAudio()
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mtk:AdhanWakeLock")
            wl.acquire(180_000L)
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val alarmVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val mediaVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            // Use ALARM stream if audible; fallback to MEDIA stream if ALARM is muted, or gently lift ALARM volume!
            val chosenUsage = when {
                alarmVol > 0 -> AudioAttributes.USAGE_ALARM
                mediaVol > 0 -> AudioAttributes.USAGE_MEDIA
                else -> {
                    try {
                        val maxA = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                        if (maxA > 0) am.setStreamVolume(AudioManager.STREAM_ALARM, (maxA * 0.7f).toInt().coerceAtLeast(1), 0)
                    } catch (_: Exception) { }
                    AudioAttributes.USAGE_ALARM
                }
            }
            val isIqama = (rawResId == R.raw.iqama)
            val mp = com.muslimtimekeeper.app.core.PrayerAudioManager.prepareMediaPlayer(
                this, store, isIqama = isIqama, usage = chosenUsage
            ) ?: run {
                try { if (wl.isHeld) wl.release() } catch (_: Exception) { }
                return
            }
            mp.setOnCompletionListener {
                stopAdhanAudio()
                try { if (wl.isHeld) wl.release() } catch (_: Exception) { }
            }
            audioStartedAtMs = System.currentTimeMillis()
            mp.start()
            adhanPlayer = mp
        } catch (_: Exception) { }
    }

    private fun triggerFajrWakeUpCallIfNeeded(prayerName: String) {
        if (!prayerName.equals("Fajr", ignoreCase = true)) return
        if (!store.fajrCallListEnabled) return
        val today = store.todayStr()
        if (store.lastFajrAutoCallDate == today) return
        val contacts = store.getFajrCallContacts().filter { it.enabled && it.phone.isNotBlank() }
        if (contacts.isEmpty()) return
        store.lastFajrAutoCallDate = today
        val first = contacts.first()
        val cleanPhone = first.phone.replace(Regex("[^+0-9]"), "")
        if (cleanPhone.isBlank()) return
        try {
            val hasCallPerm = androidx.core.content.ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.CALL_PHONE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val callIntent = Intent(
                if (hasCallPerm) Intent.ACTION_CALL else Intent.ACTION_DIAL,
                android.net.Uri.parse("tel:$cleanPhone")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(callIntent)
        } catch (_: Exception) { }
        val namesList = contacts.joinToString("، ") { it.name.ifBlank { it.phone } }
        sendPreAlert(
            "fajr_wakeup_call",
            if (store.isArabic) "📞 قائمة الفجر: جاري الاتصال لإيقاظ ($namesList) لصلاة الفجر"
            else "📞 Fajr Wake-Up List: Calling ($namesList) for Fajr prayer",
            vibrate = true
        )
    }

    private fun playAdhanOnly(prayerName: String) {
        triggerFajrWakeUpCallIfNeeded(prayerName)
        if (!store.adhanAudioEnabled) return
        val todayTag = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + "_" + prayerName
        if (store.lastAdhanPlayedKey == todayTag) return
        store.lastAdhanPlayedKey = todayTag
        playRawWithAlarmChannel(R.raw.adhan)
    }

    private fun playIqamaOnly(prayerName: String) {
        if (!store.iqamaAudioEnabled) return
        val todayTag = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + "_" + prayerName
        if (store.lastIqamaPlayedKey == todayTag) return
        store.lastIqamaPlayedKey = todayTag
        iqamaAudioStartedAt = System.currentTimeMillis()
        playRawWithAlarmChannel(R.raw.iqama)
    }

    private fun scheduleNextPrayerAlarms() {
        try {
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = System.currentTimeMillis()
            val todayMap = PrayerCalculator.calculateToday(store.latitude, store.longitude, store.timezoneOffset)
            val iqDelayMs = store.iqamaDelayMinutes.coerceIn(5, 45) * 60_000L

            var nextAdhanName = ""
            var nextAdhanMs = Long.MAX_VALUE
            var nextIqamaName = ""
            var nextIqamaMs = Long.MAX_VALUE

            for ((k, cal) in todayMap) {
                val aMs = cal.timeInMillis
                val iMs = aMs + iqDelayMs
                if (aMs > now + 2000L && aMs < nextAdhanMs) { nextAdhanMs = aMs; nextAdhanName = k }
                if (iMs > now + 2000L && iMs < nextIqamaMs) { nextIqamaMs = iMs; nextIqamaName = k }
            }
            if (nextAdhanMs == Long.MAX_VALUE) {
                val tom = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1) }
                val tf = PrayerCalculator.calculateForDate(tom, store.latitude, store.longitude, store.timezoneOffset)["Fajr"]!!.timeInMillis
                nextAdhanMs = tf; nextAdhanName = "Fajr"
            }
            if (nextIqamaMs == Long.MAX_VALUE) {
                val tom = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1) }
                val tf = PrayerCalculator.calculateForDate(tom, store.latitude, store.longitude, store.timezoneOffset)["Fajr"]!!.timeInMillis
                nextIqamaMs = tf + iqDelayMs; nextIqamaName = "Fajr"
            }

            fun setExactWake(reqCode: Int, act: String, pName: String, triggerMs: Long) {
                val pi = PendingIntent.getBroadcast(
                    this, reqCode,
                    Intent(this, PrayerAlarmReceiver::class.java).apply { action = act; putExtra("PRAYER_NAME", pName) },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
                    } else {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
                    }
                } catch (_: Exception) {
                    am.set(AlarmManager.RTC_WAKEUP, triggerMs, pi)
                }
            }
            setExactWake(701, "ACTION_TRIGGER_ADHAN", nextAdhanName, nextAdhanMs)
            setExactWake(702, "ACTION_TRIGGER_IQAMA", nextIqamaName, nextIqamaMs)
        } catch (_: Exception) { }
    }

    private fun stopAdhanAudio() {
        try {
            adhanPlayer?.stop()
            adhanPlayer?.release()
        } catch (_: Exception) { }
        adhanPlayer = null
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            evaluateRules()
            handler.postDelayed(this, 1000L)
        }
    }

    private var lastAutoNetSyncMs = 0L
    private var familyNetworkCallback: android.net.ConnectivityManager.NetworkCallback? = null
    @Volatile private var serviceAlive = true
    @Volatile private var sseThreadRunning = false

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!store.isParentRole && store.familyCode.length >= 4) {
                Thread {
                    try {
                        com.muslimtimekeeper.app.core.FamilyCloudSync.uploadChildTelemetry(this@GuardianService, store)
                    } catch (_: Exception) { }
                }.start()
            }
        }
    }

    private fun handleExecutedRemoteCommand(cmd: String) {
        handler.post {
            if (cmd == "UNBAN" || cmd == "ADD_30_MIN" || cmd == "UNBLOCK_APP" || cmd == "DISABLE_EXAM_MODE") {
                overlay.hide()
            }
            evaluateRules()
        }
        Thread {
            try {
                com.muslimtimekeeper.app.core.FamilyCloudSync.uploadChildTelemetry(this@GuardianService, store)
            } catch (_: Exception) { }
        }.start()
    }

    private fun ensureRealtimeCommandStream() {
        if (sseThreadRunning || !serviceAlive) return
        if (store.isParentRole || store.familyCode.length < 4) return
        sseThreadRunning = true
        val t = Thread {
            try {
                while (serviceAlive && !store.isParentRole && store.familyCode.length >= 4) {
                    try {
                        com.muslimtimekeeper.app.core.FamilyCloudSync.listenForRemoteCommandsRealtime(
                            store = store,
                            isRunning = { serviceAlive && !store.isParentRole && store.familyCode.length >= 4 },
                            onCommandExecuted = { cmd -> handleExecutedRemoteCommand(cmd) }
                        )
                    } catch (_: Exception) { }
                    if (!serviceAlive) break
                    try { Thread.sleep(4000L) } catch (_: InterruptedException) { break }
                }
            } finally {
                sseThreadRunning = false
            }
        }
        t.isDaemon = true
        t.start()
    }

    private fun triggerAutoCloudSyncOnNetwork() {
        val now = System.currentTimeMillis()
        if (now - lastAutoNetSyncMs < 2_500L) return
        lastAutoNetSyncMs = now
        Thread {
            try {
                if (store.familyCode.length >= 4) {
                    if (store.isParentRole) {
                        com.muslimtimekeeper.app.core.FamilyCloudSync.fetchLinkedChildren(store.familyCode)
                    } else {
                        // Execute any queued offline commands & persistent restrictions FIRST within <1s of reconnecting!
                        val cmd = com.muslimtimekeeper.app.core.FamilyCloudSync.pollAndExecuteRemoteCommand(store)
                        val persistedChanged = com.muslimtimekeeper.app.core.FamilyCloudSync.syncChildPersistentStateFromCloud(store)
                        if (cmd != null) {
                            handleExecutedRemoteCommand(cmd)
                        } else if (persistedChanged) {
                            handler.post { evaluateRules() }
                        }
                        com.muslimtimekeeper.app.core.FamilyCloudSync.uploadChildTelemetry(this@GuardianService, store)
                        ensureRealtimeCommandStream()
                    }
                }
                val cfg = com.muslimtimekeeper.app.core.FamilyCloudSync.fetchGlobalDevConfig()
                if (cfg != null) {
                    if (cfg.season != null) store.seasonThemeOverride = cfg.season
                    if (cfg.khatmahEnabled != null) store.khatmahSystemEnabled = cfg.khatmahEnabled
                    if (cfg.ramadanGmEnabled != null) store.ramadanGmEnabled = cfg.ramadanGmEnabled
                    if (cfg.examFeatureEnabled != null) store.examFeatureEnabled = cfg.examFeatureEnabled
                }
            } catch (_: Exception) { }
        }.start()
    }

    override fun onCreate() {
        super.onCreate()
        store = PrefsStore(this)
        overlay = SystemOverlayBlocker(
            context = this,
            store = store,
            onPrayerUnlocked = {
                prayerUnlockedUntil = System.currentTimeMillis() + (store.prayerDurationMinutes * 60_000L)
                lastActivePrayerKey = ""
                restoreRingerMode()
            },
            onPhoneUnlocked = {
                store.isPhoneLockedToday = false
                store.lockReason = ""
                store.phoneSecondsUsedToday = maxOf(0, (store.dailyPhoneLimitMinutes * 60) - 1800)
            },
            onBedtimeUnlocked = {
                bedtimeUnlockedUntil = System.currentTimeMillis() + (60 * 60_000L) // 1 hour parent override
            },
            onAdhkarCompleted = {
                if (store.pendingAdhkarPrayerKey.isNotEmpty()) {
                    store.lastAdhkarCompletedKey = store.pendingAdhkarPrayerKey
                    store.pendingAdhkarPrayerKey = ""
                }
            }
        )
        try {
            val f = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction("android.media.VOLUME_CHANGED_ACTION")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(hwSilenceReceiver, f, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(hwSilenceReceiver, f)
            }
        } catch (_: Exception) { }
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            if (cm != null) {
                val cb = object : android.net.ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: android.net.Network) {
                        triggerAutoCloudSyncOnNetwork()
                    }
                    override fun onCapabilitiesChanged(network: android.net.Network, caps: android.net.NetworkCapabilities) {
                        if (caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                            triggerAutoCloudSyncOnNetwork()
                        }
                    }
                }
                familyNetworkCallback = cb
                cm.registerDefaultNetworkCallback(cb)
            }
        } catch (_: Exception) { }
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        try {
            ServiceCompat.startForeground(this, 101, buildNotification(), fgsType)
        } catch (_: Exception) {
            try { startForeground(101, buildNotification()) } catch (_: Exception) { }
        }
        try {
            val pf = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(packageChangeReceiver, pf, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(packageChangeReceiver, pf)
            }
        } catch (_: Exception) { }
        scheduleNextPrayerAlarms()
        ensureRealtimeCommandStream()
        handler.post(tickRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        updatePersistentPrayerNotification()
        when (intent?.action) {
            "ACTION_PRAYER_UNLOCKED" -> {
                prayerUnlockedUntil = System.currentTimeMillis() + (store.prayerDurationMinutes * 60_000L)
                lastActivePrayerKey = ""
                restoreRingerMode()
                overlay.hide()
            }
            "ACTION_ADHKAR_COMPLETED" -> {
                if (store.pendingAdhkarPrayerKey.isNotEmpty()) {
                    store.lastAdhkarCompletedKey = store.pendingAdhkarPrayerKey
                    store.pendingAdhkarPrayerKey = ""
                }
                restoreRingerMode()
                overlay.hide()
            }
            "ACTION_BAN_UNLOCKED" -> { store.prayerBanUntilMs = 0L; overlay.hide() }
            "ACTION_BEDTIME_UNLOCKED" -> {
                bedtimeUnlockedUntil = System.currentTimeMillis() + (60 * 60_000L)
                overlay.hide()
            }
            "ACTION_STOP_ADHAN" -> {
                stopAdhanAudio()
                overlay.stopAdhan()
            }
            "ACTION_TRIGGER_ADHAN" -> {
                val pName = intent.getStringExtra("PRAYER_NAME") ?: "Prayer"
                val adhanKey = "${store.todayStr()}_adhan_$pName"
                if (lastAdhanPlayedKey != adhanKey) {
                    lastAdhanPlayedKey = adhanKey
                    playAdhanOnly(pName)
                    val pAr = PrayerCalculator.localizedName(pName, store.isArabic)
                    sendPreAlert(
                        "adhan_$pName",
                        if (store.isArabic) "🕌 حان الآن موعد أذان $pAr (الإقامة بعد ${store.iqamaDelayMinutes} دقيقة)"
                        else "🕌 Adhan time for $pAr (Iqama in ${store.iqamaDelayMinutes}m)",
                        vibrate = false
                    )
                }
                scheduleNextPrayerAlarms()
            }
            "ACTION_TRIGGER_IQAMA" -> {
                val pName = intent.getStringExtra("PRAYER_NAME") ?: "Prayer"
                val iqKey = "${store.todayStr()}_iqama_$pName"
                if (lastIqamaPlayedKey != iqKey) {
                    lastIqamaPlayedKey = iqKey
                    iqamaAudioStartedAt = System.currentTimeMillis()
                    playIqamaOnly(pName)
                    if (store.prayerLockEnabled && System.currentTimeMillis() >= prayerUnlockedUntil) {
                        val endMs = System.currentTimeMillis() + store.prayerDurationMinutes * 60_000L
                        val msg = if (store.isArabic) "حان الآن موعد صلاة ${PrayerCalculator.localizedName(pName, true)}" else "${PrayerCalculator.localizedName(pName, false)} Prayer Time"
                        enforceLockOverlay("PRAYER_LOCK", msg, endMs)
                    }
                }
                scheduleNextPrayerAlarms()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceAlive = false
        handler.removeCallbacks(tickRunnable)
        stopAdhanAudio()
        try { unregisterReceiver(hwSilenceReceiver) } catch (_: Exception) { }
        try { unregisterReceiver(packageChangeReceiver) } catch (_: Exception) { }
        try { familyNetworkCallback?.let { (getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager)?.unregisterNetworkCallback(it) } } catch (_: Exception) { }
        restoreRingerMode()
        overlay.hide()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun vibrateAlertPattern() {
        try {
            val vib: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vib == null || !vib.hasVibrator()) return
            val pattern = longArrayOf(0L, 260L, 120L, 260L, 120L, 320L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, -1)
            }
        } catch (_: Exception) { }
    }

    private fun buildNotification(): Notification {
        val chId = "mtk_prayer_live_channel"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(chId, "مواقيت الصلاة والعد التنازلي", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
        )
        val ar = store.isArabic
        val now = System.currentTimeMillis()
        val win = PrayerCalculator.getPrayerProgressWindow(store.latitude, store.longitude, store.timezoneOffset, ar)
        val exactTime = PrayerCalculator.formatExactTime(win.nextMillis, ar)
        val hms = PrayerCalculator.formatCountdownHms(win.nextMillis - now)
        val hijri = PrayerCalculator.formatHijriDate(ar, store.hijriOffsetDays)

        val totalSpan = (win.nextMillis - win.prevMillis).coerceAtLeast(1L)
        val elapsed = (now - win.prevMillis).coerceIn(0L, totalSpan)
        val progress = ((elapsed * 1000L) / totalSpan).toInt().coerceIn(0, 1000)

        val countdownLine = Strings.tr(store.appLanguage, "${win.nextName} بعد $hms", "${win.nextName} in $hms")

        val rv = RemoteViews(packageName, R.layout.notif_prayer_live).apply {
            setImageViewResource(R.id.notif_app_logo, R.drawable.notif_app_logo_small)
            setTextViewText(R.id.notif_prayer_name, win.nextName)
            setTextViewText(R.id.notif_prayer_time, exactTime)
            setTextViewText(R.id.notif_hijri_date, hijri)
            setTextViewText(R.id.notif_countdown_hms, countdownLine)
            setProgressBar(R.id.notif_prayer_progress, 1000, progress, false)
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, chId)
            .setSmallIcon(R.drawable.ic_stat_mosque)
            .setColor(Color.parseColor("#0284C7"))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(rv)
            .setCustomBigContentView(rv)
            .setContentTitle("${win.nextName} • $exactTime")
            .setContentText(countdownLine)
            .setContentIntent(pi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun updatePersistentPrayerNotification() {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(101, buildNotification())
        } catch (_: Exception) { }
    }

    private fun enableMosqueSilent() {
        if (!store.mosqueAutoSilentEnabled) return
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (store.savedRingerMode == -1) {
                store.savedRingerMode = am.ringerMode
            }
            if (nm.isNotificationPolicyAccessGranted) {
                if (am.ringerMode != AudioManager.RINGER_MODE_SILENT) {
                    am.ringerMode = AudioManager.RINGER_MODE_SILENT
                }
            } else {
                if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                    am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                }
            }
        } catch (_: Exception) { }
    }

    private fun restoreRingerMode() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val targetMode = if (store.savedRingerMode == AudioManager.RINGER_MODE_VIBRATE) {
                AudioManager.RINGER_MODE_NORMAL
            } else {
                AudioManager.RINGER_MODE_NORMAL
            }
            if (nm.isNotificationPolicyAccessGranted) {
                try { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL) } catch (_: Exception) { }
                am.ringerMode = targetMode
            } else if (am.ringerMode != AudioManager.RINGER_MODE_SILENT) {
                am.ringerMode = AudioManager.RINGER_MODE_NORMAL
            }
        } catch (_: Exception) { }
        store.savedRingerMode = -1
    }

    private fun isInBedtimeWindow(startHour: Int, endHour: Int): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (startHour == endHour) false
        else if (startHour > endHour) (hour >= startHour || hour < endHour)
        else (hour in startHour until endHour)
    }

    private fun isAllowedCallPackage(pkg: String?): Boolean {
        if (pkg.isNullOrEmpty()) return false
        val low = pkg.lowercase()
        try {
            val tm = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            if (tm.defaultDialerPackage?.equals(pkg, ignoreCase = true) == true) return true
        } catch (_: Exception) { }
        return low.contains("dialer") ||
            low.contains("incallui") ||
            low.contains("telecom") ||
            low == "com.android.phone" ||
            low == "com.android.contacts" ||
            low == "com.google.android.contacts" ||
            low == "com.samsung.android.app.contacts"
    }

    private fun isScreenOn(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        // Only count usage when screen is ON AND phone is UNLOCKED (never on lock screen or AOD!)
        return pm.isInteractive && !km.isKeyguardLocked
    }

    private fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun getForegroundPackage(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val events = usm.queryEvents(end - 120_000L, end)
        val ev = UsageEvents.Event()
        var latestPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(ev)
            if (ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED || ev.eventType == 1) {
                latestPkg = ev.packageName
            }
        }
        if (latestPkg != null) {
            lastDetectedPkg = latestPkg
            return latestPkg
        }
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfTodayMillis(), end)
        val top = stats?.maxByOrNull { it.lastTimeUsed }?.packageName
        if (top != null) {
            lastDetectedPkg = top
            return top
        }
        return lastDetectedPkg
    }

    private fun syncRealAppUsageFromSystem() {
        try {
            val rules = store.getAppRules()
            if (rules.isEmpty()) return
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val windowStart = maxOf(startOfTodayMillis(), store.dailyResetMillis)
            val agg = usm.queryAndAggregateUsageStats(windowStart, System.currentTimeMillis()) ?: return
            val today = store.todayStr()
            var changed = false
            for (rule in rules) {
                if (rule.graceUsedDate == today) continue // Preserve active 5-min grace countdown!
                val stat = agg[rule.packageName] ?: continue
                val realSec = (stat.totalTimeInForeground / 1000L).toInt()
                if (realSec > rule.secondsUsedToday) {
                    rule.secondsUsedToday = realSec
                    changed = true
                }
            }
            if (changed) store.saveAppRules(rules)
        } catch (_: Exception) { }
    }

    private fun enforceLockOverlay(mode: String, reason: String, endMillis: Long = 0L, blockedPkg: String = "") {
        if (overlay.canDrawOverlay()) {
            overlay.show(mode, reason, endMillis, blockedPkg)
        } else {
            val i = Intent(this, LockOverlayActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("MODE", mode)
                putExtra("REASON", reason)
                putExtra("END_MILLIS", endMillis)
            }
            startActivity(i)
        }
    }

    private fun sendPreAlert(key: String, msg: String, vibrate: Boolean = true) {
        val fullKey = "${store.todayStr()}_$key"
        if (sentAlerts.contains(fullKey)) return
        sentAlerts.add(fullKey)
        val chId = "mtk_alerts_v2_channel"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(chId, "تنبيهات الصلاة والدروس", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 260L, 120L, 260L)
            }
        )
        val largeBmp = try { BitmapFactory.decodeResource(resources, R.drawable.app_logo) } catch (_: Exception) { null }
        val notif = NotificationCompat.Builder(this, chId)
            .setContentTitle(if (store.isArabic) "⏰ تنبيه ميقات المسلم" else "⏰ Miqat Al-Muslim Alert")
            .setContentText(msg)
            .setStyle(NotificationCompat.BigTextStyle().bigText(msg))
            .setSmallIcon(R.drawable.ic_stat_mosque)
            .setColor(Color.parseColor("#0284C7"))
            .setLargeIcon(largeBmp)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()
        nm.notify(key.hashCode(), notif)
        if (vibrate) vibrateAlertPattern()
    }

    private fun updateDataQuotaUsage() {
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        if (rx < 0 || tx < 0) return
        val totalNow = rx + tx
        val prev = store.lastTrafficSnapshot
        store.lastTrafficSnapshot = totalNow
        if (prev in 1 until totalNow) {
            val delta = totalNow - prev
            if (delta < 500_000_000L) {
                store.dataUsedBytes = store.dataUsedBytes + delta
                store.dataUsedTodayBytes = store.dataUsedTodayBytes + delta
            }
        }

        if (!store.dataLimitEnabled) {
            if (store.isInternetBlockedByQuota) {
                store.isInternetBlockedByQuota = false
                if (store.webSafetyEnabled) startService(Intent(this, SafeDnsVpnService::class.java).apply { action = "SAFE_DNS" })
                else startService(Intent(this, SafeDnsVpnService::class.java).apply { action = "STOP_VPN" })
            }
            return
        }

        val limitBytes = store.dataLimitMb.toLong() * 1024L * 1024L
        if (limitBytes <= 0L) return
        val usedBytes = store.dataUsedBytes
        val pct = (usedBytes * 100L) / limitBytes

        if (pct in 80..94) {
            sendPreAlert("data_80", if (store.isArabic) "استهلكت 80% من باقة الإنترنت المحددة لهذا الجهاز!" else "You have used 80% of this device's internet quota!")
        } else if (pct in 95..99) {
            sendPreAlert("data_95", if (store.isArabic) "تبقّى أقل من 5% من باقة الإنترنت المحددة لهذا الجهاز!" else "Less than 5% left of this device's internet quota!")
        }

        if (usedBytes >= limitBytes) {
            if (!store.isInternetBlockedByQuota) {
                store.isInternetBlockedByQuota = true
                sendPreAlert("data_100", if (store.isArabic) "انتهت حصة الإنترنت المحددة! تم قطع الإنترنت لحين موافقة الوالدين." else "Internet data quota reached! Internet paused until parent approves.")
                if (VpnService.prepare(this) == null) {
                    startService(Intent(this, SafeDnsVpnService::class.java).apply { action = "BLOCK_ALL" })
                }
            }
        } else if (store.isInternetBlockedByQuota) {
            store.isInternetBlockedByQuota = false
            if (VpnService.prepare(this) == null) {
                if (store.webSafetyEnabled) startService(Intent(this, SafeDnsVpnService::class.java).apply { action = "SAFE_DNS" })
                else startService(Intent(this, SafeDnsVpnService::class.java).apply { action = "STOP_VPN" })
            }
        }
    }

    private fun checkProactiveReminders() {
        val ar = store.isArabic
        val nowCal = Calendar.getInstance()
        val nowMinOfDay = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)

        // 1. Upcoming Prayer Reminders (5 min & 3 min before prayer)
        val nxtP = PrayerCalculator.getNextPrayer(store.latitude, store.longitude, store.timezoneOffset, ar)
        val secToPr = ((nxtP.second - System.currentTimeMillis()) / 1000L).toInt()
        if (secToPr in 181..300) {
            sendPreAlert("pr5_${nxtP.first}", Strings.tr(store.appLanguage, "🕌 اقتربت صلاة ${nxtP.first} — متبقي 5 دقائق! استعد للوضوء والصلاة.", "🕌 ${nxtP.first} prayer is in 5 minutes!"))
        } else if (secToPr in 1..180) {
            sendPreAlert("pr3_${nxtP.first}", Strings.tr(store.appLanguage, "🕌 اقتربت صلاة ${nxtP.first} — متبقي 3 دقائق فقط!", "🕌 ${nxtP.first} prayer is in 3 minutes!"))
        }

        // 2. Bedtime Sleep Adhkar Reminder (10 min & 5 min before user's bedtime) with Prophetic Evidence!
        if (store.sleepAdhkarReminderEnabled) {
            val bedMinOfDay = store.bedtimeStartHour * 60 + store.bedtimeStartMinute
            var diffBed = bedMinOfDay - nowMinOfDay
            if (diffBed < -720) diffBed += 1440
            if (diffBed in 6..10) {
                sendPreAlert(
                    "sleep_adhkar_10",
                    Strings.tr(store.appLanguage, "🌙 اقترب ميعاد النوم (بعد 10 دقائق)! لا تنسَ أذكار النوم لأنها تقي من الشيطان؛ قال النبي ﷺ: «إذا أويت إلى فراشك فاقرأ آية الكرسي؛ فإنه لن يزال عليك من الله حافظ ولا يقربك شيطان حتى تصبح» (رواه البخاري).", "🌙 Bedtime is in 10 minutes! Don't forget Sleep Adhkar (Ayat al-Kursi & Al-Mu'awwidhat) for Allah's protection until morning (Sahih Bukhari).")
                )
            } else if (diffBed in 1..5) {
                sendPreAlert(
                    "sleep_adhkar_5",
                    Strings.tr(store.appLanguage, "🌙 متبقي 5 دقائق على ميعاد النوم! اقرأ آية الكرسي وآخر آيتين من البقرة والمعوذات؛ قال ﷺ: «من قرأ بالآيتين من آخر سورة البقرة في ليلة كفتاه» (متفق عليه).", "🌙 5 minutes until bedtime! Recite Ayat al-Kursi and the last two verses of Al-Baqarah — they suffice you against all harm (Bukhari & Muslim).")
                )
            }
        }

        // 3. Daily Schedule Pre-Alerts using global user-selected lead time (5 / 10 / 30 / 60 min) + Vibration!
        val today = store.todayStr()
        val todayDow = nowCal.get(Calendar.DAY_OF_WEEK)
        val leadMin = store.scheduleReminderMinutes.coerceIn(5, 60)
        for (item in store.getScheduleItems()) {
            if (!item.enabled || item.doneDate == today) continue
            if (item.days.isNotEmpty() && todayDow !in item.days) continue
            val itemMin = item.hour * 60 + item.minute
            val diff = itemMin - nowMinOfDay
            if (diff in 1..leadMin) {
                val calTmp = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, item.hour); set(Calendar.MINUTE, item.minute) }
                val tStr = PrayerCalculator.formatExactTime(calTmp.timeInMillis, ar)
                sendPreAlert(
                    "sched_${item.id}_$leadMin",
                    Strings.tr(store.appLanguage, "📅 تذكير بالدرس: متبقي $diff دقيقة على «${item.title}» (الساعة $tStr)!", "📅 Lesson Reminder: '${item.title}' starts in $diff min ($tStr)!"),
                    vibrate = true
                )
            }
        }
    }

    private fun evaluateRules() {
        store.ensureToday()
        store.ensureCurrentWeek()
        if (tickCounter % 3 == 0) updateDataQuotaUsage()
        if (tickCounter % 10 == 0) syncRealAppUsageFromSystem()
        if (tickCounter % 15 == 0) checkProactiveReminders()
        if (tickCounter % 600 == 0) scheduleNextPrayerAlarms()
        updatePersistentPrayerNotification()
        if (tickCounter % 60 == 0) {
            store.recordDayStats(store.todayStr(), store.phoneSecondsUsedToday, store.dataUsedTodayBytes)
        }

        // 1. At Adhan time: play Adhan audio + alert WITHOUT locking the screen (Power/Volume silences it!)
        val activeAdhan = PrayerCalculator.getActiveAdhan(store.latitude, store.longitude, store.timezoneOffset)
        if (activeAdhan != null) {
            val adhanKey = "${store.todayStr()}_adhan_${activeAdhan.name}"
            if (lastAdhanPlayedKey != adhanKey) {
                lastAdhanPlayedKey = adhanKey
                playAdhanOnly(activeAdhan.name)
                val pAr = PrayerCalculator.localizedName(activeAdhan.name, store.isArabic)
                sendPreAlert(
                    "adhan_${activeAdhan.name}",
                    if (store.isArabic) "🕌 حان الآن موعد أذان $pAr (اضغط زر الباور أو الصوت لكتم الأذان — الإقامة بعد ${store.iqamaDelayMinutes} دقيقة)"
                    else "🕌 Adhan time for $pAr (Press Power/Volume to mute — Iqama in ${store.iqamaDelayMinutes}m)",
                    vibrate = false
                )
            }
        }

        // 2. Active Iqama/Prayer Window (used for BOTH Mosque Auto-Silent AND optional Prayer Lock!)
        val rawPrayerWindow = PrayerCalculator.getActivePrayer(
            store.latitude, store.longitude, store.timezoneOffset,
            store.prayerDurationMinutes, store.iqamaDelayMinutes
        )

        // Trigger Iqama audio reliably if we just entered the Iqama window
        if (rawPrayerWindow != null) {
            val iqKey = "${store.todayStr()}_iqama_${rawPrayerWindow.name}"
            if (lastIqamaPlayedKey != iqKey) {
                lastIqamaPlayedKey = iqKey
                iqamaAudioStartedAt = System.currentTimeMillis()
                playIqamaOnly(rawPrayerWindow.name)
            }
        }

        // Independent Mosque Auto-Silent: wait 35s after Iqama audio starts so El-Hosary Iqama finishes cleanly, then go Silent!
        if (rawPrayerWindow != null && store.mosqueAutoSilentEnabled) {
            if (System.currentTimeMillis() - iqamaAudioStartedAt > 35_000L) {
                enableMosqueSilent()
            }
        } else if (store.savedRingerMode != -1) {
            restoreRingerMode()
        }

        // Optional Prayer Screen Lock & Post-Prayer Adhkar
        val activePrayer = if (store.prayerLockEnabled && System.currentTimeMillis() >= prayerUnlockedUntil) rawPrayerWindow else null
        if (activePrayer != null) {
            lastActivePrayerKey = "${store.todayStr()}_${activePrayer.name}"
        } else {
            if (lastActivePrayerKey.isNotEmpty()) {
                if (store.postPrayerAdhkarEnabled && store.lastAdhkarCompletedKey != lastActivePrayerKey) {
                    store.pendingAdhkarPrayerKey = lastActivePrayerKey
                    sendPreAlert(
                        "adhkar_$lastActivePrayerKey",
                        if (store.isArabic) "📿 يرجى قراءة أذكار بعد الصلاة لفتح الموبايل" else "📿 Please read Post-Prayer Adhkar to unlock your phone"
                    )
                }
                lastActivePrayerKey = ""
            }
        }

        if (!isScreenOn()) {
            tickCounter++
            return
        }

        val fg = getForegroundPackage()

        // 0. 4-Hour Prayer Accountability Phone Ban (Allows Emergency Calls & Parent PIN)
        val banRem = if (store.isParentRole) 0L else (store.prayerBanUntilMs - System.currentTimeMillis())
        if (banRem > 0L) {
            if (isAllowedCallPackage(fg)) {
                overlay.hide()
            } else {
                val reason = if (store.isArabic)
                    "⛔ تم تفعيل تبنيد الهاتف لمدة 4 ساعات بسبب التقصير في الصلاة — استغفر الله وحافظ على صلاتك."
                else
                    "⛔ 4-Hour Phone Ban active due to missed prayer."
                enforceLockOverlay("PRAYER_BAN", reason, store.prayerBanUntilMs)
            }
            if (tickCounter % 4 == 0 && store.familyCode.length >= 4) {
                ensureRealtimeCommandStream()
                Thread {
                    val c = com.muslimtimekeeper.app.core.FamilyCloudSync.pollAndExecuteRemoteCommand(store)
                    if (c == "UNBAN") {
                        handler.post { overlay.hide() }
                    }
                }.start()
            }
            tickCounter++
            return
        }

        // 1. Bedtime Lock (Allows Emergency Phone Calls Only)
        if (!store.isParentRole && store.bedtimeEnabled &&
            isInBedtimeWindow(store.bedtimeStartHour, store.bedtimeEndHour) &&
            System.currentTimeMillis() >= bedtimeUnlockedUntil
        ) {
            if (isAllowedCallPackage(fg)) {
                overlay.hide()
            } else {
                val windowStr = String.format("%02d:00 — %02d:00", store.bedtimeStartHour, store.bedtimeEndHour)
                val reason = if (store.isArabic)
                    "حان وقت النوم المجدول ($windowStr). المكالمات الطارئة متاحة دائماً."
                else
                    "Scheduled Bedtime ($windowStr). Emergency phone calls remain available."
                enforceLockOverlay("BEDTIME_LOCK", reason, 0L)
            }
            tickCounter++
            return
        }

        // 2. Persistent Daily Phone Lock (only when Daily Timer is enabled)
        if (!store.isParentRole && store.dailyTimerEnabled && store.isPhoneLockedToday) {
            if (isAllowedCallPackage(fg)) {
                overlay.hide()
            } else {
                val reason = store.lockReason.ifEmpty {
                    if (store.isArabic) "انتهى وقت استخدام الهاتف اليوم." else "Daily phone limit reached."
                }
                enforceLockOverlay("PHONE_LOCK", reason, 0L)
            }
            tickCounter++
            return
        }

        // 3. Prayer Time Lock + Calm Tasbeeh + Adhan (Allows Emergency Phone Calls Only)
        if (activePrayer != null) {
            if (isAllowedCallPackage(fg)) {
                overlay.hide()
            } else {
                val msg = if (store.isArabic) "حان الآن موعد صلاة ${PrayerCalculator.localizedName(activePrayer.name, store.isArabic)}" else "${PrayerCalculator.localizedName(activePrayer.name, store.isArabic)} Prayer Time"
                enforceLockOverlay("PRAYER_LOCK", msg, activePrayer.endMillis)
            }
            tickCounter++
            return
        }

        // 4. Mandatory Post-Prayer Adhkar Gate (Allows Emergency Phone Calls Only)
        if (store.postPrayerAdhkarEnabled && store.pendingAdhkarPrayerKey.isNotEmpty()) {
            if (isAllowedCallPackage(fg)) {
                overlay.hide()
            } else {
                val msg = if (store.isArabic) "يرجى قراءة أذكار بعد الصلاة لفتح الموبايل" else "Please read Post-Prayer Adhkar to unlock your phone"
                enforceLockOverlay("ADHKAR_LOCK", msg, 0L)
            }
            tickCounter++
            return
        }

        // 5. Daily Phone Limit Counter (optional — only runs if user enabled Daily Timer!)
        if (store.dailyTimerEnabled) {
            val used = store.phoneSecondsUsedToday + 1
            store.phoneSecondsUsedToday = used
            val remSec = (store.dailyPhoneLimitMinutes * 60) - used
            if (remSec in 301..600) sendPreAlert("pc_10", if (store.isArabic) "متبقي 10 دقائق على انتهاء وقت الهاتف اليوم! احفظ عملك." else "10 minutes left on phone today!")
            if (remSec in 1..300) sendPreAlert("pc_5", if (store.isArabic) "متبقي 5 دقائق فقط على انتهاء وقت الهاتف اليوم!" else "Only 5 minutes left on phone today!")
            if (used >= store.dailyPhoneLimitMinutes * 60) {
                store.isPhoneLockedToday = true
                store.lockReason = if (store.isArabic) "انتهى الحد اليومي المسموح لاستخدام الهاتف." else "Daily phone screen time limit has been reached."
                enforceLockOverlay("PHONE_LOCK", store.lockReason, 0L)
                tickCounter++
                return
            }
        }

        // 5B. Firebase Realtime Family Sync (SSE instant push + 8s fallback poll + persistent sync)
        if (!store.isParentRole && store.familyCode.length >= 4) {
            ensureRealtimeCommandStream()
            if (tickCounter % 8 == 0) {
                Thread {
                    val cmd = com.muslimtimekeeper.app.core.FamilyCloudSync.pollAndExecuteRemoteCommand(store)
                    if (cmd != null) {
                        handleExecutedRemoteCommand(cmd)
                    } else if (tickCounter % 32 == 0) {
                        if (com.muslimtimekeeper.app.core.FamilyCloudSync.syncChildPersistentStateFromCloud(store)) {
                            handler.post { evaluateRules() }
                        }
                    }
                }.start()
            }
            if (tickCounter % 60 == 2) {
                Thread {
                    com.muslimtimekeeper.app.core.FamilyCloudSync.uploadChildTelemetry(this@GuardianService, store)
                }.start()
            }
        }

                // 6. Exam Mode Automatic Lock + Per-App Limits (every 2 seconds)
        tickCounter++
        if (tickCounter % 2 != 0) return
        if (fg == null || fg == packageName) return

        if (store.isExamModeCurrentlyActive()) {
            val fgLow = fg.lowercase(Locale.US)
            val alwaysOpenStudyApps = setOf(
                "com.google.android.youtube",
                "com.whatsapp",
                "com.whatsapp.w4b",
                "com.facebook.orca",
                "com.facebook.mlite",
                "org.telegram.messenger",
                "com.android.chrome",
                "com.google.android.apps.classroom",
                "us.zoom.videomeetings",
                "com.google.android.apps.tachyon"
            )
            if (fgLow !in alwaysOpenStudyApps) {
                // Facebook capped at 60 minutes per day during Exam Mode
                if (fgLow == "com.facebook.katana" || fgLow == "com.facebook.lite") {
                    val todayKey = store.todayStr()
                    if (store.examFbDateStr != todayKey) {
                        store.examFbDateStr = todayKey
                        store.examFbSecondsToday = 0
                    }
                    store.examFbSecondsToday = store.examFbSecondsToday + 2
                    if (store.examFbSecondsToday >= 3600) {
                        val msg = if (store.isArabic) {
                            "📚 وضع الامتحان: انتهت ساعتك اليومية على فيسبوك (60 دقيقة) — ركّز في مذاكرتك يا بطل!"
                        } else {
                            "📚 Exam Mode: Your 60-minute daily Facebook limit is up — focus on studying!"
                        }
                        enforceLockOverlay("APP_BLOCKED", msg, 0L, fg)
                        return
                    }
                } else if (isExamBlockedGameOrEntertainment(fgLow)) {
                    val msg = if (store.isArabic) {
                        "📚 وضع الامتحان مفعّل — تم قفل الألعاب وتطبيقات الترفيه تلقائياً حتى انتهاء فترة امتحاناتك!"
                    } else {
                        "📚 Exam Mode active — games & entertainment are locked until exams end!"
                    }
                    enforceLockOverlay("APP_BLOCKED", msg, 0L, fg)
                    return
                }
            }
        }

        val rules = store.getAppRules()
        var changed = false
        for (rule in rules) {
            if (rule.packageName.equals(fg, ignoreCase = true)) {
                val limitSec = rule.dailyLimitMinutes * 60
                if (rule.secondsUsedToday < limitSec) {
                    rule.secondsUsedToday += 2
                    changed = true
                    if (rule.secondsUsedToday >= limitSec) {
                        val msg = if (store.isArabic) "انتهى الوقت اليومي لتطبيق ${rule.displayName}." else "${rule.displayName} daily limit reached."
                        enforceLockOverlay("APP_BLOCKED", msg, 0L, fg)
                    }
                } else {
                    if (lastBlockedPkg != fg) {
                        rule.reopenAttempts += 1
                        changed = true
                        if (rule.reopenAttempts >= store.maxReopenAttempts) {
                            store.isPhoneLockedToday = true
                            store.lockReason = if (store.isArabic) "تم قفل الهاتف لتكرار فتح ${rule.displayName} بعد انتهاء الوقت." else "Phone locked after repeated attempts to open ${rule.displayName}."
                            store.saveAppRules(rules)
                            enforceLockOverlay("PHONE_LOCK", store.lockReason, 0L)
                            return
                        }
                    }
                    val msg = if (store.isArabic)
                        "${rule.displayName} محظور اليوم (${rule.reopenAttempts}/${store.maxReopenAttempts})."
                    else
                        "${rule.displayName} is blocked today (${rule.reopenAttempts}/${store.maxReopenAttempts})."
                    enforceLockOverlay("APP_BLOCKED", msg, 0L, fg)
                }
                lastBlockedPkg = fg
                break
            }
        }
        if (fg != lastBlockedPkg) lastBlockedPkg = null
        if (changed) store.saveAppRules(rules)
    }

    private fun isExamBlockedGameOrEntertainment(pkgLower: String): Boolean {
        val blockedKeywords = listOf(
            "pubg", "tencent.ig", "freefire", "garena", "subwaysurf", "kiloo", "supercell",
            "clash", "brawlstars", "roblox", "minecraft", "mobile.legends", "callofduty",
            "activision", "easports", "fifa", "konami", "pes", "gameloft", "candycrush",
            "dreamleague", "amongus", "ludo", "chess.com", "8ballpool", "miniclip",
            "musically", "ss.android.ugc", "tiktok", "kwai", "likee", "snapchat", "netflix", "shahid"
        )
        if (blockedKeywords.any { pkgLower.contains(it) }) return true
        return try {
            val ai = packageManager.getApplicationInfo(pkgLower, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ai.category == ApplicationInfo.CATEGORY_GAME
            } else {
                @Suppress("DEPRECATION")
                (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            }
        } catch (_: Exception) {
            false
        }
    }
}
