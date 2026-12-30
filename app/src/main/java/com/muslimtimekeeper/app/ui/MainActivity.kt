package com.muslimtimekeeper.app.ui

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.app.TimePickerDialog
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.animation.OvershootInterpolator
import android.Manifest
import android.app.NotificationManager
import android.hardware.GeomagneticField
import android.location.Geocoder
import java.util.TimeZone
import android.location.LocationManager
import androidx.core.app.ActivityCompat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.icu.util.IslamicCalendar
import android.media.MediaPlayer
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.muslimtimekeeper.app.R
import com.muslimtimekeeper.app.core.AdhkarData
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.muslimtimekeeper.app.ui.compose.theme.MiqatTheme
import com.muslimtimekeeper.app.ui.compose.theme.SeasonalTheme
import com.muslimtimekeeper.app.ui.compose.components.MiqatBottomNavBar
import com.muslimtimekeeper.app.ui.compose.screens.HomeComposeScreen
import com.muslimtimekeeper.app.ui.compose.screens.AdhkarComposeScreen
import com.muslimtimekeeper.app.ui.compose.screens.QuranHubComposeScreen
import com.muslimtimekeeper.app.ui.compose.screens.AstrolabeDevLoginDialog
import com.muslimtimekeeper.app.ui.compose.screens.PrayerSkyComposeHeaderAndSelector
import com.muslimtimekeeper.app.core.MuslimAiEngine
import com.muslimtimekeeper.app.core.AppRule
import com.muslimtimekeeper.app.core.PrayerCalculator
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.QuranVerseSearchHelper
import com.muslimtimekeeper.app.core.UsagePrecisionHelper
import com.muslimtimekeeper.app.core.DuaData
import com.muslimtimekeeper.app.core.RanksManager
import com.muslimtimekeeper.app.core.QuranData
import com.muslimtimekeeper.app.core.ScheduleItem
import com.muslimtimekeeper.app.core.Strings
import com.muslimtimekeeper.app.core.UpdateManager
import com.muslimtimekeeper.app.service.DeviceAdminProtectionReceiver
import com.muslimtimekeeper.app.service.GuardianService
import com.muslimtimekeeper.app.service.SafeDnsVpnService
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var store: PrefsStore
    private var parentUnlocked = false
    private var currentTab = 0
    private val composeSelectedTab = mutableIntStateOf(0)
    private var composeBottomNavView: ComposeView? = null
    private var testPlayer: MediaPlayer? = null
    private var prayerWaveView: AdhanWaveView? = null
    private var tasbeehTts: TextToSpeech? = null
    private var tasbeehSessionCount = 0
    private var adhkarCategory = 0 // 0=Daily, 1=Morning, 2=Evening, 3=Sleep, 4=Waking
    private var adhkarCatIdx = 0
    private var manageSubTab = -1
    private var quranSubTab = 0
    private var quranMenuOpen = true
    private var activeDevPageDialog: Dialog? = null // 0=Apps, 1=Data, 2=Safety
    private var mushafDownloading = false
    private var mushafDownloadCancelled = false
    private var showFadlInTasbeeh = true
    private var adhkarMenuOpen = true
    private var adhkarFontSp = 22f
    private var freeTasbeehSelectedIdx = 0
    private var selectedDuaWirdIdx = -1
    private var selectedDuaItemIdx = 0
    private var devPreviewLevel = 0
    private var devPreviewGmLevel = 0 // 0 = use actual user level; 1..10 = developer preview
    private var devVersionTapCount = 0
    private var devLastTapMs = 0L
    private var cachedOnThisDayDate: String = ""
    private var cachedOnThisDayText: String = ""

    private fun checkAndAwardFivePrayersMission(scopeKey: String, showToast: Boolean = true) {
        val allFiveDone = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").all {
            store.getPrayerTaskStatus(scopeKey, it) == "done"
        }
        if (allFiveDone && store.completeDailyMissionOnce("five_prayers", 10)) {
            if (showToast) {
                Toast.makeText(
                    this,
                    if (store.isArabic) "🕌 ما شاء الله! أتممت الصلوات الخمس اليوم (+5 نقاط طاعة)" else "🕌 All 5 daily prayers completed! (+5 pts)",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    private lateinit var contentContainer: FrameLayout
    private lateinit var navButtons: List<TextView>
    private var liquidNavBar: LiquidGlassNavBar? = null
    private var permissionsGateSkipped = false
    private var waterRippleOverlay: WaterRippleOverlay? = null
    private var radialHubView: FloatingRadialHubView? = null
    private var pendingManageScrollTarget: String? = null
    private lateinit var lockStatusChip: TextView

    private var liveTimerTv: TextView? = null
    private var livePctTv: TextView? = null
    private var liveBar: ProgressBar? = null
    private var liveMosqueSky: MosqueSkyView? = null
    private var selectedScheduleDay: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    private var selectedPrayerKey: String? = null
    private val uiHandler = Handler(Looper.getMainLooper())
    private val liveClockRunnable = object : Runnable {
        override fun run() {
            if (currentTab == 0 || currentTab == 3) updateLiveTimerUi()
            if (currentTab == 4) updateLiveMosqueSky()
            uiHandler.postDelayed(this, 1000L)
        }
    }

    private data class MuslimAiMessage(
        val isUser: Boolean,
        val text: String,
        val timeDate: String,
        val epochMs: Long
    )

    private val muslimAiHistory = mutableListOf<MuslimAiMessage>()
    private var muslimAiHistoryLoaded = false
    private var muslimAiBusy = false
    private var activeAiChatBox: LinearLayout? = null
    private var activeAiChatScroll: ScrollView? = null
    private var activeAiSendBtn: TextView? = null
    private var activeAiTypingRow: View? = null
    private var activeAiHistoryBadge: TextView? = null

    private val googleAccountPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) {
            val email = res.data?.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME) ?: ""
            if (email.isNotBlank()) {
                store.googleEmail = email; onboardingEmailState.value = email
                if (store.userName.isBlank()) {
                    store.userName = email.substringBefore("@")
                }
                Toast.makeText(this, if (store.isArabic) "✅ تم تسجيل الدخول بحساب جوجل: $email" else "✅ Signed in: $email", Toast.LENGTH_LONG).show()
                fetchGoogleProfilePhotoAsync(email)
                buildShell()
                renderTab(currentTab)
            }
        }
    }

    private fun fetchGoogleProfilePhotoAsync(email: String) {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.isBlank()) return
        Thread {
            try {
                // Compute MD5 hash for Gravatar / Google public avatar lookup
                val md = java.security.MessageDigest.getInstance("MD5")
                val hash = md.digest(cleanEmail.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
                val enc = java.net.URLEncoder.encode(cleanEmail, "UTF-8")
                val urls = listOf(
                    "https://unavatar.io/google/$enc?fallback=false",
                    "https://www.gravatar.com/avatar/$hash?s=256&d=404"
                )
                var downloadedBytes: ByteArray? = null
                for (u in urls) {
                    var conn: java.net.HttpURLConnection? = null
                    try {
                        conn = (java.net.URL(u).openConnection() as java.net.HttpURLConnection).apply {
                            requestMethod = "GET"
                            instanceFollowRedirects = true
                            connectTimeout = 7000
                            readTimeout = 7000
                            setRequestProperty("User-Agent", "MiqatAlMuslim/5.3")
                        }
                        val ct = conn.contentType.orEmpty().lowercase(Locale.US)
                        if (conn.responseCode in 200..299 && ct.startsWith("image/")) {
                            val bytes = conn.inputStream.readBytes()
                            if (bytes.size >= 1500) {
                                downloadedBytes = bytes
                                break
                            }
                        }
                    } catch (_: Exception) {
                    } finally {
                        try { conn?.disconnect() } catch (_: Exception) { }
                    }
                }
                if (downloadedBytes != null) {
                    val bmp = android.graphics.BitmapFactory.decodeByteArray(downloadedBytes, 0, downloadedBytes.size)
                    if (bmp != null) {
                        val outFile = java.io.File(filesDir, "user_avatar_google.jpg")
                        java.io.FileOutputStream(outFile).use { fos ->
                            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, fos)
                        }
                        store.userAvatarPath = outFile.absolutePath
                        uiHandler.post {
                            buildShell()
                            renderTab(currentTab)
                        }
                    }
                }
            } catch (_: Exception) { }
        }.start()
    }

    private val qrScannerLauncher = registerForActivityResult(com.journeyapps.barcodescanner.ScanContract()) { result ->
        val raw = result?.contents
        if (raw.isNullOrBlank()) return@registerForActivityResult
        val parsedCode = com.muslimtimekeeper.app.core.QrCodeHelper.extractFamilyCode(raw)
        if (parsedCode != null) {
            store.familyCode = parsedCode
            Toast.makeText(
                this,
                if (store.isArabic) "⏳ تم قراءة رمز QR ($parsedCode) — جاري الربط والمزامنة..." else "⏳ QR scanned ($parsedCode) — linking & syncing...",
                Toast.LENGTH_SHORT
            ).show()
            Thread {
                val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.uploadChildTelemetry(this@MainActivity, store)
                com.muslimtimekeeper.app.core.FamilyCloudSync.pollAndExecuteRemoteCommand(store)
                uiHandler.post {
                    Toast.makeText(
                        this@MainActivity,
                        if (ok) (if (store.isArabic) "✅ تم ربط هاتفك بهاتف الوالد عبر QR Code والمزامنة بنجاح!" else "✅ Linked to Parent via QR Code & synced!")
                        else (if (store.isArabic) "✅ تم حفظ كود العائلة ($parsedCode) وسيتم المزامنة تلقائياً فور فتح الإنترنت" else "✅ Family code ($parsedCode) saved — will auto-sync when online"),
                        Toast.LENGTH_LONG
                    ).show()
                    renderTab(5)
                }
            }.start()
        } else {
            Toast.makeText(
                this,
                if (store.isArabic) "⚠️ هذا الـ QR Code غير خاص بكود عائلة ميقات المسلم" else "⚠️ Invalid Miqat Al-Muslim family QR code",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun launchFamilyQrScanner() {
        try {
            val opts = com.journeyapps.barcodescanner.ScanOptions().apply {
                setDesiredBarcodeFormats(com.journeyapps.barcodescanner.ScanOptions.QR_CODE)
                setPrompt(if (store.isArabic) "وجّه الكاميرا نحو QR Code على هاتف الوالد للربط التلقائي" else "Point camera at the Parent's QR Code to link automatically")
                setBeepEnabled(true)
                setOrientationLocked(false)
            }
            qrScannerLauncher.launch(opts)
        } catch (_: Exception) {
            Toast.makeText(this, if (store.isArabic) "⚠️ تعذر فتح الكاميرا لمسح الـ QR Code" else "⚠️ Could not open QR scanner", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchGoogleAccountSignIn() {
        try {
            val intent = android.accounts.AccountManager.newChooseAccountIntent(
                null, null, arrayOf("com.google"), null, null, null, null
            )
            googleAccountPickerLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(this, if (store.isArabic) "⚠️ تعذر فتح قائمة حسابات جوجل" else "⚠️ Could not open Google account picker", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openParentRemoteDashboard() {
        if (store.googleEmail.isBlank()) {
            showMiqatDialog(
                title = Strings.tr(store.appLanguage, "🔐 تسجيل الدخول بحساب جوجل مطلوب للوالد", "🔐 Google Sign-In Required for Parent"),
                message = Strings.tr(
                    store.appLanguage,
                    "لفتح لوحة مراقبة الأبناء وإظهار كود الـ QR العائلي بأمان، يجب على الوالد تسجيل الدخول بحساب Google أولاً.\n\n(ملاحظة: هاتف الابن لا يشترط تسجيل الدخول بجوجل — يكفي ربطه بالكود أو بمسح الـ QR Code).",
                    "To open the Parent Monitoring Dashboard and Family QR Code securely, the parent must sign in with a Google Account first.\n\n(Note: The child's phone does NOT require Google Sign-In.)"
                ),
                positiveText = Strings.tr(store.appLanguage, "🔵 تسجيل الدخول بجوجل", "🔵 Sign in with Google"),
                negativeText = Strings.tr(store.appLanguage, "إلغاء", "Cancel")
            ) {
                launchGoogleAccountSignIn()
            }
            return
        }
        if (!parentUnlocked) {
            requireParentPin(forcePin = true) { openParentRemoteDashboard() }
            return
        }
        ParentCommandCenterDialog.show(this, store, onRelockVault = {
            parentUnlocked = false
            updateLockChip()
            openParentRemoteDashboard()
        })
        return
        val ar = store.isArabic
        if (store.familyCode.length < 4) {
            store.familyCode = com.muslimtimekeeper.app.core.FamilyCloudSync.generateFamilyCode()
        }
        val code = store.familyCode

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(14))
            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#38BDF8", 24)
        }
        val hdrRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) }
        }
        hdrRow.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "👨‍👩‍👦 لوحة متابعة الأبناء عن بُعد", "👨‍👩‍👦 Remote Child Monitor")
            textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val refreshBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "🔄 تحديث", "🔄 Refresh")
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0284C7", "#0EA5E9", 10)
            setPadding(dp(10), dp(5), dp(10), dp(5))
        }
        hdrRow.addView(refreshBtn)
        box.addView(hdrRow)

        box.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "كود الربط العائلي:  $code  (يمكن ربط أكثر من طفل بنفس الكود)", "Family Pairing Code: $code (Link multiple children with same code)")
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A"))
            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8))
        })

        // Horizontal child selector bar (👦 حذيفة | 👦 براء | ...)
        val childSelectorScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        val childSelectorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        childSelectorScroll.addView(childSelectorRow)
        box.addView(childSelectorScroll)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(400))
        }
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val loadingTv = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "⏳ جاري تحميل تقارير الأبناء الحية من السحابة...", "⏳ Loading live child reports...")
            textSize = 13f; setTextColor(textMuted()); gravity = Gravity.CENTER; setPadding(0, dp(20), 0, dp(20))
        }
        listCol.addView(loadingTv)
        scroll.addView(listCol)
        box.addView(scroll)

        val dlg = AlertDialog.Builder(this).setView(box).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        val closeBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "إغلاق", "Close"); gravity = Gravity.CENTER; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#475569", "#334155", 16); setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
            setOnClickListener { dlg.dismiss() }
        }
        box.addView(closeBtn)
        dlg.show()

        var loadedChildren: List<com.muslimtimekeeper.app.core.RemoteChildReport> = emptyList()
        var selectedChildId: String? = null
        // Immediate local UI reflection of newly blocked/unblocked apps before next child telemetry sync
        val sessionBlockedByChild = mutableMapOf<String, MutableMap<String, com.muslimtimekeeper.app.core.RemoteRestrictedApp>>()
        val sessionUnblockedByChild = mutableMapOf<String, MutableSet<String>>()
        val sessionExamByChild = mutableMapOf<String, Boolean>()

        fun effectiveRestrictedApps(ch: com.muslimtimekeeper.app.core.RemoteChildReport): List<com.muslimtimekeeper.app.core.RemoteRestrictedApp> {
            val map = LinkedHashMap<String, com.muslimtimekeeper.app.core.RemoteRestrictedApp>()
            val unblocked = sessionUnblockedByChild[ch.childId].orEmpty()
            for (r in ch.restrictedApps) {
                if (r.packageName.lowercase(Locale.US) !in unblocked) {
                    map[r.packageName.lowercase(Locale.US)] = r
                }
            }
            sessionBlockedByChild[ch.childId]?.forEach { (k, v) ->
                if (k !in unblocked) map[k] = v
            }
            return map.values.toList()
        }

        fun renderSelectedChild() {
            listCol.removeAllViews()
            childSelectorRow.removeAllViews()
            if (loadedChildren.isEmpty()) {
                childSelectorScroll.visibility = View.GONE
                listCol.addView(TextView(this@MainActivity).apply {
                    text = Strings.tr(store.appLanguage, "لا يوجد أبناء مربوطون بهذا الكود ($code) بعد.\nافتح التطبيق على هاتف ابنك (فئة ≤ 15 سنة) وأدخل الكود $code واضغط «مزامنة الآن».", "No linked children yet for code $code.")
                    textSize = 13f; setTextColor(textPrimary()); gravity = Gravity.CENTER; setPadding(dp(8), dp(24), dp(8), dp(24))
                })
                return
            }

            if (selectedChildId == null || loadedChildren.none { it.childId == selectedChildId }) {
                selectedChildId = loadedChildren.first().childId
            }

            // Build child selector chips
            childSelectorScroll.visibility = View.VISIBLE
            for (childItem in loadedChildren) {
                val isSel = (childItem.childId == selectedChildId)
                childSelectorRow.addView(TextView(this@MainActivity).apply {
                    text = "👦 ${childItem.name}"
                    textSize = 13f; setTypeface(null, Typeface.BOLD)
                    setTextColor(if (isSel) Color.WHITE else textPrimary())
                    background = if (isSel) {
                        gradientBg("#059669", "#10B981", 14)
                    } else {
                        solidBg(if (isUiDark()) "#1E293B" else "#E2E8F0", 14, "#38BDF8")
                    }
                    setPadding(dp(14), dp(8), dp(14), dp(8))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        marginEnd = dp(6)
                    }
                    setOnClickListener {
                        selectedChildId = childItem.childId
                        renderSelectedChild()
                    }
                })
            }

            val ch = loadedChildren.firstOrNull { it.childId == selectedChildId } ?: return
            val restrictedList = effectiveRestrictedApps(ch)
            val restrictedPkgSet = restrictedList.map { it.packageName.lowercase(Locale.US) }.toSet()

            val cCard = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), if (ch.isBanned) "#EF4444" else "#10B981", 18)
                setPadding(dp(12), dp(12), dp(12), dp(14))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            val agoMin = maxOf(0L, (System.currentTimeMillis() - ch.lastSeenMs) / 60_000L)
            cCard.addView(TextView(this@MainActivity).apply {
                text = "👦 ${ch.name} (${ch.age} سنة)  •  آخر تحديث منذ $agoMin د"
                textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#34D399"))
            })
            val tH = ch.todayTotalMinutes / 60; val tM = ch.todayTotalMinutes % 60
            val wH = ch.weeklyTotalMinutes / 60; val wM = ch.weeklyTotalMinutes % 60
            cCard.addView(TextView(this@MainActivity).apply {
                text = Strings.tr(store.appLanguage, "⏱️ استخدام اليوم: ${tH}س ${tM}د  |  الأسبوع: ${wH}س ${wM}د", "⏱️ Today: ${tH}h ${tM}m | Week: ${wH}h ${wM}m")
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); setPadding(0, dp(4), 0, dp(4))
            })
            if (ch.isBanned) {
                cCard.addView(TextView(this@MainActivity).apply {
                    text = Strings.tr(store.appLanguage, "⛔ الهاتف متبند حاليًا (متبقي ${ch.banRemainingMinutes} دقيقة)", "⛔ Phone currently banned (${ch.banRemainingMinutes}m left)")
                    textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F87171"))
                })
            }
            // Prayer statuses summary
            val pSummary = listOf("Fajr" to "الفجر", "Dhuhr" to "الظهر", "Asr" to "العصر", "Maghrib" to "المغرب", "Isha" to "العشاء")
                .joinToString("  ") { (k, nm) ->
                    val ic = when (ch.prayers[k]) { "done" -> "✅"; "excused" -> "🟡"; "missed" -> "❌"; else -> "⏳" }
                    "$nm $ic"
                }
            cCard.addView(TextView(this@MainActivity).apply {
                text = pSummary; textSize = 11.5f; setTextColor(Color.parseColor("#FDE68A")); setPadding(0, dp(4), 0, dp(8))
            })

            // Remote Control Buttons (Unban + Add 30m)
            val ctrlRow = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) } }
            ctrlRow.addView(TextView(this@MainActivity).apply {
                text = Strings.tr(store.appLanguage, "🔓 فك التبنيد عن بُعد", "🔓 Remote Unban")
                gravity = Gravity.CENTER; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#059669", "#10B981", 12); setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                setOnClickListener {
                    Thread {
                        val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.sendRemoteCommand(code, ch.childId, "UNBAN")
                        uiHandler.post { Toast.makeText(this@MainActivity, if (ok) "✅ تم إرسال أمر فك التبنيد لهاتف ${ch.name}!" else "⚠️ تعذر الإرسال", Toast.LENGTH_LONG).show() }
                    }.start()
                }
            })
            ctrlRow.addView(TextView(this@MainActivity).apply {
                text = Strings.tr(store.appLanguage, "⏱️ +30 دقيقة", "⏱️ +30 Min")
                gravity = Gravity.CENTER; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#0284C7", "#0EA5E9", 12); setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    Thread {
                        val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.sendRemoteCommand(code, ch.childId, "ADD_30_MIN")
                        uiHandler.post { Toast.makeText(this@MainActivity, if (ok) "✅ تم إرسال +30 دقيقة لهاتف ${ch.name}!" else "⚠️ تعذر الإرسال", Toast.LENGTH_LONG).show() }
                    }.start()
                }
            })
            cCard.addView(ctrlRow)
            cCard.addView(TextView(this@MainActivity).apply {
                text = Strings.tr(store.appLanguage, "🌐 تحديد باقة الإنترنت للابن عن بُعد (MB)", "🌐 Set Remote Internet Quota (MB)")
                gravity = Gravity.CENTER; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#7C3AED", "#8B5CF6", 12); setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                setOnClickListener {
                    val opts = arrayOf("200 MB", "500 MB", "1000 MB (1 GB)", "2000 MB (2 GB)", Strings.tr(store.appLanguage, "إلغاء حد الإنترنت", "Remove Limit"))
                    val vals = intArrayOf(200, 500, 1000, 2000, 0)
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle(Strings.tr(store.appLanguage, "🌐 حد الإنترنت اليومي لـ ${ch.name}", "🌐 Daily Data Quota"))
                        .setItems(opts) { _, which ->
                            val mb = vals[which]
                            Thread {
                                val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.sendRemoteCommand(code, ch.childId, "SET_DATA_LIMIT", minutes = mb)
                                uiHandler.post { Toast.makeText(this@MainActivity, if (ok) "✅ تم إرسال حد الإنترنت (${opts[which]}) لهاتف ${ch.name}!" else "⚠️ تعذر الإرسال", Toast.LENGTH_LONG).show() }
                            }.start()
                        }
                        .show()
                }
            })

            // Remote Exam Mode Control (Parent can activate/deactivate Exam Mode remotely on Child's phone!)
            val childExamOn = sessionExamByChild[ch.childId] ?: ch.examModeActive
            cCard.addView(TextView(this@MainActivity).apply {
                text = if (childExamOn) {
                    Strings.tr(store.appLanguage, "📚 وضع الامتحان: مفعّل على هاتف ${ch.name} ✅ (اضغط لإيقافه عن بعد)", "📚 Exam Mode: ACTIVE on ${ch.name} (Tap to Turn Off)")
                } else {
                    Strings.tr(store.appLanguage, "📚 تفعيل وضع الامتحان عن بعد لهاتف ${ch.name}", "📚 Activate Exam Mode Remotely for ${ch.name}")
                }
                textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = if (childExamOn) gradientBg("#B91C1C", "#EF4444", 12) else gradientBg("#7C3AED", "#6366F1", 12)
                setPadding(dp(10), dp(9), dp(10), dp(9))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                setOnClickListener {
                    if (childExamOn) {
                        Thread {
                            val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.sendRemoteCommand(
                                code, ch.childId, "DISABLE_EXAM_MODE", minutes = 0
                            )
                            uiHandler.post {
                                if (ok) {
                                    sessionExamByChild[ch.childId] = false
                                    renderSelectedChild()
                                    Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "🔓 تم إرسال أمر إيقاف وضع الامتحان لهاتف ${ch.name}!", "🔓 Sent Exam Mode OFF!"), Toast.LENGTH_LONG).show()
                                }
                            }
                        }.start()
                    } else {
                        val boxIn = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(10), dp(18), dp(4))
                        }
                        val daysIn = EditText(this@MainActivity).apply {
                            hint = Strings.tr(store.appLanguage, "عدد أيام الامتحان (مثلاً: 7)", "Exam days (e.g. 7)")
                            setText("7"); inputType = InputType.TYPE_CLASS_NUMBER
                        }
                        val gradeIn = EditText(this@MainActivity).apply {
                            hint = Strings.tr(store.appLanguage, "الصف الدراسي (اختياري، مثلاً: ثالثة إعدادي)", "Grade (optional)")
                            setText(ch.examGrade)
                        }
                        boxIn.addView(daysIn); boxIn.addView(gradeIn)
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(Strings.tr(store.appLanguage, "📚 تفعيل وضع الامتحان عن بعد لـ ${ch.name}", "📚 Remote Exam Mode for ${ch.name}"))
                            .setMessage(Strings.tr(store.appLanguage, "سيتم قفل الألعاب وتحديد ساعة للفيسبوك تلقائياً على هاتف ابنك طوال مدة الامتحانات.", "Games will be locked and Facebook limited to 60m/day on your child's phone."))
                            .setView(boxIn)
                            .setPositiveButton(Strings.tr(store.appLanguage, "تفعيل الآن", "Activate Now")) { _, _ ->
                                val d = (daysIn.text.toString().trim().toIntOrNull() ?: 7).coerceIn(1, 30)
                                val gr = gradeIn.text.toString().trim()
                                Thread {
                                    val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.sendRemoteCommand(
                                        code, ch.childId, "ENABLE_EXAM_MODE", appName = gr, minutes = d
                                    )
                                    uiHandler.post {
                                        if (ok) {
                                            sessionExamByChild[ch.childId] = true
                                            renderSelectedChild()
                                            Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "✅ تم تفعيل وضع الامتحان ($d أيام) على هاتف ${ch.name}!", "✅ Exam Mode ($d days) sent!"), Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }.start()
                            }
                            .setNegativeButton(Strings.tr(store.appLanguage, "إلغاء", "Cancel"), null)
                            .show()
                    }
                }
            })

            // Helper to send UNBLOCK_APP command and update UI immediately
            fun sendUnblockApp(pkg: String, appName: String) {
                Thread {
                    val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.sendRemoteCommand(
                        code, ch.childId, "UNBLOCK_APP", pkg = pkg, appName = appName, minutes = 0
                    )
                    uiHandler.post {
                        if (ok) {
                            val key = pkg.lowercase(Locale.US)
                            sessionUnblockedByChild.getOrPut(ch.childId) { mutableSetOf() }.add(key)
                            sessionBlockedByChild[ch.childId]?.remove(key)
                            renderSelectedChild()
                            Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "🔓 تم إرسال أمر فتح تطبيق $appName لهاتف ${ch.name}!", "🔓 Sent unblock for $appName!"), Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "⚠️ تعذر الإرسال", "⚠️ Failed to send"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }.start()
            }

            // Currently Blocked / Restricted Apps section (Parent can unblock directly!)
            if (restrictedList.isNotEmpty()) {
                val blkBox = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    background = solidBg(if (isUiDark()) "#2A1215" else "#FEE2E2", 14, "#EF4444")
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                blkBox.addView(TextView(this@MainActivity).apply {
                    text = Strings.tr(store.appLanguage, "🔒 التطبيقات المحظورة / المقيّدة لدى ${ch.name} (اضغط لفتحها):", "🔒 Blocked / Restricted Apps for ${ch.name}:")
                    textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F87171"))
                    setPadding(0, 0, 0, dp(6))
                })
                for (rApp in restrictedList) {
                    val rRow = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, dp(3), 0, dp(3))
                    }
                    val statusLbl = if (rApp.isFullyBlocked) {
                        Strings.tr(store.appLanguage, "محظور بالكامل", "Blocked")
                    } else {
                        Strings.tr(store.appLanguage, "حد ${rApp.limitMinutes} د", "${rApp.limitMinutes}m limit")
                    }
                    rRow.addView(TextView(this@MainActivity).apply {
                        text = "• ${rApp.appName} ($statusLbl)"
                        textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    rRow.addView(TextView(this@MainActivity).apply {
                        text = Strings.tr(store.appLanguage, "🔓 فتح التطبيق", "🔓 Unblock")
                        textSize = 10.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                        background = gradientBg("#059669", "#10B981", 10)
                        setPadding(dp(10), dp(5), dp(10), dp(5))
                        setOnClickListener { sendUnblockApp(rApp.packageName, rApp.appName) }
                    })
                    blkBox.addView(rRow)
                }
                cCard.addView(blkBox)
            }

            // Detailed Per-App Usage Breakdown (Today & Week) with Block + Unblock!
            cCard.addView(TextView(this@MainActivity).apply {
                text = Strings.tr(store.appLanguage, "📱 التطبيقات التي فتحها ${ch.name} اليوم والأسبوع:", "📱 Apps Used by ${ch.name} Today & This Week:")
                textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol()); setPadding(0, dp(2), 0, dp(4))
            })
            val maxMin = maxOf(1, ch.apps.maxOfOrNull { it.todayMinutes } ?: 1)
            for (ap in ch.apps.take(12)) {
                val isRestrictedNow = ap.packageName.lowercase(Locale.US) in restrictedPkgSet
                val aRow = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(3), 0, dp(3)) }
                val aHdr = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                aHdr.addView(TextView(this@MainActivity).apply {
                    text = "• ${ap.appName} — اليوم: ${ap.todayMinutes} د | الأسبوع: ${ap.weeklyMinutes} د"
                    textSize = 11.5f; setTextColor(textPrimary())
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                aHdr.addView(TextView(this@MainActivity).apply {
                    text = if (isRestrictedNow) {
                        Strings.tr(store.appLanguage, "🔓 فتح / تعديل", "🔓 Unblock")
                    } else {
                        Strings.tr(store.appLanguage, "🚫 قفل/تقييد", "🚫 Block")
                    }
                    textSize = 10.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                    background = if (isRestrictedNow) gradientBg("#059669", "#10B981", 10) else gradientBg("#DC2626", "#EF4444", 10)
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                    setOnClickListener {
                        val opts = arrayOf(
                            Strings.tr(store.appLanguage, "🔓 فتح التطبيق وإلغاء الحظر", "🔓 Unblock / Allow App"),
                            Strings.tr(store.appLanguage, "🚫 حظر كامل اليوم", "🚫 Block All Day"),
                            "⏱️ 15 دقيقة",
                            "⏱️ 30 دقيقة",
                            "⏱️ 60 دقيقة"
                        )
                        val minsArr = intArrayOf(-1, 0, 15, 30, 60)
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(Strings.tr(store.appLanguage, "التحكم في ${ap.appName} على هاتف ${ch.name}", "Control ${ap.appName}"))
                            .setItems(opts) { _, which ->
                                val lim = minsArr[which]
                                if (lim == -1) {
                                    sendUnblockApp(ap.packageName, ap.appName)
                                } else {
                                    Thread {
                                        val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.sendRemoteCommand(
                                            code, ch.childId, "LIMIT_APP", pkg = ap.packageName, appName = ap.appName, minutes = lim
                                        )
                                        uiHandler.post {
                                            if (ok) {
                                                val key = ap.packageName.lowercase(Locale.US)
                                                sessionUnblockedByChild[ch.childId]?.remove(key)
                                                sessionBlockedByChild.getOrPut(ch.childId) { mutableMapOf() }[key] =
                                                    com.muslimtimekeeper.app.core.RemoteRestrictedApp(
                                                        appName = ap.appName,
                                                        packageName = ap.packageName,
                                                        limitMinutes = if (lim == 0) 1 else lim,
                                                        isFullyBlocked = (lim == 0)
                                                    )
                                                renderSelectedChild()
                                                Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "✅ تم إرسال أمر تقييد ${ap.appName}!", "✅ Sent restriction for ${ap.appName}!"), Toast.LENGTH_LONG).show()
                                            } else {
                                                Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "⚠️ تعذر الإرسال", "⚠️ Failed to send"), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }.start()
                                }
                            }
                            .show()
                    }
                })
                aRow.addView(aHdr)
                aRow.addView(ProgressBar(this@MainActivity, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = maxMin; progress = ap.todayMinutes
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6))
                })
                cCard.addView(aRow)
            }
            listCol.addView(cCard)
        }

        fun fetchChildrenLive() {
            listCol.removeAllViews()
            listCol.addView(TextView(this@MainActivity).apply {
                text = Strings.tr(store.appLanguage, "⏳ جاري تحديث تقارير الأبناء من السحابة...", "⏳ Refreshing live child reports...")
                textSize = 13f; setTextColor(textMuted()); gravity = Gravity.CENTER; setPadding(0, dp(20), 0, dp(20))
            })
            Thread {
                val children = com.muslimtimekeeper.app.core.FamilyCloudSync.fetchLinkedChildren(code)
                uiHandler.post {
                    loadedChildren = children
                    renderSelectedChild()
                }
            }.start()
        }

        refreshBtn.setOnClickListener { fetchChildrenLive() }
        fetchChildrenLive()
    }

    private var pendingVoiceCallback: ((String) -> Unit)? = null

    private val voiceRecognizerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val cb = pendingVoiceCallback
        pendingVoiceCallback = null
        if (res.resultCode == Activity.RESULT_OK && cb != null) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim() ?: ""
            if (spoken.isNotBlank()) {
                cb(spoken)
            }
        }
    }

    private fun isDeviceOnline(): Boolean {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return true
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun launchVoiceInput(onResult: (String) -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 4102)
            Toast.makeText(
                this,
                if (store.isArabic) "🎤 يرجى السماح بإذن الميكروفون ثم اضغط مرة أخرى" else "🎤 Please grant Microphone permission then tap again",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        pendingVoiceCallback = onResult
        try {
            val online = isDeviceOnline()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (store.isArabic) "ar-EG" else "en-US")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                if (!online) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
                putExtra(RecognizerIntent.EXTRA_PROMPT, if (store.isArabic) "🎤 تحدّث الآن..." else "🎤 Speak now...")
            }
            voiceRecognizerLauncher.launch(intent)
        } catch (_: Exception) {
            pendingVoiceCallback = null
            Toast.makeText(
                this,
                if (store.isArabic) "⚠️ خدمة التعرف على الصوت غير متاحة على هذا الجهاز" else "⚠️ Speech recognition not available on this device",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private val exportMtkLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            try {
                val json = store.exportToMtkJson()
                contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                Toast.makeText(this, if (store.isArabic) "✅ تم تصدير ملف النسخة الاحتياطية (.mtk) بنجاح!" else "✅ Backup (.mtk) exported!", Toast.LENGTH_LONG).show()
            } catch (_: Exception) {
                Toast.makeText(this, if (store.isArabic) "⚠️ تعذر تصدير الملف" else "⚠️ Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val importMtkLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importMtkFromUri(uri)
        }
    }

    private fun importMtkFromUri(uri: Uri) {
        try {
            val raw = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            if (store.importFromMtkJson(raw)) {
                Toast.makeText(this, if (store.isArabic) "✅ تم استرجاع كل إعداداتك وجداولك بنجاح!" else "✅ All settings & schedules restored!", Toast.LENGTH_LONG).show()
                buildShell()
                renderTab(0)
            } else {
                Toast.makeText(this, if (store.isArabic) "❌ هذا الملف ليس نسخة احتياطية صالحة (.mtk)" else "❌ Invalid .mtk backup file", Toast.LENGTH_LONG).show()
            }
        } catch (_: Exception) {
            Toast.makeText(this, if (store.isArabic) "⚠️ تعذر قراءة ملف النسخة الاحتياطية" else "⚠️ Could not read backup file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun promptAgeAndRole() {
        val ar = store.isArabic
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(20), dp(22), dp(18))
            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#38BDF8", 26)
        }
        box.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "👥 اختر الفئة العمرية ونوع الحساب", "👥 Choose Age Group & Role")
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8))
        })
        box.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "يتم ضبط خصائص التطبيق تلقائيًا حسب العمر:\n• حتى 15 سنة (طفل/طالب): يشمل المراقبة والمؤقتات وحماية الويب والتبنيد.\n• 16 سنة فأكثر (والد/كبير): واجهة عبادة وتنظيم بدون قيود المراقبة.", "App features adapt to your age:\n• Up to 15 (Child/Student): Full timers, Safe DNS & limits.\n• 16+ (Parent/Adult): Clean worship & schedule experience.")
            textSize = 12.5f; setTextColor(textPrimary()); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(14))
        })
        val ageInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            if (store.userAge > 0) setText(store.userAge.toString())
            hint = Strings.tr(store.appLanguage, "اكتب عمرك بالأرقام (مثال: 15 أو 35)", "Enter your age (e.g. 15 or 35)")
            setTextColor(textPrimary()); setHintTextColor(textMuted())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        box.addView(ageInput)

        val dlg = AlertDialog.Builder(this).setView(box).setCancelable(false).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        box.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "👦 فئة الأطفال / الطلاب (حتى 15 سنة — وضع المراقبة)", "👦 Child / Student (Up to 15 — Monitored)")
            gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0284C7", "#0EA5E9", 16)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            setOnClickListener {
                val ageVal = ageInput.text.toString().toIntOrNull()?.coerceIn(5, 15) ?: 15
                store.userAge = ageVal
                store.userRole = "child"
                dlg.dismiss()
                buildShell()
                renderTab(0)
            }
        })
        box.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "👨‍👩‍👦 فئة الوالد / الكبار (16 سنة فأكثر — وضع التحكم)", "👨‍👩‍👦 Parent / Adult (16+ — Control Mode)")
            gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#059669", "#10B981", 16)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setOnClickListener {
                val ageVal = ageInput.text.toString().toIntOrNull()?.coerceAtLeast(16) ?: 18
                store.userAge = ageVal
                store.userRole = "parent"
                store.dailyTimerEnabled = false
                store.bedtimeEnabled = false
                store.webSafetyEnabled = false
                dlg.dismiss()
                buildShell()
                renderTab(0)
            }
        })
        dlg.show()
    }

    private val avatarPickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                contentResolver.openInputStream(uri)?.use { inp ->
                    val raw = android.graphics.BitmapFactory.decodeStream(inp)
                    if (raw != null) {
                        val size = minOf(raw.width, raw.height)
                        val sq = android.graphics.Bitmap.createBitmap(raw, (raw.width - size) / 2, (raw.height - size) / 2, size, size)
                        val scaled = android.graphics.Bitmap.createScaledBitmap(sq, 256, 256, true)
                        val outFile = java.io.File(filesDir, "user_avatar.jpg")
                        java.io.FileOutputStream(outFile).use { fos ->
                            scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, fos)
                        }
                        store.userAvatarPath = outFile.absolutePath
                        cachedAvatarKey = ""
                        cachedAvatarBmp = null
                        onboardingAvatarState.value = scaled
                        invalidateTabCache()
                        Toast.makeText(this, if (store.isArabic) "✅ تم حفظ صورتك الشخصية!" else "✅ Profile photo saved!", Toast.LENGTH_SHORT).show()
                        buildShell()
                        renderTab(currentTab)
                    }
                }
            } catch (_: Exception) {
                Toast.makeText(this, if (store.isArabic) "⚠️ تعذر قراءة الصورة" else "⚠️ Could not load image", Toast.LENGTH_SHORT).show()
            }
        }
    }


    private val adhanAudioPickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val savedPath = com.muslimtimekeeper.app.core.PrayerAudioManager.copyPickedAudioUri(this, uri, isIqama = false)
            if (savedPath != null) {
                store.adhanCustomPath = savedPath
                store.adhanAudioMode = "custom_file"
                Toast.makeText(this, if (store.isArabic) "✅ تم تعيين صوت الأذان المخصص بنجاح!" else "✅ Custom Adhan audio saved!", Toast.LENGTH_SHORT).show()
                renderTab(currentTab)
            } else {
                Toast.makeText(this, if (store.isArabic) "⚠️ تعذر قراءة الملف الصوتي" else "⚠️ Could not read audio file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private var pendingExamImageCallback: ((Uri) -> Unit)? = null
    private val examImagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pendingExamImageCallback?.invoke(uri)
        }
        pendingExamImageCallback = null
    }

    private val iqamaAudioPickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val savedPath = com.muslimtimekeeper.app.core.PrayerAudioManager.copyPickedAudioUri(this, uri, isIqama = true)
            if (savedPath != null) {
                store.iqamaCustomPath = savedPath
                store.iqamaAudioMode = "custom_file"
                Toast.makeText(this, if (store.isArabic) "✅ تم تعيين صوت الإقامة المخصص بنجاح!" else "✅ Custom Iqama audio saved!", Toast.LENGTH_SHORT).show()
                renderTab(currentTab)
            } else {
                Toast.makeText(this, if (store.isArabic) "⚠️ تعذر قراءة الملف الصوتي" else "⚠️ Could not read audio file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val fajrContactPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val contactUri = res.data?.data ?: return@registerForActivityResult
        val ar = store.isArabic
        try {
            val projection = arrayOf(
                android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numIdx = cursor.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val pickedName = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                    val pickedPhone = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
                    val cleanDigits = pickedPhone.replace(Regex("[^+0-9]"), "")
                    if (cleanDigits.length >= 5) {
                        val list = store.getFajrCallContacts()
                        val already = list.any { it.phone.replace(Regex("[^+0-9]"), "") == cleanDigits }
                        if (!already) {
                            list.add(
                                com.muslimtimekeeper.app.core.FajrCallContact(
                                    id = "fc_${System.currentTimeMillis()}",
                                    name = pickedName.ifBlank { pickedPhone },
                                    phone = pickedPhone,
                                    enabled = true
                                )
                            )
                            store.saveFajrCallContacts(list)
                            Toast.makeText(
                                this,
                                if (ar) "✅ تمت إضافة ${pickedName.ifBlank { pickedPhone }} لقائمة الفجر!"
                                else "✅ Added ${pickedName.ifBlank { pickedPhone }} to Fajr list!",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                this,
                                if (ar) "ℹ️ هذا الرقم موجود بالفعل في قائمة الفجر" else "ℹ️ This number is already in your Fajr list",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        renderTab(4)
                    } else {
                        Toast.makeText(this, if (ar) "⚠️ الرقم المختار غير صالح" else "⚠️ Selected phone number is invalid", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (_: SecurityException) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_CONTACTS), 2030)
            Toast.makeText(this, if (ar) "يرجى السماح بإذن جهات الاتصال ثم المحاولة مرة أخرى" else "Please allow Contacts permission and try again", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, if (ar) "⚠️ تعذر قراءة جهة الاتصال" else "⚠️ Could not read contact", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchFajrContactPicker() {
        try {
            val pickIntent = Intent(
                Intent.ACTION_PICK,
                android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            )
            fajrContactPickerLauncher.launch(pickIntent)
        } catch (_: Exception) {
            openAddFajrContactDialog()
        }
    }

    private var cachedAvatarKey: String = ""
    private var cachedAvatarBmp: android.graphics.Bitmap? = null
    private var cachedAiBadgeBmp: android.graphics.Bitmap? = null
    private var skipNextResumeRender: Boolean = false
    private val cachedComposeTabs = HashMap<Int, View>()
    private val onboardingAvatarState = androidx.compose.runtime.mutableStateOf<android.graphics.Bitmap?>(null)
    private val onboardingEmailState = androidx.compose.runtime.mutableStateOf("")
    private val onboardingCityState = androidx.compose.runtime.mutableStateOf("")
    private var activeOnboardingDialog: Dialog? = null

    private fun invalidateTabCache() {
        cachedComposeTabs.clear()
    }

    private fun loadUserAvatarBitmap(): android.graphics.Bitmap? {
        val p = store.userAvatarPath
        if (p.isBlank()) {
            cachedAvatarKey = ""
            cachedAvatarBmp = null
            return null
        }
        val f = java.io.File(p)
        if (!f.exists()) return null
        val key = "${f.absolutePath}:${f.lastModified()}"
        if (key == cachedAvatarKey && cachedAvatarBmp != null) return cachedAvatarBmp
        return try {
            val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 1 }
            val bmp = android.graphics.BitmapFactory.decodeFile(f.absolutePath, opts)
            val circ = if (bmp != null) NeonGlassStyle.makeCircularBitmap(bmp) else null
            cachedAvatarKey = key
            cachedAvatarBmp = circ
            circ
        } catch (_: Exception) { null }
    }

    private fun makeSenderAvatarView(isUser: Boolean, sizeDp: Int = 36): View {
        val sz = dp(sizeDp)
        if (!isUser) {
            if (cachedAiBadgeBmp == null) {
                val raw = android.graphics.BitmapFactory.decodeResource(resources, R.drawable.muslim_ai_badge)
                if (raw != null) cachedAiBadgeBmp = NeonGlassStyle.makeCircularBitmap(raw)
            }
            val aiBmp = cachedAiBadgeBmp
            return ImageView(this).apply {
                if (aiBmp != null) setImageBitmap(aiBmp)
                else setImageResource(R.drawable.muslim_ai_logo)
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(sz, sz)
            }
        }
        val userBmp = loadUserAvatarBitmap()
        return if (userBmp != null) {
            ImageView(this).apply {
                setImageBitmap(userBmp)
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(sz, sz)
            }
        } else {
            val initial = store.userName.trim().firstOrNull()?.toString() ?: "أ"
            TextView(this).apply {
                text = initial
                gravity = Gravity.CENTER
                textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#0284C7", "#10B981", sizeDp)
                layoutParams = LinearLayout.LayoutParams(sz, sz)
            }
        }
    }

    private val vpnLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) {
            startService(Intent(this, SafeDnsVpnService::class.java))
            store.webSafetyEnabled = true
            renderTab(currentTab)
        }
    }

    // Unified Cohesive Palette across ALL tabs (Compose & Non-Compose) — Zero Blinding White!
    private fun activeSeason(): String = PrayerCalculator.getActiveSeason(store.hijriOffsetDays, store.seasonThemeOverride)

    private fun isUiDark(): Boolean = when (activeSeason()) {
        "RAMADAN" -> true
        "EID" -> false
        else -> store.isDarkMode
    }

    private fun currentSeasonalTheme(): SeasonalTheme = when (activeSeason()) {
        "RAMADAN" -> SeasonalTheme.RAMADAN
        "EID" -> SeasonalTheme.EID
        else -> SeasonalTheme.DEFAULT
    }

    private fun bgCanvas(): Int = when (activeSeason()) {
        "RAMADAN" -> Color.parseColor("#071A15")
        "EID" -> Color.parseColor("#F5EFE4")
        else -> Color.parseColor(if (store.isDarkMode) "#071A15" else "#F2ECE0")
    }

    private fun bgBar(): Int = when (activeSeason()) {
        "RAMADAN" -> Color.parseColor("#04241B")
        "EID" -> Color.parseColor("#2A9D8F")
        else -> Color.parseColor(if (store.isDarkMode) "#04241B" else "#0C5944")
    }

    private fun bgCard(): Int = when (activeSeason()) {
        "RAMADAN" -> Color.parseColor("#0E2A22")
        "EID" -> Color.parseColor("#FCF8F0")
        else -> Color.parseColor(if (store.isDarkMode) "#0E2A22" else "#FBF7EE")
    }

    private fun borderCol(): Int = when (activeSeason()) {
        "RAMADAN" -> Color.parseColor("#AAD4AF37")
        "EID" -> Color.parseColor("#E2D6C2")
        else -> Color.parseColor(if (store.isDarkMode) "#1E493C" else "#DDD3BF")
    }

    private fun textPrimary(): Int = when (activeSeason()) {
        "RAMADAN" -> Color.parseColor("#F4F7F5")
        "EID" -> Color.parseColor("#183834")
        else -> Color.parseColor(if (store.isDarkMode) "#F4F7F5" else "#142E26")
    }

    private fun textMuted(): Int = when (activeSeason()) {
        "RAMADAN" -> Color.parseColor("#A7C0B6")
        "EID" -> Color.parseColor("#58726D")
        else -> Color.parseColor(if (store.isDarkMode) "#A7C0B6" else "#516860")
    }

    private fun btnNeutralBg(): String = when (activeSeason()) {
        "RAMADAN" -> "#13362C"
        "EID" -> "#E4F2EE"
        else -> if (store.isDarkMode) "#13362C" else "#EAE2D2"
    }

    private fun btnNeutralFg(): String = when (activeSeason()) {
        "RAMADAN" -> "#F4F7F5"
        "EID" -> "#183834"
        else -> if (store.isDarkMode) "#F4F7F5" else "#0C5944"
    }

    private fun accentCol(): Int = when (activeSeason()) {
        "RAMADAN" -> Color.parseColor("#D4AF37")
        "EID" -> Color.parseColor("#2A9D8F")
        else -> Color.parseColor(if (store.isDarkMode) "#D4AF37" else "#0C5944")
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        return super.dispatchTouchEvent(ev)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Performance fix (v4.2.2): Removed full-screen FLAG_BLUR_BEHIND (55px per-frame blur) to achieve buttery 60fps scrolling!
        store = PrefsStore(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4001)
        }
        buildShell()
        renderTab(0)
        skipNextResumeRender = true
        // Defer background service & cloud sync slightly so Frame 1 draws instantaneously!
        uiHandler.postDelayed({ try { ContextCompat.startForegroundService(this, Intent(this, GuardianService::class.java)) } catch (_: Exception) { } }, 450L)
        intent?.data?.let { dataUri ->
            if (dataUri.toString().endsWith(".mtk", ignoreCase = true) || intent.action == Intent.ACTION_VIEW) {
                importMtkFromUri(dataUri)
            }
        }
        uiHandler.post(liveClockRunnable)
        // Sync ALL global Developer Control Panel flags (Season, Khatmah, Grand Master, Exam Visibility) via Firebase
        uiHandler.postDelayed({ syncGlobalDevConfigFromCloud(throttled = false) }, 650L)
        when {
            !store.onboardingCompleted -> uiHandler.postDelayed({ showComposeOnboardingFlow() }, 180L)
            !store.onboardingDemoDone -> uiHandler.postDelayed({ showAppDemoDialog(afterDemoContinueSetup = false) }, 250L)
            else -> {
                if (store.autoLocationEnabled) detectLocationAndCityAsync(silent = true)
                uiHandler.postDelayed({ showDevWelcomePopup(forcePreview = false) }, 450L)
                uiHandler.postDelayed({ checkForAppUpdateOnStartup() }, 1800L)
            }
        }
    }

    private fun showDevWelcomePopup(forcePreview: Boolean = false) {
        if (isFinishing || isDestroyed) return
        if (!forcePreview && !store.devWelcomePopupEnabled) return
        val msg = store.devWelcomePopupMessage.trim()
        val author = store.devWelcomePopupAuthor.trim()
        if (msg.isEmpty()) return

        val contentHash = "${msg.hashCode()}_${author.hashCode()}"
        if (!forcePreview && store.devWelcomePopupSeenHash == contentHash) return
        if (!forcePreview) {
            store.devWelcomePopupSeenHash = contentHash
        }

        val arW = store.isArabic
        val dlg = Dialog(this)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dlg.setCancelable(true)

        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (arW) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(24), dp(24), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#08221A"), Color.parseColor("#0B162C"))
            ).apply {
                cornerRadius = dp(26).toFloat()
                setStroke(dp(2), Color.parseColor("#D4AF37"))
            }
        }

        shell.addView(TextView(this).apply {
            text = "🕌 🤲"
            textSize = 36f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        })

        shell.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "رسالة من مطوّر التطبيق", "A Note from the Developer")
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#34D399"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        })

        val msgCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#14FFFFFF"))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.parseColor("#66D4AF37"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }

        msgCard.addView(TextView(this).apply {
            text = msg
            textSize = 16.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setLineSpacing(dp(5).toFloat(), 1.22f)
        })
        shell.addView(msgCard)

        if (author.isNotEmpty()) {
            shell.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "مع تحيات المطور: $author ✨", "With regards from Developer: $author ✨")
                textSize = 13.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F5D77A"))
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(18))
            })
        }

        shell.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "🤲 آمين يا رب العالمين — دخول للتطبيق", "🤲 Ameen — Enter App")
            textSize = 14.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#047857"), Color.parseColor("#10B981"))
            ).apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#D4AF37"))
            }
            setPadding(dp(18), dp(13), dp(18), dp(13))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { dlg.dismiss() }
        })

        dlg.setContentView(shell)
        dlg.window?.setLayout((resources.displayMetrics.widthPixels * 0.90f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT)
        dlg.show()
    }

    private var autoUpdateCheckedOnce = false

    private fun checkForAppUpdateOnStartup() {
        if (autoUpdateCheckedOnce || updateInProgress) return
        autoUpdateCheckedOnce = true
        val repo = store.updateRepo.ifBlank { UpdateManager.DEFAULT_REPO }
        if (!repo.contains("/")) return
        Thread {
            try {
                val res = UpdateManager.checkLatestReleaseDetailed(this@MainActivity, repo)
                val rel = res.release ?: return@Thread
                if (rel.versionTag.equals(store.dismissedUpdateTag, ignoreCase = true)) return@Thread
                uiHandler.post {
                    if (!isFinishing && !isDestroyed) {
                        showAutoUpdateDialog(rel)
                    }
                }
            } catch (_: Exception) { }
        }.start()
    }

    private fun showAutoUpdateDialog(rel: com.muslimtimekeeper.app.core.ReleaseInfo) {
        val ar = store.isArabic
        val curVer = UpdateManager.getCurrentVersionName(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(22), dp(20), dp(18))
            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#10B981", 24)
        }
        box.addView(TextView(this).apply {
            text = "🚀"
            textSize = 38f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(4))
        })
        box.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "يتوفر تحديث جديد للتطبيق!", "New Update Available!")
            textSize = 18.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#34D399"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        })
        box.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "الإصدار الحالي: v$curVer   ⬅   الجديد: ${rel.versionTag}", "Current: v$curVer  ->  New: ${rel.versionTag}")
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FDE68A"))
            gravity = Gravity.CENTER
            background = solidBg(if (isUiDark()) "#1E293B" else "#E2E8F0", 12, "#F59E0B")
            setPadding(dp(14), dp(6), dp(14), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        })
        box.addView(TextView(this).apply {
            text = if (ar) {
                "نزل إصدار جديد من ميقات المسلم بتحسينات ومميزات جديدة. هل تريد تثبيته الآن أم لاحقاً؟"
            } else {
                "A newer version of Miqat Al-Muslim is ready with improvements and fixes. Would you like to install it now or later?"
            }
            textSize = 13.5f
            setTextColor(textPrimary())
            gravity = Gravity.CENTER
            setLineSpacing(dp(2).toFloat(), 1.12f)
            setPadding(dp(4), 0, dp(4), dp(10))
        })

        val cleanNotes = rel.releaseNotes.trim()
        if (cleanNotes.isNotBlank()) {
            val snippet = if (cleanNotes.length > 260) cleanNotes.take(260) + "..." else cleanNotes
            box.addView(TextView(this).apply {
                text = snippet
                textSize = 12f
                setTextColor(textMuted())
                background = solidBg(if (isUiDark()) "#0F172A" else "#F1F5F9", 12, "#334155")
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(12)
                }
            })
        }

        val dlg = AlertDialog.Builder(this).setView(box).setCancelable(true).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        val installNowBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "🚀 تثبيت الآن", "🚀 Install Now")
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = gradientBg("#059669", "#10B981", 16)
            setPadding(dp(14), dp(13), dp(14), dp(13))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
            setOnClickListener {
                dlg.dismiss()
                launchApkUpdate(rel.apkDownloadUrl, rel.apkSizeBytes)
            }
        }
        val installLaterBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "⏳ التثبيت لاحقاً", "⏳ Install Later")
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textPrimary())
            gravity = Gravity.CENTER
            background = solidBg(if (isUiDark()) "#1E293B" else "#E2E8F0", 16, "#475569")
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setOnClickListener {
                store.dismissedUpdateTag = rel.versionTag
                dlg.dismiss()
                Toast.makeText(
                    this@MainActivity,
                    Strings.tr(store.appLanguage, "حسناً! يمكنك التحديث يدوياً في أي وقت من الإدارة ← التحديثات", "Got it! You can update anytime from Manage -> Updates"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        box.addView(installNowBtn)
        box.addView(installLaterBtn)
        dlg.show()
    }

    private fun vibrateDhikr(completed: Boolean) {
        try {
            val vib: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vib == null || !vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (completed) {
                    // Distinct double-pulse vibration whenever any Dhikr finishes (even target == 1)
                    vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 120L, 65L, 150L), -1))
                } else {
                    vib.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                if (completed) vib.vibrate(longArrayOf(0L, 120L, 65L, 150L), -1)
                else vib.vibrate(18L)
            }
        } catch (_: Exception) { }
    }

    private var updateInProgress = false

    private fun showLoadingSpinnerDialog(message: String): AlertDialog {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(20))
            background = solidBg(if (isUiDark()) "#0F172A" else "#FBF7EE", 18, "#38BDF8")
        }
        box.addView(ProgressBar(this).apply {
            isIndeterminate = true
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(14) }
        })
        box.addView(TextView(this).apply {
            text = message
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textPrimary())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val dlg = AlertDialog.Builder(this).setView(box).setCancelable(false).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dlg.show()
        return dlg
    }

    private fun formatUpdateEta(seconds: Long, isAr: Boolean): String {
        if (seconds <= 0L) return if (isAr) "لحظات..." else "Almost done..."
        val mins = seconds / 60L
        val secs = seconds % 60L
        return if (isAr) {
            when {
                mins >= 1L && secs > 0L -> "~$mins دقيقة و $secs ثانية"
                mins >= 1L -> "~$mins دقيقة"
                else -> "~$secs ثانية"
            }
        } else {
            when {
                mins >= 1L -> "~${mins}m ${secs}s"
                else -> "~${secs}s"
            }
        }
    }

    private fun launchApkUpdate(apkUrl: String, expectedTotalBytes: Long = -1L) {
        if (updateInProgress) return
        val ar = store.isArabic
        if (UpdateManager.needsInstallPermission(this)) {
            Toast.makeText(
                this,
                Strings.tr(store.appLanguage, "يرجى تفعيل إذن (تثبيت التطبيقات غير المعروفة) لـ ميقات المسلم ثم الضغط على تحديث مرة أخرى", "Please allow 'Install unknown apps' for Miqat Al-Muslim, then tap Update again"),
                Toast.LENGTH_LONG
            ).show()
            UpdateManager.openInstallPermissionSettings(this)
            return
        }
        updateInProgress = true
        var cancelledByUser = false

        // Build Premium Circular Percentage + MB Size + Live ETA Update Dialog
        var progressPct = 0f
        val ringView = object : View(this) {
            private val trackPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = dp(10).toFloat()
                color = Color.parseColor("#1E3A34")
            }
            private val arcPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = dp(10).toFloat()
                strokeCap = android.graphics.Paint.Cap.ROUND
                color = Color.parseColor("#10B981")
            }
            private val pctPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5D77A")
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = dp(24).toFloat()
                typeface = Typeface.DEFAULT_BOLD
            }
            private val subPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = dp(10).toFloat()
            }
            override fun onDraw(canvas: android.graphics.Canvas) {
                super.onDraw(canvas)
                val pad = dp(12).toFloat()
                val rect = android.graphics.RectF(pad, pad, width - pad, height - pad)
                canvas.drawArc(rect, 0f, 360f, false, trackPaint)
                val sweep = (progressPct.coerceIn(0f, 100f) / 100f) * 360f
                canvas.drawArc(rect, -90f, sweep, false, arcPaint)
                val cx = width / 2f
                val cy = height / 2f
                canvas.drawText("${progressPct.toInt()}%", cx, cy + dp(4), pctPaint)
                canvas.drawText(if (ar) "مكتمل" else "Done", cx, cy + dp(20), subPaint)
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(dp(124), dp(124)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(14)
            }
        }

        val titleTv = TextView(this).apply {
            text = if (ar) "🚀 جاري تنزيل التحديث الجديد" else "🚀 Downloading New Update"
            textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        }
        val fillBarTrack = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#142C26"))
                cornerRadius = dp(8).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10)).apply {
                bottomMargin = dp(12)
            }
        }
        val fillBarView = View(this).apply {
            background = gradientBg("#10B981", "#D4AF37", 8)
            layoutParams = FrameLayout.LayoutParams(dp(8), FrameLayout.LayoutParams.MATCH_PARENT)
        }
        fillBarTrack.addView(fillBarView)

        val sizeTv = TextView(this).apply {
            text = if (ar) "📦 الحجم: جاري حساب حجم التحديث..." else "📦 Size: Calculating..."
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#34D399"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(4))
        }
        val etaTv = TextView(this).apply {
            text = if (ar) "⏱️ الوقت المتبقي: جاري التقدير..." else "⏱️ Time left: Estimating..."
            textSize = 12.5f; setTextColor(Color.parseColor("#E2E8F0"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(4))
        }
        val speedTv = TextView(this).apply {
            text = if (ar) "⚡ جاري الاتصال بسيرفر التحديث..." else "⚡ Connecting to update server..."
            textSize = 11.5f; setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
        }

        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(14)
            }
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, true, "#10B981", 24)
            setPadding(dp(22), dp(20), dp(22), dp(18))
            addView(titleTv)
            addView(ringView)
            addView(fillBarTrack)
            addView(sizeTv)
            addView(etaTv)
            addView(speedTv)
            addView(actionsRow)
        }
        val dlg = AlertDialog.Builder(this).setView(box).setCancelable(false).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        actionsRow.addView(TextView(this).apply {
            text = if (ar) "🌐 تحميل بالمتصفح" else "🌐 Browser"
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
            gravity = Gravity.CENTER
            background = solidBg("#142536", 12, "#38BDF8")
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
            setOnClickListener {
                cancelledByUser = true
                updateInProgress = false
                try { dlg.dismiss() } catch (_: Exception) { }
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(apkUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                } catch (_: Exception) { }
            }
        })
        actionsRow.addView(TextView(this).apply {
            text = if (ar) "إلغاء" else "Cancel"
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FCA5A5"))
            gravity = Gravity.CENTER
            background = solidBg("#2B1418", 12, "#EF4444")
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f)
            setOnClickListener {
                cancelledByUser = true
                updateInProgress = false
                try { dlg.dismiss() } catch (_: Exception) { }
            }
        })
        dlg.show()

        Thread {
            val (ok, err) = UpdateManager.downloadAndInstallApk(
                context = this,
                apkUrl = apkUrl,
                expectedTotalBytes = expectedTotalBytes,
                cancelCheck = { cancelledByUser }
            ) { downloaded, total, speed ->
                uiHandler.post {
                    if (cancelledByUser) return@post
                    val dlMb = downloaded / (1024.0 * 1024.0)
                    val totMb = if (total > 0L) total / (1024.0 * 1024.0) else -1.0
                    val pct = if (total > 0L) ((downloaded * 100.0) / total).toFloat().coerceIn(0f, 100f)
                              else ((downloaded / (18.0 * 1024.0 * 1024.0)) * 95.0).toFloat().coerceIn(2f, 95f)
                    progressPct = pct
                    ringView.invalidate()

                    val trackW = fillBarTrack.width
                    if (trackW > 0) {
                        val lp = fillBarView.layoutParams
                        lp.width = ((trackW * (pct / 100f)).toInt()).coerceAtLeast(dp(8))
                        fillBarView.layoutParams = lp
                        fillBarView.requestLayout()
                    }

                    sizeTv.text = if (totMb > 0.0) {
                        if (ar) String.format(java.util.Locale.US, "📦 الحجم: %.1f / %.1f ميجابايت", dlMb, totMb)
                        else String.format(java.util.Locale.US, "📦 Size: %.1f / %.1f MB", dlMb, totMb)
                    } else {
                        if (ar) String.format(java.util.Locale.US, "📦 تم تنزيل: %.1f ميجابايت", dlMb)
                        else String.format(java.util.Locale.US, "📦 Downloaded: %.1f MB", dlMb)
                    }

                    if (total > 0L && speed > 0L) {
                        val remBytes = (total - downloaded).coerceAtLeast(0L)
                        val etaSec = remBytes / speed
                        etaTv.text = if (pct >= 99.5f) {
                            if (ar) "✅ اكتمل التنزيل! جاري فتح التثبيت..." else "✅ Download complete! Opening installer..."
                        } else {
                            if (ar) "⏱️ الوقت المتبقي: ${formatUpdateEta(etaSec, true)}" else "⏱️ Time left: ${formatUpdateEta(etaSec, false)}"
                        }
                    } else if (downloaded > 0L) {
                        etaTv.text = if (ar) "⏱️ جاري التنزيل السريع..." else "⏱️ Downloading..."
                    }

                    if (speed > 0L) {
                        val speedStr = if (speed >= 1024L * 1024L) {
                            String.format(java.util.Locale.US, "%.2f MB/s", speed / (1024.0 * 1024.0))
                        } else {
                            String.format(java.util.Locale.US, "%.0f KB/s", speed / 1024.0)
                        }
                        speedTv.text = if (ar) "⚡ سرعة التحميل: $speedStr" else "⚡ Speed: $speedStr"
                    }
                }
            }
            uiHandler.post {
                updateInProgress = false
                try { dlg.dismiss() } catch (_: Exception) { }
                if (!ok && !cancelledByUser) {
                    Toast.makeText(
                        this,
                        if (ar) "تعذر تحميل التحديث: ${err ?: "خطأ في الشبكة"}" else "Update failed: ${err ?: "Network error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }.start()
    }

    /**
     * Privacy Policy & Terms and Conditions Onboarding Gate (matching User Reference Image #2).
     */
    private fun showPrivacyTermsDialog() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(22), dp(28), dp(22), dp(24))
        }
        // Top decorative soft-blue shield hero
        val heroWrap = FrameLayout(this).apply {
            background = gradientBg("#EEF6FC", "#E0F2FE", 28)
            layoutParams = LinearLayout.LayoutParams(dp(168), dp(168)).apply { bottomMargin = dp(20) }
        }
        heroWrap.addView(ImageView(this).apply {
            setImageResource(R.drawable.app_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(26), dp(26), dp(26), dp(26))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        })
        root.addView(heroWrap)

        root.addView(TextView(this).apply {
            text = "الخصوصية أولاً"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(12))
        })

        val checkRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(18) }
        }
        val agreeBox = CheckBox(this).apply {
            isChecked = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) }
        }
        val termsCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        termsCol.addView(TextView(this).apply {
            text = "أوافق على الشروط والأحكام ومعالجة المعلومات على النحو المبين في سياسة الخصوصية"
            textSize = 13f
            setTextColor(Color.parseColor("#1E293B"))
        })
        val linksRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(6), 0, 0)
        }
        linksRow.addView(TextView(this).apply {
            text = "قراءة الشروط والأحكام"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0D9488"))
            setPadding(0, 0, dp(14), 0)
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("📜 الشروط والأحكام")
                    .setMessage("• تطبيق ميقات المسلم مخصص لمساعدتك على المحافظة على الصلاة، الأذكار، القرآن، وتنظيم الوقت والرقابة الأبوية.\n• جميع إعداداتك وبياناتك محفوظة محلياً على جهازك، ولا يتم مزامنة تقارير الطفل إلا بموافقة الوالد عبر كود العائلة الخاص.\n• استخدامك للتطبيق يعني موافقتك على الالتزام بالاستخدام الحسن وعدم محاولة العبث بقاعدة البيانات أو التعديل غير المصرح به.")
                    .setPositiveButton("فهمت", null).show()
            }
        })
        linksRow.addView(TextView(this).apply {
            text = "سياسة الخصوصية"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0D9488"))
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("🔒 سياسة الخصوصية")
                    .setMessage("• نحترم خصوصيتك بالكامل: لا نبيع بياناتك ولا نشاركها مع أي طرف ثالث أو شبكات إعلانية.\n• يُستخدم الموقع الجغرافي فقط لحساب مواقيت الصلاة واتجاه القبلة بدقة.\n• تُستخدم صلاحية بيانات الاستخدام فقط لحساب وقت تطبيقاتك وحجب التطبيقات وقت الصلاة أو عند تجاوز الحد اليومي.")
                    .setPositiveButton("فهمت", null).show()
            }
        })
        termsCol.addView(linksRow)
        checkRow.addView(agreeBox)
        checkRow.addView(termsCol)
        root.addView(checkRow)

        val nextBtn = Button(this).apply {
            text = "التالي"
            textSize = 15.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isAllCaps = false
            isEnabled = false
            alpha = 0.45f
            background = gradientBg("#67B7DC", "#38BDF8", 28)
            layoutParams = LinearLayout.LayoutParams(dp(210), dp(48))
        }
        agreeBox.setOnCheckedChangeListener { _, checked ->
            nextBtn.isEnabled = checked
            nextBtn.alpha = if (checked) 1f else 0.45f
            nextBtn.background = if (checked) gradientBg("#0284C7", "#0EA5E9", 28) else gradientBg("#67B7DC", "#38BDF8", 28)
        }
        root.addView(nextBtn)

        val dlg = AlertDialog.Builder(this).setView(root).setCancelable(false).create()
        nextBtn.setOnClickListener {
            store.termsAccepted = true
            dlg.dismiss()
            if (!store.onboardingDemoDone) {
                showAppDemoDialog(afterDemoContinueSetup = true)
            } else if (!store.languageChosen) {
                showLanguagePickerDialog(true)
            }
        }
        dlg.show()
    }

    /**
     * LIVE Interactive Tab-by-Tab Guided Tour (الديمو التفاعلي الحقيقي):
     * Actually switches the user through every real screen of the app (Home -> Adhkar -> Schedule -> Prayer -> Muslim AI -> Admin/Manage sub-tabs)
     * with a sleek bottom floating coach-mark bar so the user sees the real live UI above!
     */
    /**
     * Full-Screen 3-Page Jetpack Compose Onboarding Flow (Privacy & Terms -> All Languages, Location & Category -> Optional Gmail, Profile & Demo).
     * Shown on first launch before entering the app; completing it launches the detailed Interactive Demo Tour.
     */
    private fun showComposeOnboardingFlow() {
        try { activeOnboardingDialog?.dismiss() } catch (_: Exception) { }
        onboardingAvatarState.value = loadUserAvatarBitmap()
        onboardingEmailState.value = store.googleEmail
        onboardingCityState.value = store.cityName

        val dlg = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.setCancelable(false)
        dlg.window?.apply {
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            decorView.setViewTreeLifecycleOwner(this@MainActivity)
            decorView.setViewTreeSavedStateRegistryOwner(this@MainActivity)
            decorView.setViewTreeViewModelStoreOwner(this@MainActivity)
        }
        activeOnboardingDialog = dlg

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@MainActivity)
            setViewTreeSavedStateRegistryOwner(this@MainActivity)
            setViewTreeViewModelStoreOwner(this@MainActivity)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                MiqatTheme(
                    darkTheme = false,
                    isRtl = Strings.isRtl(store.appLanguage)
                ) {
                    com.muslimtimekeeper.app.ui.compose.screens.OnboardingComposeScreen(
                        store = store,
                        avatarBitmap = onboardingAvatarState.value,
                        googleEmail = onboardingEmailState.value,
                        cityLabel = onboardingCityState.value,
                        onLanguageSelected = { _ ->
                            invalidateTabCache()
                        },
                        onDetectLocation = {
                            store.autoLocationEnabled = true
                            detectLocationAndCityAsync(silent = false)
                            uiHandler.postDelayed({
                                onboardingCityState.value = store.cityName
                            }, 2000L)
                        },
                        onPickPhoto = {
                            avatarPickerLauncher.launch("image/*")
                        },
                        onGoogleSignIn = {
                            launchGoogleAccountSignIn()
                        },
                        onFinishOnboarding = { startDemoNow ->
                            store.termsAccepted = true
                            store.languageChosen = true
                            store.onboardingCompleted = true
                            invalidateTabCache()
                            try { dlg.dismiss() } catch (_: Exception) { }
                            activeOnboardingDialog = null
                            buildShell()
                            renderTab(0)
                            if (startDemoNow) {
                                uiHandler.postDelayed({
                                    showAppDemoDialog(afterDemoContinueSetup = false)
                                }, 260L)
                            }
                        }
                    )
                }
            }
        }
        dlg.setContentView(composeView)
        dlg.show()
    }

    /**
     * Comprehensive 16-Step LIVE Interactive Feature-by-Feature Guided Tour (الديمو التعليمي التفصيلي):
     * Walks the user through every screen, sub-tab, and feature in Miqat Al-Muslim with a sleek
     * Miqat Emerald & Gold bottom coach-mark card and an always-visible Skip button.
     */
    private fun showAppDemoDialog(afterDemoContinueSetup: Boolean = false) {
        val ar = store.isArabic
        data class TourStep(
            val tabIdx: Int,
            val subTab: Int,
            val adhkarCat: Int,
            val icon: String,
            val title: String,
            val body: String
        )
        val defaultPinNoteAr = if (store.isUsingDefaultPin()) {
            "رمز ولي الأمر الافتراضي لأول مرة هو (1234) لحماية إعدادات القفل والتطبيقات — يمكنك تغييره فوراً من الإعدادات أو تفعيل القفل الصوتي."
        } else {
            "رمز ولي الأمر المخصص الخاص بك مفعّل لحماية إعدادات القفل والتطبيقات، مع دعم فتح الخزنة بالكلمة الصوتية السرية."
        }
        val defaultPinNoteEn = if (store.isUsingDefaultPin()) {
            "Default first-time Parent PIN is 1234 to protect lock & app settings — change it anytime in Settings or enable Voice Unlock."
        } else {
            "Your custom Parent PIN is active to protect lock & app controls, with optional secret Voice Passphrase unlock."
        }

        val steps = listOf(
            TourStep(
                0, -1, -1, "🏠",
                Strings.tr(store.appLanguage, "1. الواجهة الرئيسية وبطاقة الترحيب", "1. Home Dashboard & Greeting Card"),
                Strings.tr(store.appLanguage, "تعرض بطاقة الترحيب الإسلامية اسمك الكامل مع التاريخ الهجري والميلادي وموقعك الحالي، وتحتها عداد الصلاة القادمة الذهبي بالثواني لتعرف المتبقي على الأذان بنظرة واحدة.", "Displays your full name, Hijri & Gregorian dates, current city, and the golden live countdown ring to the next prayer.")
            ),
            TourStep(
                0, -1, -1, "🏅",
                Strings.tr(store.appLanguage, "2. بطاقة الإنجازات والوصول السريع والتقارير", "2. Achievements, Quick Actions & Reports"),
                Strings.tr(store.appLanguage, "في الرئيسية تجد نقاط طاعتك ومستواك (من 1 إلى 10) وعدد تسبيحات اليوم، مع أزرار الوصول السريع للمصحف والسبحة والقبلة والجدول، وتقارير الإنجاز اليومي والأسبوعي.", "Track your obedience points, rank level (1–10), daily Tasbeeh count, quick shortcuts, and daily/weekly progress reports.")
            ),
            TourStep(
                1, 0, -1, "📖",
                Strings.tr(store.appLanguage, "3. المصحف الشريف (مصحف المدينة المنورة)", "3. Holy Quran (Madinah Mushaf)"),
                Strings.tr(store.appLanguage, "اقرأ القرآن الكريم كاملاً بالرسم العثماني الأصلي مع الوضع الليلي والنهاري، والتفسير الميسر لكل آية، والبحث الفوري في السور والآيات، وحفظ آخر صفحة وصلت إليها تلقائياً.", "Read the complete Holy Quran in authentic Uthmanic script with Day/Night mode, easy Tafsir, instant search, and auto-bookmarking.")
            ),
            TourStep(
                1, 1, -1, "🧠",
                Strings.tr(store.appLanguage, "4. الحفظ والتسميع الصوتي والختمة اليومية", "4. Memorization, Voice Recitation & Khatmah"),
                Strings.tr(store.appLanguage, "حدد السورة والآيات (من / إلى) ثم أخفِ نص الآيات لاختبار حفظك، أو سمّع بصوتك عبر الميكروفون مع تصحيح ذكي، وتابع ورد الختمة اليومي خطوة بخطوة.", "Select any Surah & verse range, hide verse text to test memory, recite aloud via microphone, and track your daily Khatmah.")
            ),
            TourStep(
                2, -1, -1, "📿",
                Strings.tr(store.appLanguage, "5. الأذكار اليومية الشاملة والأدعية", "5. Daily Adhkar & Supplications Hub"),
                Strings.tr(store.appLanguage, "يضم أذكار الصباح والمساء والنوم والاستيقاظ وبعد الصلاة والسفر، مع عداد تفاعلي لكل ذكر يهتز برفق عند الإتمام ويحفظ تقدمك اليومي تلقائياً.", "Includes Morning, Evening, Sleep, Wake-up, Post-Prayer, and Travel Adhkar with gentle haptic counters and automatic progress saving.")
            ),
            TourStep(
                2, -1, 9, "⭕",
                Strings.tr(store.appLanguage, "6. السبحة الإلكترونية الدائرية الحرة", "6. Circular Water-Ripple Tasbeeh"),
                Strings.tr(store.appLanguage, "سبحة إلكترونية سلسة بموجات مائية دائرية وصوت نقر لطيف، تدعم اختيار صيغ التسبيح وأهداف (33 / 99 / مفتوح) مع احتساب إجمالي تسبيحاتك اليومية والكلية.", "Smooth circular Tasbeeh with water-ripple feedback, subtle click sound, selectable phrases, and 33/99/unlimited targets.")
            ),
            TourStep(
                2, -1, -1, "📚",
                Strings.tr(store.appLanguage, "7. مكتبة الحديث الشريف وحدث في مثل هذا اليوم", "7. Hadith Library & Islamic History"),
                Strings.tr(store.appLanguage, "تصفح صحيح البخاري (97 كتاباً) وصحيح مسلم (57 كتاباً) بأسماء الكتب الأصلية، واكتشف أبرز أحداث التاريخ الإسلامي في قسم «حدث في مثل هذا اليوم».", "Browse Sahih al-Bukhari (97 books) and Sahih Muslim (57 books) plus daily Islamic history highlights.")
            ),
            TourStep(
                3, -1, -1, "📅",
                Strings.tr(store.appLanguage, "8. الجدول اليومي ومقياس الإنجاز الأسبوعي", "8. Daily Schedule & 7-Day Progress Chart"),
                Strings.tr(store.appLanguage, "نظّم مهامك اليومية لأي يوم في الأسبوع مع تنبيه قبل الموعد (5 إلى 60 دقيقة)، وتابع صلواتك الخمس وورد الصلاة على النبي مع رسم بياني لإنجاز آخر 7 أيام.", "Plan daily tasks with 5–60 min pre-reminders, check off prayers, and monitor your 7-day completion column chart.")
            ),
            TourStep(
                4, -1, -1, "🕌",
                Strings.tr(store.appLanguage, "9. سماء المسجد المتحركة وبطاقات المواقيت", "9. Live Mosque Sky & Prayer Cards"),
                Strings.tr(store.appLanguage, "استمتع بسماء مسجد متحركة تتغير ألوانها والشمس والقمر والسحب والحمام حسب وقت كل صلاة؛ واضغط على أي صلاة من البطاقات الخمس لمعاينة سمائها وموعدها.", "Dynamic animated mosque sky that shifts with each prayer time; tap any of the 5 vertical prayer cards to preview its sky and countdown.")
            ),
            TourStep(
                4, -1, -1, "📞",
                Strings.tr(store.appLanguage, "10. ميزة «قائمة الفجر» لإيقاظ الأصدقاء", "10. Fajr Wake-Up Auto-Call List"),
                Strings.tr(store.appLanguage, "في تبويب الصلاة، أضف أرقام أصدقائك في «قائمة الفجر» وفعّلها ليقوم التطبيق تلقائياً بالاتصال بهم فور أذان الفجر لإيقاظهم للصلاة.", "Inside the Prayer tab, add friends to the Fajr Wake-Up List so the app automatically calls them when Fajr Adhan arrives.")
            ),
            TourStep(
                4, -1, -1, "🧭",
                Strings.tr(store.appLanguage, "11. بوصلة القبلة والتقويم الهجري والصامت للمسجد", "11. Qibla Compass, Hijri Calendar & Auto-Silent"),
                Strings.tr(store.appLanguage, "حدد اتجاه القبلة بدقة عالية عبر GPS، وتصفح التقويم الهجري، وفعّل الوضع الصامت التلقائي في المسجد وقفل الصلاة وأذكار ما بعد الصلاة.", "Find exact Qibla direction via GPS, view the Hijri calendar, and enable Mosque Auto-Silent, Prayer Lock, and Post-Prayer Adhkar.")
            ),
            TourStep(
                6, -1, -1, "✨",
                Strings.tr(store.appLanguage, "12. المساعد الشرعي الذكي «مسلم AI»", "12. Muslim AI — Multi-Chat Assistant"),
                Strings.tr(store.appLanguage, "اسأل في الدين والعبادات والأذكار والآداب الإسلامية؛ يدعم محادثات متعددة من القائمة الجانبية (☰) مع تثبيت المحادثات وحفظها والبحث فيها.", "Ask Islamic questions anytime with full multi-conversation drawer support (☰), pinning, and persistent history.")
            ),
            TourStep(
                5, 0, -1, "🎮",
                Strings.tr(store.appLanguage, "13. التحكم بالتطبيقات والحد اليومي", "13. App Limits & Focus Blocking"),
                Strings.tr(store.appLanguage, "راقب وقت استخدام كل تطبيق على الهاتف وحدد له حداً يومياً بالدقائق، أو فعّل قفل التطبيقات المشتتة تلقائياً وقت الصلاة لحماية تركيزك ووقتك.", "Monitor app screen time, set daily minute limits per app, and automatically block distracting apps during prayer.")
            ),
            TourStep(
                5, 1, -1, "👨‍👩‍👦",
                Strings.tr(store.appLanguage, "14. الرقابة العائلية (QR Code) وباقة الإنترنت", "14. Family QR Pairing & Data Quota"),
                Strings.tr(store.appLanguage, "اربط هاتف الابن بمسح رمز الـ QR العائلي لمتابعة التطبيقات والإنترنت عن بُعد، وراقب استهلاك الواي فاي وبيانات الهاتف لكل تطبيق بدقة.", "Pair a child's device via Family QR Code for remote parental care, and monitor Wi-Fi & mobile data usage per app.")
            ),
            TourStep(
                5, 2, -1, "🎙️",
                Strings.tr(store.appLanguage, "15. الملف الشخصي وأصوات الأذان والإقامة", "15. Profile & Custom Adhan/Iqama Voices"),
                Strings.tr(store.appLanguage, "من تبويب الإعدادات يمكنك تعديل اسمك وصورتك وعمرك في أي وقت، وتغيير صوت شيخ الأذان وصوت الإقامة من قائمة المؤذنين أو من ملفات هاتفك مع المعاينة الفورية.", "Edit your name, photo, and age anytime in Settings, and choose custom Adhan & Iqama reciters or pick local audio files from your phone.")
            ),
            TourStep(
                5, 2, -1, "🔐",
                Strings.tr(store.appLanguage, "16. الأمان والإنترنت الآمن والتحديث التلقائي", "16. Safety, Safe DNS & Auto-Updates"),
                Strings.tr(store.appLanguage, "$defaultPinNoteAr كما يمكنك تفعيل فلتر الإنترنت الآمن (Safe DNS) وتصدير نسخة احتياطية .mtk وتحديث التطبيق تلقائياً.", "$defaultPinNoteEn Also enable Safe DNS filtering, .mtk backups, and one-tap in-app OTA updates.")
            )
        )

        var step = 0
        val isDark = isUiDark()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(15), dp(18), dp(15))
            layoutDirection = if (Strings.isRtl(store.appLanguage)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (isDark) "#F5071C16" else "#FAF8FBF9"))
                cornerRadius = dp(24).toFloat()
                setStroke(dp(2), Color.parseColor("#D4AF37"))
            }
        }
        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val iconTv = TextView(this).apply { textSize = 26f; setPadding(0, 0, dp(10), 0) }
        val headCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        val badgeTv = TextView(this).apply {
            textSize = 11.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (isDark) "#F5D77A" else "#B45309"))
        }
        val titleTv = TextView(this).apply {
            textSize = 15.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(if (isDark) Color.WHITE else Color.parseColor("#06382B"))
        }
        headCol.addView(badgeTv); headCol.addView(titleTv)
        val topSkipTv = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "تخطي ✕", "Skip ✕")
            textSize = 12f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (isDark) "#CBE3DA" else "#475569"))
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        topRow.addView(iconTv); topRow.addView(headCol); topRow.addView(topSkipTv)
        card.addView(topRow)

        val progBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = steps.size
            progress = 1
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)).apply {
                topMargin = dp(8); bottomMargin = dp(6)
            }
        }
        card.addView(progBar)

        val bodyTv = TextView(this).apply {
            textSize = 13.5f
            setLineSpacing(dp(3).toFloat(), 1.0f)
            setTextColor(if (isDark) Color.parseColor("#E2F2EC") else Color.parseColor("#273A34"))
            setPadding(0, dp(4), 0, dp(14))
        }
        card.addView(bodyTv)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val prevBtn = Button(this).apply {
            text = Strings.tr(store.appLanguage, "السابق", "Prev")
            textSize = 12.5f; isAllCaps = false; setTypeface(null, Typeface.BOLD)
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14)
            setTextColor(Color.parseColor(btnNeutralFg()))
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 0.85f).apply { marginEnd = dp(6) }
        }
        val skipBtn = Button(this).apply {
            text = Strings.tr(store.appLanguage, "تخطي الجولة", "Skip Tour")
            textSize = 12.5f; isAllCaps = false; setTypeface(null, Typeface.BOLD)
            background = gradientBg("#475569", "#334155", 14)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 0.95f).apply { marginEnd = dp(6) }
        }
        val nextStepBtn = Button(this).apply {
            textSize = 13f; setTypeface(null, Typeface.BOLD); isAllCaps = false; setTextColor(Color.WHITE)
            background = gradientBg("#064E3B", "#10B981", 14)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1.35f)
        }
        btnRow.addView(prevBtn); btnRow.addView(skipBtn); btnRow.addView(nextStepBtn)
        card.addView(btnRow)

        val wrap = FrameLayout(this).apply {
            setPadding(dp(10), 0, dp(10), dp(14))
            addView(card)
        }

        val dlg = Dialog(this)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.setContentView(wrap)
        dlg.setCancelable(true)
        dlg.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
            setGravity(Gravity.BOTTOM)
            setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT)
        }

        fun bindLiveStep() {
            val st = steps[step]
            permissionsGateSkipped = true
            if (st.tabIdx == 1 && st.subTab >= 0) quranSubTab = st.subTab
            if (st.tabIdx == 2) {
                if (st.adhkarCat >= 0) {
                    adhkarCategory = st.adhkarCat
                    adhkarMenuOpen = false
                } else {
                    adhkarMenuOpen = true
                }
            }
            if (st.tabIdx == 5 && st.subTab >= 0) manageSubTab = st.subTab
            renderTab(st.tabIdx)

            iconTv.text = st.icon
            progBar.progress = step + 1
            badgeTv.text = Strings.tr(store.appLanguage, "الديمو التعليمي التفصيلي • ${step + 1} من ${steps.size}", "Detailed Interactive Tour • ${step + 1} of ${steps.size}")
            titleTv.text = st.title
            bodyTv.text = st.body
            prevBtn.visibility = if (step > 0) View.VISIBLE else View.GONE
            nextStepBtn.text = if (step == steps.lastIndex) (Strings.tr(store.appLanguage, "ابدأ الاستخدام 🚀", "Start Now 🚀")) else (Strings.tr(store.appLanguage, "الميزة التالية ←", "Next Feature →"))
        }

        fun finishTour() {
            store.onboardingDemoDone = true
            dlg.dismiss()
            adhkarMenuOpen = true
            renderTab(0)
            if (afterDemoContinueSetup) {
                if (!store.languageChosen) showLanguagePickerDialog(true)
                else if (store.autoLocationEnabled) detectLocationAndCityAsync(silent = true)
            }
        }

        prevBtn.setOnClickListener { if (step > 0) { step--; bindLiveStep() } }
        skipBtn.setOnClickListener { finishTour() }
        topSkipTv.setOnClickListener { finishTour() }
        nextStepBtn.setOnClickListener {
            if (step < steps.lastIndex) { step++; bindLiveStep() } else finishTour()
        }
        dlg.show()
        bindLiveStep()
    }

    private fun autoCheckUpdateOnStart() {
        if (autoUpdateCheckedOnce) return
        autoUpdateCheckedOnce = true
        val repo = store.updateRepo.ifBlank { "Anas-crack/Mekat-Al-Muslim" }
        Thread {
            val res = UpdateManager.checkLatestReleaseDetailed(this, repo)
            val rel = res.release ?: return@Thread
            uiHandler.post {
                if (isFinishing || isDestroyed) return@post
                val ar = store.isArabic
                AlertDialog.Builder(this)
                    .setTitle(Strings.tr(store.appLanguage, "🚀 تحديث جديد متاح (${rel.versionTag})", "🚀 New Update Available (${rel.versionTag})"))
                    .setMessage(
                        Strings.tr(store.appLanguage, "يتوفر إصدار أحدث من ميقات المسلم (${rel.versionTag}).\nهل تريد تحميله وتثبيته الآن؟", "A newer version (${rel.versionTag}) is available.\nDownload and install now?")
                    )
                    .setPositiveButton(Strings.tr(store.appLanguage, "تحديث الآن", "Update Now")) { _, _ ->
                        launchApkUpdate(rel.apkDownloadUrl, rel.apkSizeBytes)
                    }
                    .setNegativeButton(Strings.tr(store.appLanguage, "لاحقاً", "Later"), null)
                    .show()
            }
        }.start()
    }

    private fun promptUserName() {
        val ar = store.isArabic
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(20), dp(22), dp(18))
            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#38BDF8", 26)
        }
        box.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "👤 ملفك الشخصي في ميقات المسلم", "👤 Your Profile")
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(12))
        })
        val avPreview = makeSenderAvatarView(true, 68).apply {
            layoutParams = LinearLayout.LayoutParams(dp(68), dp(68)).apply { bottomMargin = dp(8) }
        }
        box.addView(avPreview)
        val pickPhotoBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "📷 اختيار صورة شخصية من المعرض", "📷 Choose Profile Photo")
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradientBg("#0284C7", "#0EA5E9", 14)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        box.addView(pickPhotoBtn)

        val input = EditText(this).apply {
            setText(store.userName)
            hint = Strings.tr(store.appLanguage, "اكتب اسمك (مثال: أنس)", "Enter your name (e.g. Anas)")
            setTextColor(textPrimary()); setHintTextColor(textMuted())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        box.addView(input)

        val dlg = AlertDialog.Builder(this).setView(box).setCancelable(true).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        pickPhotoBtn.setOnClickListener {
            dlg.dismiss()
            avatarPickerLauncher.launch("image/*")
        }

        val saveBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "💾 حفظ الاسم والصورة", "💾 Save Profile")
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradientBg("#059669", "#10B981", 16)
            setPadding(dp(16), dp(11), dp(16), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setOnClickListener {
                store.userName = input.text.toString().trim().ifEmpty { Strings.tr(store.appLanguage, "أنس", "Anas") }
                dlg.dismiss()
                if (store.userRole.isBlank()) {
                    promptAgeAndRole()
                } else {
                    buildShell()
                    renderTab(currentTab)
                }
            }
        }
        box.addView(saveBtn)
        dlg.show()
    }

    private fun s(key: String): String = Strings.get(store.appLanguage, key)
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun cardBg(borderHex: String? = null): GradientDrawable = GradientDrawable().apply {
        setColor(bgCard())
        cornerRadius = dp(20).toFloat()
        setStroke(dp(1), if (borderHex != null) Color.parseColor(borderHex) else borderCol())
    }

    private fun makeMiqatDialogCard(borderHex: String = "#D4AF37"): LinearLayout {
        val isDark = isUiDark()
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(18))
            layoutDirection = if (Strings.isRtl(store.appLanguage)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (isDark) "#071C16" else "#F8FBF9"))
                cornerRadius = dp(24).toFloat()
                setStroke(dp(2), Color.parseColor(borderHex))
            }
        }
    }

    private fun showMiqatDialog(
        title: String,
        message: String,
        positiveText: String,
        negativeText: String? = null,
        accentHex: String = "#D4AF37",
        onPositive: () -> Unit
    ) {
        val isDark = isUiDark()
        val box = makeMiqatDialogCard(accentHex)
        box.addView(TextView(this).apply {
            text = title
            textSize = 17f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (isDark) "#F5D77A" else "#064E3B"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        })
        box.addView(TextView(this).apply {
            text = message
            textSize = 14f; setTextColor(textPrimary())
            gravity = Gravity.CENTER
            setLineSpacing(dp(3).toFloat(), 1.05f)
            setPadding(0, 0, 0, dp(18))
        })
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
        }
        val dlg = AlertDialog.Builder(this).setView(box).setCancelable(true).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        val bPos = TextView(this).apply {
            text = positiveText; gravity = Gravity.CENTER; textSize = 13.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = gradientBg("#064E3B", "#10B981", 14)
            setPadding(dp(16), dp(11), dp(16), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (negativeText != null) marginEnd = dp(6)
            }
            setOnClickListener { dlg.dismiss(); onPositive() }
        }
        btnRow.addView(bPos)
        if (negativeText != null) {
            val bNeg = TextView(this).apply {
                text = negativeText; gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD)
                setTextColor(textPrimary())
                background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14)
                setPadding(dp(14), dp(11), dp(14), dp(11))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) }
                setOnClickListener { dlg.dismiss() }
            }
            btnRow.addView(bNeg)
        }
        box.addView(btnRow)
        dlg.show()
    }

    private fun showCurvedNeonDialog(
        title: String,
        message: String,
        neonHex: String = "#D4AF37",
        positiveText: String,
        negativeText: String? = null,
        onPositive: () -> Unit
    ) {
        showMiqatDialog(
            title = title,
            message = message,
            positiveText = positiveText,
            negativeText = negativeText,
            accentHex = "#D4AF37",
            onPositive = onPositive
        )
    }

    private fun playPrayerPreviewAudio(isIqama: Boolean) {
        try {
            testPlayer?.stop(); testPlayer?.release()
            testPlayer = com.muslimtimekeeper.app.core.PrayerAudioManager.prepareMediaPlayer(
                this, store, isIqama = isIqama, usage = android.media.AudioAttributes.USAGE_MEDIA
            )
            testPlayer?.setOnCompletionListener { prayerWaveView?.isPlayingWave = false }
            testPlayer?.start()
            prayerWaveView?.isPlayingWave = true
        } catch (_: Exception) { }
    }

    private fun openAudioReciterPickerDialog(isIqama: Boolean) {
        val ar = store.isArabic
        val isDark = isUiDark()
        val presets = if (isIqama) com.muslimtimekeeper.app.core.PrayerAudioManager.iqamaPresets
                      else com.muslimtimekeeper.app.core.PrayerAudioManager.adhanPresets
        val currentMode = if (isIqama) store.iqamaAudioMode else store.adhanAudioMode

        val box = makeMiqatDialogCard("#D4AF37")
        box.addView(TextView(this).apply {
            text = if (isIqama) {
                if (ar) "📢 اختيار صوت شيخ الإقامة" else "📢 Select Iqama Voice"
            } else {
                if (ar) "🕌 اختيار صوت شيخ الأذان" else "🕌 Select Adhan Muezzin"
            }
            textSize = 17f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (isDark) "#F5D77A" else "#064E3B"))
            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(10))
        })

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val dlg = AlertDialog.Builder(this).setView(box).setCancelable(true).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        for (preset in presets) {
            val isSel = (currentMode == preset.id)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(
                        if (isSel) (if (isDark) "#0E3B2E" else "#DCFCE7")
                        else (if (isDark) "#0E251F" else "#FBF7EE")
                    ))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(if (isSel) 2 else 1), Color.parseColor(if (isSel) "#D4AF37" else "#1E4B3E"))
                }
                setPadding(dp(14), dp(11), dp(14), dp(11))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                }
                setOnClickListener {
                    if (preset.url == null) {
                        if (isIqama) store.iqamaAudioMode = "default" else store.adhanAudioMode = "default"
                        Toast.makeText(this@MainActivity, if (ar) "✅ تم اختيار الصوت الافتراضي المدمج" else "✅ Default audio selected", Toast.LENGTH_SHORT).show()
                        dlg.dismiss()
                        renderTab(currentTab)
                    } else {
                        val spinner = showLoadingSpinnerDialog(if (ar) "جاري تحميل وحفظ الصوت محلياً..." else "Downloading audio for offline use...")
                        Thread {
                            val ok = com.muslimtimekeeper.app.core.PrayerAudioManager.downloadPresetSync(this@MainActivity, preset)
                            uiHandler.post {
                                try { spinner.dismiss() } catch (_: Exception) { }
                                if (ok) {
                                    if (isIqama) store.iqamaAudioMode = preset.id else store.adhanAudioMode = preset.id
                                    Toast.makeText(this@MainActivity, if (ar) "✅ تم حفظ الصوت بنجاح وسيعمل بدون إنترنت!" else "✅ Voice saved for offline use!", Toast.LENGTH_SHORT).show()
                                    dlg.dismiss()
                                    renderTab(currentTab)
                                } else {
                                    Toast.makeText(this@MainActivity, if (ar) "⚠️ تعذر التحميل حالياً — تحقق من الإنترنت أو اختر ملفاً من هاتفك" else "⚠️ Download failed — check internet or pick a local file", Toast.LENGTH_LONG).show()
                                }
                            }
                        }.start()
                    }
                }
            }
            row.addView(TextView(this).apply {
                text = (if (isSel) "✅ " else "🎙️ ") + (if (ar) preset.titleAr else preset.titleEn)
                textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            })
            row.addView(TextView(this).apply {
                text = if (ar) preset.subtitleAr else preset.subtitleEn
                textSize = 11.5f; setTextColor(textMuted())
            })
            listCol.addView(row)
        }
        scroll.addView(listCol)
        box.addView(scroll)

        // Pick audio from phone storage button
        box.addView(TextView(this).apply {
            text = if (ar) "📂 اختيار ملف صوتي من ذاكرة الهاتف" else "📂 Pick Audio File From Phone"
            gravity = Gravity.CENTER; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#B45309", "#D4AF37", 14)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
            setOnClickListener {
                dlg.dismiss()
                if (isIqama) iqamaAudioPickerLauncher.launch("audio/*") else adhanAudioPickerLauncher.launch("audio/*")
            }
        })

        // Close button
        box.addView(TextView(this).apply {
            text = if (ar) "إغلاق" else "Close"
            gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            setOnClickListener { dlg.dismiss() }
        })
        dlg.show()
    }

    private fun openAddFajrContactDialog() {
        val ar = store.isArabic
        val isDark = isUiDark()
        val box = makeMiqatDialogCard("#D4AF37")
        box.addView(TextView(this).apply {
            text = if (ar) "📞 إضافة صديق إلى قائمة الفجر" else "📞 Add Friend to Fajr Wake-Up List"
            textSize = 16.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (isDark) "#F5D77A" else "#064E3B"))
            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(12))
        })
        val pickContactInsideDlgBtn = TextView(this).apply {
            text = if (ar) "📇 اختيار مباشرة من جهات الاتصال" else "📇 Pick Directly from Contacts"
            gravity = Gravity.CENTER; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0F766E", "#10B981", 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        box.addView(pickContactInsideDlgBtn)

        val nameIn = EditText(this).apply {
            hint = if (ar) "اسم الصديق (مثلاً: أحمد)" else "Friend's Name"
            setTextColor(textPrimary()); setHintTextColor(textMuted())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val phoneIn = EditText(this).apply {
            hint = if (ar) "رقم الهاتف (مثلاً: 010xxxxxxxx)" else "Phone Number"
            inputType = InputType.TYPE_CLASS_PHONE
            setTextColor(textPrimary()); setHintTextColor(textMuted())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        box.addView(nameIn)
        box.addView(phoneIn)

        val dlg = AlertDialog.Builder(this).setView(box).setCancelable(true).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        pickContactInsideDlgBtn.setOnClickListener { dlg.dismiss(); launchFajrContactPicker() }

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnRow.addView(TextView(this).apply {
            text = if (ar) "💾 إضافة للقائمة" else "💾 Add to List"
            gravity = Gravity.CENTER; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#064E3B", "#10B981", 14)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
            setOnClickListener {
                val nm = nameIn.text.toString().trim()
                val ph = phoneIn.text.toString().trim()
                if (ph.length < 5) {
                    Toast.makeText(this@MainActivity, if (ar) "⚠️ يرجى إدخال رقم هاتف صحيح" else "⚠️ Enter a valid phone number", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val list = store.getFajrCallContacts()
                list.add(
                    com.muslimtimekeeper.app.core.FajrCallContact(
                        id = "fc_${System.currentTimeMillis()}",
                        name = nm.ifBlank { ph },
                        phone = ph,
                        enabled = true
                    )
                )
                store.saveFajrCallContacts(list)
                Toast.makeText(this@MainActivity, if (ar) "✅ تمت إضافة الصديق لقائمة الفجر!" else "✅ Added to Fajr list!", Toast.LENGTH_SHORT).show()
                dlg.dismiss()
                renderTab(4)
            }
        })
        btnRow.addView(TextView(this).apply {
            text = if (ar) "إلغاء" else "Cancel"
            gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) }
            setOnClickListener { dlg.dismiss() }
        })
        box.addView(btnRow)
        dlg.show()
    }

    private fun activateFourHourPrayerBan(prayerLabel: String) {
        if (store.isParentRole) return
        val banMs = 4L * 60L * 60L * 1000L
        store.prayerBanUntilMs = System.currentTimeMillis() + banMs
        val reason = if (store.isArabic)
            "⛔ تم تفعيل تبنيد الهاتف لمدة 4 ساعات بسبب التقصير في صلاة $prayerLabel.\nاستغفر الله واقضِ صلاتك وحافظ على مواقيتك."
        else
            "⛔ 4-Hour Phone Ban activated due to missed $prayerLabel prayer."
        try {
            startActivity(Intent(this, LockOverlayActivity::class.java).apply {
                putExtra("LOCK_MODE", "PRAYER_BAN")
                putExtra("LOCK_REASON", reason)
                putExtra("DURATION_MS", banMs)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
        } catch (_: Exception) { }
    }

    private fun solidBg(bgHex: String, radiusDp: Int = 14, strokeHex: String? = null): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = dp(radiusDp).toFloat()
            setColor(Color.parseColor(bgHex))
            if (!strokeHex.isNullOrBlank()) setStroke(dp(1), Color.parseColor(strokeHex))
        }
    }

    private fun gradientBg(c1: String, c2: String, radius: Int = 20): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
    ).apply { cornerRadius = dp(radius).toFloat() }

    private fun requireParentPin(onSuccess: () -> Unit) {
        requireParentPinWithCancel(onCancel = null, forcePin = false, onSuccess = onSuccess)
    }

    private fun requireParentPin(forcePin: Boolean, onSuccess: () -> Unit) {
        requireParentPinWithCancel(onCancel = null, forcePin = forcePin, onSuccess = onSuccess)
    }

    private fun requireParentPinWithCancel(onCancel: (() -> Unit)?, forcePin: Boolean = false, onSuccess: () -> Unit) {
        if (parentUnlocked || (!forcePin && store.isParentRole)) { onSuccess(); return }
        ParentVaultDialog.show(
            context = this,
            store = store,
            titleText = s("auth_title"),
            subtitleText = s("auth_msg"),
            onVoiceRequest = { cb -> launchVoiceInput(cb) },
            onCancel = onCancel,
            onUnlocked = {
                parentUnlocked = true
                updateLockChip()
                onSuccess()
            }
        )
    }

    private fun bindProtectedSwitch(sw: Switch, getVal: () -> Boolean, applyVal: (Boolean) -> Unit) {
        var ignoreChange = false
        sw.isChecked = getVal()
        sw.setOnCheckedChangeListener { _, want ->
            if (ignoreChange) return@setOnCheckedChangeListener
            val current = getVal()
            if (want == current) return@setOnCheckedChangeListener
            if (parentUnlocked || store.isParentRole) {
                applyVal(want)
                val saved = getVal()
                if (sw.isChecked != saved) {
                    ignoreChange = true
                    sw.isChecked = saved
                    ignoreChange = false
                }
                return@setOnCheckedChangeListener
            }
            ignoreChange = true
            sw.isChecked = current
            ignoreChange = false
            requireParentPinWithCancel(
                onCancel = {
                    ignoreChange = true
                    sw.isChecked = getVal()
                    ignoreChange = false
                },
                onSuccess = {
                    applyVal(want)
                    ignoreChange = true
                    sw.isChecked = getVal()
                    ignoreChange = false
                }
            )
        }
    }

    private fun updateLockChip() {
        lockStatusChip.text = if (parentUnlocked) s("unlocked") else s("locked")
        lockStatusChip.background = if (parentUnlocked) gradientBg("#059669", "#10B981", 12) else gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
        lockStatusChip.setTextColor(if (parentUnlocked) Color.WHITE else Color.parseColor(btnNeutralFg()))
    }

    private fun showLanguagePickerDialog(isFirstLaunch: Boolean) {
        GlobeLanguageDialog.show(this, store, isFirstLaunch) { code ->
            store.appLanguage = code
            store.languageChosen = true
            buildShell()
            renderTab(currentTab)
            if (isFirstLaunch) {
                val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (!hasFine) {
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                        2027
                    )
                }
                detectLocationAndCityAsync(silent = true)
                if (store.userName.isBlank()) promptUserName()
            }
        }
    }

    private var autoLocationListener: android.location.LocationListener? = null

    private fun resolveOfflineNearestPlace(lat: Double, lon: Double, isAr: Boolean): String {
        val places = listOf(
            Triple(30.5228, 31.3484, if (isAr) "منيا القمح، الشرقية" else "Minya Al-Qamh, Egypt"),
            Triple(30.5877, 31.5020, if (isAr) "الزقازيق، الشرقية" else "Zagazig, Egypt"),
            Triple(30.4204, 31.5622, if (isAr) "بلبيس، الشرقية" else "Bilbeis, Egypt"),
            Triple(30.4660, 31.1848, if (isAr) "بنها، القليوبية" else "Benha, Egypt"),
            Triple(30.0444, 31.2357, if (isAr) "القاهرة، مصر" else "Cairo, Egypt"),
            Triple(30.0131, 31.2089, if (isAr) "الجيزة، مصر" else "Giza, Egypt"),
            Triple(31.2001, 29.9187, if (isAr) "الإسكندرية، مصر" else "Alexandria, Egypt"),
            Triple(31.0409, 31.3785, if (isAr) "المنصورة، الدقهلية" else "Mansoura, Egypt"),
            Triple(30.7865, 31.0004, if (isAr) "طنطا، الغربية" else "Tanta, Egypt"),
            Triple(30.5503, 31.0106, if (isAr) "شبين الكوم، المنوفية" else "Shibin El Kom, Egypt"),
            Triple(30.5965, 32.2715, if (isAr) "الإسماعيلية، مصر" else "Ismailia, Egypt"),
            Triple(29.9668, 32.5498, if (isAr) "السويس، مصر" else "Suez, Egypt"),
            Triple(31.2653, 32.3019, if (isAr) "بورسعيد، مصر" else "Port Said, Egypt"),
            Triple(27.1809, 31.1837, if (isAr) "أسيوط، مصر" else "Assiut, Egypt"),
            Triple(26.5569, 31.6948, if (isAr) "سوهاج، مصر" else "Sohag, Egypt"),
            Triple(25.6872, 32.6396, if (isAr) "الأقصر، مصر" else "Luxor, Egypt"),
            Triple(24.0889, 32.8998, if (isAr) "أسوان، مصر" else "Aswan, Egypt"),
            Triple(21.4225, 39.8262, if (isAr) "مكة المكرمة" else "Makkah"),
            Triple(24.4672, 39.6112, if (isAr) "المدينة المنورة" else "Madinah"),
            Triple(24.7136, 46.6753, if (isAr) "الرياض، السعودية" else "Riyadh, KSA"),
            Triple(21.4858, 39.1925, if (isAr) "جدة، السعودية" else "Jeddah, KSA"),
            Triple(25.2048, 55.2708, if (isAr) "دبي، الإمارات" else "Dubai, UAE")
        )
        var bestName = ""
        var bestDist = Double.MAX_VALUE
        val res = FloatArray(1)
        for ((plat, plon, pname) in places) {
            android.location.Location.distanceBetween(lat, lon, plat, plon, res)
            if (res[0] < bestDist) {
                bestDist = res[0].toDouble()
                bestName = pname
            }
        }
        return if (bestDist <= 65_000.0 && bestName.isNotBlank()) bestName
        else String.format(Locale.US, "GPS %.2f, %.2f", lat, lon)
    }

    private fun applyResolvedCoordinatesAsync(lat: Double, lon: Double, silent: Boolean) {
        val prevLat = store.latitude
        val prevLon = store.longitude
        val distArr = FloatArray(1)
        android.location.Location.distanceBetween(prevLat, prevLon, lat, lon, distArr)
        val movedSignificantly = distArr[0] >= 800f || !silent

        store.latitude = lat
        store.longitude = lon
        store.timezoneOffset = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000.0

        Thread {
            var resolvedName = ""
            try {
                val geo = Geocoder(this, Locale(store.appLanguage))
                @Suppress("DEPRECATION")
                val list = geo.getFromLocation(lat, lon, 1)
                if (!list.isNullOrEmpty()) {
                    val addr = list[0]
                    val villageOrTown = addr.subLocality?.takeIf { it.isNotBlank() }
                        ?: addr.locality?.takeIf { it.isNotBlank() }
                        ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
                        ?: addr.adminArea.orEmpty()
                    val gov = addr.adminArea?.takeIf { it.isNotBlank() && it != villageOrTown }.orEmpty()
                    resolvedName = listOf(villageOrTown, gov).filter { it.isNotBlank() }.joinToString("، ")
                }
            } catch (_: Exception) { }

            if (resolvedName.isBlank()) {
                resolvedName = resolveOfflineNearestPlace(lat, lon, store.isArabic)
            }
            if (resolvedName.isNotBlank()) {
                store.cityName = resolvedName
            }
            uiHandler.post {
                if (!silent) {
                    Toast.makeText(
                        this,
                        if (store.isArabic) "📍 تم تحديد موقعك وتوقيت الصلاة (GPS): ${store.cityName}" else "📍 GPS Location updated: ${store.cityName}",
                        Toast.LENGTH_LONG
                    ).show()
                }
                if (movedSignificantly && (currentTab == 0 || currentTab == 4)) {
                    renderTab(currentTab)
                }
            }
        }.start()
    }

    private fun startAutoLocationMonitor() {
        if (!store.autoLocationEnabled) return
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return
        if (autoLocationListener != null) return
        try {
            val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val listener = object : android.location.LocationListener {
                override fun onLocationChanged(loc: android.location.Location) {
                    val d = FloatArray(1)
                    android.location.Location.distanceBetween(store.latitude, store.longitude, loc.latitude, loc.longitude, d)
                    if (d[0] >= 1200f) {
                        applyResolvedCoordinatesAsync(loc.latitude, loc.longitude, silent = true)
                    }
                }
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }
            autoLocationListener = listener
            if (hasFine && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5L * 60_000L, 1200f, listener, android.os.Looper.getMainLooper())
            }
            if (lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.PASSIVE_PROVIDER, 5L * 60_000L, 1200f, listener, android.os.Looper.getMainLooper())
            }
        } catch (_: Exception) { }
    }

    private fun detectLocationAndCityAsync(silent: Boolean) {
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            if (!silent) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                    2027
                )
            }
            return
        }
        startAutoLocationMonitor()
        val gotGps = tryUpdateLocationFromGps()
        if (gotGps) {
            applyResolvedCoordinatesAsync(store.latitude, store.longitude, silent)
        } else {
            // Request an offline single GPS fix directly from satellite hardware!
            try {
                val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
                if (hasFine && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    if (!silent) {
                        Toast.makeText(
                            this,
                            if (store.isArabic) "🛰️ جاري التقاط موقعك عبر GPS بدون إنترنت..." else "🛰️ Acquiring offline GPS fix...",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        lm.getCurrentLocation(LocationManager.GPS_PROVIDER, null, mainExecutor) { loc ->
                            if (loc != null) {
                                applyResolvedCoordinatesAsync(loc.latitude, loc.longitude, silent)
                            } else if (!silent) {
                                Toast.makeText(
                                    this,
                                    if (store.isArabic) "تأكد من تفعيل الـ GPS في مكان مفتوح أو اختر مدينتك من القائمة" else "Enable GPS outdoors or pick your city below",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        lm.requestSingleUpdate(LocationManager.GPS_PROVIDER, object : android.location.LocationListener {
                            override fun onLocationChanged(loc: android.location.Location) {
                                applyResolvedCoordinatesAsync(loc.latitude, loc.longitude, silent)
                            }
                            override fun onProviderEnabled(provider: String) {}
                            override fun onProviderDisabled(provider: String) {}
                        }, android.os.Looper.getMainLooper())
                    }
                } else if (!silent) {
                    Toast.makeText(
                        this,
                        if (store.isArabic) "فعّل GPS على هاتفك لتحديد موقعك تلقائياً بدون إنترنت" else "Enable GPS for offline location detection",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (_: Exception) { }
        }
    }

    private fun skyPhaseForKey(k: String): String = when (k) {
        "Fajr" -> "FAJR"
        "Sunrise" -> "SUNRISE"
        "Dhuhr" -> "DHUHR"
        "Asr" -> "ASR"
        "Maghrib" -> "MAGHRIB"
        else -> "ISHA"
    }

    private fun updateLiveMosqueSky() {
        val sky = liveMosqueSky ?: return
        val ar = store.isArabic
        val now = System.currentTimeMillis()
        val selK = selectedPrayerKey
        if (selK != null) {
            val disp = PrayerCalculator.calculateDisplayTimes(store.latitude, store.longitude, store.timezoneOffset)
            val targetMs = disp[selK]?.timeInMillis ?: now
            val locName = PrayerCalculator.localizedName(selK, ar)
            sky.skyPhase = skyPhaseForKey(selK)
            if (targetMs >= now) {
                sky.nextPrayerLabel = Strings.tr(store.appLanguage, "$locName بعد", "$locName in")
                sky.countdownHms = PrayerCalculator.formatCountdownHms(targetMs - now)
            } else {
                sky.nextPrayerLabel = Strings.tr(store.appLanguage, "$locName منذ", "$locName ago")
                sky.countdownHms = PrayerCalculator.formatCountdownHms(now - targetMs)
            }
        } else {
            val nxt = PrayerCalculator.getNextPrayer(store.latitude, store.longitude, store.timezoneOffset, ar)
            sky.skyPhase = PrayerCalculator.getCurrentSkyPhase(store.latitude, store.longitude, store.timezoneOffset)
            sky.nextPrayerLabel = Strings.tr(store.appLanguage, "${nxt.first} بعد", "${nxt.first} in")
            sky.countdownHms = PrayerCalculator.formatCountdownHms(nxt.second - now)
        }
        sky.locationLabel = "📍 ${store.cityName}"
    }

    private fun openMuslimAiDialog() {
        renderTab(6)
    }

    private fun formatAiTimestamp(epochMs: Long): String {
        val loc = if (store.isArabic) Locale("ar", "EG") else Locale.US
        val timeStr = SimpleDateFormat("hh:mm a", loc).format(Date(epochMs))
        val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(epochMs))
        return "🕒 $timeStr  •  📅 $dateStr"
    }

    private data class MuslimAiSession(
        val id: String,
        var title: String,
        var pinned: Boolean,
        var updatedMs: Long,
        val messages: MutableList<MuslimAiMessage>
    )

    private var activeAiSessionId: String = ""

    private fun loadAllAiSessions(): MutableList<MuslimAiSession> {
        val list = mutableListOf<MuslimAiSession>()
        try {
            val arr = org.json.JSONArray(store.muslimAiSessionsJson)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").ifBlank { "chat_$i" }
                val title = o.optString("title", "").ifBlank { "محادثة" }
                val pinned = o.optBoolean("pinned", false)
                val upd = o.optLong("updatedMs", System.currentTimeMillis())
                val msgs = mutableListOf<MuslimAiMessage>()
                val mArr = o.optJSONArray("messages")
                if (mArr != null) {
                    for (j in 0 until mArr.length()) {
                        val mo = mArr.optJSONObject(j) ?: continue
                        val txt = mo.optString("t", "")
                        if (txt.isNotBlank()) {
                            val ms = mo.optLong("ms", upd)
                            msgs.add(MuslimAiMessage(mo.optBoolean("u", false), txt, mo.optString("d", "").ifBlank { formatAiTimestamp(ms) }, ms))
                        }
                    }
                }
                if (msgs.any { it.isUser }) {
                    list.add(MuslimAiSession(id, title, pinned, upd, msgs))
                }
            }
        } catch (_: Exception) { }

        // One-time migration from legacy single chat history
        if (list.isEmpty() && store.muslimAiChatJson.length > 5) {
            try {
                val oldArr = org.json.JSONArray(store.muslimAiChatJson)
                val legacyMsgs = mutableListOf<MuslimAiMessage>()
                for (i in 0 until oldArr.length()) {
                    val obj = oldArr.optJSONObject(i) ?: continue
                    val txt = obj.optString("t", "")
                    val ms = obj.optLong("ms", System.currentTimeMillis())
                    if (txt.isNotBlank()) {
                        legacyMsgs.add(MuslimAiMessage(obj.optBoolean("u", false), txt, obj.optString("d", "").ifBlank { formatAiTimestamp(ms) }, ms))
                    }
                }
                val firstQ = legacyMsgs.firstOrNull { it.isUser }?.text
                if (!firstQ.isNullOrBlank()) {
                    val migrated = MuslimAiSession(
                        id = "legacy_${System.currentTimeMillis()}",
                        title = firstQ.take(44),
                        pinned = false,
                        updatedMs = legacyMsgs.lastOrNull()?.epochMs ?: System.currentTimeMillis(),
                        messages = legacyMsgs
                    )
                    list.add(migrated)
                    saveAllAiSessions(list)
                }
            } catch (_: Exception) { }
        }
        return list
    }

    private fun saveAllAiSessions(sessions: List<MuslimAiSession>) {
        try {
            val sorted = sessions.sortedWith(compareByDescending<MuslimAiSession> { it.pinned }.thenByDescending { it.updatedMs }).take(50)
            val arr = org.json.JSONArray()
            for (s in sorted) {
                val o = org.json.JSONObject()
                o.put("id", s.id)
                o.put("title", s.title)
                o.put("pinned", s.pinned)
                o.put("updatedMs", s.updatedMs)
                val mArr = org.json.JSONArray()
                for (m in s.messages.takeLast(120)) {
                    mArr.put(org.json.JSONObject().put("u", m.isUser).put("t", m.text).put("d", m.timeDate).put("ms", m.epochMs))
                }
                o.put("messages", mArr)
                arr.put(o)
            }
            store.muslimAiSessionsJson = arr.toString()
        } catch (_: Exception) { }
    }

    private fun startFreshMuslimAiConversation() {
        activeAiSessionId = "chat_${System.currentTimeMillis()}"
        muslimAiHistory.clear()
        val now = System.currentTimeMillis()
        muslimAiHistory.add(
            MuslimAiMessage(
                isUser = false,
                text = Strings.tr(
                    store.appLanguage,
                    "السلام عليكم ورحمة الله وبركاته 👋\nأنا مسلم AI — ابدأ محادثة جديدة الآن، وكل محادثاتك السابقة محفوظة بأمان في قائمة (☰) بالأعلى.",
                    "Assalamu Alaikum 👋\nI am Muslim AI — start a fresh conversation now. All your previous chats are saved in the (☰) menu above."
                ),
                timeDate = formatAiTimestamp(now),
                epochMs = now
            )
        )
    }

    private fun ensureMuslimAiHistoryLoaded() {
        if (muslimAiHistoryLoaded) return
        muslimAiHistoryLoaded = true
        // Migrate any legacy chat into sessions, then always open a fresh new chat on app launch!
        loadAllAiSessions()
        startFreshMuslimAiConversation()
    }

    private fun persistMuslimAiHistory() {
        try {
            val firstUserQ = muslimAiHistory.firstOrNull { it.isUser }?.text?.trim().orEmpty()
            if (firstUserQ.isBlank()) return
            if (activeAiSessionId.isBlank()) activeAiSessionId = "chat_${System.currentTimeMillis()}"
            val sessions = loadAllAiSessions()
            val idx = sessions.indexOfFirst { it.id == activeAiSessionId }
            val now = muslimAiHistory.lastOrNull()?.epochMs ?: System.currentTimeMillis()
            val title = firstUserQ.take(46)
            if (idx >= 0) {
                val existing = sessions[idx]
                sessions[idx] = existing.copy(title = title, updatedMs = now, messages = muslimAiHistory.toMutableList())
            } else {
                sessions.add(0, MuslimAiSession(activeAiSessionId, title, false, now, muslimAiHistory.toMutableList()))
            }
            saveAllAiSessions(sessions)
        } catch (_: Exception) { }
    }

    private fun showMuslimAiConversationsDrawer() {
        val ar = store.isArabic
        val sessions = loadAllAiSessions().sortedWith(compareByDescending<MuslimAiSession> { it.pinned }.thenByDescending { it.updatedMs }).toMutableList()
        var dlgRef: AlertDialog? = null

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#38BDF8", 22)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutDirection = if (Strings.isRtl(store.appLanguage)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(10))
        }
        topBar.addView(TextView(this).apply {
            text = if (ar) "☰ سجل المحادثات (${sessions.size})" else "☰ Conversations (${sessions.size})"
            textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        topBar.addView(TextView(this).apply {
            text = if (ar) "➕ جديدة" else "➕ New"
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#059669", "#10B981", 12)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener {
                startFreshMuslimAiConversation()
                dlgRef?.dismiss()
                renderTab(6)
            }
        })
        root.addView(topBar)

        val sc = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(360))
        }
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        if (sessions.isEmpty()) {
            listCol.addView(TextView(this).apply {
                text = if (ar) "لا توجد محادثات محفوظة بعد.\nابدأ بسؤال مسلم AI وسيتم حفظ المحادثة هنا تلقائياً!" else "No saved conversations yet."
                textSize = 13f; setTextColor(textMuted()); gravity = Gravity.CENTER
                setPadding(dp(12), dp(40), dp(12), dp(40))
            })
        } else {
            for (sess in sessions) {
                val isCurrent = (sess.id == activeAiSessionId)
                val rowCard = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    background = GradientDrawable().apply {
                        setColor(
                            if (isUiDark()) Color.parseColor(if (isCurrent) "#10352D" else "#09211C")
                            else Color.parseColor(if (isCurrent) "#E2F7EE" else "#F4FBF8")
                        )
                        setStroke(dp(1), Color.parseColor(if (sess.pinned) "#D4AF37" else if (isCurrent) "#10B981" else "#1E3A34"))
                        cornerRadius = dp(14).toFloat()
                    }
                    setPadding(dp(12), dp(10), dp(10), dp(10))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(8)
                    }
                }
                val infoCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    setOnClickListener {
                        activeAiSessionId = sess.id
                        muslimAiHistory.clear()
                        muslimAiHistory.addAll(sess.messages)
                        dlgRef?.dismiss()
                        renderTab(6)
                    }
                }
                val pinPrefix = if (sess.pinned) "📌 " else "💬 "
                infoCol.addView(TextView(this).apply {
                    text = pinPrefix + sess.title
                    textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
                    maxLines = 1
                })
                val qCount = sess.messages.count { it.isUser }
                infoCol.addView(TextView(this).apply {
                    text = (if (ar) "$qCount رسالة • " else "$qCount msgs • ") + formatAiTimestamp(sess.updatedMs)
                    textSize = 10.5f; setTextColor(textMuted())
                    setPadding(0, dp(3), 0, 0)
                })

                val pinBtn = TextView(this).apply {
                    text = if (sess.pinned) "📌" else "📍"
                    textSize = 15f
                    setPadding(dp(8), dp(6), dp(8), dp(6))
                    setOnClickListener {
                        val all = loadAllAiSessions()
                        all.firstOrNull { it.id == sess.id }?.let { it.pinned = !it.pinned }
                        saveAllAiSessions(all)
                        Toast.makeText(
                            this@MainActivity,
                            if (!sess.pinned) (if (ar) "📌 تم تثبيت المحادثة بالأعلى" else "📌 Conversation pinned")
                            else (if (ar) "تم إلغاء التثبيت" else "Unpinned"),
                            Toast.LENGTH_SHORT
                        ).show()
                        dlgRef?.dismiss()
                        showMuslimAiConversationsDrawer()
                    }
                }
                val delBtn = TextView(this).apply {
                    text = "🗑️"
                    textSize = 15f
                    setPadding(dp(6), dp(6), dp(6), dp(6))
                    setOnClickListener {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(if (ar) "حذف المحادثة" else "Delete Chat")
                            .setMessage(if (ar) "هل تريد حذف هذه المحادثة نهائياً؟" else "Delete this conversation permanently?")
                            .setPositiveButton(if (ar) "حذف" else "Delete") { _, _ ->
                                val all = loadAllAiSessions().filter { it.id != sess.id }
                                saveAllAiSessions(all)
                                if (activeAiSessionId == sess.id) {
                                    startFreshMuslimAiConversation()
                                    renderTab(6)
                                }
                                dlgRef?.dismiss()
                                showMuslimAiConversationsDrawer()
                            }
                            .setNegativeButton(if (ar) "إلغاء" else "Cancel", null)
                            .show()
                    }
                }

                rowCard.addView(infoCol)
                rowCard.addView(pinBtn)
                rowCard.addView(delBtn)
                listCol.addView(rowCard)
            }
        }
        sc.addView(listCol)
        root.addView(sc)

        val closeBtn = TextView(this).apply {
            text = if (ar) "إغلاق" else "Close"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(4))
            setOnClickListener { dlgRef?.dismiss() }
        }
        root.addView(closeBtn)

        val dlg = AlertDialog.Builder(this).setView(root).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dlgRef = dlg
        dlg.show()
    }

    private fun updateAiHistoryBadge() {
        val count = muslimAiHistory.count { it.isUser }
        activeAiHistoryBadge?.text = Strings.tr(
            store.appLanguage,
            "📜 السجل المحفوظ: $count سؤال • ذكاء ديناميكي متصل بالسياق ✨",
            "📜 Saved History: $count questions • Dynamic Context AI ✨"
        )
    }

    private fun buildAiChatBubbleView(msg: MuslimAiMessage, animate: Boolean = false): View {
        val ar = store.isArabic
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (msg.isUser) Gravity.END or Gravity.TOP else Gravity.START or Gravity.TOP
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        val avatar = makeSenderAvatarView(msg.isUser, 34).apply {
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                marginStart = dp(6); marginEnd = dp(6); topMargin = dp(4)
            }
        }
        val bubbleBg = GradientDrawable().apply {
            if (msg.isUser) {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(Color.parseColor("#065F46"), Color.parseColor("#047857"))
                setStroke(dp(1), Color.parseColor("#34D399"))
            } else {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = if (isUiDark()) {
                    intArrayOf(Color.parseColor("#0A2220"), Color.parseColor("#0D2D2A"))
                } else {
                    intArrayOf(Color.parseColor("#F8FAFC"), Color.parseColor("#F0FDF4"))
                }
                setStroke(dp(1), Color.parseColor(if (store.muslimAiDeepMode) "#D4AF37" else "#38BDF8"))
            }
            val rBig = dp(20).toFloat()
            val rTail = dp(6).toFloat()
            cornerRadii = if (msg.isUser) {
                floatArrayOf(rBig, rBig, rTail, rTail, rBig, rBig, rBig, rBig)
            } else {
                floatArrayOf(rTail, rTail, rBig, rBig, rBig, rBig, rBig, rBig)
            }
        }
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bubbleBg
            elevation = dp(4).toFloat()
            setPadding(dp(15), dp(11), dp(15), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(5))
        }
        headerRow.addView(TextView(this).apply {
            text = if (msg.isUser) store.userName.ifBlank { Strings.tr(store.appLanguage, "أنت", "You") }
            else Strings.tr(store.appLanguage, "✨ مسلم AI", "✨ Muslim AI")
            textSize = 11.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (msg.isUser) "#A7F3D0" else "#38BDF8"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (!msg.isUser) {
            headerRow.addView(TextView(this).apply {
                text = if (ar) "📋 نسخ" else "📋 Copy"
                textSize = 10.5f; setTextColor(Color.parseColor("#94A3B8"))
                setPadding(dp(8), dp(2), dp(8), dp(2))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1A38BDF8"))
                    cornerRadius = dp(10).toFloat()
                }
                setOnClickListener {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("Muslim AI", msg.text))
                    Toast.makeText(this@MainActivity, if (ar) "✅ تم نسخ الإجابة" else "✅ Copied", Toast.LENGTH_SHORT).show()
                }
            })
        }
        bubble.addView(headerRow)
        bubble.addView(TextView(this).apply {
            text = msg.text
            textSize = 14f
            setTextColor(if (msg.isUser) Color.WHITE else textPrimary())
            setLineSpacing(dp(4).toFloat(), 1.05f)
            setTextIsSelectable(true)
        })
        bubble.addView(TextView(this).apply {
            text = msg.timeDate
            textSize = 10f
            setTextColor(if (msg.isUser) Color.parseColor("#A7F3D0") else textMuted())
            gravity = if (msg.isUser) Gravity.END else Gravity.START
            setPadding(0, dp(7), 0, 0)
        })
        if (msg.isUser) {
            row.addView(bubble); row.addView(avatar)
        } else {
            row.addView(avatar); row.addView(bubble)
        }
        if (animate) {
            row.alpha = 0f
            row.translationY = dp(24).toFloat()
            row.scaleX = 0.96f
            row.scaleY = 0.96f
            row.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(300L)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
        }
        return row
    }

    private fun buildAiTypingBubbleView(deepMode: Boolean = false): View {
        val ar = store.isArabic
        val accentHex = if (deepMode) "#D4AF37" else "#38BDF8"
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.TOP
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        val avatar = makeSenderAvatarView(false, 34).apply {
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                marginStart = dp(6); marginEnd = dp(6); topMargin = dp(4)
            }
        }
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (isUiDark()) "#0B2420" else "#F2FBF7"))
                setStroke(dp(1), Color.parseColor(accentHex))
                cornerRadius = dp(18).toFloat()
            }
            setPadding(dp(15), dp(12), dp(15), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(8))
        }
        val statusTv = TextView(this).apply {
            text = if (deepMode) {
                if (ar) "🔬 جاري البحث العميق في القرآن والسنة والأدلة الفقهية..." else "🔬 Deep researching Quran, Sunnah & Fiqh..."
            } else {
                if (ar) "⚡ مسلم AI يصيغ لك الإجابة الآن..." else "⚡ Muslim AI is crafting your answer..."
            }
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(accentHex))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        topRow.addView(statusTv)

        // 3 Animated pulsing dots
        val dotsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        for (dIdx in 0..2) {
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(accentHex))
                }
                layoutParams = LinearLayout.LayoutParams(dp(7), dp(7)).apply { marginStart = dp(4) }
            }
            val anim = android.animation.ObjectAnimator.ofFloat(dot, "alpha", 0.25f, 1f, 0.25f).apply {
                duration = 900L
                startDelay = (dIdx * 220).toLong()
                repeatCount = android.animation.ValueAnimator.INFINITE
            }
            anim.start()
            dotsRow.addView(dot)
        }
        topRow.addView(dotsRow)
        bubble.addView(topRow)

        // Sleek animated filling progress bar (شكل تعبئة متدرج متحرك)
        val fillTrack = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (isUiDark()) "#163530" else "#D0E8DE"))
                cornerRadius = dp(6).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8))
        }
        val fillThumb = View(this).apply {
            background = gradientBg(
                if (deepMode) "#D4AF37" else "#0284C7",
                if (deepMode) "#F5D77A" else "#34D399",
                6
            )
            layoutParams = FrameLayout.LayoutParams(dp(18), FrameLayout.LayoutParams.MATCH_PARENT)
        }
        fillTrack.addView(fillThumb)
        bubble.addView(fillTrack)

        // Animate fill smoothly from 8% -> 92% while waiting, and rotate Deep Research phases
        val phaseTexts = if (deepMode) {
            if (ar) listOf(
                "🔬 فحص الآيات القرآنية المتعلقة بالسؤال...",
                "📜 مراجعة الأحاديث النبوية الصحيحة...",
                "⚖️ جمع الأدلة الفقهية وأقوال المذاهب الأربعة...",
                "✨ تنسيق الإجابة الشاملة بوضوح..."
            ) else listOf(
                "🔬 Checking Quranic verses...",
                "📜 Reviewing authentic Hadiths...",
                "⚖️ Gathering Fiqh & Madhhab evidences...",
                "✨ Formatting comprehensive answer..."
            )
        } else {
            if (ar) listOf(
                "⚡ جاري تحليل سؤالك بدقة...",
                "✨ جاري صياغة الإجابة الواضحة..."
            ) else listOf(
                "⚡ Analyzing your question...",
                "✨ Crafting a clear answer..."
            )
        }

        fillTrack.post {
            val maxW = fillTrack.width.coerceAtLeast(dp(120))
            val fillAnim = android.animation.ValueAnimator.ofInt((maxW * 0.12f).toInt(), (maxW * 0.92f).toInt()).apply {
                duration = if (deepMode) 9000L else 3800L
                interpolator = android.view.animation.DecelerateInterpolator()
                addUpdateListener { va ->
                    val lp = fillThumb.layoutParams
                    lp.width = va.animatedValue as Int
                    fillThumb.layoutParams = lp
                }
            }
            fillAnim.start()
        }
        for (pIdx in 1 until phaseTexts.size) {
            statusTv.postDelayed({
                if (statusTv.isAttachedToWindow) {
                    statusTv.animate().alpha(0.3f).setDuration(150L).withEndAction {
                        statusTv.text = phaseTexts[pIdx]
                        statusTv.animate().alpha(1f).setDuration(200L).start()
                    }.start()
                }
            }, (pIdx * (if (deepMode) 2200L else 1800L)))
        }

        row.addView(avatar); row.addView(bubble)
        row.alpha = 0f
        row.translationY = dp(18).toFloat()
        row.animate().alpha(1f).translationY(0f).setDuration(260L).start()
        return row
    }

    private fun scrollAiChatToBottom() {
        val scroll = activeAiChatScroll ?: return
        val box = activeAiChatBox ?: return
        box.requestLayout()
        scroll.post {
            scroll.fullScroll(View.FOCUS_DOWN)
        }
        scroll.postDelayed({
            if (scroll.isAttachedToWindow) {
                scroll.smoothScrollTo(0, box.bottom)
                scroll.fullScroll(View.FOCUS_DOWN)
            }
        }, 90L)
    }

    private fun submitMuslimAiQuestion(qText: String) {
        val clean = qText.trim()
        if (clean.length < 2 || muslimAiBusy) return
        ensureMuslimAiHistoryLoaded()

        val userNow = System.currentTimeMillis()
        val userMsg = MuslimAiMessage(true, clean, formatAiTimestamp(userNow), userNow)
        muslimAiHistory.add(userMsg)
        persistMuslimAiHistory()
        muslimAiBusy = true

        val box = activeAiChatBox
        if (box != null && box.isAttachedToWindow) {
            box.addView(buildAiChatBubbleView(userMsg, animate = true))
            activeAiTypingRow?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
            val typingRow = buildAiTypingBubbleView(store.muslimAiDeepMode)
            activeAiTypingRow = typingRow
            box.addView(typingRow)
            updateAiHistoryBadge()
            activeAiSendBtn?.isEnabled = false
            activeAiSendBtn?.alpha = 0.6f
            scrollAiChatToBottom()
        }

        val ar = store.isArabic
        val histSnap = muslimAiHistory.dropLast(1).map { it.isUser to it.text }

        Thread {
            val reply = try {
                MuslimAiEngine.setApiKey(store.muslimAiApiKey)
                MuslimAiEngine.answerWithHistory(clean, histSnap, ar, store.muslimAiDeepMode)
            } catch (_: Exception) {
                if (ar) "حدث خطأ مؤقت أثناء تجهيز الإجابة، حاول مرة أخرى." else "A temporary error occurred. Please try again."
            }
            val replyNow = System.currentTimeMillis()
            val aiMsg = MuslimAiMessage(false, reply, formatAiTimestamp(replyNow), replyNow)

            uiHandler.post {
                muslimAiHistory.add(aiMsg)
                persistMuslimAiHistory()
                muslimAiBusy = false

                activeAiTypingRow?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
                activeAiTypingRow = null

                val liveBox = activeAiChatBox
                if (currentTab == 6) {
                    if (liveBox != null && liveBox.isAttachedToWindow) {
                        liveBox.addView(buildAiChatBubbleView(aiMsg, animate = true))
                        updateAiHistoryBadge()
                        activeAiSendBtn?.isEnabled = true
                        activeAiSendBtn?.alpha = 1f
                        scrollAiChatToBottom()
                    } else {
                        renderTab(6)
                    }
                }
            }
        }.start()
    }

    private fun buildMuslimAiTab(): View {
        val ar = store.isArabic
        ensureMuslimAiHistoryLoaded()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }

        // Curved Dark Neon Header Card with User's Official Muslim AI Logo + Clear History Button
        val hdrCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#38BDF8", 24)
            setPadding(dp(12), dp(10), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        val logoView = ImageView(this).apply {
            val raw = android.graphics.BitmapFactory.decodeResource(resources, R.drawable.muslim_ai_logo)
            if (raw != null) setImageBitmap(NeonGlassStyle.makeCircularBitmap(raw))
            else setImageResource(R.drawable.muslim_ai_logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = LinearLayout.LayoutParams(dp(50), dp(50)).apply { marginEnd = dp(10) }
        }
        val hdrText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        hdrText.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "مسلم AI — المساعد الشرعي", "Muslim AI — Islamic Assistant")
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
        })
        val historyBadgeTv = TextView(this).apply {
            textSize = 11f; setTextColor(textMuted())
        }
        activeAiHistoryBadge = historyBadgeTv
        updateAiHistoryBadge()
        hdrText.addView(historyBadgeTv)

        val newChatBtn = TextView(this).apply {
            text = "➕"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = gradientBg("#059669", "#10B981", 12)
            setPadding(dp(9), dp(6), dp(9), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                muslimAiBusy = false
                startFreshMuslimAiConversation()
                renderTab(6)
                Toast.makeText(this@MainActivity, if (ar) "✨ تم فتح محادثة جديدة" else "✨ New conversation started", Toast.LENGTH_SHORT).show()
            }
        }
        val clearHistoryBtn = TextView(this).apply {
            text = "☰"
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = gradientBg("#0284C7", "#38BDF8", 12)
            setPadding(dp(11), dp(5), dp(11), dp(5))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
            setOnClickListener { showMuslimAiConversationsDrawer() }
        }
        val avatarEditBtn = makeSenderAvatarView(true, 34).apply {
            setOnClickListener { promptUserName() }
        }
        MuslimAiEngine.setApiKey(store.muslimAiApiKey)
        hdrCard.addView(clearHistoryBtn); hdrCard.addView(logoView); hdrCard.addView(hdrText); hdrCard.addView(newChatBtn); hdrCard.addView(avatarEditBtn)
        root.addView(hdrCard)

        // Mode Switcher Bar: ⚡ Fast Mode vs 🔬 Deep Research Mode
        val modeBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (isUiDark()) "#081C18" else "#E6F4EE"))
                setStroke(dp(1), Color.parseColor(if (isUiDark()) "#1E3A34" else "#B8DDD0"))
                cornerRadius = dp(16).toFloat()
            }
            setPadding(dp(4), dp(4), dp(4), dp(4))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        val isDeep = store.muslimAiDeepMode
        val fastTabBtn = TextView(this).apply {
            text = if (ar) "⚡ النموذج السريع" else "⚡ Fast Model"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(if (!isDeep) Color.WHITE else Color.parseColor(if (isUiDark()) "#94A3B8" else "#335C50"))
            background = if (!isDeep) gradientBg("#059669", "#10B981", 13) else null
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                if (store.muslimAiDeepMode) {
                    store.muslimAiDeepMode = false
                    renderTab(6)
                }
            }
        }
        val deepTabBtn = TextView(this).apply {
            text = if (ar) "🔬 البحث العميق بالأدلة" else "🔬 Deep Research"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setTextColor(if (isDeep) Color.parseColor("#04140F") else Color.parseColor(if (isUiDark()) "#94A3B8" else "#335C50"))
            background = if (isDeep) gradientBg("#D4AF37", "#F5D77A", 13) else null
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                if (!store.muslimAiDeepMode) {
                    store.muslimAiDeepMode = true
                    renderTab(6)
                }
            }
        }
        modeBar.addView(fastTabBtn)
        modeBar.addView(deepTabBtn)
        root.addView(modeBar)

        // Quick question chips
        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val quickQs = listOf(
            "ما حكم تارك الصلاة؟",
            "بأخر الصلاة بسبب الدرس",
            "أول من أسلم من الرجال؟",
            "صحة حديث: اطلبوا العلم ولو بالصين؟"
        )
        chipScroll.addView(chipRow)
        root.addView(chipScroll)

        // Chat Messages Scroll Area
        val chatScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            isVerticalScrollBarEnabled = false
            isFillViewport = true
        }
        val chatBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(4), dp(2), dp(12))
        }
        chatScroll.addView(chatBox)
        root.addView(chatScroll)

        activeAiChatScroll = chatScroll
        activeAiChatBox = chatBox

        muslimAiHistory.forEach { msg -> chatBox.addView(buildAiChatBubbleView(msg)) }
        if (muslimAiBusy) {
            val typingRow = buildAiTypingBubbleView()
            activeAiTypingRow = typingRow
            chatBox.addView(typingRow)
        }
        scrollAiChatToBottom()

        // Curved Floating Input Bar with Neon Rim
        val inputBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#10B981", 24)
            setPadding(dp(12), dp(8), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
        }
        val inputEt = EditText(this).apply {
            hint = Strings.tr(store.appLanguage, "اكتب سؤالك الشرعي أو تابع المحادثة...", "Ask your question or follow up...")
            setTextColor(textPrimary()); setHintTextColor(textMuted())
            background = null; textSize = 13.5f
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEND
            maxLines = 4
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
        }
        val sendBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "إرسال 🚀", "Send 🚀")
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradientBg("#059669", "#10B981", 16)
            setPadding(dp(14), dp(9), dp(14), dp(9))
            isEnabled = !muslimAiBusy
            alpha = if (muslimAiBusy) 0.6f else 1f
        }
        activeAiSendBtn = sendBtn

        sendBtn.setOnClickListener {
            val txt = inputEt.text.toString()
            if (txt.trim().length >= 2) {
                inputEt.setText("")
                submitMuslimAiQuestion(txt)
            }
        }
        inputEt.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) {
                val txt = inputEt.text.toString()
                if (txt.trim().length >= 2) {
                    inputEt.setText("")
                    submitMuslimAiQuestion(txt)
                }
                true
            } else false
        }

        quickQs.forEach { q ->
            chipRow.addView(TextView(this).apply {
                text = q; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
                background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#38BDF8", 16)
                setPadding(dp(12), dp(7), dp(12), dp(9))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
                setOnClickListener { submitMuslimAiQuestion(q) }
            })
        }

        val micBtn = TextView(this).apply {
            text = "🎤"
            textSize = 18f
            gravity = Gravity.CENTER
            background = gradientBg("#7C3AED", "#8B5CF6", 14)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                launchVoiceInput { spoken ->
                    inputEt.setText("")
                    submitMuslimAiQuestion(spoken)
                }
            }
        }
        inputBar.addView(micBtn); inputBar.addView(inputEt); inputBar.addView(sendBtn)
        root.addView(inputBar)
        return root
    }

    private fun legacyUnusedMuslimAiDialog() {
        val ar = store.isArabic
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }

        // Quick suggestion chips
        val chipsScroll = HorizontalScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        val chipsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val quickQs = if (ar) listOf(
            "من أول من أسلم من النساء؟",
            "ما صحة حديث اطلبوا العلم ولو في الصين؟",
            "حكم صلاة الوتر",
            "فضل الصلاة على النبي",
            "نواقض الوضوء",
            "النظافة من الإيمان",
            "أدعية المذاكرة"
        ) else listOf("Pillars of Islam", "Witr prayer", "Salawat virtue", "Wudu steps")

        val chatScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(300)).apply { bottomMargin = dp(8) }
        }
        val chatCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        chatScroll.addView(chatCol)

        fun addBubble(sender: String, body: String, isUser: Boolean) {
            val bubble = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = if (isUser) gradientBg("#0284C7", "#0369A1", 14) else gradientBg("#1E293B", "#0F172A", 14)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                    if (isUser) marginStart = dp(28) else marginEnd = dp(18)
                }
            }
            bubble.addView(TextView(this).apply {
                text = sender; textSize = 11f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (isUser) Color.parseColor("#E0F2FE") else Color.parseColor("#34D399"))
            })
            bubble.addView(TextView(this).apply {
                text = body; textSize = 13.5f; setTextColor(Color.WHITE)
                setLineSpacing(dp(3).toFloat(), 1.12f)
            })
            chatCol.addView(bubble)
            chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
        }

        addBubble(
            Strings.tr(store.appLanguage, "🤖 مسلم AI", "🤖 Muslim AI"),
            Strings.tr(store.appLanguage, "السلام عليكم! أنا «مسلم AI» — اسألني أي سؤال ديني أو تحقق من دليل وصحة الأحاديث المشهورة.", "Assalamu Alaikum! I am Muslim AI. Ask me any Islamic question or verify famous Hadiths."),
            isUser = false
        )

        val inputRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val qInput = EditText(this).apply {
            hint = Strings.tr(store.appLanguage, "اكتب سؤالك أو الحديث هنا...", "Type your question...")
            textSize = 13.5f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        }
        fun sendQ(q: String) {
            val clean = q.trim()
            if (clean.isEmpty()) return
            addBubble(Strings.tr(store.appLanguage, "👤 أنت", "👤 You"), clean, isUser = true)
            qInput.text.clear()
            val loadingTv = TextView(this).apply {
                text = Strings.tr(store.appLanguage, "⏳ جاري البحث على الإنترنت عن الإجابة والدليل...", "⏳ Searching online for verified answer...")
                textSize = 13f; setTextColor(Color.parseColor("#38BDF8")); setPadding(dp(8), dp(6), dp(8), dp(6))
            }
            chatCol.addView(loadingTv)
            chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
            Thread {
                val ans = MuslimAiEngine.answerOnline(clean, ar)
                uiHandler.post {
                    chatCol.removeView(loadingTv)
                    addBubble(Strings.tr(store.appLanguage, "🤖 مسلم AI", "🤖 Muslim AI"), ans, isUser = false)
                }
            }.start()
        }
        val sendBtn = Button(this).apply {
            text = Strings.tr(store.appLanguage, "إرسال", "Ask")
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#059669", "#10B981", 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(40))
            setOnClickListener { sendQ(qInput.text.toString()) }
        }
        inputRow.addView(qInput); inputRow.addView(sendBtn)

        for (sq in quickQs) {
            chipsRow.addView(TextView(this).apply {
                text = sq; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#334155", "#475569", 12)
                setPadding(dp(10), dp(6), dp(10), dp(6))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
                setOnClickListener { sendQ(sq) }
            })
        }
        chipsScroll.addView(chipsRow)

        box.addView(chipsScroll)
        box.addView(chatScroll)
        box.addView(inputRow)

        AlertDialog.Builder(this)
            .setTitle(Strings.tr(store.appLanguage, "🤖 مسلم AI — المساعد الديني والحديثي", "🤖 Muslim AI Assistant"))
            .setView(box)
            .setPositiveButton(Strings.tr(store.appLanguage, "إغلاق", "Close"), null)
            .show()
    }

    private fun buildShell() {
        invalidateTabCache()
        window.decorView.layoutDirection = if (Strings.isRtl(store.appLanguage)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        window.statusBarColor = bgBar()
        window.navigationBarColor = bgBar()

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false; setBackgroundColor(bgCanvas()) }

        // Top Bar: Logo + Title + Theme Toggle (🌙/☀️) + Language Toggle (EN/عربي) + Lock Chip
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(bgBar()); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.app_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(10) }
        }
        val titleBox = LinearLayout(this).apply {
            setOnClickListener { promptUserName() }
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleBox.addView(TextView(this).apply {
            val sNow = activeSeason()
            text = when (sNow) {
                "RAMADAN" -> "🏮 " + s("app_name")
                "EID" -> "🎉 " + s("app_name")
                else -> s("app_name")
            }
            textSize = 15.5f
            setTypeface(if (sNow != "NORMAL") Typeface.SERIF else null, Typeface.BOLD)
            setTextColor(if (sNow == "RAMADAN") Color.parseColor("#F3E5AB") else Color.WHITE)
        })
        titleBox.addView(TextView(this).apply {
            text = if (store.isArabic) "أهلاً ${store.userName.ifBlank { "" }}" else "Hi ${store.userName.ifBlank { "" }}"
            textSize = 11.5f; setTextColor(Color.parseColor("#F3E5AB"))
        })

        val themeBtn = ParticleThemeSwitchView(this, initialIsLight = !store.isDarkMode).apply {
            layoutParams = LinearLayout.LayoutParams(dp(56), dp(30)).apply { marginEnd = dp(6) }
            setOnClickListener {
                val switchingToLight = store.isDarkMode
                ParticleThemeShowcaseDialog.playTransition(this@MainActivity, switchingToLight) {
                    com.muslimtimekeeper.app.ui.compose.screens.AdhkarLiveSessionCache.preserveOnNextCompose = true
                    store.isDarkMode = !switchingToLight
                    buildShell()
                    renderTab(currentTab)
                }
            }
        }

        val langBtn = TextView(this).apply {
            text = "🌐 " + store.appLanguage.uppercase(Locale.US)
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10); setPadding(dp(8), dp(6), dp(8), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
            setOnClickListener { showLanguagePickerDialog(false) }
        }

        lockStatusChip = TextView(this).apply {
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { if (parentUnlocked) { parentUnlocked = false; updateLockChip() } else requireParentPin(forcePin = true) { } }
        }
        updateLockChip()
        topBar.addView(logo); topBar.addView(titleBox); topBar.addView(themeBtn); topBar.addView(langBtn); topBar.addView(lockStatusChip)

        contentContainer = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }

        val labels = listOf(s("tab_home"), s("tab_quran"), s("tab_tasbeeh"), s("tab_schedule"), s("tab_prayer"), s("tab_manage"), s("tab_ai"))
        val navBar = LiquidGlassNavBar(
            context = this,
            isDarkMode = isUiDark(),
            isRtl = Strings.isRtl(store.appLanguage),
            labels = labels,
            seasonTheme = activeSeason(),
            customTabIcons = mapOf(6 to R.drawable.muslim_ai_badge),
            onTabSelected = { idx -> renderTab(idx) }
        ).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(74)).apply {
                marginStart = dp(12); marginEnd = dp(12); topMargin = dp(0); bottomMargin = dp(8)
            }
            elevation = dp(10).toFloat()
        }
        liquidNavBar = navBar
        navButtons = navBar.tabViews

        // Animated Rotating Crescent Ramadan Countdown Strip (opens on launch, spins & folds automatically!)
        val arShell = store.isArabic
        val (ramDays, ramCurDay) = PrayerCalculator.getRamadanCountdown(store.hijriOffsetDays)
        val ramTextStr = when {
            ramCurDay > 0 -> if (arShell) "رمضان مبارك! اليوم $ramCurDay من شهر رمضان ✨" else "Ramadan Mubarak! Day $ramCurDay ✨"
            ramDays > 0 -> if (arShell) "باقي $ramDays يومًا على شهر رمضان المبارك ✨" else "$ramDays days remaining until Ramadan ✨"
            else -> if (arShell) "اللهم بلغنا رمضان ✨" else "May Allah let us reach Ramadan ✨"
        }
        val ramBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = gradientBg("#0F2A3E", "#134E4A", 14)
            setPadding(dp(10), dp(6), dp(12), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(10); marginEnd = dp(10); topMargin = dp(4); bottomMargin = dp(4)
            }
        }
        val crescentTv = TextView(this).apply {
            text = "🌙"; textSize = 18f; gravity = Gravity.CENTER
            setPadding(dp(4), 0, dp(6), 0)
        }
        val ramMsgTv = TextView(this).apply {
            text = ramTextStr; textSize = 12.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FDE68A"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val hijriQuickBtn = TextView(this).apply {
            text = if (arShell) "🗓️ هجري" else "🗓️ Hijri"
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0284C7", "#0EA5E9", 10)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setOnClickListener { openHijriCalendarDialog() }
        }
        ramBar.addView(crescentTv); ramBar.addView(ramMsgTv); ramBar.addView(hijriQuickBtn)

        var ramExpanded = true
        fun toggleRamadanRibbon(expand: Boolean) {
            ramExpanded = expand
            ObjectAnimator.ofFloat(crescentTv, "rotation", crescentTv.rotation, crescentTv.rotation + 360f).apply {
                duration = 650L; start()
            }
            if (expand) {
                ramMsgTv.visibility = View.VISIBLE
                hijriQuickBtn.visibility = View.VISIBLE
                ramBar.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginStart = dp(10); marginEnd = dp(10); topMargin = dp(4); bottomMargin = dp(4)
                }
            } else {
                ramMsgTv.visibility = View.GONE
                hijriQuickBtn.visibility = View.GONE
                ramBar.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginStart = dp(10); marginEnd = dp(10); topMargin = dp(4); bottomMargin = dp(4)
                }
            }
        }
        ramBar.setOnClickListener { toggleRamadanRibbon(!ramExpanded) }
        // Spin open on launch, then auto-fold after 4.5s
        uiHandler.postDelayed({
            ObjectAnimator.ofFloat(crescentTv, "rotation", 0f, 360f).apply { duration = 700L; start() }
        }, 250L)
        uiHandler.postDelayed({
            if (ramExpanded) toggleRamadanRibbon(false)
        }, 4600L)

        val curSeason = activeSeason()
        if (curSeason == "RAMADAN") {
            ramMsgTv.text = if (arShell) "🏮 رمضان كريم ومبارك — تقبل الله صيامكم وقيامكم ✨" else "🏮 Ramadan Kareem — May Allah accept your fasting ✨"
            ramBar.background = gradientBg("#2E1065", "#78350F", 14)
        } else if (curSeason == "EID") {
            ramMsgTv.text = if (arShell) "🎉 عيد مبارك وسعيد — كل عام وأنتم بخير 🍪💵🌙" else "🎉 Eid Mubarak — Joy & Blessings to You 🍪💵🌙"
            ramBar.background = gradientBg("#065F46", "#B45309", 14)
        }
        val composeNav = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setContent {
                MiqatTheme(
                    darkTheme = isUiDark(),
                    isRtl = Strings.isRtl(store.appLanguage),
                    seasonalTheme = currentSeasonalTheme()
                ) {
                    MiqatBottomNavBar(
                        selectedTab = composeSelectedTab.intValue,
                        isArabic = store.isArabic,
                        onSelectTab = { idx ->
                            if (idx == 1 && currentTab == 1) quranMenuOpen = true
                            if (idx == 2 && currentTab == 2) { adhkarMenuOpen = true; store.activeAdhkarSectionId = -2 }
                            renderTab(idx)
                        }
                    )
                }
            }
        }
        composeBottomNavView = composeNav
        root.addView(topBar); root.addView(ramBar); root.addView(contentContainer); root.addView(composeNav)

        val masterFrame = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            addView(root, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            radialHubView = buildFloatingRadialHub().also {
                addView(it, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            }
            waterRippleOverlay = WaterRippleOverlay(this@MainActivity).also {
                addView(it, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            }
        }
        setContentView(masterFrame)
    }

    private fun buildFloatingRadialHub(): FloatingRadialHubView {
        val rootItems = listOf(
            RadialActionItem(
                id = "sec_adhkar", icon = "📿", labelAr = "الأذكار", labelEn = s("tab_tasbeeh"), accentHex = "#10B981",
                children = listOf(
                    RadialActionItem("adhkar_1", "☀️", "الصباح", "Morning", "#F59E0B"),
                    RadialActionItem("adhkar_2", "🌙", "المساء", "Evening", "#FB923C"),
                    RadialActionItem("adhkar_3", "🛏️", "النوم", "Sleep", "#818CF8"),
                    RadialActionItem("adhkar_6", "🕌", "بعد الصلاة", "Post-Prayer", "#10B981"),
                    RadialActionItem("adhkar_9", "📿", "السبحة", s("tab_tasbeeh"), "#38BDF8"),
                    RadialActionItem("adhkar_12", "📜", "حدث اليوم", "OnThisDay", "#F5D061")
                )
            ),
            RadialActionItem(
                id = "sec_protect", icon = "🛡️", labelAr = "الحماية", labelEn = s("tab_safety"), accentHex = "#0EA5E9",
                children = listOf(
                    RadialActionItem("manage_web", "🌐", "الإنترنت الآمن", s("web_safety"), "#10B981"),
                    RadialActionItem("manage_quota", "📶", "الباقة", s("tab_data"), "#38BDF8"),
                    RadialActionItem("manage_family", "👨‍👩‍👧‍👦", "المراقبة", s("tab_safety"), "#F59E0B"),
                    RadialActionItem("manage_apps", "📱", "التطبيقات", s("tab_apps"), "#A855F7"),
                    RadialActionItem("manage_update", "🔄", "التحديث", "Update", "#0EA5E9")
                )
            ),
            RadialActionItem(
                id = "sec_quran", icon = "📖", labelAr = "المصحف", labelEn = s("tab_quran"), accentHex = "#F5D061",
                children = buildList {
                    add(RadialActionItem("tab_quran", "📖", "المصحف", s("tab_quran"), "#F5D061"))
                    add(RadialActionItem("quran_memorize", "🧠", "التحفيظ", "Memorize", "#10B981"))
                    add(RadialActionItem("quran_hadith", "📜", "الأحاديث", "Hadith", "#38BDF8"))
                    if (store.khatmahSystemEnabled) {
                        add(RadialActionItem("quran_khatmah", "📅", "الختمة", "Khatmah", "#F59E0B"))
                    }
                    add(RadialActionItem("adhkar_7", "🛡️", "حصن المسلم", "Hisn", "#A855F7"))
                }
            ),
            RadialActionItem("tab_prayer", "🕌", "الصلاة", s("tab_prayer"), "#F59E0B"),
            RadialActionItem("tab_schedule", "📅", "الجدول", s("tab_schedule"), "#A855F7"),
            RadialActionItem("tab_ai", "🤖", "مسلم AI", s("tab_ai"), "#38BDF8")
        )
        return FloatingRadialHubView(
            context = this,
            isArabic = store.isArabic,
            seasonTheme = activeSeason(),
            isDarkMode = isUiDark(),
            rootItems = rootItems,
            onLeafSelected = { item -> handleRadialAction(item.id) },
            onCenterExamClick = if (store.isEligibleForExamMode()) {
                {
                    ExamModeDialog.show(
                        context = this,
                        store = store,
                        onLaunchVoice = { onVoiceReady -> launchVoiceInput(onVoiceReady) },
                        onPickExamImage = { onImageReady ->
                            pendingExamImageCallback = onImageReady
                            examImagePickerLauncher.launch("image/*")
                        }
                    )
                }
            } else null
        )
    }

    private fun handleRadialAction(id: String) {
        when {
            id.startsWith("adhkar_") -> {
                val cat = id.removePrefix("adhkar_").toIntOrNull() ?: 0
                adhkarCategory = cat
                adhkarMenuOpen = false
                renderTab(2)
            }
            id == "tab_quran" -> { quranSubTab = 0; renderTab(1) }
            id == "quran_khatmah" -> { quranSubTab = 1; quranMenuOpen = false; renderTab(1) }
            id == "quran_memorize" -> { quranSubTab = 2; quranMenuOpen = false; renderTab(1) }
            id == "quran_hadith" -> { quranSubTab = 3; quranMenuOpen = false; renderTab(1) }
            id == "tab_schedule" -> renderTab(3)
            id == "tab_prayer" -> renderTab(4)
            id == "tab_ai" -> renderTab(6)
            id == "manage_apps" -> { manageSubTab = 0; pendingManageScrollTarget = null; renderTab(5) }
            id == "manage_quota" -> { manageSubTab = 1; pendingManageScrollTarget = "quota"; renderTab(5) }
            id == "manage_family" -> { manageSubTab = 1; pendingManageScrollTarget = "family"; renderTab(5) }
            id == "manage_web" -> { manageSubTab = 2; pendingManageScrollTarget = "web"; renderTab(5) }
            id == "manage_update" -> { manageSubTab = 2; pendingManageScrollTarget = "update"; renderTab(5) }
            else -> renderTab(5)
        }
    }

    private fun hasOverlayPerm(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

    private fun hasUsagePerm(): Boolean {
        return try {
            val appOps = getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName)
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName)
            }
            mode == android.app.AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) { false }
    }

    private fun hasDndPerm(): Boolean {
        return try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M || nm.isNotificationPolicyAccessGranted
        } catch (_: Exception) { true }
    }

    private fun hasBatteryIgnorePerm(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) true
            else {
                val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                pm.isIgnoringBatteryOptimizations(packageName)
            }
        } catch (_: Exception) { true }
    }

    private fun areAllRequiredPermissionsGranted(): Boolean =
        hasOverlayPerm() && hasUsagePerm() && hasDndPerm()

    private fun buildPermissionsGateView(): View {
        val ar = store.isArabic
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(28))
        }

        val hdr = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#F59E0B", 24)
            setPadding(dp(18), dp(18), dp(18), dp(20))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
        }
        hdr.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "🛡️ لوحة تفعيل صلاحيات الحماية الإجبارية", "🛡️ Mandatory Protection Permissions")
            textSize = 17.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F59E0B"))
            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8))
        })
        hdr.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "لن يعمل التطبيق إلا بعد تفعيل جميع الصلاحيات التالية، لضمان عمل قفل الصلاة، والتبنيد، والصامت التلقائي وإلغائه، والتذكيرات بدقة 100%.", "Please enable all required permissions below so Prayer Lock, 4h Ban, Auto-Silent, and Reminders work reliably.")
            textSize = 13f; setTextColor(textPrimary()); gravity = Gravity.CENTER
            setLineSpacing(dp(3).toFloat(), 1.0f)
        })
        col.addView(hdr)

        data class PermRow(val title: String, val desc: String, val granted: Boolean, val onGrant: () -> Unit)
        val rows = listOf(
            PermRow(
                Strings.tr(store.appLanguage, "1. الظهور فوق التطبيقات", "1. Display Over Other Apps"),
                Strings.tr(store.appLanguage, "ضروري لقفل الشاشة وقت الصلاة وتبنيد الـ 4 ساعات.", "Required for Prayer Lock & 4-Hour Ban."),
                hasOverlayPerm()
            ) {
                try {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } catch (_: Exception) { }
            },
            PermRow(
                Strings.tr(store.appLanguage, "2. الوصول لإحصائيات الاستخدام", "2. Usage Access"),
                Strings.tr(store.appLanguage, "لو ظهر «إعداد محظور»: اضغط زر (فك الحظر) أسفل ← الثلاث نقاط (⋮) ← السماح بالإعدادات المحظورة، ثم ارجع وفعّله.", "If Restricted: tap Unlock below → 3 dots (⋮) → Allow restricted settings, then enable."),
                hasUsagePerm()
            ) {
                try { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } catch (_: Exception) { }
            },
            PermRow(
                Strings.tr(store.appLanguage, "3. صلاحية عدم الإزعاج والصامت", "3. Do Not Disturb Access"),
                Strings.tr(store.appLanguage, "ضروري لكتم الهاتف وقت الإقامة وإلغاء الصامت تلقائيًا بعد الصلاة.", "Required to mute during Iqama & auto-unmute after prayer."),
                hasDndPerm()
            ) {
                try { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) } catch (_: Exception) { }
            },
            PermRow(
                Strings.tr(store.appLanguage, "4. استثناء البطارية في الخلفية (اختياري)", "4. Battery Optimization (Optional)"),
                Strings.tr(store.appLanguage, "اختياري (لا يمنع فتح التطبيق) — يُنصح بتفعيله إن أمكن لثبات التذكير.", "Optional (not required to enter) — recommended for 24/7 alerts."),
                hasBatteryIgnorePerm()
            ) {
                try {
                    val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
                    startActivity(i)
                } catch (_: Exception) {
                    try {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                    } catch (_: Exception) { }
                }
            }
        )

        rows.forEach { r ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), if (r.granted) "#10B981" else "#EF4444", 20)
                setPadding(dp(14), dp(12), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            card.addView(TextView(this).apply {
                text = if (r.granted) "✅" else "❌"
                textSize = 22f; gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { marginEnd = dp(10) }
            })
            val txtCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            txtCol.addView(TextView(this).apply {
                text = r.title; textSize = 14f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (r.granted) Color.parseColor("#10B981") else textPrimary())
            })
            txtCol.addView(TextView(this).apply {
                text = r.desc; textSize = 11.5f; setTextColor(textMuted())
            })
            card.addView(txtCol)

            if (!r.granted) {
                card.addView(TextView(this).apply {
                    text = Strings.tr(store.appLanguage, "تفعيل", "Enable")
                    textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                    background = gradientBg("#DC2626", "#EF4444", 14)
                    setPadding(dp(12), dp(8), dp(12), dp(8))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) }
                    setOnClickListener { r.onGrant() }
                })
            } else {
                card.addView(TextView(this).apply {
                    text = Strings.tr(store.appLanguage, "مفعّل ✓", "Active ✓")
                    textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981"))
                    setPadding(dp(8), dp(6), dp(8), dp(6))
                })
            }
            col.addView(card)
        }

        val checkBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "🔄 التحقق من الصلاحيات والدخول للتطبيق", "🔄 Verify Permissions & Enter App")
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradientBg("#0284C7", "#10B981", 18)
            setPadding(dp(16), dp(13), dp(16), dp(13))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            setOnClickListener {
                if (areAllRequiredPermissionsGranted()) {
                    Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "✅ تم تفعيل جميع الصلاحيات بنجاح!", "✅ All permissions granted!"), Toast.LENGTH_SHORT).show()
                    renderTab(0)
                } else {
                    Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "⚠️ يرجى تفعيل جميع الصلاحيات التي بجانبها ❌ أولًا", "⚠️ Please enable all ❌ permissions first"), Toast.LENGTH_SHORT).show()
                    renderTab(currentTab)
                }
            }
        }
        col.addView(checkBtn)

        val appInfoBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "🔓 فك حظر الإعدادات المحظورة (معلومات التطبيق ← ⋮)", "🔓 Unlock Restricted Settings (App Info → ⋮)")
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradientBg("#D97706", "#F59E0B", 16)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
            setOnClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                } catch (_: Exception) { }
            }
        }
        col.addView(appInfoBtn)

        val guideBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "📖 دليل فك حظر «الإعداد المقيد» على كل الهواتف (تكنو / شاومي / سامسونج...)", "📖 How to Unlock Restricted Settings (Tecno / Xiaomi / Samsung...)")
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradientBg("#0284C7", "#0EA5E9", 16)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            setOnClickListener {
                val guideMsg = if (ar)
                    "📱 هواتف Tecno / Infinix / Itel (مثل Tecno Spark):\n" +
                    "1. اضغط زر «افتح معلومات التطبيق الآن» بالأسفل.\n" +
                    "2. اضغط الثلاث نقاط (⋮) في أعلى الزاوية.\n" +
                    "3. اختر «السماح بالإعدادات المقيدة» وأكد ببصمتك أو رمز الهاتف.\n" +
                    "4. ارجع للتطبيق واضغط «تفعيل» أمام إحصائيات الاستخدام.\n\n" +
                    "📱 هواتف Xiaomi / Redmi / Poco:\n" +
                    "1. افتح «معلومات التطبيق» وانزل لأسفل الصفحة (أو اضغط ⋮ بالأعلى).\n" +
                    "2. فعّل خيار «السماح بالإعدادات المقيدة» ثم ارجع وفعّل الإذن.\n\n" +
                    "📱 هواتف Samsung / Oppo / Realme / Vivo:\n" +
                    "1. افتح «معلومات التطبيق» ← اضغط الثلاث نقاط (⋮) بالأعلى.\n" +
                    "2. اختر «السماح بالإعدادات المقيدة» (Allow restricted settings) ثم ارجع وفعّل الإذن."
                else
                    "📱 Tecno / Infinix / Samsung / Oppo / Realme / Android 13+:\n" +
                    "1. Tap 'Open App Info Now' below.\n" +
                    "2. Tap the 3 dots (⋮) in the top corner.\n" +
                    "3. Select 'Allow restricted settings' and confirm with PIN/fingerprint.\n" +
                    "4. Return and enable Usage Access.\n\n" +
                    "📱 Xiaomi / Redmi / Poco:\n" +
                    "Open App Info → scroll to bottom → enable 'Allow restricted settings'."
                showCurvedNeonDialog(
                    title = Strings.tr(store.appLanguage, "📖 دليل فك حظر الإعدادات المقيدة", "📖 Restricted Settings Guide"),
                    message = guideMsg,
                    neonHex = "#38BDF8",
                    positiveText = Strings.tr(store.appLanguage, "🔓 افتح معلومات التطبيق الآن", "🔓 Open App Info Now"),
                    negativeText = Strings.tr(store.appLanguage, "إغلاق", "Close")
                ) {
                    try {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                    } catch (_: Exception) { }
                }
            }
        }
        col.addView(guideBtn)

        val skipBtn = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "⏭️ دخول للتطبيق الآن (تفعيل الباقي لاحقًا)", "⏭️ Enter App Now (Enable Rest Later)")
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(textMuted()); gravity = Gravity.CENTER
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 16)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            setOnClickListener {
                permissionsGateSkipped = true
                renderTab(0)
            }
        }
        col.addView(skipBtn)
        scroll.addView(col)
        return scroll
    }

    private var lastGlobalConfigSyncMs: Long = 0L

    private fun syncGlobalDevConfigFromCloud(throttled: Boolean) {
        val now = System.currentTimeMillis()
        if (throttled && (now - lastGlobalConfigSyncMs) < 5_000L) return
        lastGlobalConfigSyncMs = now
        Thread {
            val cfg = com.muslimtimekeeper.app.core.FamilyCloudSync.fetchGlobalDevConfig() ?: return@Thread
            var changed = false
            var shellChanged = false
            if (cfg.season != null && cfg.season != store.seasonThemeOverride) {
                store.seasonThemeOverride = cfg.season
                changed = true; shellChanged = true
            }
            if (cfg.khatmahEnabled != null && cfg.khatmahEnabled != store.khatmahSystemEnabled) {
                store.khatmahSystemEnabled = cfg.khatmahEnabled
                changed = true; shellChanged = true
            }
            if (cfg.ramadanGmEnabled != null && cfg.ramadanGmEnabled != store.ramadanGmEnabled) {
                store.ramadanGmEnabled = cfg.ramadanGmEnabled
                changed = true
            }
            if (cfg.examFeatureEnabled != null && cfg.examFeatureEnabled != store.examFeatureEnabled) {
                store.examFeatureEnabled = cfg.examFeatureEnabled
                changed = true; shellChanged = true
            }
            if (changed) {
                uiHandler.post {
                    if (!isFinishing && !isDestroyed && ::contentContainer.isInitialized) {
                        if (shellChanged) buildShell()
                        renderTab(currentTab)
                    }
                }
            }
        }.start()
    }

    private var lastFamilyResumeSyncMs = 0L

    private fun autoSyncFamilyIfOnline() {
        if (store.familyCode.length < 4) return
        val now = System.currentTimeMillis()
        if (now - lastFamilyResumeSyncMs < 30_000L) return
        lastFamilyResumeSyncMs = now
        Thread {
            try {
                if (store.isParentRole) {
                    com.muslimtimekeeper.app.core.FamilyCloudSync.fetchLinkedChildren(store.familyCode)
                } else {
                    com.muslimtimekeeper.app.core.FamilyCloudSync.uploadChildTelemetry(this@MainActivity, store)
                    com.muslimtimekeeper.app.core.FamilyCloudSync.pollAndExecuteRemoteCommand(store)
                }
            } catch (_: Exception) { }
        }.start()
    }

    override fun onStop() {
        try { activeDevPageDialog?.dismiss(); activeDevPageDialog = null } catch (_: Exception) { }
        super.onStop()
        // Auto-exit any open Adhkar section when leaving/closing the app so next launch starts fresh
        com.muslimtimekeeper.app.ui.compose.screens.AdhkarLiveSessionCache.clearAllOnAppExit()
        store.activeAdhkarSectionId = -2
        adhkarMenuOpen = true
        if (store.isDeveloperMode) {
            store.isDeveloperMode = false
            devPreviewLevel = 0
            try { activeDevPageDialog?.dismiss() } catch (_: Exception) { }
            activeDevPageDialog = null
        }
    }

    override fun onResume() {
        super.onResume()
        if (skipNextResumeRender) {
            skipNextResumeRender = false
            return
        }
        uiHandler.postDelayed({
            try { ContextCompat.startForegroundService(this, Intent(this, GuardianService::class.java)) } catch (_: Exception) { }
            syncGlobalDevConfigFromCloud(throttled = true)
            autoSyncFamilyIfOnline()
        }, 300L)
        if (::contentContainer.isInitialized) {
            if (currentTab != 0 && currentTab != 4 && !(currentTab == 6 && activeAiChatBox?.isAttachedToWindow == true)) {
                renderTab(currentTab)
            }
        }
    }

    private fun findFirstScrollView(v: View?): ScrollView? {
        if (v == null) return null
        if (v is ScrollView) return v
        if (v is android.view.ViewGroup) {
            for (i in 0 until v.childCount) {
                val found = findFirstScrollView(v.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    private fun renderTab(index: Int) {
        val isSameTab = (index == currentTab && ::contentContainer.isInitialized && contentContainer.childCount > 0)
        if (isSameTab) {
            cachedComposeTabs.remove(index)
        }
        val savedScrollY = if (isSameTab) {
            findFirstScrollView(contentContainer.getChildAt(0))?.scrollY ?: 0
        } else 0
        if (index != 4) selectedPrayerKey = null
        currentTab = index
        composeSelectedTab.intValue = index
        liveTimerTv = null; livePctTv = null; liveBar = null; liveMosqueSky = null
        activeAiChatBox = null; activeAiChatScroll = null; activeAiSendBtn = null; activeAiTypingRow = null; activeAiHistoryBadge = null
        if (!permissionsGateSkipped && !areAllRequiredPermissionsGranted()) {
            liquidNavBar?.visibility = View.GONE
            composeBottomNavView?.visibility = View.GONE
            radialHubView?.collapseMenu()
            radialHubView?.visibility = View.GONE
            contentContainer.removeAllViews()
            contentContainer.addView(buildPermissionsGateView())
            return
        }
        liquidNavBar?.visibility = View.VISIBLE
        composeBottomNavView?.visibility = View.VISIBLE
        radialHubView?.collapseMenu()
        radialHubView?.visibility = if (index == 0) View.VISIBLE else View.GONE
        liquidNavBar?.selectTab(index, animate = true)
        val pageView = when (index) {
            0 -> cachedComposeTabs.getOrPut(0) { buildComposeHomeTab() }
            1 -> buildQuranTab()
            2 -> if (adhkarMenuOpen || adhkarCategory in 0..6 || adhkarCategory == 9) buildComposeAdhkarTab() else buildTasbeehTab()
            3 -> buildScheduleTab()
            4 -> if (selectedPrayerKey == null) cachedComposeTabs.getOrPut(4) { buildPrayerTab() } else buildPrayerTab()
            5 -> buildManageTab()
            else -> buildMuslimAiTab()
        }
        (pageView.parent as? ViewGroup)?.removeView(pageView)
        contentContainer.removeAllViews()
        pageView.alpha = if (isSameTab) 1f else 0f
        if (!isSameTab) {
            pageView.translationY = dp(16).toFloat()
            pageView.scaleX = 0.985f
            pageView.scaleY = 0.985f
        }
        contentContainer.addView(pageView)
        if (!isSameTab) {
            val startTy = dp(16).toFloat()
            // Start animation right after the first measure/layout pass so frame 1 never stutters!
            pageView.post {
                SmoothFrameAnim.run(pageView, 260L, onUpdate = { raw ->
                    val e = SmoothFrameAnim.easeOutCubic(raw)
                    pageView.alpha = e
                    pageView.translationY = startTy * (1f - e)
                    val sc = 0.985f + 0.015f * e
                    pageView.scaleX = sc
                    pageView.scaleY = sc
                })
                // Staggered entrance cascade for top-level cards inside classic ScrollView tabs
                val firstChild = (pageView as? ScrollView)?.getChildAt(0) as? LinearLayout
                    ?: (pageView as? LinearLayout)
                if (firstChild != null) {
                    val maxCascade = minOf(firstChild.childCount, 8)
                    val cardStartTy = dp(18).toFloat()
                    for (ci in 0 until maxCascade) {
                        val card = firstChild.getChildAt(ci) ?: continue
                        card.alpha = 0f
                        card.translationY = cardStartTy
                        SmoothFrameAnim.run(
                            view = card,
                            durationMs = 240L,
                            delayMs = (ci * 36L).coerceAtMost(210L),
                            onUpdate = { raw ->
                                val e = SmoothFrameAnim.easeOutCubic(raw)
                                card.alpha = e
                                card.translationY = cardStartTy * (1f - e)
                            }
                        )
                    }
                }
            }
        }
        if (isSameTab && savedScrollY > 0) {
            findFirstScrollView(pageView)?.let { sv ->
                sv.post { sv.scrollTo(0, savedScrollY) }
            }
        }
        if (index == 0 || index == 3) updateLiveTimerUi()
    }

    private fun updateLiveTimerUi() {
        if (!store.dailyTimerEnabled) {
            liveTimerTv?.text = if (store.isArabic) "مغلق" else "OFF"
            livePctTv?.text = if (store.isArabic) "مغلق" else "OFF"
            liveBar?.progress = 0
            return
        }
        val totalSec = maxOf(1, store.dailyPhoneLimitMinutes * 60)
        val usedSec = store.phoneSecondsUsedToday.coerceAtLeast(0)
        val remSec = maxOf(0, totalSec - usedSec)
        val remFmt = String.format(Locale.US, "%02d:%02d:%02d", remSec / 3600, (remSec % 3600) / 60, remSec % 60)
        val usedFmt = String.format(Locale.US, "%02d:%02d:%02d", usedSec / 3600, (usedSec % 3600) / 60, usedSec % 60)
        liveTimerTv?.text = if (currentTab == 3) {
            if (store.isArabic) "⏱️ المستخدم: $usedFmt  •  المتبقي: $remFmt" else "⏱️ Used: $usedFmt • Left: $remFmt"
        } else remFmt
        val pct = ((usedSec * 100.0) / totalSec).toInt().coerceIn(0, 100)
        livePctTv?.text = "$pct%"
        liveBar?.progress = pct
    }

    private fun makeCard(title: String? = null, borderHex: String? = null): LinearLayout {
        val season = activeSeason()
        val effectiveBorder = borderHex ?: when (season) {
            "RAMADAN" -> "#D97706"
            "EID" -> "#10B981"
            else -> null
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = when (season) {
                "RAMADAN" -> gradientBg("#CC1D1144", "#CC120B2E", 18).apply { setStroke(dp(1), Color.parseColor(effectiveBorder ?: "#D97706")) }
                "EID" -> gradientBg("#CC0B332E", "#CC072420", 18).apply { setStroke(dp(1), Color.parseColor(effectiveBorder ?: "#F59E0B")) }
                else -> cardBg(borderHex)
            }
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
            if (title != null) addView(TextView(this@MainActivity).apply {
                text = when (season) {
                    "RAMADAN" -> "۞ $title ۞"
                    "EID" -> "✨ $title ✨"
                    else -> title
                }
                textSize = 15f
                setTypeface(if (season != "NORMAL") Typeface.SERIF else null, Typeface.BOLD)
                setTextColor(accentCol())
                setPadding(0, 0, 0, dp(10))
            })
        }
    }

    private fun makeBtn(label: String, c1: String, c2: String, fgHex: String = "#FFFFFF", onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label; background = gradientBg(c1, c2, 12); setTextColor(Color.parseColor(fgHex)); isAllCaps = false; textSize = 13.5f; setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)).apply { topMargin = dp(10) }
            setOnClickListener { onClick() }
        }
    }

    // --- Tab 0: Emerald Hero Card (Matching User's Reference Screenshots — No Pomodoro!) ---
    private fun buildComposeHomeTab(): View {
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setContent {
                MiqatTheme(
                    darkTheme = isUiDark(),
                    isRtl = Strings.isRtl(store.appLanguage),
                    seasonalTheme = currentSeasonalTheme()
                ) {
                    HomeComposeScreen(
                        store = store,
                        userAvatarBitmap = loadUserAvatarBitmap(),
                        onAvatarClick = {},
                        activeSeason = activeSeason(),
                        onOpenQuran = { quranMenuOpen = true; renderTab(1) },
                        onOpenAdhkar = { adhkarMenuOpen = true; renderTab(2) },
                        onOpenTasbeeh = { adhkarCategory = 9; adhkarMenuOpen = false; renderTab(2) },
                        onOpenQibla = { renderTab(4) },
                        onOpenSchedule = { renderTab(3) },
                        onOpenPrayerTab = { renderTab(4) },
                        onOpenMuslimAi = { renderTab(6) },
                        onOpenBadges = { adhkarCategory = 13; adhkarMenuOpen = false; renderTab(2) },
                        onOpenManage = { manageSubTab = 0; renderTab(5) },
                        onOpenDemoTour = { showAppDemoDialog(afterDemoContinueSetup = false) },
                        onOpenDailyReport = { showDailyReportDialog() },
                        onOpenWeeklyReport = { showWeeklyReportDialog() }
                    )
                }
            }
        }
    }

    private fun buildComposeAdhkarTab(): View {
        val initialSec: Int? = when {
            adhkarMenuOpen -> null
            adhkarCategory == 9 -> -1
            adhkarCategory == 1 -> 0
            adhkarCategory == 2 -> 1
            adhkarCategory == 0 -> 2
            adhkarCategory == 3 -> 3
            adhkarCategory == 4 -> 4
            adhkarCategory == 5 -> 5
            adhkarCategory == 6 -> 6
            else -> null
        }
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setContent {
                MiqatTheme(
                    darkTheme = isUiDark(),
                    isRtl = Strings.isRtl(store.appLanguage),
                    seasonalTheme = currentSeasonalTheme()
                ) {
                    AdhkarComposeScreen(
                        store = store,
                        initialSectionId = initialSec,
                        onOpenSpecialSection = { specialCat ->
                            adhkarCategory = specialCat
                            adhkarMenuOpen = false
                            renderTab(2)
                        }
                    )
                }
            }
        }
    }

    private fun buildHomeTab(): View {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(24)) }

        // 0. Native 60fps Hardware-Accelerated 3D-Tilt Rank & Shield Card (Zero WebView Flicker or Scroll Tearing!)
        run {
            val ar3d = store.isArabic
            val season3d = activeSeason()
            val pts = store.obediencePoints
            val effectiveGmPts = RanksManager.getEffectiveRamadanGmPoints(pts, store.ramadanGmPoints)
            val showGmOnHome = (store.ramadanGmEnabled || season3d == "RAMADAN") && effectiveGmPts >= 500
            val lvl = if (showGmOnHome) RanksManager.getCurrentRamadanGmLevel(effectiveGmPts) else RanksManager.getCurrentLevel(pts)
            val lvlDef = if (showGmOnHome) RanksManager.ramadanGrandMasterLevels[lvl - 1] else RanksManager.getCurrentLevelDef(pts)
            val lvlStart = if (showGmOnHome) ((lvl - 1) * RanksManager.RAMADAN_GM_POINTS_PER_LEVEL) else RanksManager.getLevelStartPoints(lvl)
            val lvlEnd = if (showGmOnHome) (lvl * RanksManager.RAMADAN_GM_POINTS_PER_LEVEL) else RanksManager.getLevelEndPoints(lvl)
            val nextThresh = if (showGmOnHome) {
                RanksManager.ramadanGrandMasterLevels.flatMap { it.badges }.map { it.requiredTotal }.firstOrNull { it > effectiveGmPts } ?: 10000
            } else RanksManager.getNextTotalThreshold(pts)
            val activeBadge = if (showGmOnHome) RanksManager.getActiveRamadanGmBadge(effectiveGmPts) else RanksManager.getActiveBadge(pts)
            val curMetricPts = if (showGmOnHome) effectiveGmPts else pts
            val pct = (((curMetricPts - lvlStart).coerceAtLeast(0).toFloat() / (lvlEnd - lvlStart).coerceAtLeast(1).toFloat()) * 100f).toInt().coerceIn(4, 100)

            val cardBg = when {
                showGmOnHome || season3d == "RAMADAN" -> gradientBg("#DD0E1B31", "#DD091322", 24).apply { setStroke(dp(1), Color.parseColor("#AAD4AF37")) }
                season3d == "EID" -> gradientBg("#064E3B", "#B45309", 22).apply { setStroke(dp(2), Color.parseColor("#FDE047")) }
                else -> gradientBg(if (isUiDark()) "#0F2942" else "#0284C7", if (isUiDark()) "#164E63" else "#0E7490", 22).apply {
                    setStroke(dp(1), Color.parseColor("#557DD3FC"))
                }
            }
            val rank3dCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBg
                elevation = dp(8).toFloat()
                cameraDistance = 6000f * resources.displayMetrics.density
                setPadding(dp(15), dp(14), dp(15), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
                setOnTouchListener { v, ev ->
                    when (ev.action) {
                        MotionEvent.ACTION_MOVE -> {
                            val nx = (ev.x / v.width.coerceAtLeast(1)) - 0.5f
                            val ny = (ev.y / v.height.coerceAtLeast(1)) - 0.5f
                            v.rotationY = (nx * 8f).coerceIn(-6f, 6f)
                            v.rotationX = (-ny * 8f).coerceIn(-6f, 6f)
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.animate().rotationX(0f).rotationY(0f).setDuration(180L).start()
                        }
                    }
                    false
                }
            }

            val topRow3d = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            }
            val shieldSpotFrame = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(172), dp(164)).apply { bottomMargin = dp(6) }
            }
            shieldSpotFrame.addView(ShieldAuraBackdrop(this).apply {
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            })
            val heroShieldIv = ImageView(this).apply {
                setImageResource(RanksManager.getDrawableResId(this@MainActivity, activeBadge.drawableName))
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = FrameLayout.LayoutParams(dp(140), dp(140), Gravity.CENTER)
                setOnClickListener {
                    val zoomBox = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(dp(22), dp(22), dp(22), dp(18))
                        background = solidBg(if (isUiDark()) "#0F172A" else "#FBF7EE", 22, "#F59E0B")
                    }
                    zoomBox.addView(ImageView(this@MainActivity).apply {
                        setImageResource(RanksManager.getDrawableResId(this@MainActivity, activeBadge.drawableName))
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        layoutParams = LinearLayout.LayoutParams(dp(220), dp(220)).apply { bottomMargin = dp(12) }
                    })
                    zoomBox.addView(TextView(this@MainActivity).apply {
                        text = if (ar3d) activeBadge.titleAr else activeBadge.titleEn
                        textSize = 19f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); gravity = Gravity.CENTER
                    })
                    zoomBox.addView(TextView(this@MainActivity).apply {
                        text = if (ar3d) "المستوى $lvl • ${lvlDef.nameAr}  (${activeBadge.requiredTotal} نقطة)" else "Level $lvl • ${lvlDef.nameEn} (${activeBadge.requiredTotal} pts)"
                        textSize = 13f; setTextColor(Color.parseColor("#F59E0B")); gravity = Gravity.CENTER; setPadding(0, dp(4), 0, dp(6))
                    })
                    zoomBox.addView(TextView(this@MainActivity).apply {
                        text = if (ar3d) activeBadge.reqAr else activeBadge.reqEn
                        textSize = 12.5f; setTextColor(textMuted()); gravity = Gravity.CENTER
                    })
                    val zDlg = AlertDialog.Builder(this@MainActivity).setView(zoomBox).setPositiveButton(if (ar3d) "إغلاق" else "Close", null).create()
                    zDlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
                    zDlg.show()
                }
            }
            shieldSpotFrame.addView(heroShieldIv)
            topRow3d.addView(shieldSpotFrame)
            val infoCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            infoCol.addView(TextView(this).apply {
                text = if (showGmOnHome) (if (ar3d) "🌙 ${lvlDef.nameAr}" else "🌙 ${lvlDef.nameEn}") else (if (ar3d) "المستوى $lvl • ${lvlDef.nameAr}" else "Level $lvl • ${lvlDef.nameEn}")
                textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A"))
                background = solidBg("#33F59E0B", 20, "#99F59E0B")
                setPadding(dp(10), dp(2), dp(10), dp(2))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) }
            })
            infoCol.addView(TextView(this).apply {
                text = if (ar3d) activeBadge.titleAr else activeBadge.titleEn
                textSize = 18.5f; setTypeface(null, Typeface.BOLD); setTextColor(if (isUiDark()) Color.WHITE else textPrimary()); gravity = Gravity.CENTER
            })
            val pBarBg = FrameLayout(this).apply {
                background = solidBg("#660F172A", 10)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply { topMargin = dp(6); bottomMargin = dp(4) }
            }
            pBarBg.addView(View(this).apply {
                background = gradientBg("#F59E0B", "#FDE047", 10)
                layoutParams = FrameLayout.LayoutParams((dp(210) * pct / 100).coerceAtLeast(dp(12)), FrameLayout.LayoutParams.MATCH_PARENT)
            })
            infoCol.addView(pBarBg)
            infoCol.addView(TextView(this).apply {
                text = if (showGmOnHome) {
                    if (ar3d) "$effectiveGmPts / $nextThresh نقطة رمضانية (نهاية جراند ماستر $lvl عند $lvlEnd)" else "$effectiveGmPts / $nextThresh Ramadan pts (GM$lvl ends at $lvlEnd)"
                } else {
                    if (ar3d) "$pts / $nextThresh نقطة للوسام القادم (المستوى التالي عند $lvlEnd)" else "$pts / $nextThresh pts (next level at $lvlEnd)"
                }
                textSize = 10.5f; setTextColor(Color.parseColor("#E2E8F0"))
            })
            topRow3d.addView(infoCol)
            rank3dCard.addView(topRow3d)

            val kpiRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            fun addKpi(icon: String, value: String, label: String) {
                val box = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = solidBg("#440F172A", 14, "#33FFFFFF")
                    setPadding(dp(6), dp(7), dp(6), dp(7))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                }
                box.addView(TextView(this).apply { text = icon; textSize = 13f; gravity = Gravity.CENTER })
                box.addView(TextView(this).apply { text = value; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A")); gravity = Gravity.CENTER })
                box.addView(TextView(this).apply { text = label; textSize = 10.5f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.CENTER })
                kpiRow.addView(box)
            }
            addKpi("⭐", pts.toString(), if (ar3d) "نقاط طاعتك" else "Points")
            addKpi("📿", store.totalTasbeehCount.toString(), if (ar3d) "التسبيحات" else "Tasbeeh")
            addKpi(if (showGmOnHome) "👑" else "🏆", if (showGmOnHome) "GM $lvl / 5" else "$lvl / ${RanksManager.MAX_LEVEL}", if (showGmOnHome) (if (ar3d) "جراند ماستر" else "Grand Master") else (if (ar3d) "المستوى" else "Level"))
            rank3dCard.addView(kpiRow)
            rank3dCard.addView(makeBtn(
                if (ar3d) "🏆 عرض خانة الإنجازات والأوسمة" else "🏆 Open Achievements & Badges",
                if (season3d == "RAMADAN") "#B47B19" else "#0284C7",
                if (season3d == "RAMADAN") "#D4AF37" else "#0EA5E9"
            ) {
                adhkarCategory = 13; adhkarMenuOpen = false; renderTab(2)
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38)).apply { topMargin = dp(10) }; textSize = 12.5f })

            col.addView(rank3dCard)
        }

        // 1. Seasonal Hero Greeting Card (with Hanging Ramadan Lanterns or Eid Bunting/Kahk/Eidiya on the Card itself!)
        val seasonNow = activeSeason()
        val heroBg = when (seasonNow) {
            "RAMADAN" -> gradientBg("#DD101E36", "#DD091322", 24).apply { setStroke(dp(1), Color.parseColor("#AAD4AF37")) }
            "EID" -> gradientBg("#064E3B", "#B45309", 22).apply { setStroke(dp(2), Color.parseColor("#FDE047")) }
            else -> gradientBg(if (isUiDark()) "#880F2942" else "#B80284C7", if (isUiDark()) "#780C4A6E" else "#A80369A1", 22).apply { setStroke(dp(1), Color.parseColor("#557DD3FC")) }
        }
        val heroFrame = FrameLayout(this).apply {
            background = heroBg
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(16) }
        }
        val heroTopPad = if (seasonNow != "NORMAL") dp(42) else dp(18)
        val heroSidePad = if (seasonNow != "NORMAL") dp(36) else dp(18)
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(heroSidePad, heroTopPad, heroSidePad, dp(18))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        }
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greetWord = when (seasonNow) {
            "RAMADAN" -> if (store.isArabic) "🏮 رمضان كريم ومبارك" else "🏮 Ramadan Kareem"
            "EID" -> if (store.isArabic) "🎉 عيد سعيد ومبارك" else "🎉 Eid Mubarak"
            else -> if (store.isArabic) (if (hour < 12) "☀️ صباح الخير" else "🌙 مساء الخير") else (if (hour < 12) "☀️ Good Morning" else "🌙 Good Evening")
        }
        val displayName = store.userName.ifBlank { if (store.isArabic) "أنس" else "Anas" }

        hero.addView(TextView(this).apply {
            text = greetWord; textSize = 13.5f
            setTypeface(if (seasonNow != "NORMAL") Typeface.SERIF else null, Typeface.BOLD)
            setTextColor(if (seasonNow != "NORMAL") Color.parseColor("#FDE68A") else Color.parseColor("#D1FAE5"))
            gravity = if (seasonNow != "NORMAL") Gravity.CENTER else Gravity.START
        })
        val nameRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (seasonNow != "NORMAL") Gravity.CENTER else Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
            setOnClickListener { promptUserName() }
        }
        val homeAvatarRing = FrameLayout(this).apply {
            background = gradientBg("#66FFFFFF", "#4438BDF8", 28)
            setPadding(dp(2), dp(2), dp(2), dp(2))
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(10) }
            addView(makeSenderAvatarView(true, 44).apply {
                layoutParams = FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER)
            })
        }
        nameRow.addView(homeAvatarRing)
        val nameTv = TextView(this).apply {
            text = if (seasonNow != "NORMAL") "۞ $displayName ۞" else displayName
            textSize = 24f
            setTypeface(if (seasonNow != "NORMAL") Typeface.SERIF else null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            alpha = 0f
            translationX = if (store.isArabic) 28f else -28f
            animate().alpha(1f).translationX(0f).setDuration(550L).setInterpolator(OvershootInterpolator(1.2f)).start()
        }
        val waveHandTv = TextView(this).apply {
            text = " 👋"
            textSize = 23f
            pivotX = dp(12).toFloat()
            pivotY = dp(20).toFloat()
            // Cheerful continuous waving hand animation!
            ObjectAnimator.ofFloat(this, "rotation", -14f, 22f).apply {
                duration = 650L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                start()
            }
        }
        nameRow.addView(nameTv)
        nameRow.addView(waveHandTv)
        hero.addView(nameRow)
        val dateFmt = SimpleDateFormat("EEEE • dd MMMM", if (store.isArabic) Locale("ar") else Locale.US)
        hero.addView(TextView(this).apply { text = dateFmt.format(Date()); textSize = 12f; setTextColor(Color.parseColor("#A7F3D0")); setPadding(0, 0, 0, dp(14)) })

        // 4 Mini Translucent Stat Pills inside Emerald Hero (just like reference image!)
        val nextP = PrayerCalculator.getNextPrayer(store.latitude, store.longitude, store.timezoneOffset, store.isArabic)
        val timeFmt = SimpleDateFormat("hh:mm", Locale.US)

        val pillsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun addMiniPill(valText: String, lblText: String, captureTimer: Boolean = false) {
            val pill = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = GradientDrawable().apply { setColor(Color.argb(46, 255, 255, 255)); cornerRadius = dp(14).toFloat() }
                setPadding(dp(6), dp(10), dp(6), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
            }
            val vTv = TextView(this).apply {
                text = valText; textSize = if (captureTimer) 13.5f else 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            }
            if (captureTimer) liveTimerTv = vTv
            pill.addView(vTv)
            pill.addView(TextView(this).apply { text = lblText; textSize = 10f; setTextColor(Color.parseColor("#D1FAE5")); gravity = Gravity.CENTER })
            pillsRow.addView(pill)
        }
        addMiniPill("03:00:00", if (store.isArabic) "المتبقي" else "Left", true)
        addMiniPill("${nextP.first}\n${timeFmt.format(Date(nextP.second))}", if (store.isArabic) "الصلاة" else "Prayer")
        addMiniPill("${store.getAppRules().size}", if (store.isArabic) "تطبيقات" else "Apps")
        addMiniPill(if (store.webSafetyEnabled) "✓" else "✕", if (store.isArabic) "الويب" else "Web")
        hero.addView(pillsRow)
        // Ramadan Premium Showcase Layout (ONLY when RAMADAN theme is active — matches Left Phone!)
        if (seasonNow == "RAMADAN") {
            val todayPctVal = store.getTaskDayPct(store.todayStr())
            // A. Horizontal "إنجازك اليومي" Glass Card (Text + 76dp Golden Ring)
            val dailyProgRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = solidBg("#66091324", 18, "#66D4AF37")
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(12); bottomMargin = dp(10)
                }
            }
            val dailyTxtCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(10) }
            }
            dailyTxtCol.addView(TextView(this).apply {
                text = if (store.isArabic) "إنجازك اليومي" else "Daily Progress"
                textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            })
            dailyTxtCol.addView(TextView(this).apply {
                text = if (store.isArabic) "تابع التزامك اليومي بالصلوات والأذكار والقرآن • نقاط اليوم: +${store.todayObediencePoints}" else "Track your daily prayers, adhkar & Quran • Today: +${store.todayObediencePoints} pts"
                textSize = 11.5f; setTextColor(Color.parseColor("#CBD5E1")); setPadding(0, dp(3), 0, 0)
            })
            dailyProgRow.addView(dailyTxtCol)
            dailyProgRow.addView(GoldenRingProgressView(this).apply {
                progressPct = todayPctVal
                labelText = ""
                isDarkMode = true
                layoutParams = LinearLayout.LayoutParams(dp(74), dp(74))
            })
            hero.addView(dailyProgRow)

            // B. "مواقيت الصلاة" Glass Card with 5 cells + Solid Brushed-Gold Iftar Countdown Banner
            val prayerStripCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = solidBg("#66091324", 18, "#66D4AF37")
                setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(10)
                }
            }
            val pHdrRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), 0, dp(2), dp(8))
            }
            pHdrRow.addView(TextView(this).apply {
                text = if (store.isArabic) "🕒 مواقيت الصلاة" else "🕒 Prayer Times"
                textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F5D061"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            pHdrRow.addView(TextView(this).apply {
                text = if (store.isArabic) "عرض الكل ›" else "View All ›"
                textSize = 11f; setTextColor(Color.parseColor("#94A3B8"))
                setOnClickListener { renderTab(4) }
            })
            prayerStripCard.addView(pHdrRow)

            val pStripRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val todayPrayersMap = PrayerCalculator.calculateToday(store.latitude, store.longitude, store.timezoneOffset)
            val pShortFmt = SimpleDateFormat("hh:mm", Locale.US)
            for (pk in listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")) {
                val pCal = todayPrayersMap[pk]
                val pCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = solidBg("#5512223A", 10, "#33D4AF37")
                    setPadding(dp(2), dp(6), dp(2), dp(6))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = dp(2); marginEnd = dp(2)
                    }
                }
                pCol.addView(TextView(this).apply {
                    text = PrayerCalculator.localizedName(pk, store.isArabic)
                    textSize = 10f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.CENTER; maxLines = 1
                })
                pCol.addView(TextView(this).apply {
                    text = if (pCal != null) pShortFmt.format(pCal.time) else "--:--"
                    textSize = 11f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                })
                pStripRow.addView(pCol)
            }
            prayerStripCard.addView(pStripRow)

            // Solid Brushed-Gold Iftar / Next Prayer Countdown Banner (exact match to left phone!)
            val maghribMs = todayPrayersMap["Maghrib"]?.timeInMillis ?: 0L
            val diffIftar = maghribMs - System.currentTimeMillis()
            val bannerTitle = if (diffIftar > 0L) (if (store.isArabic) "متبقي للإفطار" else "Time Until Iftar")
                              else (if (store.isArabic) "متبقي لصلاة ${nextP.first}" else "Until ${nextP.first}")
            val bannerTime = if (diffIftar > 0L) PrayerCalculator.formatCountdownHms(diffIftar)
                             else PrayerCalculator.formatCountdownHms((nextP.second - System.currentTimeMillis()).coerceAtLeast(0L))
            val goldBanner = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = gradientBg("#E8C068", "#B87E25", 14)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            }
            goldBanner.addView(TextView(this).apply {
                text = bannerTitle; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#1E1506")); gravity = Gravity.CENTER
            })
            goldBanner.addView(TextView(this).apply {
                text = bannerTime; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0A1124")); gravity = Gravity.CENTER
            })
            prayerStripCard.addView(goldBanner)
            hero.addView(prayerStripCard)

            // C. 2x2 Premium Glass Shortcut Cards (الأذكار | المصحف الشريف / القبلة | الأوسمة)
            fun addRamShortRow(lIcon: String, lTxt: String, lAct: () -> Unit, rIcon: String, rTxt: String, rAct: () -> Unit) {
                val r = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                }
                fun mkTile(ic: String, tx: String, act: () -> Unit) = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
                    background = solidBg("#770E1B31", 14, "#66D4AF37")
                    setPadding(dp(10), dp(11), dp(10), dp(11))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                    setOnClickListener { act() }
                    addView(TextView(this@MainActivity).apply { text = ic; textSize = 16f; setPadding(0, 0, dp(6), 0) })
                    addView(TextView(this@MainActivity).apply { text = tx; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE) })
                }
                r.addView(mkTile(lIcon, lTxt, lAct))
                r.addView(mkTile(rIcon, rTxt, rAct))
                hero.addView(r)
            }
            addRamShortRow(
                "🌙", if (store.isArabic) "الأذكار" else "Adhkar", { adhkarMenuOpen = true; renderTab(2) },
                "📖", if (store.isArabic) "المصحف الشريف" else "Holy Quran", { renderTab(1) }
            )
            addRamShortRow(
                "🧭", if (store.isArabic) "القبلة" else "Qibla", { renderTab(4) },
                "🏆", if (store.isArabic) "الأوسمة" else "Badges", { adhkarCategory = 13; adhkarMenuOpen = false; renderTab(2) }
            )
        }
        heroFrame.addView(hero)
        if (seasonNow != "NORMAL") {
            val heroDecor = SeasonalOverlayView(this).apply {
                seasonMode = seasonNow
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            }
            heroFrame.addView(heroDecor)
        }
        col.addView(heroFrame)
        col.addView(makeBtn(
            if (store.isArabic) "🤖 اسأل مسلم AI (أسئلة دينية والتحقق من الأحاديث)" else "🤖 Ask Muslim AI (Islamic Q&A & Hadith Check)",
            "#0F766E", "#0284C7"
        ) { openMuslimAiDialog() }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)).apply { bottomMargin = dp(12) }
        })

        // 2. Clean 2x5 Circular Quick-Access Grid (Organized Home Hub — ready for Muslim Community!)
        run {
            val arG = store.isArabic
            val gridCard = makeCard(if (arG) "✨ الوصول السريع لأقسام التطبيق" else "✨ Quick Access Hub", "#0EA5E9")
            data class QuickItem(val icon: String, val labelAr: String, val labelEn: String, val bgHex: String, val onTap: () -> Unit)
            val quickItems = listOf(
                QuickItem("📖", "المصحف", "Quran", "#10B981") { renderTab(1) },
                QuickItem("📿", "الأذكار", "Adhkar", "#0284C7") { adhkarMenuOpen = true; renderTab(2) },
                QuickItem("🧿", "السبحة", "Tasbeeh", "#312E81") { adhkarCategory = 9; adhkarMenuOpen = false; renderTab(2) },
                QuickItem("🧭", "القبلة", "Qibla", "#0EA5E9") { renderTab(4) },
                QuickItem("📜", "حدث اليوم", "On This Day", "#D97706") { adhkarCategory = 12; adhkarMenuOpen = false; renderTab(2) },
                QuickItem("⭐", "طاعتك", "Obedience", "#7C3AED") { adhkarCategory = 8; adhkarMenuOpen = false; renderTab(2) },
                QuickItem("🤲", "الدعاء", "Duas", "#0891B2") { adhkarCategory = 10; selectedDuaWirdIdx = -1; adhkarMenuOpen = false; renderTab(2) },
                QuickItem("📚", "الختمة", "Khatmah", "#059669") {
                    if (store.khatmahSystemEnabled) {
                        quranSubTab = 1; renderTab(1)
                    } else {
                        Toast.makeText(this@MainActivity, if (arG) "📖 نظام الختمات يُفعّل في مواسم الخير (من وضع المطور)" else "Khatmah system is seasonal", Toast.LENGTH_SHORT).show()
                    }
                },
                QuickItem("⏰", "الجدول", "Schedule", "#E11D48") { renderTab(3) },
                QuickItem("🏆", "الإنجازات", "Badges", "#CA8A04") { adhkarCategory = 13; adhkarMenuOpen = false; renderTab(2) }
            )
            for (rStart in 0 until quickItems.size step 5) {
                val qRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = if (rStart == 0) dp(12) else dp(2)
                    }
                }
                for (qi in rStart until minOf(rStart + 5, quickItems.size)) {
                    val item = quickItems[qi]
                    val cell = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        setOnClickListener { item.onTap() }
                    }
                    val circle = TextView(this).apply {
                        text = item.icon
                        textSize = 22f
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            if (activeSeason() == "RAMADAN") {
                                setColor(Color.parseColor("#13223A"))
                                setStroke(dp(1), Color.parseColor("#CCD4AF37"))
                            } else {
                                setColor(Color.parseColor(item.bgHex))
                                setStroke(dp(1), Color.parseColor("#66FFFFFF"))
                            }
                        }
                        elevation = dp(4).toFloat()
                        layoutParams = LinearLayout.LayoutParams(dp(50), dp(50)).apply { bottomMargin = dp(5) }
                    }
                    val lbl = TextView(this).apply {
                        text = if (arG) item.labelAr else item.labelEn
                        textSize = 11f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(textPrimary())
                        gravity = Gravity.CENTER
                        maxLines = 1
                    }
                    cell.addView(circle)
                    cell.addView(lbl)
                    qRow.addView(cell)
                }
                gridCard.addView(qRow)
            }
            col.addView(gridCard)
        }

        // 4. Daily & Weekly Usage Reports Card (with Auto-Weekly Reset + Manual Reset!)
        val repCard = makeCard(if (store.isArabic) "📊 تقارير الاستهلاك (اليومي والأسبوعي)" else "📊 Daily & Weekly Usage Reports", "#10B981")
        repCard.addView(TextView(this).apply {
            text = if (store.isArabic) "تابع استهلاكك اليومي والأسبوعي للتطبيقات والإنترنت (يتجدد التقرير الأسبوعي تلقائياً كل أسبوع، ويمكنك التصفير في أي وقت)."
            else "Track daily & weekly app and data usage (weekly report auto-resets each week; manual reset anytime)."
            textSize = 12.5f; setTextColor(textMuted())
        })
        val repBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, dp(4)) }
        repBtnRow.addView(Button(this).apply {
            text = if (store.isArabic) "📅 التقرير اليومي" else "📅 Daily Report"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0284C7", "#0EA5E9", 10)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(5) }
            setOnClickListener { showDailyReportDialog() }
        })
        repBtnRow.addView(Button(this).apply {
            text = if (store.isArabic) "📈 التقرير الأسبوعي" else "📈 Weekly Report"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#059669", "#10B981", 10)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(5) }
            setOnClickListener { showWeeklyReportDialog() }
        })
        repCard.addView(repBtnRow)

        val resetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(4), 0, 0) }
        resetRow.addView(Button(this).apply {
            text = if (store.isArabic) "🔄 تصفير اليوم" else "🔄 Reset Today"
            isAllCaps = false; textSize = 11.5f; setTypeface(null, Typeface.BOLD)
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10); setTextColor(Color.parseColor(btnNeutralFg()))
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(5) }
            setOnClickListener {
                requireParentPin({
                    store.resetTodayUsageOnly()
                    Toast.makeText(this@MainActivity, if (store.isArabic) "✅ تم تصفير استهلاك اليوم والبدء من جديد" else "✅ Today's usage reset", Toast.LENGTH_SHORT).show()
                    renderTab(0)
                })
            }
        })
        resetRow.addView(Button(this).apply {
            text = if (store.isArabic) "🗑️ تصفير الأسبوع" else "🗑️ Reset Week"
            isAllCaps = false; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#B91C1C", "#DC2626", 10)
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginStart = dp(5) }
            setOnClickListener {
                requireParentPin({
                    store.resetWeeklyUsage()
                    Toast.makeText(this@MainActivity, if (store.isArabic) "✅ تم تصفير التقرير الأسبوعي بالكامل" else "✅ Weekly report reset", Toast.LENGTH_SHORT).show()
                    renderTab(0)
                })
            }
        })
        repCard.addView(resetRow)
        col.addView(repCard)

        // 3. Quick Reset Card
        col.addView(makeBtn(s("reset_today"), btnNeutralBg(), btnNeutralBg(), btnNeutralFg()) {
            requireParentPin { store.resetAllToday(); renderTab(0) }
        })

        updateLiveTimerUi()
        scroll.addView(col)
        return scroll
    }

    private fun showDailyReportDialog() {
        val ar = store.isArabic
        val now = System.currentTimeMillis()
        val preciseDaily = UsagePrecisionHelper.queryDailyPrecise(this, store, now)
        val appMap = preciseDaily.appDurationsMs
        val totalMs = preciseDaily.totalMs

        val topApps = appMap.entries.sortedByDescending { it.value }.take(10)
        val phoneMin = if (totalMs > 0L) (totalMs / 60_000L).toInt() else (store.phoneSecondsUsedToday / 60)
        val dataMb = store.dataUsedTodayBytes / (1024.0 * 1024.0)
        val taskPct = store.getTaskDayPct(store.todayStr())

        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12)) }
        col.addView(TextView(this).apply {
            text = if (ar) "⏱️ وقت الشاشة اليوم: ${phoneMin / 60} س ${phoneMin % 60} د\n📶 استهلاك الإنترنت اليوم: ${String.format(Locale.US, "%.1f", dataMb)} MB\n✅ إنجاز مهام الجدول اليوم: $taskPct%"
            else "⏱️ Screen Time Today: ${phoneMin / 60}h ${phoneMin % 60}m\n📶 Data Today: ${String.format(Locale.US, "%.1f", dataMb)} MB\n✅ Tasks Completed: $taskPct%"
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            setPadding(0, 0, 0, dp(10))
        })

        col.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "📱 أكثر التطبيقات استخداماً اليوم:", "📱 Top Apps Used Today:")
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); setPadding(0, 0, 0, dp(6))
        })
        if (topApps.isEmpty()) {
            col.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "لا يوجد استهلاك مسجّل حتى الآن اليوم.", "No app usage recorded yet today.")
                textSize = 13f; setTextColor(textMuted())
            })
        } else {
            val pm = packageManager
            for ((pkg, ms) in topApps) {
                val appName = try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (_: Exception) { pkg.substringAfterLast('.') }
                val mins = (ms / 60_000L).toInt()
                col.addView(TextView(this).apply {
                    text = "• $appName — ${Strings.tr(store.appLanguage, "$mins دقيقة", "$mins min")}"
                    textSize = 13f; setTextColor(textPrimary()); setPadding(0, dp(3), 0, dp(3))
                })
            }
        }
        scroll.addView(col)
        AlertDialog.Builder(this)
            .setTitle(Strings.tr(store.appLanguage, "📅 تقرير الاستهلاك اليومي", "📅 Daily Usage Report"))
            .setView(scroll)
            .setPositiveButton(Strings.tr(store.appLanguage, "إغلاق", "Close"), null)
            .setNeutralButton(Strings.tr(store.appLanguage, "🔄 تصفير اليوم", "🔄 Reset Today")) { _, _ ->
                requireParentPin({ store.resetTodayUsageOnly(); renderTab(0) })
            }
            .show()
    }

    private fun showWeeklyReportDialog() {
        val ar = store.isArabic
        val dayMs = 24L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        // v5.5.0: Exact Friday-to-Friday weekly usage (resets every Friday at 12:00 AM)
        store.ensureCurrentWeek()
        val curWeekPrecise = UsagePrecisionHelper.queryWeeklyFridayPrecise(this, store, now)
        val prevWeekPrecise = UsagePrecisionHelper.queryPreviousFridayWeekPrecise(this, now)
        val thisWeekMap = curWeekPrecise.appDurationsMs
        val thisWeekMs = curWeekPrecise.totalMs
        val prevWeekMs = prevWeekPrecise.totalMs

        // Aggregate daily history data (Internet bytes) for this week vs previous week
        val hist = store.getDailyHistoryMap()
        val fmtDay = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        var thisWeekDataBytes = 0L
        var prevWeekDataBytes = 0L
        for (d in 0 until 7) {
            val kCur = fmtDay.format(Date(now - d * dayMs))
            val kPrev = fmtDay.format(Date(now - (d + 7) * dayMs))
            thisWeekDataBytes += hist[kCur]?.second ?: 0L
            prevWeekDataBytes += hist[kPrev]?.second ?: 0L
        }
        if (thisWeekDataBytes == 0L) thisWeekDataBytes = store.dataUsedBytes

        val thisMin = (thisWeekMs / 60_000L).toInt()
        val prevMin = (prevWeekMs / 60_000L).toInt()
        val diffTimeStr = if (prevMin > 0) {
            val pct = ((thisMin - prevMin) * 100) / prevMin
            if (pct >= 0) "▲ +$pct%" else "▼ $pct%"
        } else {
            Strings.tr(store.appLanguage, "أول أسبوع", "First week")
        }
        val diffDataStr = if (prevWeekDataBytes > 0L) {
            val pct = (((thisWeekDataBytes - prevWeekDataBytes) * 100L) / prevWeekDataBytes).toInt()
            if (pct >= 0) "▲ +$pct%" else "▼ $pct%"
        } else {
            Strings.tr(store.appLanguage, "أول أسبوع", "First week")
        }

        val pm = packageManager
        val topApps = thisWeekMap.entries.sortedByDescending { it.value }.take(5)

        val scroll = ScrollView(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (ar) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }

        fun addSummaryLine(title: String, value: String, badge: String, colHex: String) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            val left = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            left.addView(TextView(this).apply { text = title; textSize = 12f; setTextColor(textMuted()) })
            left.addView(TextView(this).apply { text = value; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor(colHex)) })
            row.addView(left)
            row.addView(TextView(this).apply { text = badge; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F59E0B")) })
            box.addView(row)
        }

        val hThis = thisMin / 60; val mThis = thisMin % 60
        addSummaryLine(
            Strings.tr(store.appLanguage, "⏱️ إجمالي وقت الشاشة (آخر 7 أيام)", "⏱️ Total Screen Time (Last 7 Days)"),
            Strings.tr(store.appLanguage, "${hThis}س ${mThis}د", "${hThis}h ${mThis}m"),
            diffTimeStr,
            "#10B981"
        )
        addSummaryLine(
            Strings.tr(store.appLanguage, "📶 إجمالي استهلاك الإنترنت (آخر 7 أيام)", "📶 Total Internet Usage (Last 7 Days)"),
            formatDataMb(thisWeekDataBytes),
            diffDataStr,
            "#0284C7"
        )

        box.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "\n🏆 أكثر 5 تطبيقات استخداماً هذا الأسبوع:", "\n🏆 Top 5 Most Used Apps This Week:")
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            setPadding(0, dp(4), 0, dp(8))
        })

        if (topApps.isEmpty()) {
            box.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "لا توجد بيانات كافية بعد — تأكد من تفعيل صلاحية تتبع التطبيقات (Usage Access).", "No usage data yet — make sure Usage Access permission is granted.")
                textSize = 12.5f; setTextColor(textMuted())
            })
        } else {
            val maxMs = maxOf(1L, topApps.first().value)
            for ((pkg, ms) in topApps) {
                val appLabel = try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (_: Exception) { pkg }
                val mins = (ms / 60_000L).toInt()
                val hrs = mins / 60; val remM = mins % 60
                val timeStr = if (hrs > 0) "${hrs}h ${remM}m" else "${remM}m"

                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(TextView(this).apply { text = appLabel; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) })
                row.addView(TextView(this).apply { text = timeStr; textSize = 13f; setTextColor(Color.parseColor("#10B981")) })
                box.addView(row)

                val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 100
                    progress = ((ms * 100L) / maxMs).toInt().coerceIn(5, 100)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10)).apply { topMargin = dp(3); bottomMargin = dp(10) }
                }
                box.addView(bar)
            }
        }

        scroll.addView(box)
        AlertDialog.Builder(this)
            .setTitle(Strings.tr(store.appLanguage, "📊 التقرير الأسبوعي السريع", "📊 Quick Weekly Report"))
            .setView(scroll)
            .setPositiveButton(Strings.tr(store.appLanguage, "إغلاق", "Close"), null)
            .show()
    }

    // --- Tab 1: Apps Picker ---
    private fun showInstalledAppPicker() {
        val pm = packageManager
        val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != packageName }
            .map { Pair(pm.getApplicationLabel(it).toString(), it.packageName) }
            .sortedBy { it.first.lowercase() }

        val dialogLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14)) }
        val searchIn = EditText(this).apply { hint = s("search_hint") }
        val listView = ListView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(360)) }
        dialogLayout.addView(searchIn); dialogLayout.addView(listView)

        val dlg = AlertDialog.Builder(this).setTitle(s("pick_app_title")).setView(dialogLayout).setNegativeButton(s("cancel"), null).create()
        fun refreshList(q: String) {
            val filtered = if (q.isEmpty()) installed else installed.filter { it.first.contains(q, true) || it.second.contains(q, true) }
            listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, filtered.map { it.first })
            listView.setOnItemClickListener { _, _, pos, _ -> dlg.dismiss(); askAppLimitDialog(filtered[pos].first, filtered[pos].second) }
        }
        refreshList("")
        searchIn.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) { refreshList(s?.toString() ?: "") }
            override fun afterTextChanged(s: Editable?) {}
        })
        dlg.show()
    }

    private fun askAppLimitDialog(appName: String, pkg: String) {
        val limIn = EditText(this).apply { setText("60"); inputType = InputType.TYPE_CLASS_NUMBER }
        AlertDialog.Builder(this).setTitle("$appName — ${s("limit_min")}").setView(limIn)
            .setPositiveButton(s("save")) { _, _ ->
                val lim = (limIn.text.toString().toIntOrNull() ?: 60).coerceIn(1, 720)
                val list = store.getAppRules(); list.removeAll { it.packageName.equals(pkg, true) }
                list.add(AppRule(pkg, appName, lim)); store.saveAppRules(list); run { manageSubTab = 0; renderTab(5) }
            }.setNegativeButton(s("cancel"), null).show()
    }

    private fun buildAppsTab(): View {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(24)) }
        col.addView(makeBtn(s("add_app_btn"), "#059669", "#10B981") { requireParentPin { showInstalledAppPicker() } })
        col.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(14)) })

        for (rule in store.getAppRules()) {
            val itemCard = makeCard()
            itemCard.addView(TextView(this).apply { text = "${rule.displayName}  (${rule.dailyLimitMinutes} ${s("minutes")})"; textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()) })
            itemCard.addView(TextView(this).apply { text = "${s("used_today")}: ${rule.secondsUsedToday / 60}m  •  ${rule.packageName}"; textSize = 12f; setTextColor(textMuted()) })

            val actionRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
            }
            val btnEdit = Button(this).apply {
                text = if (store.isArabic) "✏️ تعديل الوقت" else "✏️ Edit Time"
                background = gradientBg("#0284C7", "#0EA5E9", 12)
                setTextColor(Color.WHITE); isAllCaps = false; textSize = 13f; setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1.2f).apply { marginEnd = dp(8) }
                setOnClickListener {
                    requireParentPin {
                        val limIn = EditText(this@MainActivity).apply {
                            setText(rule.dailyLimitMinutes.toString())
                            inputType = InputType.TYPE_CLASS_NUMBER
                            setSelection(text.length)
                        }
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(if (store.isArabic) "تعديل وقت ${rule.displayName} (بالدقائق)" else "Edit ${rule.displayName} Limit (min)")
                            .setMessage(if (store.isArabic) "اكتب الوقت الجديد مباشرة (مثلاً 120) بدون حذف المؤقت:" else "Enter the new daily limit in minutes directly:")
                            .setView(limIn)
                            .setPositiveButton(s("save")) { _, _ ->
                                val newLim = (limIn.text.toString().toIntOrNull() ?: rule.dailyLimitMinutes).coerceIn(1, 1440)
                                val list = store.getAppRules()
                                for (i in list.indices) {
                                    if (list[i].packageName.equals(rule.packageName, true)) {
                                        list[i] = list[i].copy(dailyLimitMinutes = newLim, reopenAttempts = 0)
                                        break
                                    }
                                }
                                store.saveAppRules(list)
                                Toast.makeText(this@MainActivity, if (store.isArabic) "تم تعديل الوقت إلى $newLim دقيقة!" else "Updated limit to $newLim min!", Toast.LENGTH_SHORT).show()
                                run { manageSubTab = 0; renderTab(5) }
                            }
                            .setNegativeButton(s("cancel"), null)
                            .show()
                    }
                }
            }
            val btnRemove = Button(this).apply {
                text = s("remove")
                background = gradientBg("#DC2626", "#EF4444", 12)
                setTextColor(Color.WHITE); isAllCaps = false; textSize = 13f; setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f)
                setOnClickListener {
                    requireParentPin { val list = store.getAppRules(); list.removeAll { it.packageName.equals(rule.packageName, true) }; store.saveAppRules(list); run { manageSubTab = 0; renderTab(5) } }
                }
            }
            actionRow.addView(btnEdit); actionRow.addView(btnRemove)
            itemCard.addView(actionRow)
            col.addView(itemCard)
        }
        scroll.addView(col)
        return scroll
    }

    // --- Tab 2: Prayer & Adhan (Localized Prayer Names!) ---
    private fun buildPrayerTab(): View {
        val ar = store.isArabic
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(24)) }

        // 0. New Jetpack Compose Dynamic Mosque Sky + Zero-Overlap Countdown + Interactive 5-Prayer Selector
        liveMosqueSky = null
        val composeSkyHost = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
            setContent {
                MiqatTheme(
                    darkTheme = isUiDark(),
                    isRtl = Strings.isRtl(store.appLanguage),
                    seasonalTheme = currentSeasonalTheme()
                ) {
                    PrayerSkyComposeHeaderAndSelector(store = store)
                }
            }
        }
        col.addView(composeSkyHost)

        // 0B. Hijri Calendar & GPS Quick Actions Card (preserves all existing Prayer Tab controls!)
        val stripCard = makeCard()
        stripCard.addView(TextView(this).apply {
            text = "🗓️ ${PrayerCalculator.formatHijriDate(ar, store.hijriOffsetDays)}"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol()); gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
            setOnClickListener { openHijriCalendarDialog() }
        })
        stripCard.addView(makeBtn(
            Strings.tr(store.appLanguage, "📍 تحديد موقعي وتوقيت بلدي تلقائياً (GPS)", "📍 Auto-Detect My Country & Prayer Times (GPS)"),
            "#0284C7", "#0EA5E9"
        ) {
            store.autoLocationEnabled = true
            detectLocationAndCityAsync(silent = false)
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38)).apply { topMargin = dp(8) }
            textSize = 12.5f
        })
        col.addView(stripCard)

        val ctrlCard = makeCard(s("prayer_title"), "#10B981")
        var ignorePrayerLockSwitch = false
        val swLock = Switch(this).apply {
            text = s("prayer_lock_sw")
            isChecked = store.prayerLockEnabled
            setTextColor(textPrimary())
            setOnCheckedChangeListener { _, wantOn ->
                if (ignorePrayerLockSwitch) return@setOnCheckedChangeListener
                if (wantOn == store.prayerLockEnabled) return@setOnCheckedChangeListener
                if (wantOn) {
                    ignorePrayerLockSwitch = true
                    isChecked = false
                    ignorePrayerLockSwitch = false
                    showMiqatDialog(
                        title = if (store.isArabic) "⚠️ تنبيه مهم قبل تفعيل قفل الصلاة" else "⚠️ Important Warning Before Enabling",
                        message = if (store.isArabic) "عند تفعيل هذا الخيار، سيتم قفل الهاتف وقت الصلاة ولن تستطيع فتح الموبايل إلا برمز الوالدين (أو بعد انتهاء مدة الصلاة). المكالمات الطارئة فقط ستبقى متاحة.\n\nيرجى التأكد من قرارك قبل التفعيل." else "When enabled, your phone will lock automatically at prayer time and can only be unlocked with the Parent PIN (or when the prayer break ends). Emergency calls remain available.\n\nPlease confirm your decision.",
                        positiveText = if (store.isArabic) "تأكيد التفعيل" else "Confirm & Enable",
                        negativeText = s("cancel")
                    ) {
                        requireParentPin {
                            store.prayerLockEnabled = true
                            ignorePrayerLockSwitch = true
                            isChecked = true
                            ignorePrayerLockSwitch = false
                        }
                    }
                } else {
                    ignorePrayerLockSwitch = true
                    isChecked = true
                    ignorePrayerLockSwitch = false
                    requireParentPin {
                        store.prayerLockEnabled = false
                        ignorePrayerLockSwitch = true
                        isChecked = false
                        ignorePrayerLockSwitch = false
                    }
                }
            }
        }
        val swAdhan = Switch(this).apply { text = s("adhan_sw"); setTextColor(textPrimary()) }; bindProtectedSwitch(swAdhan, { store.adhanAudioEnabled }) { store.adhanAudioEnabled = it }
        val swSilent = Switch(this).apply {
            text = if (store.isArabic) "🔇 وضع الصمت التلقائي للمسجد (كتم الرنين وإعادته)" else "🔇 Mosque Auto-Silent (Mute & restore ringer)"
            setTextColor(textPrimary())
        }
        bindProtectedSwitch(swSilent, { store.mosqueAutoSilentEnabled }) { store.mosqueAutoSilentEnabled = it }
        val swAdhkar = Switch(this).apply {
            text = if (store.isArabic) "📿 إلزام أذكار بعد الصلاة لفتح الموبايل" else "📿 Require Post-Prayer Adhkar to unlock phone"
            setTextColor(textPrimary())
        }
        bindProtectedSwitch(swAdhkar, { store.postPrayerAdhkarEnabled }) { store.postPrayerAdhkarEnabled = it }
        ctrlCard.addView(swLock); ctrlCard.addView(swAdhan); ctrlCard.addView(swSilent); ctrlCard.addView(swAdhkar)

        ctrlCard.addView(TextView(this).apply { text = "\n${s("prayer_dur_label")} ${store.prayerDurationMinutes} ${s("minutes")}"; setTextColor(Color.parseColor("#10B981")); setTypeface(null, Typeface.BOLD) })
        val durRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, dp(4)) }
        for (mins in listOf(15, 30, 45, 60)) {
            val sel = (store.prayerDurationMinutes == mins)
            val b = Button(this).apply {
                text = "${mins}m"
                background = if (sel) gradientBg("#059669", "#10B981", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (sel) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                setOnClickListener {
                    requireParentPin {
                        store.prayerDurationMinutes = mins
                        cachedComposeTabs.remove(4)
                        Toast.makeText(
                            this@MainActivity,
                            Strings.tr(store.appLanguage, "✅ تم تعيين مدة قفل الصلاة إلى $mins دقيقة", "✅ Prayer lock duration set to $mins min"),
                            Toast.LENGTH_SHORT
                        ).show()
                        renderTab(4)
                    }
                }
            }
            durRow.addView(b)
        }
        ctrlCard.addView(durRow)

        prayerWaveView = AdhanWaveView(this).apply {
            isPlayingWave = (testPlayer?.isPlaying == true)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply {
                topMargin = dp(10); bottomMargin = dp(4)
            }
        }
        ctrlCard.addView(prayerWaveView)
        // Iqama Settings (El-Hosary Audio + Delay after Adhan)
        val swIqama = Switch(this).apply {
            text = if (store.isArabic) "📢 تشغيل صوت الإقامة (الشيخ الحصري) وقفل الشاشة عند الإقامة" else "📢 Play Iqama Audio (El-Hosary) & Lock at Iqama"
            setTextColor(textPrimary())
        }
        bindProtectedSwitch(swIqama, { store.iqamaAudioEnabled }) { store.iqamaAudioEnabled = it }
        ctrlCard.addView(swIqama)
        val nmCheck = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nmCheck.isNotificationPolicyAccessGranted) {
            ctrlCard.addView(makeBtn(
                if (store.isArabic) "🔕 تفعيل صلاحية الصامت التلقائي وقت الصلاة" else "🔕 Grant Auto-Silent (DND) Permission",
                "#D97706", "#F59E0B"
            ) {
                try {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                } catch (_: Exception) { }
            })
        }
        ctrlCard.addView(TextView(this).apply {
            text = if (store.isArabic) "⏱️ موعد الإقامة بعد الأذان بـ ${store.iqamaDelayMinutes} دقيقة:" else "⏱️ Iqama delay after Adhan: ${store.iqamaDelayMinutes} min:"
            setTextColor(accentCol()); setTypeface(null, Typeface.BOLD); setPadding(0, dp(6), 0, dp(4))
        })
        val iqRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(8)) }
        for (mins in listOf(5, 10, 15, 20)) {
            val sel = (store.iqamaDelayMinutes == mins)
            iqRow.addView(Button(this).apply {
                text = if (store.isArabic) "$mins د" else "${mins}m"
                background = if (sel) gradientBg("#0284C7", "#0EA5E9", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (sel) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                setOnClickListener {
                    requireParentPin {
                        store.iqamaDelayMinutes = mins
                        cachedComposeTabs.remove(4)
                        Toast.makeText(
                            this@MainActivity,
                            Strings.tr(store.appLanguage, "✅ تم تغيير موعد الإقامة إلى $mins دقيقة بعد الأذان", "✅ Iqama delay updated to $mins min after Adhan"),
                            Toast.LENGTH_SHORT
                        ).show()
                        renderTab(4)
                    }
                }
            })
        }
        ctrlCard.addView(iqRow)

        // Qibla Compass + Hijri Calendar quick tools row
        val islamicToolsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        islamicToolsRow.addView(Button(this).apply {
            text = if (store.isArabic) "🧭 بوصلة القبلة" else "🧭 Qibla Compass"
            isAllCaps = false; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#059669", "#10B981", 12)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(6) }
            setOnClickListener { openQiblaCompassDialog() }
        })
        islamicToolsRow.addView(Button(this).apply {
            text = if (store.isArabic) "🗓️ التقويم الهجري" else "🗓️ Hijri Calendar"
            isAllCaps = false; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0284C7", "#0EA5E9", 12)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f)
            setOnClickListener { openHijriCalendarDialog() }
        })
        ctrlCard.addView(islamicToolsRow)

        ctrlCard.addView(makeBtn(if (store.isArabic) "📢 تجربة صوت الإقامة" else "📢 Test Iqama Audio", "#059669", "#10B981") {
            playPrayerPreviewAudio(isIqama = true)
        })
        ctrlCard.addView(makeBtn(s("test_adhan"), "#D97706", "#F59E0B") {
            playPrayerPreviewAudio(isIqama = false)
        })
        ctrlCard.addView(makeBtn(s("stop"), btnNeutralBg(), btnNeutralBg(), btnNeutralFg()) {
            try { testPlayer?.stop(); testPlayer?.release() } catch (_: Exception) { }
            testPlayer = null
            prayerWaveView?.isPlayingWave = false
        })
        ctrlCard.addView(makeBtn(s("test_lock"), "#0D9488", "#0284C7") {
            requireParentPin {
                startActivity(Intent(this, LockOverlayActivity::class.java).apply {
                    putExtra("MODE", "PRAYER_LOCK")
                    putExtra("REASON", if (store.isArabic) "صلاة العصر (تجربة)" else "Asr (Test)")
                    putExtra("END_MILLIS", System.currentTimeMillis() + store.prayerDurationMinutes * 60_000L)
                })
            }
        })
        ctrlCard.addView(makeBtn(if (store.isArabic) "📿 تجربة شاشة أذكار بعد الصلاة" else "📿 Test Post-Prayer Adhkar Screen", "#059669", "#10B981") {
            startActivity(Intent(this, LockOverlayActivity::class.java).apply {
                putExtra("MODE", "ADHKAR_LOCK")
                putExtra("REASON", if (store.isArabic) "يرجى قراءة أذكار بعد الصلاة لفتح الموبايل" else "Please read Post-Prayer Adhkar to unlock your phone")
            })
        })
        col.addView(ctrlCard)

        // NEW FEATURE: قائمة الفجر (Fajr Wake-Up Auto-Call List)
        val fajrCard = makeCard(
            if (ar) "📞 قائمة الفجر (إيقاظ الأصدقاء لصلاة الفجر)" else "📞 Fajr Wake-Up Call List",
            "#D4AF37"
        )
        fajrCard.addView(TextView(this).apply {
            text = if (ar) "أضف أرقام أصدقائك ليقوم التطبيق بالاتصال بهم تلقائياً فور دخول وقت أذان الفجر لإيقاظهم للصلاة."
                   else "Add friends' numbers so the app automatically calls them when Fajr Adhan arrives."
            textSize = 12.5f; setTextColor(textMuted()); setPadding(0, 0, 0, dp(8))
        })
        val swFajrCall = Switch(this).apply {
            text = if (ar) "🔔 تفعيل الاتصال التلقائي وقت أذان الفجر" else "🔔 Auto-call enabled friends at Fajr Adhan"
            isChecked = store.fajrCallListEnabled
            setTextColor(textPrimary())
            setOnCheckedChangeListener { _, checked ->
                store.fajrCallListEnabled = checked
                if (checked) {
                    val hasCallPerm = ContextCompat.checkSelfPermission(
                        this@MainActivity, Manifest.permission.CALL_PHONE
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasCallPerm) {
                        ActivityCompat.requestPermissions(
                            this@MainActivity, arrayOf(Manifest.permission.CALL_PHONE), 2029
                        )
                    }
                }
            }
        }
        fajrCard.addView(swFajrCall)

        val fajrContacts = store.getFajrCallContacts()
        if (fajrContacts.isEmpty()) {
            fajrCard.addView(TextView(this).apply {
                text = if (ar) "لا توجد أرقام في قائمة الفجر بعد — اضغط الزر أدناه لإضافة صديق."
                       else "No friends added yet — tap below to add a friend."
                textSize = 12f; setTextColor(textMuted()); gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(8))
            })
        } else {
            fajrContacts.forEachIndexed { idx, fc ->
                val cRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = solidBg(if (isUiDark()) "#0E251F" else "#F3F7F5", 12, "#1E4B3E")
                    setPadding(dp(12), dp(8), dp(10), dp(8))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(6) }
                }
                val infoCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                infoCol.addView(TextView(this).apply {
                    text = "👤 ${fc.name}"
                    textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
                })
                infoCol.addView(TextView(this).apply {
                    text = fc.phone
                    textSize = 12.5f; setTextColor(Color.parseColor("#10B981"))
                })
                val toggleSw = Switch(this).apply {
                    isChecked = fc.enabled
                    setOnCheckedChangeListener { _, on ->
                        val cur = store.getFajrCallContacts()
                        if (idx < cur.size) {
                            cur[idx] = cur[idx].copy(enabled = on)
                            store.saveFajrCallContacts(cur)
                        }
                    }
                }
                val callTestBtn = TextView(this).apply {
                    text = "📞"
                    textSize = 15f; gravity = Gravity.CENTER
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                    setOnClickListener {
                        val clean = fc.phone.replace(Regex("[^+0-9]"), "")
                        if (clean.isNotBlank()) {
                            try {
                                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
                            } catch (_: Exception) { }
                        }
                    }
                }
                val delBtn = TextView(this).apply {
                    text = "🗑️"
                    textSize = 15f; gravity = Gravity.CENTER
                    setPadding(dp(8), dp(4), dp(6), dp(4))
                    setOnClickListener {
                        val cur = store.getFajrCallContacts()
                        cur.removeAll { it.id == fc.id }
                        store.saveFajrCallContacts(cur)
                        renderTab(4)
                    }
                }
                cRow.addView(infoCol)
                cRow.addView(toggleSw)
                cRow.addView(callTestBtn)
                cRow.addView(delBtn)
                fajrCard.addView(cRow)
            }
        }

        fajrCard.addView(makeBtn(
            if (ar) "📇 اختيار صديق من جهات الاتصال" else "📇 Pick Friend from Contacts",
            "#064E3B", "#10B981"
        ) {
            launchFajrContactPicker()
        })
        fajrCard.addView(makeBtn(
            if (ar) "⌨️ أو إدخال رقم يدوياً" else "⌨️ Or Enter Number Manually",
            btnNeutralBg(), btnNeutralBg(), if (isUiDark()) "#F4F7F5" else "#102A22"
        ) {
            openAddFajrContactDialog()
        })
        col.addView(fajrCard)

        scroll.addView(col)
        return scroll
    }

    private fun tryUpdateLocationFromGps(): Boolean {
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return false
        return try {
            val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            var best: android.location.Location? = null
            for (p in providers) {
                if (lm.isProviderEnabled(p)) {
                    val loc = lm.getLastKnownLocation(p)
                    if (loc != null && (best == null || loc.accuracy < best.accuracy)) best = loc
                }
            }
            if (best != null) {
                store.latitude = best.latitude
                store.longitude = best.longitude
                true
            } else false
        } catch (_: Exception) { false }
    }

    private fun openQiblaCompassDialog() {
        val ar = store.isArabic
        // Request Location permission so Qibla & Magnetic Declination use exact real coordinates!
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                2026
            )
        }
        val gpsUsed = tryUpdateLocationFromGps()

        val lat = store.latitude
        val lon = store.longitude
        val qiblaBearing = PrayerCalculator.calculateQiblaBearing(lat, lon)
        val magDeclination = try {
            GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis()).declination
        } catch (_: Exception) { 4.8f }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val statusTv = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "ضع الهاتف أفقيًا تمامًا وأدره حتى يصبح السهم أخضر للأعلى", "Hold phone flat and rotate until arrow turns green pointing up")
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol()); gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(6))
        }
        val accTv = TextView(this).apply {
            text = if (ar) (if (gpsUsed) "📍 تم تحديد موقعك بدقة عبر GPS" else "📍 الموقع: إحداثيات المدينة المحفوظة")
            else (if (gpsUsed) "📍 Exact GPS location active" else "📍 Using saved city coordinates")
            textSize = 11.5f; setTextColor(textMuted()); gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        }
        val compass = QiblaCompassView(this).apply {
            qiblaBearingDeg = qiblaBearing
            layoutParams = LinearLayout.LayoutParams(dp(260), dp(260))
        }
        val degTv = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "زاوية القبلة الحقيقية: ${qiblaBearing.toInt()}°", "True Qibla Bearing: ${qiblaBearing.toInt()}°")
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }
        box.addView(statusTv); box.addView(accTv); box.addView(compass); box.addView(degTv)

        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val gravity = FloatArray(3)
        val geomag = FloatArray(3)
        var hasGrav = false
        var hasMag = false
        var smoothAz: Float? = null
        var lastAlignedVibrated = false

        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    val calMsg = when (accuracy) {
                        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> Strings.tr(store.appLanguage, "✅ دقة البوصلة: عالية جدًا", "✅ Compass Accuracy: High")
                        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> Strings.tr(store.appLanguage, "ℹ️ دقة البوصلة: متوسطة", "ℹ️ Compass Accuracy: Medium")
                        else -> Strings.tr(store.appLanguage, "⚠️ حرّك الهاتف على شكل ∞ في الهواء لمعايرة البوصلة", "⚠️ Move phone in a figure-8 (∞) to calibrate")
                    }
                    accTv.text = calMsg
                }
            }

            override fun onSensorChanged(event: SensorEvent) {
                val alphaRaw = 0.25f
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    if (!hasGrav) {
                        System.arraycopy(event.values, 0, gravity, 0, 3); hasGrav = true
                    } else {
                        for (i in 0..2) gravity[i] += alphaRaw * (event.values[i] - gravity[i])
                    }
                } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    if (!hasMag) {
                        System.arraycopy(event.values, 0, geomag, 0, 3); hasMag = true
                    } else {
                        for (i in 0..2) geomag[i] += alphaRaw * (event.values[i] - geomag[i])
                    }
                }
                if (!hasGrav || !hasMag) return
                val rm = FloatArray(9)
                val im = FloatArray(9)
                if (!SensorManager.getRotationMatrix(rm, im, gravity, geomag)) return
                val ori = FloatArray(3)
                SensorManager.getOrientation(rm, ori)
                // Convert magnetic azimuth -> TRUE NORTH using GeomagneticField declination!
                val rawTrueAz = ((Math.toDegrees(ori[0].toDouble()).toFloat() + magDeclination + 360f) % 360f)

                // Shortest-angle circular smoothing (zero 359->0 jump, zero lag!)
                val cur = smoothAz
                val nextAz = if (cur == null) {
                    rawTrueAz
                } else {
                    var delta = rawTrueAz - cur
                    if (delta > 180f) delta -= 360f
                    if (delta < -180f) delta += 360f
                    ((cur + 0.20f * delta) + 360f) % 360f
                }
                smoothAz = nextAz
                compass.azimuthDeg = nextAz

                val aligned = compass.isAlignedToQibla()
                if (aligned) {
                    statusTv.text = Strings.tr(store.appLanguage, "✅ ممتاز! أنت متجه الآن نحو القبلة بدقة", "✅ Aligned with Qibla!")
                    statusTv.setTextColor(Color.parseColor("#10B981"))
                    if (!lastAlignedVibrated) {
                        lastAlignedVibrated = true
                        vibrateDhikr(false)
                    }
                } else {
                    lastAlignedVibrated = false
                    statusTv.text = Strings.tr(store.appLanguage, "أدِر الهاتف أفقيًا حتى يشير السهم الأخضر للأعلى", "Rotate flat until green arrow points up")
                    statusTv.setTextColor(accentCol())
                }
                degTv.text = Strings.tr(store.appLanguage, "اتجاهك الحقيقي: ${nextAz.toInt()}°  •  القبلة: ${qiblaBearing.toInt()}°", "True Heading: ${nextAz.toInt()}° • Qibla: ${qiblaBearing.toInt()}°")
            }
        }

        val dlg = AlertDialog.Builder(this)
            .setTitle(Strings.tr(store.appLanguage, "🧭 بوصلة القبلة الدقيقة", "🧭 Accurate Qibla Compass"))
            .setView(box)
            .setPositiveButton(Strings.tr(store.appLanguage, "إغلاق", "Close"), null)
            .create()
        dlg.setOnDismissListener { sm.unregisterListener(listener) }
        if (accelSensor != null && magSensor != null) {
            sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_GAME)
            sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            statusTv.text = Strings.tr(store.appLanguage, "⚠️ هذا الهاتف لا يحتوي على حساس بوصلة مغناطيسية — زاوية القبلة ${qiblaBearing.toInt()}° (جنوب شرق)", "No magnetic compass sensor — Qibla is ${qiblaBearing.toInt()}°")
        }
        dlg.show()
    }

    private fun openHijriCalendarDialog() {
        TearOffCalendarDialog.show(this, store)
    }

    private fun speakTasbeeh(text: String) {
        try {
            if (tasbeehTts == null) {
                tasbeehTts = TextToSpeech(this) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val loc = if (store.isArabic) Locale("ar", "EG") else Locale.US
                        val res = tasbeehTts?.setLanguage(loc)
                        if (store.isArabic && (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED)) {
                            tasbeehTts?.setLanguage(Locale("ar"))
                        }
                        tasbeehTts?.setSpeechRate(0.90f)
                        tasbeehTts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tasbeeh_tts")
                    }
                }
            } else {
                tasbeehTts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tasbeeh_tts")
            }
        } catch (_: Exception) { }
    }

    // --- Tab 1: Authentic King Fahd Madinah Mushaf (مصحف المدينة المنورة — 604 صفحة) ---
    private fun buildQuranTab(): View {
        val ar = store.isArabic
        if (!store.khatmahSystemEnabled && quranSubTab == 1) quranSubTab = 0

        if (quranMenuOpen) {
            return ComposeView(this).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                setContent {
                    MiqatTheme(
                        darkTheme = isUiDark(),
                        isRtl = Strings.isRtl(store.appLanguage),
                        seasonalTheme = currentSeasonalTheme()
                    ) {
                        QuranHubComposeScreen(
                            store = store,
                            onSelectSubTab = { chosen ->
                                quranSubTab = chosen
                                quranMenuOpen = false
                                renderTab(1)
                            }
                        )
                    }
                }
            }
        }

        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(12), dp(12), dp(24)) }

        val activeTitle = when (quranSubTab) {
            2 -> Strings.tr(store.appLanguage, "🎙️ نظام الحفظ الذكي", "🎙️ Smart Memorization")
            3 -> Strings.tr(store.appLanguage, "📜 الأحاديث النبوية", "📜 Sahih Hadith")
            1 -> Strings.tr(store.appLanguage, "📅 الختمات والورد اليومي", "📅 Quran Khatmah")
            else -> Strings.tr(store.appLanguage, "📖 مصحف المدينة المنورة", "📖 Madinah Mushaf")
        }
        val backRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = gradientBg("#06382B", "#0C5944", 18)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        backRow.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "← رجوع", "← Back")
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F3E5AB"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#22D4AF37"))
                setStroke(dp(1), Color.parseColor("#D4AF37"))
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener {
                quranMenuOpen = true
                renderTab(1)
            }
        })
        backRow.addView(TextView(this).apply {
            text = activeTitle
            textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        col.addView(backRow)

        if (quranSubTab == 2) {
            col.addView(QuranMemorizationView.build(this, store))
            scroll.addView(col)
            return scroll
        }
        if (quranSubTab == 3) {
            col.addView(HadithLibraryView.build(this, store))
            scroll.addView(col)
            return scroll
        }

        if (store.khatmahSystemEnabled) {
            if (quranSubTab == 1) {
            if (!store.khatmahActive) {
                val setupCard = makeCard(Strings.tr(store.appLanguage, "📖 إنشاء ختمة جديدة للقرآن الكريم", "📖 Create New Quran Khatmah"), "#D97706")
                setupCard.addView(TextView(this).apply {
                    text = Strings.tr(store.appLanguage, "حدد عدد الختمات التي تريد إنجازها وعدد الأيام، وسيحسب التطبيق تلقائياً وبدقة عدد الصفحات اليومية المطلوبة (المصحف 604 صفحات).", "Choose how many Khatmahs and in how many days — the app automatically calculates your exact daily pages (604 pages/Mushaf).")
                    textSize = 13f; setTextColor(textMuted()); setPadding(0, 0, 0, dp(10))
                })

                val countIn = EditText(this).apply {
                    hint = Strings.tr(store.appLanguage, "عدد الختمات (مثلاً: 1 أو 2 أو 3)", "Number of Khatmahs (e.g. 1)")
                    inputType = InputType.TYPE_CLASS_NUMBER
                    setText(store.khatmahTargetCount.toString())
                    setTextColor(textPrimary()); setHintTextColor(textMuted())
                    background = solidBg(if (isUiDark()) "#1E293B" else "#F1F5F9", 12, "#D97706")
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                }
                val daysIn = EditText(this).apply {
                    hint = Strings.tr(store.appLanguage, "عدد الأيام (مثلاً: 5 أو 7 أو 15 أو 30)", "Number of Days (e.g. 30)")
                    inputType = InputType.TYPE_CLASS_NUMBER
                    setText(store.khatmahTargetDays.toString())
                    setTextColor(textPrimary()); setHintTextColor(textMuted())
                    background = solidBg(if (isUiDark()) "#1E293B" else "#F1F5F9", 12, "#D97706")
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                }
                val previewTv = TextView(this).apply {
                    textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981"))
                    gravity = Gravity.CENTER; setPadding(dp(8), dp(8), dp(8), dp(10))
                }
                fun updatePreview() {
                    val c = (countIn.text.toString().toIntOrNull() ?: 1).coerceIn(1, 20)
                    val d = (daysIn.text.toString().toIntOrNull() ?: 30).coerceIn(1, 365)
                    val tot = c * 604
                    val perDay = (tot + d - 1) / d
                    val perPrayer = (perDay + 4) / 5
                    previewTv.text = Strings.tr(store.appLanguage, "📊 الحساب التلقائي الدقيق: $perDay صفحة يومياً (≈ $perPrayer صفحات بعد كل صلاة)\nالإجمالي: $tot صفحة في $d يوم", "📊 Auto-Plan: $perDay pages/day (≈ $perPrayer pages/prayer) • Total: $tot pages in $d days")
                }
                val watcher = object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                    override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) { updatePreview() }
                    override fun afterTextChanged(s: Editable?) {}
                }
                countIn.addTextChangedListener(watcher)
                daysIn.addTextChangedListener(watcher)
                updatePreview()

                // Quick Preset Buttons
                val preRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                for ((lbl, pair) in listOf("ختمة/30 يوم" to (1 to 30), "ختمتان/30" to (2 to 30), "ختمة/أسبوع" to (1 to 7), "ختمة/5 أيام" to (1 to 5))) {
                    preRow.addView(Button(this).apply {
                        text = lbl; textSize = 10.5f; isAllCaps = false; setTextColor(Color.WHITE)
                        background = gradientBg("#0284C7", "#0369A1", 10)
                        layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { marginStart = dp(2); marginEnd = dp(2) }
                        setOnClickListener { countIn.setText(pair.first.toString()); daysIn.setText(pair.second.toString()) }
                    })
                }

                setupCard.addView(TextView(this).apply { text = Strings.tr(store.appLanguage, "خطط سريعة جاهزة:", "Quick Presets:"); textSize = 12f; setTextColor(textPrimary()); setPadding(0, 0, 0, dp(4)) })
                setupCard.addView(preRow)
                setupCard.addView(TextView(this).apply { text = Strings.tr(store.appLanguage, "عدد الختمات:", "Khatmahs:"); textSize = 12f; setTextColor(textPrimary()); setPadding(0, 0, 0, dp(4)) })
                setupCard.addView(countIn)
                setupCard.addView(TextView(this).apply { text = Strings.tr(store.appLanguage, "عدد الأيام:", "Days:"); textSize = 12f; setTextColor(textPrimary()); setPadding(0, 0, 0, dp(4)) })
                setupCard.addView(daysIn)
                setupCard.addView(previewTv)
                setupCard.addView(makeBtn(Strings.tr(store.appLanguage, "🚀 ابدأ الختمة الآن", "🚀 Start Khatmah Plan"), "#059669", "#10B981") {
                    store.khatmahTargetCount = (countIn.text.toString().toIntOrNull() ?: 1).coerceIn(1, 20)
                    store.khatmahTargetDays = (daysIn.text.toString().toIntOrNull() ?: 30).coerceIn(1, 365)
                    store.khatmahPagesRead = 0
                    store.khatmahStartDayMs = System.currentTimeMillis()
                    store.khatmahActive = true
                    quranSubTab = 1; renderTab(1)
                })
                col.addView(setupCard)
            } else {
                val totalPages = store.khatmahTargetCount * 604
                val readPages = store.khatmahPagesRead.coerceAtMost(totalPages)
                val remPages = (totalPages - readPages).coerceAtLeast(0)
                val daysElapsed = ((System.currentTimeMillis() - store.khatmahStartDayMs) / 86_400_000L).toInt().coerceAtLeast(0)
                val remDays = (store.khatmahTargetDays - daysElapsed).coerceAtLeast(1)
                val dailyPages = if (remPages == 0) 0 else ((remPages + remDays - 1) / remDays).coerceAtLeast(1)
                val perPrayer = if (dailyPages == 0) 0 else (dailyPages + 4) / 5
                val pct = ((readPages * 100f) / totalPages.coerceAtLeast(1)).toInt().coerceIn(0, 100)
                val nextStartPage = ((readPages % 604) + 1).coerceIn(1, 604)
                val nextEndPage = (nextStartPage + dailyPages - 1).coerceAtMost(604)

                val todayRead = store.khatmahTodayPagesRead
                val fixedDailyGoal = ((totalPages + store.khatmahTargetDays - 1) / store.khatmahTargetDays).coerceAtLeast(1)
                val todayRem = (fixedDailyGoal - todayRead).coerceAtLeast(0)
                val todayPct = ((todayRead * 100f) / fixedDailyGoal.toFloat()).toInt().coerceIn(0, 100)

                val progCard = makeCard(Strings.tr(store.appLanguage, "📖 خطة ختمتك الحالية (${store.khatmahTargetCount} ختمة في ${store.khatmahTargetDays} يوم)", "📖 Active Khatmah Plan"), "#D97706")
                progCard.addView(TextView(this).apply {
                    text = if (todayRem == 0) (Strings.tr(store.appLanguage, "✅ ما شاء الله! أتممت ورد اليوم بالكامل ($todayRead / $fixedDailyGoal صفحة — 100%)!", "✅ Today's Wird Completed (100%)!"))
                    else (Strings.tr(store.appLanguage, "🔥 تقدم ورد اليوم (تلقائي من قراءتك): قرأت $todayRead من $fixedDailyGoal صفحة ($todayPct%) • متبقي $todayRem صفحة", "🔥 Today's Progress: $todayRead / $fixedDailyGoal pages ($todayPct%) • $todayRem left"))
                    textSize = 13.5f; setTypeface(null, Typeface.BOLD)
                    setTextColor(if (todayRem == 0) Color.parseColor("#10B981") else Color.parseColor("#F59E0B"))
                    setPadding(0, 0, 0, dp(6))
                })
                progCard.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 100; progress = todayPct
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(12)).apply { bottomMargin = dp(10) }
                })
                progCard.addView(TextView(this).apply {
                    text = if (remPages == 0) (Strings.tr(store.appLanguage, "🎉 ما شاء الله! أتممت الختمة بالكامل! تقبل الله منك!", "🎉 Khatmah Completed!"))
                    else (Strings.tr(store.appLanguage, "📌 الورد اليومي: $fixedDailyGoal صفحة (≈ $perPrayer صفحات بعد كل صلاة)\n📖 التقدم الكلي: $readPages / $totalPages صفحة ($pct%)  •  المتبقي: $remPages صفحة في $remDays يوم\n🎯 ابدأ القراءة من صفحة $nextStartPage (يحسب التطبيق كل صفحة تقرأها تلقائياً)", "📌 Daily Goal: $fixedDailyGoal pages (≈ $perPrayer/prayer)\nTotal: $readPages / $totalPages ($pct%) • Remaining: $remPages pages"))
                    textSize = 13f; setTextColor(textPrimary()); setPadding(0, 0, 0, dp(6))
                })
                progCard.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 100; progress = pct
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10)).apply { bottomMargin = dp(12) }
                })
                if (remPages > 0) {
                    progCard.addView(makeBtn(Strings.tr(store.appLanguage, "📖 افتح المصحف لورد اليوم (صفحة $nextStartPage)", "📖 Open Mushaf at p.$nextStartPage"), "#0284C7", "#0EA5E9") {
                        store.lastMushafPage = nextStartPage
                        quranSubTab = 0
                        renderTab(1)
                    })
                    progCard.addView(makeBtn(Strings.tr(store.appLanguage, "✅ سجّل إتمام ورد اليوم (+$dailyPages صفحة • +5 نقاط)", "✅ Mark Today's Wird Done (+$dailyPages pages)"), "#059669", "#10B981") {
                        store.khatmahPagesRead = (readPages + dailyPages).coerceAtMost(totalPages)
                        val ptsOk = store.completeDailyMissionOnce("khatmah_daily", 5)
                        Toast.makeText(
                            this,
                            if (ptsOk) (Strings.tr(store.appLanguage, "🎉 تقبل الله! تم تسجيل $dailyPages صفحة وإضافة +5 نقاط طاعة", "🎉 Recorded $dailyPages pages +5 pts!"))
                            else (Strings.tr(store.appLanguage, "✅ تم تحديث تقدم الختمة (+$dailyPages صفحة)", "✅ Khatmah progress updated!")),
                            Toast.LENGTH_LONG
                        ).show()
                        quranSubTab = 1; renderTab(1)
                    })
                }
                progCard.addView(makeBtn(Strings.tr(store.appLanguage, "🔄 تعديل الخطة أو بدء ختمة جديدة", "🔄 Reset / New Khatmah Plan"), "#475569", "#334155") {
                    store.khatmahActive = false
                    quranSubTab = 1; renderTab(1)
                })
                col.addView(progCard)
            }
                scroll.addView(col)
                return scroll
            }
        } else {
            quranSubTab = 0
        }

        val curPage = store.lastMushafPage.coerceIn(1, 604)
        val surah = QuranData.getSurahForPage(curPage)
        val juz = QuranData.getJuzForPage(curPage)

        // 1. Mushaf Header Bar (Surah Index + Juz Jump + Page Jump + Night Mode)
        val barCard = makeCard(Strings.tr(store.appLanguage, "📖 مصحف المدينة المنورة الأصلي", "📖 Al-Mushaf Al-Madani"))
        barCard.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "سورة ${surah.nameAr}  •  الجزء $juz  •  صفحة $curPage / 604", "Surah ${surah.nameEn}  •  Juz $juz  •  Page $curPage / 604")
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol()); gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        })

        val toolsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val toolsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }
        toolsScroll.addView(toolsRow)
        fun addTool(lbl: String, onClick: () -> Unit) {
            val b = TextView(this).apply {
                text = lbl
                textSize = 12.5f
                setTypeface(null, Typeface.BOLD)
                maxLines = 1
                gravity = Gravity.CENTER
                background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
                setTextColor(Color.parseColor(btnNeutralFg()))
                setPadding(dp(12), dp(9), dp(12), dp(9))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(4); marginEnd = dp(4) }
                setOnClickListener { onClick() }
            }
            toolsRow.addView(b)
        }

        addTool(Strings.tr(store.appLanguage, "📚 السور", "📚 Surahs")) {
            val dlgCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)) }
            val searchIn = EditText(this).apply { hint = Strings.tr(store.appLanguage, "ابحث باسم السورة...", "Search Surah...") }
            val lv = ListView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(380)) }
            dlgCol.addView(searchIn); dlgCol.addView(lv)
            val dlg = AlertDialog.Builder(this).setTitle(Strings.tr(store.appLanguage, "فهرس السور (114 سورة)", "Surah Index (114)")).setView(dlgCol).setNegativeButton(s("cancel"), null).create()
            fun fill(q: String) {
                val list = if (q.isBlank()) QuranData.surahs else QuranData.surahs.filter { it.nameAr.contains(q) || it.nameEn.contains(q, true) || it.number.toString() == q }
                lv.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, list.map {
                    Strings.tr(store.appLanguage, "${it.number}. سورة ${it.nameAr}  (ص ${it.startPage} • ${it.ayahs} آية)", "${it.number}. ${it.nameEn} (p.${it.startPage})")
                })
                lv.setOnItemClickListener { _, _, pos, _ ->
                    store.lastMushafPage = list[pos].startPage
                    dlg.dismiss()
                    renderTab(1)
                }
            }
            fill("")
            searchIn.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) { fill(s?.toString() ?: "") }
                override fun afterTextChanged(s: Editable?) {}
            })
            dlg.show()
        }

        addTool(Strings.tr(store.appLanguage, "🔍 بالآية", "🔍 Ayah")) {
            val arQ = store.isArabic
            val dlg = Dialog(this)
            dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
            dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

            val shell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = if (arQ) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                setPadding(dp(18), dp(18), dp(18), dp(14))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.parseColor("#0A1F18"), Color.parseColor("#0B1324"))
                ).apply {
                    cornerRadius = dp(24).toFloat()
                    setStroke(dp(2), Color.parseColor("#D4AF37"))
                }
            }

            val hdrRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            hdrRow.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "📖 البحث الدقيق بالآية في المصحف", "📖 Exact Quran Verse Search")
                textSize = 16.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F5D77A"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            hdrRow.addView(TextView(this).apply {
                text = "✕"
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#33FFFFFF"))
                    cornerRadius = dp(18).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
                setOnClickListener { dlg.dismiss() }
            })
            shell.addView(hdrRow)

            shell.addView(TextView(this).apply {
                text = Strings.tr(
                    store.appLanguage,
                    "اكتب كلمات الآية بالترتيب (بدون تشكيل) للانتقال الفوري لصفحتها:",
                    "Type words of the Ayah in order (Arabic) to jump straight to its page:"
                )
                textSize = 12f
                setTextColor(Color.parseColor("#CBD5E1"))
                setPadding(0, 0, 0, dp(8))
            })

            val searchIn = EditText(this).apply {
                hint = Strings.tr(store.appLanguage, "مثال: إن الله مع الذين اتقوا", "e.g. إن الله مع الذين اتقوا")
                setSingleLine(true)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.parseColor("#94A3B8"))
                textSize = 14.5f
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#132638"))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.parseColor("#D4AF37"))
                }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            shell.addView(searchIn)

            val countTv = TextView(this).apply {
                text = Strings.tr(store.appLanguage, "اكتب كلمتين أو أكثر لبدء البحث الدقيق...", "Type 2+ characters to start exact search...")
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#34D399"))
                setPadding(dp(4), 0, dp(4), dp(8))
            }
            shell.addView(countTv)

            val resScroll = ScrollView(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(360))
            }
            val resContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }
            resScroll.addView(resContainer)
            shell.addView(resScroll)

            var latestSeq = 0
            var pendingRunnable: Runnable? = null
            fun runSearch(q: String) {
                val seq = ++latestSeq
                val trimmed = q.trim()
                if (trimmed.length < 2) {
                    resContainer.removeAllViews()
                    countTv.text = Strings.tr(store.appLanguage, "اكتب كلمتين أو أكثر لبدء البحث الدقيق...", "Type 2+ characters to start exact search...")
                    countTv.setTextColor(Color.parseColor("#34D399"))
                    return
                }
                countTv.text = Strings.tr(store.appLanguage, "⏳ جاري البحث الدقيق في المصحف...", "⏳ Searching 604 pages...")
                countTv.setTextColor(Color.parseColor("#F5D77A"))
                Thread {
                    val hits = QuranVerseSearchHelper.search(this, trimmed, limit = 35)
                    runOnUiThread {
                        if (seq != latestSeq || !dlg.isShowing) return@runOnUiThread
                        resContainer.removeAllViews()
                        if (hits.isEmpty()) {
                            countTv.text = Strings.tr(
                                store.appLanguage,
                                "⚠️ لم يتم العثور على آية مطابقة — تأكد من صحة الكلمات أو الإملاء.",
                                "⚠️ No matching Ayah found — check spelling or word order."
                            )
                            countTv.setTextColor(Color.parseColor("#FCA5A5"))
                            resContainer.addView(TextView(this).apply {
                                text = Strings.tr(
                                    store.appLanguage,
                                    "تلميح: اكتب الكلمات كما تنطق في الآية بالترتيب (مثلاً: «إن الله مع الذين اتقوا» أو «إن المتقين عند ربهم»).",
                                    "Tip: Type consecutive words from the verse in order."
                                )
                                textSize = 12.5f
                                setTextColor(Color.parseColor("#94A3B8"))
                                gravity = Gravity.CENTER
                                setPadding(dp(14), dp(24), dp(14), dp(24))
                            })
                            return@runOnUiThread
                        }

                        countTv.text = Strings.tr(
                            store.appLanguage,
                            "✅ تم العثور على ${hits.size} آية مطابقة (اضغط للانتقال للصفحة):",
                            "✅ Found ${hits.size} matching verses (tap to open page):"
                        )
                        countTv.setTextColor(Color.parseColor("#34D399"))

                        for (m in hits) {
                            val cleanSurah = m.surahName.ifBlank { "سورة ${m.surahNum}" }
                            val card = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(14), dp(11), dp(14), dp(11))
                                background = GradientDrawable().apply {
                                    setColor(Color.parseColor("#112233"))
                                    cornerRadius = dp(14).toFloat()
                                    setStroke(dp(1), Color.parseColor("#38D4AF37"))
                                }
                                layoutParams = LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                                ).apply { bottomMargin = dp(8) }
                                setOnClickListener {
                                    store.lastMushafPage = m.pageNum
                                    dlg.dismiss()
                                    Toast.makeText(
                                        this@MainActivity,
                                        Strings.tr(store.appLanguage, "📖 $cleanSurah — آية ${m.ayahNum} (صفحة ${m.pageNum})", "📖 Page ${m.pageNum}, Ayah ${m.ayahNum}"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    renderTab(1)
                                }
                            }
                            card.addView(TextView(this).apply {
                                text = "🕌 $cleanSurah  •  آية ${m.ayahNum}  •  صفحة ${m.pageNum}"
                                textSize = 12f
                                setTypeface(null, Typeface.BOLD)
                                setTextColor(Color.parseColor("#F5D77A"))
                                setPadding(0, 0, 0, dp(4))
                            })
                            card.addView(TextView(this).apply {
                                text = "﴿${m.text}﴾"
                                textSize = 14.5f
                                setTextColor(Color.WHITE)
                                setLineSpacing(dp(3).toFloat(), 1.2f)
                            })
                            resContainer.addView(card)
                        }
                    }
                }.start()
            }

            searchIn.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {
                    pendingRunnable?.let { uiHandler.removeCallbacks(it) }
                    val txt = s?.toString() ?: ""
                    val r = Runnable { runSearch(txt) }
                    pendingRunnable = r
                    uiHandler.postDelayed(r, 220L)
                }
                override fun afterTextChanged(s: Editable?) {}
            })

            dlg.setContentView(shell)
            dlg.window?.setLayout((resources.displayMetrics.widthPixels * 0.94f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT)
            dlg.show()
        }

        addTool(Strings.tr(store.appLanguage, "📑 الأجزاء", "📑 Juz")) {
            val items = (1..30).map { Strings.tr(store.appLanguage, "الجزء $it  (صفحة ${QuranData.juzStartPages[it - 1]})", "Juz $it (p.${QuranData.juzStartPages[it - 1]})") }.toTypedArray()
            AlertDialog.Builder(this).setTitle(Strings.tr(store.appLanguage, "اختر الجزء", "Select Juz")).setItems(items) { _, which ->
                store.lastMushafPage = QuranData.juzStartPages[which]
                renderTab(1)
            }.show()
        }

        addTool(Strings.tr(store.appLanguage, "🔢 صفحة", "🔢 Page")) {
            val pin = EditText(this).apply { setText(curPage.toString()); inputType = InputType.TYPE_CLASS_NUMBER }
            AlertDialog.Builder(this).setTitle(Strings.tr(store.appLanguage, "انتقال إلى صفحة (1 - 604)", "Go to Page (1 - 604)")).setView(pin)
                .setPositiveButton(s("save")) { _, _ ->
                    val p = (pin.text.toString().toIntOrNull() ?: curPage).coerceIn(1, 604)
                    store.lastMushafPage = p
                    renderTab(1)
                }.setNegativeButton(s("cancel"), null).show()
        }

        addTool(if (store.mushafNightMode) (Strings.tr(store.appLanguage, "☀️ نهار", "☀️ Day")) else (Strings.tr(store.appLanguage, "🌙 ليل", "🌙 Night"))) {
            store.mushafNightMode = !store.mushafNightMode
            renderTab(1)
        }
        barCard.addView(toolsScroll)
        // Smart Automatic Mushaf Bookmark Bar:
        // - If no bookmark -> saves here
        // - If bookmark is on another page -> jumps straight back to bookmark (never deletes!)
        // - If already ON bookmarked page -> removes bookmark so you can move it!
        val bmP = store.mushafBookmarkPage
        val isBookmarkedHere = (bmP == curPage)
        // Auto-complete Daily Quran Wird (+5 pts) when reading a Mushaf page!
        if (store.completeDailyMissionOnce("quran_wird", 5)) {
            Toast.makeText(this, Strings.tr(store.appLanguage, "📖 ما شاء الله! أتممت مهمة ورد القرآن اليومي (+5 نقاط طاعة)", "📖 Daily Quran Wird complete! (+5 pts)"), Toast.LENGTH_SHORT).show()
        }
        // Auto-record current page for active Khatmah plan!
        if (store.recordKhatmahPageRead(curPage)) {
            val totP = store.khatmahTargetCount * 604
            val dEl = ((System.currentTimeMillis() - store.khatmahStartDayMs) / 86_400_000L).toInt().coerceAtLeast(0)
            val rDays = (store.khatmahTargetDays - dEl).coerceAtLeast(1)
            val dTarget = ((totP + store.khatmahTargetDays - 1) / store.khatmahTargetDays).coerceAtLeast(1)
            if (store.khatmahTodayPagesRead >= dTarget && store.completeDailyMissionOnce("khatmah_daily", 5)) {
                if (activeSeason() == "RAMADAN") store.addRamadanGmPoints(80)
                Toast.makeText(this, Strings.tr(store.appLanguage, "🎉 ما شاء الله! أتممت ورد الختمة اليومي ($dTarget صفحة) +5 نقاط طاعة", "🎉 Daily Khatmah Wird complete! +5 pts"), Toast.LENGTH_LONG).show()
            }
        }
        val bmRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        bmRow.addView(Button(this).apply {
            text = when {
                bmP == 0 -> Strings.tr(store.appLanguage, "🔖 وضع علامة هنا (ص $curPage)", "🔖 Set Bookmark (p.$curPage)")
                isBookmarkedHere -> Strings.tr(store.appLanguage, "🔖 إزالة العلامة (العلامة هنا ✓)", "🔖 Remove Bookmark (Here ✓)")
                else -> Strings.tr(store.appLanguage, "📌 الذهاب للعلامة (ص $bmP)", "📌 Return to Bookmark (p.$bmP)")
            }
            textSize = 12.5f; isAllCaps = false; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = when {
                bmP == 0 -> gradientBg("#059669", "#10B981", 10)
                isBookmarkedHere -> gradientBg("#D97706", "#F59E0B", 10)
                else -> gradientBg("#7C3AED", "#6D28D9", 10)
            }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38))
            setOnClickListener {
                when {
                    bmP == 0 -> {
                        store.mushafBookmarkPage = curPage
                        Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "🔖 تم حفظ العلامة عند صفحة $curPage", "🔖 Bookmarked p.$curPage"), Toast.LENGTH_SHORT).show()
                        renderTab(1)
                    }
                    isBookmarkedHere -> {
                        store.mushafBookmarkPage = 0
                        Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "تمت إزالة العلامة — انتقل لأي صفحة وضعها من جديد", "Bookmark removed"), Toast.LENGTH_SHORT).show()
                        renderTab(1)
                    }
                    else -> {
                        store.lastMushafPage = bmP
                        renderTab(1)
                    }
                }
            }
        })
        barCard.addView(bmRow)
        barCard.addView(makeBtn(Strings.tr(store.appLanguage, "⛶ فتح المصحف بوضع ملء الشاشة", "⛶ Open Fullscreen Reader"), "#0284C7", "#0EA5E9") {
            openMushafFullscreen()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)).apply { topMargin = dp(8) }
            textSize = 13f
        })
        col.addView(barCard)

        // 1B. Full Offline Mushaf Downloader Card (0% -> 100% Resumable!)
        val cachedNow = QuranData.countCachedPages(this)
        val dlCard = makeCard()
        if (cachedNow >= 604) {
            dlCard.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "✅ المصحف الشريف محمّل بالكامل (604/604) ويعمل أوفلاين بدون إنترنت!", "✅ Full Madinah Mushaf downloaded (604/604) — Ready 100% Offline!")
                textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981")); gravity = Gravity.CENTER
            })
        } else {
            val initPct = (cachedNow * 100) / 604
            val dlStatusTv = TextView(this).apply {
                text = Strings.tr(store.appLanguage, "📥 تحميل المصحف للعمل بدون نت: $cachedNow / 604 صفحة ($initPct%)", "📥 Offline Mushaf Download: $cachedNow / 604 pages ($initPct%)")
                textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            }
            val dlBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = initPct
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(12)).apply {
                    topMargin = dp(8); bottomMargin = dp(8)
                }
            }
            lateinit var dlBtn: Button
            dlBtn = makeBtn(
                if (mushafDownloading) (Strings.tr(store.appLanguage, "⏹️ إيقاف التحميل مؤقتاً", "⏹️ Pause Download"))
                else if (cachedNow > 0) (Strings.tr(store.appLanguage, "⬇️ استكمال تحميل المصحف كاملاً ($initPct%)", "⬇️ Resume Full Mushaf Download ($initPct%)"))
                else (Strings.tr(store.appLanguage, "⬇️ تحميل المصحف كاملاً مرة واحدة (604 صفحة)", "⬇️ Download Full Mushaf Once (604 Pages)")),
                if (mushafDownloading) "#D97706" else "#059669",
                if (mushafDownloading) "#F59E0B" else "#10B981"
            ) {
                if (mushafDownloading) {
                    mushafDownloadCancelled = true
                    mushafDownloading = false
                    dlBtn.text = Strings.tr(store.appLanguage, "⬇️ استكمال تحميل المصحف كاملاً", "⬇️ Resume Full Mushaf Download")
                    Toast.makeText(this, Strings.tr(store.appLanguage, "تم إيقاف التحميل مؤقتاً — يمكنك الاستكمال لاحقاً!", "Download paused — you can resume anytime!"), Toast.LENGTH_SHORT).show()
                } else {
                    mushafDownloading = true
                    mushafDownloadCancelled = false
                    dlBtn.text = Strings.tr(store.appLanguage, "⏹️ إيقاف التحميل مؤقتاً", "⏹️ Pause Download")
                    dlBtn.background = gradientBg("#D97706", "#F59E0B", 12)
                    Thread {
                        val completed = QuranData.downloadAllPages(
                            context = this,
                            isCancelled = { mushafDownloadCancelled },
                            onProgress = { done, total ->
                                val pct = (done * 100) / total
                                uiHandler.post {
                                    dlBar.progress = pct
                                    dlStatusTv.text = Strings.tr(store.appLanguage, "📥 جاري التحميل: $done / $total صفحة ($pct%)", "📥 Downloading: $done / $total pages ($pct%)")
                                }
                            }
                        )
                        mushafDownloading = false
                        uiHandler.post {
                            if (completed) {
                                Toast.makeText(this, Strings.tr(store.appLanguage, "ما شاء الله! اكتمل تحميل المصحف كاملاً (100%) ويعمل الآن بدون إنترنت!", "Full Mushaf downloaded (100%) — Now works offline!"), Toast.LENGTH_LONG).show()
                                if (currentTab == 1) renderTab(1)
                            } else if (!mushafDownloadCancelled) {
                                dlBtn.text = Strings.tr(store.appLanguage, "⬇️ استكمال تحميل المصحف كاملاً", "⬇️ Resume Download")
                                dlBtn.background = gradientBg("#059669", "#10B981", 12)
                            }
                        }
                    }.start()
                }
            }
            dlCard.addView(dlStatusTv)
            dlCard.addView(dlBar)
            dlCard.addView(dlBtn)
        }
        col.addView(dlCard)

        // 2. Authentic Madinah Mushaf Page Viewer Card (Offline Cached!)
        val pageCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = gradientBg(
                if (store.mushafNightMode) "#101622" else "#FCF8EC",
                if (store.mushafNightMode) "#0B101A" else "#F7EED7",
                18
            ).apply { setStroke(dp(1), Color.parseColor("#B48A3E")) }
            setPadding(dp(8), dp(10), dp(8), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        val statusTv = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "جاري تحميل صفحة $curPage من مصحف المدينة...", "Loading Madinah Mushaf page $curPage...")
            textSize = 13f; setTextColor(if (store.mushafNightMode) Color.parseColor("#CBD5E1") else Color.parseColor("#475569"))
            gravity = Gravity.CENTER; setPadding(dp(8), dp(20), dp(8), dp(20))
        }
        val pageImg = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            visibility = View.GONE
            if (store.mushafNightMode) {
                val inv = ColorMatrix(floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                ))
                colorFilter = ColorMatrixColorFilter(inv)
            }
        }
        pageImg.setOnClickListener { openMushafFullscreen() }
        pageCard.addView(statusTv)
        pageCard.addView(pageImg)
        col.addView(pageCard)

        fun applyMushafResult(res: com.muslimtimekeeper.app.core.MushafPageResult) {
            if (res.bitmap != null) {
                pageImg.setImageBitmap(res.bitmap)
                pageImg.visibility = View.VISIBLE
                statusTv.visibility = View.GONE
            } else if (!res.fallbackText.isNullOrEmpty()) {
                statusTv.text = res.fallbackText
                statusTv.textSize = 20f
                statusTv.setLineSpacing(dp(10).toFloat(), 1.15f)
                statusTv.setTextColor(if (store.mushafNightMode) Color.parseColor("#F8FAFC") else Color.parseColor("#1E293B"))
                statusTv.gravity = Gravity.CENTER
                statusTv.setPadding(dp(12), dp(14), dp(12), dp(14))
            } else {
                statusTv.text = Strings.tr(store.appLanguage, "تعذّر تحميل الصفحة — تأكد من اتصال الإنترنت لأول مرة (يتم حفظ كل صفحة تلقائياً للقراءة بدون إنترنت لاحقاً).", "Could not load page — check internet connection for first-time download (pages are cached offline automatically).")
            }
        }

        val targetPage = curPage
        val instant = QuranData.getCachedPageInstant(this, targetPage)
        if (instant != null) {
            applyMushafResult(instant)
        } else {
            Thread {
                val res = QuranData.loadMushafPage(this, targetPage)
                uiHandler.post {
                    if (store.lastMushafPage == targetPage) applyMushafResult(res)
                }
            }.start()
        }

        // 3. Previous / Next Page Navigation Row
        val navRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnPrev = Button(this).apply {
            text = Strings.tr(store.appLanguage, "◀ الصفحة السابقة", "◀ Prev Page")
            isAllCaps = false; textSize = 13.5f; setTypeface(null, Typeface.BOLD)
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12); setTextColor(Color.parseColor(btnNeutralFg()))
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(6) }
            setOnClickListener { if (curPage > 1) { store.lastMushafPage = curPage - 1; renderTab(1) } }
        }
        val btnNext = Button(this).apply {
            text = Strings.tr(store.appLanguage, "الصفحة التالية ▶", "Next Page ▶")
            isAllCaps = false; textSize = 13.5f; setTypeface(null, Typeface.BOLD)
            background = gradientBg("#059669", "#10B981", 12); setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginStart = dp(6) }
            setOnClickListener { if (curPage < 604) { store.lastMushafPage = curPage + 1; renderTab(1) } }
        }
        navRow.addView(btnPrev); navRow.addView(btnNext)
        col.addView(navRow)

        scroll.addView(col)
        return scroll
    }

    private fun openMushafFullscreen() {
        val ar = store.isArabic
        val dlg = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.window?.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val fsStatus = TextView(this).apply {
            textSize = 14f; gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val fsImg = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }

        // Top overlay bar (Surah/Page title + Night Mode + Exit)
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#CC0F172A"))
            setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP)
        }
        val titleTv = TextView(this).apply {
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        // Dynamic 3D Page-Fold Shadow Overlay for realistic page-turn effect
        val pageShadowOverlay = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.TRANSPARENT, Color.parseColor("#88000000"), Color.TRANSPARENT)
            )
            alpha = 0f
            isClickable = false
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        fsImg.cameraDistance = 9000f * resources.displayMetrics.density

        val btnBmToggle = Button(this).apply {
            isAllCaps = false; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)).apply { marginEnd = dp(5) }
        }
        val btnBmJump = Button(this).apply {
            isAllCaps = false; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#7C3AED", "#6D28D9", 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)).apply { marginEnd = dp(5) }
        }
        val btnNight = Button(this).apply {
            isAllCaps = false; textSize = 12f; setTextColor(Color.WHITE)
            background = gradientBg("#334155", "#475569", 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)).apply { marginEnd = dp(5) }
        }
        val btnExit = Button(this).apply {
            text = Strings.tr(store.appLanguage, "✕ خروج", "✕ Exit")
            isAllCaps = false; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#DC2626", "#EF4444", 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36))
            setOnClickListener { dlg.dismiss(); renderTab(1) }
        }
        topBar.addView(titleTv); topBar.addView(btnBmJump); topBar.addView(btnBmToggle); topBar.addView(btnNight); topBar.addView(btnExit)

        // Bottom overlay bar (Prev / Next)
        val botBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#CC0F172A"))
            setPadding(dp(12), dp(8), dp(12), dp(10))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        }
        val btnPrev = Button(this).apply {
            text = Strings.tr(store.appLanguage, "◀ السابقة", "◀ Prev")
            isAllCaps = false; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#334155", "#475569", 10)
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(8) }
        }
        val btnNext = Button(this).apply {
            text = Strings.tr(store.appLanguage, "التالية ▶", "Next ▶")
            isAllCaps = false; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#059669", "#10B981", 10)
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginStart = dp(8) }
        }
        botBar.addView(btnPrev); botBar.addView(btnNext)

        fun applyTheme() {
            val nm = store.mushafNightMode
            root.setBackgroundColor(if (nm) Color.parseColor("#0B101A") else Color.parseColor("#FCF8EC"))
            fsStatus.setTextColor(if (nm) Color.parseColor("#CBD5E1") else Color.parseColor("#475569"))
            btnNight.text = if (nm) (Strings.tr(store.appLanguage, "☀️ نهاري", "☀️ Day")) else (Strings.tr(store.appLanguage, "🌙 ليلي", "🌙 Night"))
            if (nm) {
                val inv = ColorMatrix(floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                ))
                fsImg.colorFilter = ColorMatrixColorFilter(inv)
            } else {
                fsImg.colorFilter = null
            }
        }

        fun loadFsPage(p: Int) {
            val target = p.coerceIn(1, 604)
            store.lastMushafPage = target
            val surah = QuranData.getSurahForPage(target)
            val juz = QuranData.getJuzForPage(target)
            titleTv.text = Strings.tr(store.appLanguage, "سورة ${surah.nameAr} • ج $juz • ص $target/604", "${surah.nameEn} • J$juz • $target/604")
            val instant = QuranData.getCachedPageInstant(this, target)
            if (instant?.bitmap != null) {
                fsImg.setImageBitmap(instant.bitmap)
                fsImg.visibility = View.VISIBLE
                fsStatus.visibility = View.GONE
            } else {
                fsImg.visibility = View.GONE
                fsStatus.visibility = View.VISIBLE
                fsStatus.text = Strings.tr(store.appLanguage, "⏳ جاري تحميل صفحة $target...", "⏳ Loading page $target...")
                Thread {
                    val res = QuranData.loadMushafPage(this, target)
                    uiHandler.post {
                        if (store.lastMushafPage == target) {
                            if (res.bitmap != null) {
                                fsImg.setImageBitmap(res.bitmap)
                                fsImg.visibility = View.VISIBLE
                                fsStatus.visibility = View.GONE
                            } else {
                                fsStatus.text = Strings.tr(store.appLanguage, "⚠️ تعذّر تحميل الصفحة — تأكد من الإنترنت", "⚠️ Could not load page")
                            }
                        }
                    }
                }.start()
            }
        }

        fun refreshFsBookmarkUi() {
            val curP = store.lastMushafPage
            val bmP = store.mushafBookmarkPage
            val here = (bmP == curP)
            btnBmJump.visibility = View.GONE
            btnBmToggle.text = when {
                bmP == 0 -> Strings.tr(store.appLanguage, "🔖 علامة", "🔖 Mark")
                here -> Strings.tr(store.appLanguage, "🔖 إزالة ✓", "🔖 Unpin ✓")
                else -> Strings.tr(store.appLanguage, "📌 ص $bmP", "📌 p.$bmP")
            }
            btnBmToggle.background = when {
                bmP == 0 -> gradientBg("#059669", "#10B981", 10)
                here -> gradientBg("#D97706", "#F59E0B", 10)
                else -> gradientBg("#7C3AED", "#6D28D9", 10)
            }
            // Auto-complete Daily Quran Wird (+5 pts) in Fullscreen Mushaf!
            if (store.completeDailyMissionOnce("quran_wird", 5)) {
                Toast.makeText(this, Strings.tr(store.appLanguage, "📖 ما شاء الله! أتممت مهمة ورد القرآن اليومي (+5 نقاط طاعة)", "📖 Daily Quran Wird complete! (+5 pts)"), Toast.LENGTH_SHORT).show()
            }
            // Auto-track page read for active Khatmah plan!
            if (store.recordKhatmahPageRead(curP)) {
                val totP = store.khatmahTargetCount * 604
                val dTarget = ((totP + store.khatmahTargetDays - 1) / store.khatmahTargetDays).coerceAtLeast(1)
                if (store.khatmahTodayPagesRead >= dTarget && store.completeDailyMissionOnce("khatmah_daily", 5)) {
                    if (activeSeason() == "RAMADAN") store.addRamadanGmPoints(80)
                    Toast.makeText(this, Strings.tr(store.appLanguage, "🎉 أتممت ورد الختمة اليومي ($dTarget صفحة) +5 نقاط!", "🎉 Daily Khatmah complete! +5 pts"), Toast.LENGTH_LONG).show()
                }
            }
        }

        // Realistic Hand-Turned Paper Page Slide with Moving Book-Spine Shadow!
        fun turnFsPageAnimated(targetPage: Int, forward: Boolean) {
            val w = fsImg.width.toFloat().coerceAtLeast(600f)
            val exitX = if (forward) w else -w
            pageShadowOverlay.translationX = 0f
            pageShadowOverlay.animate().alpha(0.75f).translationX(exitX * 0.45f).setDuration(170L).start()
            fsImg.animate()
                .translationX(exitX)
                .alpha(0.88f)
                .setDuration(170L)
                .withEndAction {
                    loadFsPage(targetPage)
                    refreshFsBookmarkUi()
                    fsImg.translationX = -exitX * 0.35f
                    fsImg.alpha = 0.75f
                    fsImg.animate()
                        .translationX(0f)
                        .alpha(1f)
                        .setDuration(190L)
                        .start()
                    pageShadowOverlay.animate().alpha(0f).translationX(0f).setDuration(190L).start()
                }
                .start()
        }

        btnBmToggle.setOnClickListener {
            val curP = store.lastMushafPage
            val bmP = store.mushafBookmarkPage
            when {
                bmP == 0 -> {
                    store.mushafBookmarkPage = curP
                    Toast.makeText(this, Strings.tr(store.appLanguage, "🔖 تم حفظ العلامة عند ص $curP", "🔖 Bookmarked p.$curP"), Toast.LENGTH_SHORT).show()
                    refreshFsBookmarkUi()
                }
                bmP == curP -> {
                    store.mushafBookmarkPage = 0
                    Toast.makeText(this, Strings.tr(store.appLanguage, "تمت إزالة العلامة — يمكنك وضعها في أي صفحة أخرى", "Bookmark removed"), Toast.LENGTH_SHORT).show()
                    refreshFsBookmarkUi()
                }
                else -> {
                    turnFsPageAnimated(bmP, bmP > curP)
                }
            }
        }
        btnNight.setOnClickListener {
            store.mushafNightMode = !store.mushafNightMode
            applyTheme()
        }
        btnPrev.setOnClickListener { if (store.lastMushafPage > 1) turnFsPageAnimated(store.lastMushafPage - 1, false) }
        btnNext.setOnClickListener { if (store.lastMushafPage < 604) turnFsPageAnimated(store.lastMushafPage + 1, true) }

        var controlsVisible = true
        var downX = 0f
        var downY = 0f
        fsImg.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> { downX = ev.x; downY = ev.y; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.x - downX
                    val dy = ev.y - downY
                    if (kotlin.math.abs(dx) > 16f && kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                        // Live finger-tracking paper drag + dynamic book-fold shadow!
                        fsImg.translationX = dx * 0.85f
                        pageShadowOverlay.translationX = dx * 0.5f
                        pageShadowOverlay.alpha = (kotlin.math.abs(dx) / 420f).coerceIn(0f, 0.72f)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val dx = ev.x - downX
                    val dy = ev.y - downY
                    if (kotlin.math.abs(dx) > 95f && kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                        if (dx > 0) {
                            if (store.lastMushafPage < 604) turnFsPageAnimated(store.lastMushafPage + 1, true)
                            else { fsImg.animate().translationX(0f).setDuration(140L).start(); pageShadowOverlay.animate().alpha(0f).setDuration(140L).start() }
                        } else {
                            if (store.lastMushafPage > 1) turnFsPageAnimated(store.lastMushafPage - 1, false)
                            else { fsImg.animate().translationX(0f).setDuration(140L).start(); pageShadowOverlay.animate().alpha(0f).setDuration(140L).start() }
                        }
                    } else if (kotlin.math.abs(dx) < 25f && kotlin.math.abs(dy) < 25f) {
                        controlsVisible = !controlsVisible
                        val vis = if (controlsVisible) View.VISIBLE else View.GONE
                        topBar.visibility = vis
                        botBar.visibility = vis
                    } else {
                        fsImg.animate().translationX(0f).setDuration(150L).start()
                        pageShadowOverlay.animate().alpha(0f).translationX(0f).setDuration(150L).start()
                    }
                    true
                }
                else -> false
            }
        }

        root.addView(fsStatus)
        root.addView(fsImg)
        root.addView(topBar)
        root.addView(botBar)
        dlg.setContentView(root)
        dlg.setOnDismissListener { if (currentTab == 1) renderTab(1) }

        applyTheme()
        loadFsPage(store.lastMushafPage)
        refreshFsBookmarkUi()
        dlg.show()
    }

    // --- Tab 2: Modern Visual Adhkar Grid + Spacious Full-Size Reader (with Original BeadTasbeehView!) ---
    private fun shareAppForReward() {
        val ar = store.isArabic
        val shareText = if (ar) {
            "✨ طريقك إلى الله والالتزام يبدأ بخطوة واحدة! 🕌🌿\n\nاكتشف تطبيق «ميقات المسلم» — رفيقك الذكي لتنظيم يومك وحفظ وقتك على طاعة الله:\n\n🕌 مواقيت الصلاة بدقة عالية مع الأذان والإقامة وبوصلة قبلة إسلامية فاخرة.\n📿 أذكار الصباح والمساء والنوم، سبحة حرة مفتوحة، و5 أوراد يومية من جوامع الدعاء.\n🏆 نظام تحفيزي من 10 مستويات وأوسمة ودروع «نقاط طاعتك» لمواصلة الالتزام.\n🛡️ حماية وقتك بحجب التطبيقات وقت الصلاة، والإنترنت الآمن، ولوحة رقابة عائلية سحابية.\n🤖 مساعد «مسلم AI» الذكي للإجابة على أسئلتك الدينية والتنظيمية.\n\n🤲 الدال على الخير كفاعله — شاركه مع من تحب وحمّله مجاناً الآن:\n🔗 https://github.com/Anas-crack/Mekat-Al-Muslim/releases"
        } else {
            "✨ Your path to devotion and discipline starts with a single step! 🕌🌿\n\nDiscover Miqat Al-Muslim — your smart daily companion:\n🕌 Accurate Prayer Times, Adhan/Iqama & Ornate Qibla Compass\n📿 Adhkar, Free Prophetic Tasbeeh, 5 Daily Dua Wirds & 10-Level Rank Shields\n🛡️ App Blocking during Prayer, Safe DNS & Cloud Family Control\n🤖 Muslim AI Assistant\n\n🔗 Download free:\nhttps://github.com/Anas-crack/Mekat-Al-Muslim/releases"
        }
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, Strings.tr(store.appLanguage, "تطبيق ميقات المسلم", "Miqat Al-Muslim"))
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(sendIntent, Strings.tr(store.appLanguage, "شارك التطبيق واكسب الأجر", "Share Miqat Al-Muslim")))
            if (store.completeDailyMissionOnce("share_reward", 5)) {
                Toast.makeText(this, Strings.tr(store.appLanguage, "🎉 جزاك الله خيراً! +5 نقاط للأجر بالنشر", "🎉 Thank you for sharing! +5 pts"), Toast.LENGTH_LONG).show()
                renderTab(2)
            }
        } catch (_: Exception) { }
    }

    private fun buildTasbeehTab(): View {
        val ar = store.isArabic
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(12), dp(12), dp(24)) }

        data class CatMeta(val idx: Int, val icon: String, val arTitle: String, val enTitle: String, val count: Int, val bgLight: String, val bgDark: String)
        val baseCategories = mutableListOf(
            CatMeta(8, "⭐", "طاعتك", "Obedience", DuaData.dailyTaatakMissions.size + (if (store.khatmahSystemEnabled) 1 else 0), "#FEF3C7", "#3D2B10"),
            CatMeta(9, "📿", "السبحة الحرة", "Free Tasbeeh", DuaData.propheticFreeTasbeeh.size, "#CFFAFE", "#0F313D"),
            CatMeta(10, "🤲", "الدعاء والنشر", "Dua & Share", DuaData.fiveDuaWirds.size, "#FCE7F3", "#3B1330"),
            CatMeta(1, "☀️", "أذكار الصباح", "Morning", AdhkarData.morningAdhkar.size, "#FEF9C3", "#3B3112"),
            CatMeta(2, "🌙", "أذكار المساء", "Evening", AdhkarData.eveningAdhkar.size, "#E0E7FF", "#1E224A"),
            CatMeta(3, "🛏️", "أذكار النوم", "Sleep", AdhkarData.sleepAdhkar.size, "#F3E8FF", "#2D1B4E"),
            CatMeta(6, "🕌", "أذكار بعد الصلاة", "Post-Prayer", AdhkarData.postPrayerAdhkarTasbeeh.size, "#D1FAE5", "#10382C"),
            CatMeta(4, "🌅", "الاستيقاظ", "Waking Up", AdhkarData.wakingAdhkar.size, "#FFEDD5", "#3E2414"),
            CatMeta(0, "📿", "تسبيح يومي", "Daily Tasbeeh", AdhkarData.tasbeehLibrary.size, "#E0F2FE", "#102E44"),
            CatMeta(5, "🛡️", "حصن المسلم", "Hisn Al-Muslim", AdhkarData.hisnSimpleAdhkar.size, "#DCFCE7", "#123824"),
            CatMeta(7, "💚", "ورد الصلاة على النبي", "Salawat (100x)", AdhkarData.salawatWird.size, "#FCE7F3", "#3B122B"),
            CatMeta(12, "📜", "حدث في هذا اليوم", "On This Day", 1, "#FEF3C7", "#3D2B10"),
            CatMeta(13, "🏆", "الإنجازات والأوسمة", "Achievements", 40, "#FEF3C7", "#3D2B10")
        )

        val categories: List<CatMeta> = baseCategories

        if (adhkarMenuOpen) {
            // === SCREEN A: Visual Category Grid Menu (Inspired by Reference Screenshot!) ===
            val isRamadanAdhkar = (activeSeason() == "RAMADAN")
            val heroCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = if (isRamadanAdhkar) gradientBg("#DD0F1E34", "#DD091322", 22).apply { setStroke(dp(1), Color.parseColor("#AAD4AF37")) }
                else gradientBg("#0284C7", "#0369A1", 20)
                setPadding(dp(16), dp(16), dp(16), dp(16))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            }
            if (isRamadanAdhkar) {
                // 1. الورد اليومي Card with Golden Play Button -> Mushaf
                val wirdRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    background = solidBg("#77112038", 16, "#55D4AF37")
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                    setOnClickListener { renderTab(1) }
                }
                val wTxt = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                wTxt.addView(TextView(this).apply {
                    text = Strings.tr(store.appLanguage, "📖 الورد اليومي:", "📖 Daily Quran Wird:")
                    textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                })
                wTxt.addView(TextView(this).apply {
                    text = Strings.tr(store.appLanguage, "متابعة القراءة من صفحة ${store.lastMushafPage} في المصحف الشريف", "Continue reading from Page ${store.lastMushafPage}")
                    textSize = 11.5f; setTextColor(Color.parseColor("#CBD5E1"))
                })
                wirdRow.addView(wTxt)
                wirdRow.addView(TextView(this).apply {
                    text = "▶"; textSize = 15f; gravity = Gravity.CENTER; setTextColor(Color.parseColor("#0A1124"))
                    background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#E8C068")) }
                    layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
                })
                heroCard.addView(wirdRow)

                // 2. Ornate Golden Verse Plaque (سورة الرعد - آية 28)
                val versePlaque = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = gradientBg("#15243D", "#0B1628", 16).apply { setStroke(dp(1), Color.parseColor("#D4AF37")) }
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                versePlaque.addView(TextView(this).apply {
                    text = "۞  ﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾  ۞"
                    textSize = 16.5f; setTypeface(Typeface.SERIF, Typeface.BOLD); setTextColor(Color.parseColor("#F5D061")); gravity = Gravity.CENTER
                })
                versePlaque.addView(TextView(this).apply {
                    text = Strings.tr(store.appLanguage, "سورة الرعد - آية 28", "Surah Ar-Ra'd • Verse 28")
                    textSize = 11f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0)
                })
                heroCard.addView(versePlaque)

                // 3. Side-by-side Morning & Evening Highlight Cards (أذكار الصباح | أذكار المساء)
                val meRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                fun mkQuickAdhkar(ic: String, title: String, catIdx: Int) = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    background = solidBg("#77112038", 16, "#66D4AF37")
                    setPadding(dp(10), dp(14), dp(10), dp(14))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4); marginEnd = dp(4) }
                    setOnClickListener { adhkarCategory = catIdx; adhkarCatIdx = 0; tasbeehSessionCount = 0; adhkarMenuOpen = false; renderTab(2) }
                    addView(TextView(this@MainActivity).apply { text = ic; textSize = 26f; gravity = Gravity.CENTER })
                    addView(TextView(this@MainActivity).apply {
                        text = title; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0)
                    })
                }
                meRow.addView(mkQuickAdhkar("☀️", Strings.tr(store.appLanguage, "أذكار الصباح", "Morning Adhkar"), 1))
                meRow.addView(mkQuickAdhkar("🌙", Strings.tr(store.appLanguage, "أذكار المساء", "Evening Adhkar"), 2))
                heroCard.addView(meRow)

                // 4. Embedded Live Electronic Tasbeeh Card (المسبحة الإلكترونية — matches Right Phone!)
                val miniTasbeehCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                    background = solidBg("#77112038", 18, "#66D4AF37")
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                miniTasbeehCard.addView(TextView(this).apply {
                    text = Strings.tr(store.appLanguage, "📿 المسبحة الإلكترونية", "📿 Electronic Tasbeeh")
                    textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F5D061"))
                    gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(6))
                })
                val miniRing = CircularTasbeehView(this).apply {
                    isDarkMode = true
                    isFreeMode = false
                    targetCount = 100
                    currentCount = store.freeTasbeehCount % 100
                    accentColor = Color.parseColor("#F5D061")
                    layoutParams = LinearLayout.LayoutParams(dp(136), dp(136)).apply { bottomMargin = dp(8) }
                    onCounterTapped = {
                        store.freeTasbeehCount = store.freeTasbeehCount + 1
                        store.totalTasbeehCount = store.totalTasbeehCount + 1
                        val mod100 = store.freeTasbeehCount % 100
                        currentCount = if (mod100 == 0) 100 else mod100
                        vibrateDhikr(mod100 == 0)
                        if (mod100 == 0 && store.completeDailyMissionOnce("tasbeeh_100", 5)) {
                            Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "🎉 ما شاء الله! أتممت 100 تسبيحة اليوم (+5 نقاط)", "🎉 100 Tasbeeh complete! (+5 pts)"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                miniTasbeehCard.addView(miniRing)
                miniTasbeehCard.addView(Button(this).apply {
                    text = Strings.tr(store.appLanguage, "سبحان الله وبحمده  (فتح السبحة الحرة)", "SubhanAllah wa Bihamdihi (Open Full)")
                    isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0A1124"))
                    background = gradientBg("#E8C068", "#B87E25", 20)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38))
                    setPadding(dp(18), 0, dp(18), 0)
                    setOnClickListener { adhkarCategory = 9; adhkarMenuOpen = false; renderTab(2) }
                })
                heroCard.addView(miniTasbeehCard)
            }
            heroCard.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "📿 قائمة الأذكار ووردك اليومي", "📿 Adhkar Library & Daily Wird")
                textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            })
            heroCard.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "🗓️ ${PrayerCalculator.formatHijriDate(true, store.hijriOffsetDays)}  •  إجمالي تسبيحاتك: ${store.totalTasbeehCount}", "🗓️ ${PrayerCalculator.formatHijriDate(false, store.hijriOffsetDays)} • Total Tasbeeh: ${store.totalTasbeehCount}")
                textSize = 12.5f; setTextColor(Color.parseColor("#E0F2FE")); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(4))
            })
            heroCard.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "اختر قسم الأذكار للبدء بالقراءة بخط كبير وواضح مع السبحة", "Choose an Adhkar category to start reading with beads")
                textSize = 12f; setTextColor(Color.parseColor("#BAE6FD")); gravity = Gravity.CENTER
            })
            heroCard.addView(makeBtn(Strings.tr(store.appLanguage, "🤖 اسأل مسلم AI عن أي دليل أو حديث", "🤖 Ask Muslim AI about any Hadith"), "#059669", "#10B981") {
                openMuslimAiDialog()
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38)).apply { topMargin = dp(8) }; textSize = 12.5f })
            col.addView(heroCard)

            // 3-column visual category cards grid
            for (rStart in categories.indices step 3) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                for (c in 0 until 3) {
                    val pos = rStart + c
                    if (pos < categories.size) {
                        val meta = categories[pos]
                        val tile = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                            val tileBg = if (isUiDark()) meta.bgDark else meta.bgLight
                            background = gradientBg(tileBg, tileBg, 18).apply {
                                setStroke(dp(1), Color.parseColor(if (isUiDark()) "#334155" else "#CBD5E1"))
                            }
                            setPadding(dp(8), dp(16), dp(8), dp(14))
                            layoutParams = LinearLayout.LayoutParams(0, dp(122), 1f).apply { marginStart = dp(4); marginEnd = dp(4) }
                            setOnClickListener {
                                adhkarCategory = meta.idx
                                adhkarCatIdx = 0
                                tasbeehSessionCount = 0
                                adhkarMenuOpen = false
                                renderTab(2)
                            }
                        }
                        tile.addView(TextView(this).apply { text = meta.icon; textSize = 32f; gravity = Gravity.CENTER })
                        tile.addView(TextView(this).apply {
                            text = if (ar) meta.arTitle else meta.enTitle
                            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); gravity = Gravity.CENTER
                            setPadding(0, dp(8), 0, dp(2))
                        })
                        tile.addView(TextView(this).apply {
                            text = Strings.tr(store.appLanguage, "${meta.count} ذكر", "${meta.count}")
                            textSize = 10.5f; setTextColor(textMuted()); gravity = Gravity.CENTER
                        })
                        row.addView(tile)
                    } else {
                        row.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, dp(10), 1f).apply { marginStart = dp(4); marginEnd = dp(4) } })
                    }
                }
                col.addView(row)
            }
            scroll.addView(col)
            return scroll
        }

        // === SCREEN B-0: 🏆 خانة الإنجازات والأوسمة المستقلة (بتصميم الشاشة الوسطى: وسام كبير بالأعلى + شبكة 3 أعمدة مصغرة للأوسمة) ===
        if (adhkarCategory == 13) {
            col.addView(makeBtn(Strings.tr(store.appLanguage, "← العودة لقائمة الأذكار", "← Back to Adhkar Menu"), "#334155", "#1E293B") {
                adhkarMenuOpen = true; renderTab(2)
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)).apply { bottomMargin = dp(10) } })

            val totalPts = store.obediencePoints
            val gmOnNow = (store.ramadanGmEnabled || activeSeason() == "RAMADAN")
            val gmPts = RanksManager.getEffectiveRamadanGmPoints(totalPts, store.ramadanGmPoints)
            val showGmHero = gmOnNow && gmPts >= 500

            val allRegBadges = RanksManager.levels.flatMap { it.badges }
            val allGmBadges = RanksManager.ramadanGrandMasterLevels.flatMap { it.badges }
            val unlockedRegCount = allRegBadges.count { totalPts >= it.requiredTotal }
            val unlockedGmCount = if (gmOnNow) allGmBadges.count { gmPts >= it.requiredTotal } else 0
            val totalUnlocked = unlockedRegCount + unlockedGmCount
            val totalPossible = allRegBadges.size + (if (gmOnNow) allGmBadges.size else 0)

            val achCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = if (activeSeason() == "RAMADAN" || showGmHero) {
                    gradientBg("#DD0E1B31", "#DD081221", 24).apply { setStroke(dp(1), Color.parseColor("#AAD4AF37")) }
                } else {
                    cardBg("#38BDF8")
                }
                setPadding(dp(16), dp(16), dp(16), dp(16))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
            }

            // Header: الإنجازات والأوسمة + counter + golden progress bar
            achCard.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "🏆 الإنجازات والأوسمة", "🏆 Achievements & Badges")
                textSize = 18.5f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (activeSeason() == "RAMADAN" || showGmHero) Color.WHITE else textPrimary())
                gravity = Gravity.CENTER
            })
            achCard.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "$totalUnlocked / $totalPossible وسام", "$totalUnlocked / $totalPossible Badges")
                textSize = 12.5f; setTextColor(Color.parseColor("#F5D061")); gravity = Gravity.CENTER
                setPadding(0, dp(3), 0, dp(8))
            })
            val topProgBg = FrameLayout(this).apply {
                background = solidBg("#441E293B", 8)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(7)).apply { bottomMargin = dp(12) }
            }
            val topProgPct = ((totalUnlocked * 100) / totalPossible.coerceAtLeast(1)).coerceIn(4, 100)
            topProgBg.addView(View(this).apply {
                background = gradientBg("#B47B19", "#F5D061", 8)
                layoutParams = FrameLayout.LayoutParams((dp(280) * topProgPct / 100).coerceAtLeast(dp(14)), FrameLayout.LayoutParams.MATCH_PARENT)
            })
            achCard.addView(topProgBg)

            // Centered Hero Active Shield Spotlight (Large top badge!)
            val heroBadge = if (showGmHero) RanksManager.getActiveRamadanGmBadge(gmPts) else RanksManager.getActiveBadge(totalPts)
            val heroLvlTitle = if (showGmHero) {
                val gl = RanksManager.getCurrentRamadanGmLevel(gmPts)
                val gd = RanksManager.ramadanGrandMasterLevels[gl - 1]
                if (ar) gd.nameAr else gd.nameEn
            } else {
                val rl = RanksManager.getCurrentLevel(totalPts)
                val rd = RanksManager.levels[rl - 1]
                Strings.tr(store.appLanguage, "المستوى $rl • ${rd.nameAr}", "Level $rl • ${rd.nameEn}")
            }

            val heroFrameBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                background = gradientBg("#66192B45", "#660C1628", 22).apply { setStroke(dp(1), Color.parseColor("#99D4AF37")) }
                setPadding(dp(14), dp(14), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
            }
            val spot = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(180), dp(172)).apply {
                    gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(6)
                }
            }
            spot.addView(ShieldAuraBackdrop(this).apply {
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            })
            spot.addView(ImageView(this).apply {
                setImageResource(RanksManager.getDrawableResId(this@MainActivity, heroBadge.drawableName))
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = FrameLayout.LayoutParams(dp(148), dp(148), Gravity.CENTER)
                setOnClickListener {
                    val zBox = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(dp(22), dp(22), dp(22), dp(18))
                        background = solidBg(if (isUiDark()) "#0F172A" else "#FBF7EE", 22, "#F5D061")
                    }
                    zBox.addView(ImageView(this@MainActivity).apply {
                        setImageResource(RanksManager.getDrawableResId(this@MainActivity, heroBadge.drawableName))
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        layoutParams = LinearLayout.LayoutParams(dp(220), dp(220)).apply { bottomMargin = dp(10) }
                    })
                    zBox.addView(TextView(this@MainActivity).apply {
                        text = if (ar) heroBadge.titleAr else heroBadge.titleEn
                        textSize = 18.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); gravity = Gravity.CENTER
                    })
                    zBox.addView(TextView(this@MainActivity).apply {
                        text = heroLvlTitle; textSize = 13f; setTextColor(Color.parseColor("#F5D061")); gravity = Gravity.CENTER
                    })
                    AlertDialog.Builder(this@MainActivity).setView(zBox).setPositiveButton(Strings.tr(store.appLanguage, "إغلاق", "Close"), null).show()
                }
            })
            heroFrameBox.addView(spot)
            heroFrameBox.addView(TextView(this).apply {
                text = if (ar) heroBadge.titleAr else heroBadge.titleEn
                textSize = 18.5f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (activeSeason() == "RAMADAN" || showGmHero) Color.WHITE else textPrimary())
                gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8))
            })
            // Brushed-Gold Ribbon Banner inside the Hero Frame (matches Middle Phone!)
            heroFrameBox.addView(TextView(this).apply {
                text = heroLvlTitle
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0A1124"))
                gravity = Gravity.CENTER
                background = gradientBg("#E8C068", "#B87E25", 10)
                setPadding(dp(18), dp(6), dp(18), dp(6))
            })
            achCard.addView(heroFrameBox)

            // Developer level preview strip (if Developer Mode)
            val realLvl = RanksManager.getCurrentLevel(totalPts)
            val curLvl = if (store.isDeveloperMode && devPreviewLevel in 1..RanksManager.MAX_LEVEL) devPreviewLevel else realLvl
            if (store.isDeveloperMode) {
                val devScroll = HorizontalScrollView(this).apply {
                    isHorizontalScrollBarEnabled = false
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                val devRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (dl in 1..RanksManager.MAX_LEVEL) {
                    val isSel = (curLvl == dl)
                    devRow.addView(Button(this).apply {
                        text = Strings.tr(store.appLanguage, "م$dl", "L$dl")
                        textSize = 11f; isAllCaps = false; setTypeface(null, Typeface.BOLD)
                        setTextColor(if (isSel) Color.WHITE else Color.parseColor("#FDE68A"))
                        background = if (isSel) gradientBg("#D97706", "#F59E0B", 10) else solidBg("#1E293B", 10, "#D97706")
                        layoutParams = LinearLayout.LayoutParams(dp(44), dp(32)).apply { marginEnd = dp(4) }
                        setOnClickListener { devPreviewLevel = dl; renderTab(2) }
                    })
                }
                devScroll.addView(devRow)
                achCard.addView(devScroll)
            }

            // Compact 3-Column Grid of Earned Badges + Current Level Badges (matching Showcase Middle Phone!)
            val displayBadges = if (store.isDeveloperMode && devPreviewLevel in 1..RanksManager.MAX_LEVEL) {
                RanksManager.levels[curLvl - 1].badges
            } else {
                val earned = allRegBadges.filter { totalPts >= it.requiredTotal }
                val currentSet = RanksManager.levels[realLvl - 1].badges
                (earned + currentSet).distinctBy { it.drawableName }
            }
            for (rStart in displayBadges.indices step 3) {
                val bRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                for (c in 0 until 3) {
                    val idx = rStart + c
                    if (idx < displayBadges.size) {
                        val b = displayBadges[idx]
                        val unlocked = totalPts >= b.requiredTotal
                        val tile = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                            background = solidBg(
                                if (unlocked) "#261B2A42" else "#22111827",
                                14,
                                if (unlocked) "#88D4AF37" else "#3364748B"
                            )
                            setPadding(dp(6), dp(8), dp(6), dp(8))
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                                marginStart = dp(3); marginEnd = dp(3)
                            }
                        }
                        tile.addView(ImageView(this).apply {
                            setImageResource(RanksManager.getDrawableResId(this@MainActivity, b.drawableName))
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            alpha = if (unlocked || store.isDeveloperMode) 1f else 0.30f
                            layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply { bottomMargin = dp(4) }
                        })
                        tile.addView(TextView(this).apply {
                            text = if (ar) b.titleAr else b.titleEn
                            textSize = 10.5f; setTypeface(null, Typeface.BOLD)
                            setTextColor(if (unlocked) Color.WHITE else textMuted())
                            gravity = Gravity.CENTER; maxLines = 2
                        })
                        tile.addView(TextView(this).apply {
                            text = if (unlocked) "✅ ${b.requiredTotal}" else "🔒 ${b.requiredTotal}"
                            textSize = 9.5f
                            setTextColor(if (unlocked) Color.parseColor("#F5D061") else textMuted())
                            gravity = Gravity.CENTER
                        })
                        bRow.addView(tile)
                    } else {
                        bRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, dp(10), 1f).apply { marginStart = dp(3); marginEnd = dp(3) } })
                    }
                }
                achCard.addView(bRow)
            }

            // Bottom Brushed-Gold Pill: المستوى والنقاط (matches Middle Phone bottom bar!)
            achCard.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "🏅 نقاط الإنجاز • $totalPts نقطة  (اليوم +${store.todayObediencePoints})", "🏅 Achievement Points • $totalPts pts (+${store.todayObediencePoints} today)")
                textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A"))
                gravity = Gravity.CENTER
                background = gradientBg("#66B47B19", "#446B4910", 18).apply { setStroke(dp(1), Color.parseColor("#CCD4AF37")) }
                setPadding(dp(14), dp(11), dp(14), dp(11))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
            })
            col.addView(achCard)

            // Ramadan Grand Master Section (when enabled or in Ramadan)
            if (gmOnNow) {
                val gmLvl = if (store.isDeveloperMode && devPreviewGmLevel in 1..5) devPreviewGmLevel else RanksManager.getCurrentRamadanGmLevel(gmPts)
                val gmDef = RanksManager.ramadanGrandMasterLevels[gmLvl - 1]
                val gmCard = makeCard(
                    Strings.tr(store.appLanguage, "🌙 أوسمة جراند ماستر الرمضانية • ${gmDef.nameAr}", "🌙 Ramadan Grand Master • ${gmDef.nameEn}"),
                    "#D4AF37"
                )
                if (store.isDeveloperMode) {
                    val gmDevRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                    }
                    for (gl in 1..5) {
                        val isSel = (gmLvl == gl)
                        gmDevRow.addView(Button(this).apply {
                            text = Strings.tr(store.appLanguage, "ج$gl", "GM$gl")
                            textSize = 11f; isAllCaps = false; setTypeface(null, Typeface.BOLD)
                            setTextColor(if (isSel) Color.WHITE else Color.parseColor("#FDE68A"))
                            background = if (isSel) gradientBg("#D97706", "#F59E0B", 10) else solidBg("#2E1065", 10, "#F59E0B")
                            layoutParams = LinearLayout.LayoutParams(0, dp(32), 1f).apply { marginEnd = dp(3) }
                            setOnClickListener { devPreviewGmLevel = gl; renderTab(2) }
                        })
                    }
                    gmCard.addView(gmDevRow)
                }
                gmCard.addView(TextView(this).apply {
                    text = Strings.tr(store.appLanguage, "⭐ نقاط رمضان الأسطورية: $gmPts / 10000 (تُحسب تلقائياً بعد 10,000 نقطة)", "⭐ Ramadan GM Points: $gmPts / 10000")
                    textSize = 12f; setTextColor(Color.parseColor("#F5D061")); setPadding(0, 0, 0, dp(8))
                })
                for (rs in 0 until gmDef.badges.size step 2) {
                    val gRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                    }
                    for (bi in rs until minOf(rs + 2, gmDef.badges.size)) {
                        val b = gmDef.badges[bi]
                        val unl = gmPts >= b.requiredTotal
                        val gTile = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                            background = solidBg(if (unl) "#2E1065" else "#1E293B", 14, if (unl) "#F5D061" else "#64748B")
                            setPadding(dp(8), dp(10), dp(8), dp(10))
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4); marginEnd = dp(4) }
                        }
                        gTile.addView(ImageView(this).apply {
                            setImageResource(RanksManager.getDrawableResId(this@MainActivity, b.drawableName))
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            alpha = if (unl || store.isDeveloperMode) 1f else 0.35f
                            layoutParams = LinearLayout.LayoutParams(dp(76), dp(76)).apply { bottomMargin = dp(5) }
                        })
                        gTile.addView(TextView(this).apply {
                            text = if (ar) b.titleAr else b.titleEn
                            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                        })
                        gTile.addView(TextView(this).apply {
                            text = if (unl) "✅ مفتوح (${b.requiredTotal})" else "🔒 عند ${b.requiredTotal}"
                            textSize = 10.5f; setTextColor(if (unl) Color.parseColor("#F5D061") else textMuted()); gravity = Gravity.CENTER
                        })
                        gRow.addView(gTile)
                    }
                    gmCard.addView(gRow)
                }
                col.addView(gmCard)
            }

            scroll.addView(col)
            return scroll
        }

                // === SCREEN B-1: قسم طاعتك (المهام اليومية الثابتة — كل مهمة +5 نقاط) ===
        if (adhkarCategory == 8) {
            checkAndAwardFivePrayersMission(store.todayStr(), false)
            col.addView(makeBtn(Strings.tr(store.appLanguage, "← العودة لقائمة الأذكار", "← Back to Adhkar Menu"), "#334155", "#1E293B") {
                adhkarMenuOpen = true; renderTab(2)
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)).apply { bottomMargin = dp(10) } })

            val doneCount = DuaData.dailyTaatakMissions.count { store.isDailyMissionDone(it.key) }
            val header = makeCard(Strings.tr(store.appLanguage, "⭐ قسم طاعتك • المهام اليومية الثابتة", "⭐ Your Obedience • Daily Missions"), "#D97706")
            header.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "التزم بمهامك اليومية، وكل مهمة تكتمل تمنحك +5 نقاط طاعة فوراً!\nإنجازك اليوم: $doneCount / ${DuaData.dailyTaatakMissions.size} مهام  •  نقاطك الإجمالية: ${store.obediencePoints}", "Complete your daily missions (+5 pts each)!\nToday: $doneCount / ${DuaData.dailyTaatakMissions.size}  •  Total Points: ${store.obediencePoints}")
                textSize = 13f; setTextColor(textPrimary())
            })
            col.addView(header)

            val activeMissions = if (store.khatmahSystemEnabled) {
                listOf(com.muslimtimekeeper.app.core.DailyMissionDef("khatmah_daily", "📖", "ورد الختمة اليومي", "Daily Khatmah Wird", "أتمم صفحات وردك اليومي في نظام الختمات (+5 نقاط)", "Complete today's Khatmah pages (+5 pts)")) + DuaData.dailyTaatakMissions
            } else DuaData.dailyTaatakMissions
            for (m in activeMissions) {
                val done = store.isDailyMissionDone(m.key)
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = solidBg(
                        if (done) (if (isUiDark()) "#14382B" else "#ECFDF5") else (if (isUiDark()) "#1E293B" else "#FBF7EE"),
                        16,
                        if (done) "#10B981" else "#64748B"
                    )
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                }
                row.addView(TextView(this).apply { text = m.icon; textSize = 24f; setPadding(0, 0, dp(10), 0) })
                val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
                info.addView(TextView(this).apply {
                    text = if (ar) m.titleAr else m.titleEn
                    textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
                })
                info.addView(TextView(this).apply {
                    text = if (ar) m.descAr else m.descEn
                    textSize = 11.5f; setTextColor(textMuted())
                })
                row.addView(info)
                val actBtn = Button(this).apply {
                    text = if (done) (Strings.tr(store.appLanguage, "✅ مكتمل", "✅ Done")) else (if (m.key == "share_reward") (Strings.tr(store.appLanguage, "مشاركة", "Share")) else (Strings.tr(store.appLanguage, "ابدأ ←", "Start →")))
                    textSize = 12f; isAllCaps = false; setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    background = if (done) gradientBg("#059669", "#10B981", 10) else gradientBg("#0284C7", "#0EA5E9", 10)
                    layoutParams = LinearLayout.LayoutParams(dp(86), dp(38))
                    setOnClickListener {
                        when (m.key) {
                            "morning_adhkar" -> { adhkarCategory = 1; adhkarCatIdx = 0; tasbeehSessionCount = 0; adhkarMenuOpen = false; renderTab(2) }
                            "evening_adhkar" -> { adhkarCategory = 2; adhkarCatIdx = 0; tasbeehSessionCount = 0; adhkarMenuOpen = false; renderTab(2) }
                            "sleep_adhkar" -> { adhkarCategory = 3; adhkarCatIdx = 0; tasbeehSessionCount = 0; adhkarMenuOpen = false; renderTab(2) }
                            "tasbeeh_100" -> { adhkarCategory = 9; adhkarMenuOpen = false; renderTab(2) }
                            "dua_wird" -> { adhkarCategory = 10; selectedDuaWirdIdx = -1; adhkarMenuOpen = false; renderTab(2) }
                            "five_prayers" -> { renderTab(3) }
                            "quran_wird" -> { renderTab(1) }
                            "khatmah_daily" -> { quranSubTab = 1; quranMenuOpen = false; renderTab(1) }
                            "share_reward" -> { shareAppForReward() }
                        }
                    }
                }
                row.addView(actBtn)
                col.addView(row)
            }
            scroll.addView(col)
            return scroll
        }

        // === SCREEN B-2: قسم السبحة الحرة (كل الأذكار النبوية بدون عدد محدد • كل 100 تسبيحة = +5 نقاط) ===
        if (adhkarCategory == 9) {
            col.addView(makeBtn(Strings.tr(store.appLanguage, "← العودة لقائمة الأذكار", "← Back to Adhkar Menu"), "#334155", "#1E293B") {
                adhkarMenuOpen = true; renderTab(2)
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)).apply { bottomMargin = dp(10) } })

            val selIdx = freeTasbeehSelectedIdx.coerceIn(0, DuaData.propheticFreeTasbeeh.lastIndex)
            val dhikrPair = DuaData.propheticFreeTasbeeh[selIdx]
            val curDhikrCount = store.getFreeTasbeehCount(selIdx)
            val freeCard = makeCard(Strings.tr(store.appLanguage, "📿 السبحة الحرة (أذكار نبوية • عدد مفتوح لكل ذكر)", "📿 Free Prophetic Tasbeeh (Per-Dhikr Unlimited)"), "#0284C7")
            freeCard.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "لكل ذكر عداد مستقل لا محدود خاص به، وكل 100 تسبيحة تحصل تلقائياً على +5 نقاط طاعة!", "Each dhikr has its own independent unlimited counter — every 100 tasbeehs awards +5 pts!")
                textSize = 12f; setTextColor(textMuted()); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8))
            })
            val curDhikrTv = TextView(this).apply {
                text = dhikrPair.first
                textSize = 21f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); gravity = Gravity.CENTER
                setPadding(dp(8), dp(10), dp(8), dp(4))
            }
            val curSubTv = TextView(this).apply {
                text = dhikrPair.second
                textSize = 12f; setTextColor(textMuted()); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(10))
            }
            val freeCountTv = TextView(this).apply {
                text = Strings.tr(store.appLanguage, "عداد هذا الذكر: $curDhikrCount  •  التالي للـ +5 نقاط: ${100 - (curDhikrCount % 100)}", "Dhikr Count: $curDhikrCount  •  Next +5 pts in: ${100 - (curDhikrCount % 100)}")
                textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981")); gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(8))
            }
            freeCard.addView(curDhikrTv); freeCard.addView(curSubTv); freeCard.addView(freeCountTv)

            val styleSwitchFree = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            styleSwitchFree.addView(Button(this).apply {
                text = Strings.tr(store.appLanguage, "📿 سبحة خرز", "📿 Beads")
                textSize = 12f; isAllCaps = false; setTypeface(null, Typeface.BOLD)
                val sel = store.tasbeehStyleMode == 0
                background = if (sel) gradientBg("#0284C7", "#0EA5E9", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (sel) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(4) }
                setOnClickListener { store.tasbeehStyleMode = 0; renderTab(2) }
            })
            styleSwitchFree.addView(Button(this).apply {
                text = Strings.tr(store.appLanguage, "⭕ عداد دائري", "⭕ Circular Ring")
                textSize = 12f; isAllCaps = false; setTypeface(null, Typeface.BOLD)
                val sel = store.tasbeehStyleMode == 1
                background = if (sel) gradientBg("#059669", "#10B981", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (sel) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginStart = dp(4) }
                setOnClickListener { store.tasbeehStyleMode = 1; renderTab(2) }
            })
            freeCard.addView(styleSwitchFree)

            val onFreeTap: () -> Unit = {
                val newFree = store.getFreeTasbeehCount(selIdx) + 1
                store.setFreeTasbeehCount(selIdx, newFree)
                store.freeTasbeehCount = newFree
                store.totalTasbeehCount = store.totalTasbeehCount + 1
                vibrateDhikr(newFree % 100 == 0)
                if (newFree % 100 == 0 && store.completeDailyMissionOnce("tasbeeh_100", 5)) {
                    Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "🎉 أتممت 100 تسبيحة اليوم! +5 نقاط طاعة", "🎉 100 Tasbeehs! +5 Obedience Points"), Toast.LENGTH_SHORT).show()
                }
                freeCountTv.text = Strings.tr(store.appLanguage, "عداد هذا الذكر: $newFree  •  التالي للـ +5 نقاط: ${100 - (newFree % 100)}", "Dhikr Count: $newFree  •  Next +5 pts in: ${100 - (newFree % 100)}")
            }

            if (store.tasbeehStyleMode == 1) {
                val circ = CircularTasbeehView(this).apply {
                    isFreeMode = true
                    isDarkMode = isUiDark()
                    currentCount = store.getFreeTasbeehCount(selIdx)
                    targetCount = 100
                    accentColor = Color.parseColor(if (activeSeason() == "RAMADAN") "#F5D061" else "#10B981")
                    layoutParams = LinearLayout.LayoutParams(dp(190), dp(190)).apply { gravity = Gravity.CENTER_HORIZONTAL }
                    onCounterTapped = {
                        onFreeTap()
                        currentCount = store.getFreeTasbeehCount(selIdx)
                    }
                }
                freeCard.addView(circ)
            } else {
                val freeBead = BeadTasbeehView(this).apply {
                    beadTheme = store.selectedBeadTheme
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(185))
                    onBeadTapped = onFreeTap
                }
                freeCard.addView(freeBead)
            }

            val ctrlRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, 0) }
            ctrlRow.addView(makeBtn(Strings.tr(store.appLanguage, "🔄 تصفير عداد هذا الذكر", "🔄 Reset This Dhikr"), "#475569", "#334155") {
                store.setFreeTasbeehCount(selIdx, 0); renderTab(2)
            }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f) })
            freeCard.addView(ctrlRow)
            col.addView(freeCard)

            val listCard = makeCard(
                Strings.tr(store.appLanguage, "📜 مكتبة السبحة الحرة (${DuaData.propheticFreeTasbeeh.size} ذكراً نبوياً)", "📜 Free Tasbeeh Library (${DuaData.propheticFreeTasbeeh.size} Adhkar)"),
                "#059669"
            )
            val searchIn = EditText(this).apply {
                hint = Strings.tr(store.appLanguage, "🔍 ابحث في الـ ${DuaData.propheticFreeTasbeeh.size} ذكراً (مثلاً: استغفر، صلي، الحمد)...", "🔍 Search adhkar...")
                setTextColor(textPrimary()); setHintTextColor(textMuted())
                background = solidBg(if (isUiDark()) "#1E293B" else "#F1F5F9", 12, "#059669")
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            val itemsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            fun renderFilteredAdhkar(query: String) {
                itemsContainer.removeAllViews()
                val q = query.trim()
                val matched = DuaData.propheticFreeTasbeeh.mapIndexedNotNull { idx, pair ->
                    if (q.isEmpty() || pair.first.contains(q, ignoreCase = true) || pair.second.contains(q, ignoreCase = true)) idx to pair else null
                }
                for ((idx, pair) in matched) {
                    val isSel = idx == freeTasbeehSelectedIdx
                    itemsContainer.addView(TextView(this).apply {
                        val itemCnt = store.getFreeTasbeehCount(idx)
                        text = (if (isSel) "✅ " else "${idx + 1}. ") + pair.first + (if (itemCnt > 0) "  ($itemCnt)" else "")
                        textSize = 13.5f; setTypeface(null, if (isSel) Typeface.BOLD else Typeface.NORMAL)
                        setTextColor(if (isSel) Color.parseColor("#10B981") else textPrimary())
                        background = solidBg(if (isSel) (if (isUiDark()) "#10382C" else "#DCFCE7") else (if (isUiDark()) "#1E293B" else "#F8FAFC"), 12)
                        setPadding(dp(12), dp(9), dp(12), dp(9))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                        setOnClickListener { freeTasbeehSelectedIdx = idx; renderTab(2) }
                    })
                }
            }
            searchIn.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    renderFilteredAdhkar(s?.toString() ?: "")
                }
                override fun afterTextChanged(s: Editable?) {}
            })
            listCard.addView(searchIn)
            listCard.addView(itemsContainer)
            renderFilteredAdhkar("")
            col.addView(listCard)
            scroll.addView(col)
            return scroll
        }

        // === SCREEN B-3: قسم الدعاء (5 أوراد يومية × 20-22 دعاء) + الأجر بالنشر ===
        if (adhkarCategory == 10) {
            col.addView(makeBtn(Strings.tr(store.appLanguage, "← العودة لقائمة الأذكار", "← Back to Adhkar Menu"), "#334155", "#1E293B") {
                if (selectedDuaWirdIdx >= 0) { selectedDuaWirdIdx = -1; renderTab(2) }
                else { adhkarMenuOpen = true; renderTab(2) }
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)).apply { bottomMargin = dp(10) } })

            if (selectedDuaWirdIdx < 0) {
                // Share for Reward Card (الأجر بالنشر)
                val shareCard = makeCard(Strings.tr(store.appLanguage, "📢 الأجر بالنشر • شارك الخير واكسب +5 نقاط", "📢 Share & Earn Reward (+5 pts)"), "#059669")
                shareCard.addView(TextView(this).apply {
                    text = Strings.tr(store.appLanguage, "الدال على الخير كفاعله! شارك تطبيق ميقات المسلم مع أصدقائك وأحبائك على واتساب أو فيسبوك واكسب +5 نقاط طاعة يومياً.", "Guide others to good! Share Miqat Al-Muslim on WhatsApp or Facebook and earn +5 daily points.")
                    textSize = 13f; setTextColor(textPrimary()); setPadding(0, 0, 0, dp(8))
                })
                val sharedToday = store.isDailyMissionDone("share_reward")
                shareCard.addView(makeBtn(
                    if (sharedToday) (Strings.tr(store.appLanguage, "✅ تمت المشاركة اليوم (+5 نقاط) • شارك مجدداً", "✅ Shared Today • Share Again"))
                    else (Strings.tr(store.appLanguage, "📤 شارك التطبيق الآن (+5 نقاط)", "📤 Share App Now (+5 pts)")),
                    "#059669", "#10B981"
                ) { shareAppForReward() })
                col.addView(shareCard)

                // 5 Daily Dua Wirds List
                val wirdsCard = makeCard(Strings.tr(store.appLanguage, "🤲 أوراد الدعاء اليومية (5 أوراد • كل ورد +5 نقاط)", "🤲 5 Daily Dua Wirds (+5 pts each)"), "#7C3AED")
                DuaData.fiveDuaWirds.forEachIndexed { idx, w ->
                    val doneW = store.isDailyMissionDone("dua_${w.id}")
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                        background = solidBg(if (doneW) (if (isUiDark()) "#14382B" else "#ECFDF5") else (if (isUiDark()) "#1E293B" else "#F8FAFC"), 14, if (doneW) "#10B981" else "#7C3AED")
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                        setOnClickListener { selectedDuaWirdIdx = idx; selectedDuaItemIdx = 0; renderTab(2) }
                    }
                    row.addView(TextView(this).apply { text = w.icon; textSize = 24f; setPadding(0, 0, dp(10), 0) })
                    val wInfo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
                    wInfo.addView(TextView(this).apply {
                        text = if (ar) w.titleAr else w.titleEn
                        textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
                    })
                    wInfo.addView(TextView(this).apply {
                        text = if (ar) "${w.duas.size} دعاء مأثور  •  " + (if (doneW) "✅ مكتمل اليوم (+5)" else "اضغط للقراءة (+5 نقاط)")
                        else "${w.duas.size} Duas • " + (if (doneW) "✅ Done today" else "Tap to read (+5 pts)")
                        textSize = 11.5f; setTextColor(if (doneW) Color.parseColor("#10B981") else textMuted())
                    })
                    row.addView(wInfo)
                    wirdsCard.addView(row)
                }
                col.addView(wirdsCard)
            } else {
                // Interactive Dua Wird Reader
                val w = DuaData.fiveDuaWirds[selectedDuaWirdIdx.coerceIn(0, DuaData.fiveDuaWirds.lastIndex)]
                val idx = selectedDuaItemIdx.coerceIn(0, w.duas.lastIndex)
                val readerCard = makeCard("${w.icon} ${if (ar) w.titleAr else w.titleEn} (${idx + 1} / ${w.duas.size})", "#7C3AED")
                readerCard.addView(TextView(this).apply {
                    text = w.duas[idx]
                    textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); gravity = Gravity.CENTER
                    setPadding(dp(10), dp(22), dp(10), dp(22))
                })
                val navR = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                if (idx > 0) {
                    navR.addView(makeBtn(Strings.tr(store.appLanguage, "السابق", "Prev"), "#475569", "#334155") {
                        selectedDuaItemIdx = idx - 1; renderTab(2)
                    }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(8) } })
                }
                val isLast = idx == w.duas.lastIndex
                navR.addView(makeBtn(
                    if (isLast) (Strings.tr(store.appLanguage, "✅ إتمام الورد (+5 نقاط)", "✅ Finish Wird (+5 pts)"))
                    else (Strings.tr(store.appLanguage, "الدعاء التالي ←", "Next Dua →")),
                    if (isLast) "#059669" else "#7C3AED",
                    if (isLast) "#10B981" else "#6D28D9"
                ) {
                    if (isLast) {
                        val awarded = store.completeDailyMissionOnce("dua_${w.id}", 5)
                        store.completeDailyMissionOnce("dua_wird", if (awarded) 0 else 5)
                        Toast.makeText(
                            this@MainActivity,
                            if (awarded) (Strings.tr(store.appLanguage, "🎉 تقبل الله دعاءك! +5 نقاط طاعة", "🎉 Dua Wird complete! +5 pts"))
                            else (Strings.tr(store.appLanguage, "🤲 تقبل الله دعاءك!", "🤲 May Allah accept your dua!")),
                            Toast.LENGTH_SHORT
                        ).show()
                        selectedDuaWirdIdx = -1; renderTab(2)
                    } else {
                        selectedDuaItemIdx = idx + 1; renderTab(2)
                    }
                }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(44), 1.4f) })
                readerCard.addView(navR)
                col.addView(readerCard)
            }
            scroll.addView(col)
            return scroll
        }

        // === SCREEN B-4: نظام الختمات التلقائي (مفعّل من المطور لموسم رمضان) ===
        // === SCREEN B-5: حدث في هذا اليوم في التاريخ الإسلامي (تلقائي بالتاريخ الهجري عبر الإنترنت) ===
        if (adhkarCategory == 12) {
            col.addView(makeBtn(Strings.tr(store.appLanguage, "← العودة لقائمة الأذكار", "← Back to Adhkar Menu"), "#334155", "#1E293B") {
                adhkarMenuOpen = true; renderTab(2)
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)).apply { bottomMargin = dp(10) } })

            val hijriToday = PrayerCalculator.formatHijriDate(ar, store.hijriOffsetDays)
            val hdr = makeCard(Strings.tr(store.appLanguage, "📜 حدث في هذا اليوم في التاريخ الإسلامي", "📜 On This Day in Islamic History"), "#D97706")
            hdr.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "🗓️ التاريخ الهجري اليوم: $hijriToday", "🗓️ Today's Hijri Date: $hijriToday")
                textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F59E0B"))
                setPadding(0, 0, 0, dp(8))
            })
            val bodyTv = TextView(this).apply {
                text = if (cachedOnThisDayDate == hijriToday && cachedOnThisDayText.isNotBlank()) cachedOnThisDayText
                else (Strings.tr(store.appLanguage, "⏳ جاري البحث في كتب السيرة والتاريخ الإسلامي عن أحداث يوم $hijriToday...", "⏳ Fetching authentic Islamic historical events for $hijriToday..."))
                textSize = 14.5f
                setTextColor(textPrimary())
                setLineSpacing(dp(5).toFloat(), 1.15f)
                setPadding(dp(4), dp(6), dp(4), dp(10))
            }
            hdr.addView(bodyTv)
            fun loadOnThisDay(forceRefresh: Boolean) {
                if (!forceRefresh && cachedOnThisDayDate == hijriToday && cachedOnThisDayText.isNotBlank()) return
                bodyTv.text = Strings.tr(store.appLanguage, "⏳ جاري جلب الأحداث الإسلامية ليوم $hijriToday...", "⏳ Loading Islamic events for $hijriToday...")
                Thread {
                    val result = com.muslimtimekeeper.app.core.MuslimAiEngine.fetchOnThisDayIslamicEvent(hijriToday, ar)
                    uiHandler.post {
                        cachedOnThisDayDate = hijriToday
                        cachedOnThisDayText = result
                        bodyTv.text = result
                    }
                }.start()
            }
            hdr.addView(makeBtn(Strings.tr(store.appLanguage, "🔄 تحديث أحداث اليوم", "🔄 Refresh Today's Events"), "#0284C7", "#0EA5E9") {
                loadOnThisDay(true)
            })
            col.addView(hdr)
            loadOnThisDay(false)
            scroll.addView(col)
            return scroll
        }

        if (adhkarCategory == 11) {
            quranSubTab = 1
            adhkarMenuOpen = true
            uiHandler.post { renderTab(1) }
            scroll.addView(col)
            return scroll
        }

        // === SCREEN B: Fixed-Position Tasbeeh + Scrollable Dhikr Text + Bead/Circular Switcher ===
        val curMeta = categories.firstOrNull { it.idx == adhkarCategory } ?: categories.first()
        val list = when (adhkarCategory) {
            1 -> AdhkarData.morningAdhkar
            2 -> AdhkarData.eveningAdhkar
            3 -> AdhkarData.sleepAdhkar
            4 -> AdhkarData.wakingAdhkar
            5 -> AdhkarData.hisnSimpleAdhkar
            6 -> AdhkarData.postPrayerAdhkarTasbeeh
            7 -> AdhkarData.salawatWird
            else -> AdhkarData.tasbeehLibrary
        }
        val selIdx = if (adhkarCategory == 0) store.selectedTasbeehIndex.coerceIn(0, list.lastIndex) else adhkarCatIdx.coerceIn(0, list.lastIndex)
        val item = list[selIdx]

        // Fixed Full-Height Root: Top bar + Scrollable Middle Dhikr Card (weight=1) + Fixed Bottom Tasbeeh Dock!
        val fixedRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }

        // 1. Reader Top Header Bar
        val topBarCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = gradientBg("#0284C7", "#0369A1", 16)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        topBarCard.addView(Button(this).apply {
            text = Strings.tr(store.appLanguage, "◀ القائمة", "◀ Menu")
            isAllCaps = false; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0369A1", "#075985", 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(34)).apply { marginEnd = dp(6) }
            setOnClickListener { adhkarMenuOpen = true; renderTab(2) }
        })
        topBarCard.addView(TextView(this).apply {
            text = "${curMeta.icon} " + (if (ar) curMeta.arTitle else curMeta.enTitle)
            textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        topBarCard.addView(Button(this).apply {
            text = "T+"; isAllCaps = false; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0369A1", "#075985", 10)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(34)).apply { marginEnd = dp(4) }
            setOnClickListener { adhkarFontSp = (adhkarFontSp + 2f).coerceAtMost(32f); renderTab(2) }
        })
        topBarCard.addView(Button(this).apply {
            text = "T-"; isAllCaps = false; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0369A1", "#075985", 10)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(34)).apply { marginEnd = dp(4) }
            setOnClickListener { adhkarFontSp = (adhkarFontSp - 2f).coerceAtLeast(16f); renderTab(2) }
        })
        topBarCard.addView(Button(this).apply {
            text = "📖"; isAllCaps = false; textSize = 13f; setTextColor(Color.WHITE)
            background = gradientBg("#0369A1", "#075985", 10)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(34))
            setOnClickListener {
                val titles = list.map { Strings.tr(store.appLanguage, "${it.titleAr} (${it.target})", "${it.titleEn} (${it.target})") }.toTypedArray()
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(if (ar) curMeta.arTitle else curMeta.enTitle)
                    .setItems(titles) { _, which ->
                        if (adhkarCategory == 0) store.selectedTasbeehIndex = which else adhkarCatIdx = which
                        tasbeehSessionCount = 0
                        renderTab(2)
                    }.setNegativeButton(s("cancel"), null).show()
            }
        })
        fixedRoot.addView(topBarCard)

        // 2. SCROLLABLE Middle Dhikr Reading Area (weight = 1f -> long dhikr scrolls INSIDE here, NEVER pushing Tasbeeh down!)
        val dhikrScroll = ScrollView(this).apply {
            isFillViewport = true
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { bottomMargin = dp(8) }
        }
        val readCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val cBg = if (isUiDark()) "#111C30" else "#FFFDF7"
            background = gradientBg(cBg, cBg, 18).apply {
                setStroke(dp(1), Color.parseColor(if (isUiDark()) "#334155" else "#E2E8F0"))
            }
            setPadding(dp(16), dp(14), dp(16), dp(12))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        }
        readCard.addView(TextView(this).apply {
            text = if (ar) item.textAr else item.textEn
            textSize = adhkarFontSp
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (isUiDark()) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A"))
            gravity = Gravity.CENTER
            setLineSpacing(dp(6).toFloat(), 1.22f)
            setPadding(0, dp(4), 0, dp(10))
        })
        val fadlTv = TextView(this).apply {
            text = "✨ " + (if (ar) item.fadlAr else item.fadlEn)
            textSize = 12.5f; setTextColor(if (isUiDark()) Color.parseColor("#A7F3D0") else Color.parseColor("#047857"))
            gravity = Gravity.CENTER
            background = gradientBg(if (isUiDark()) "#1E293B" else "#ECFDF5", if (isUiDark()) "#1E293B" else "#ECFDF5", 12)
            setPadding(dp(10), dp(7), dp(10), dp(7))
            visibility = if (showFadlInTasbeeh) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        readCard.addView(fadlTv)

        val actStrip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        fun addAct(lbl: String, onClick: () -> Unit) {
            actStrip.addView(Button(this).apply {
                text = lbl; isAllCaps = false; textSize = 11f; setTypeface(null, Typeface.BOLD)
                background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10); setTextColor(Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { marginStart = dp(2); marginEnd = dp(2) }
                setOnClickListener { onClick() }
            })
        }
        addAct(Strings.tr(store.appLanguage, "ℹ️ الدليل", "ℹ️ Dalil")) {
            showFadlInTasbeeh = !showFadlInTasbeeh
            fadlTv.visibility = if (showFadlInTasbeeh) View.VISIBLE else View.GONE
        }
        addAct(Strings.tr(store.appLanguage, "🔊 استماع", "🔊 Listen")) {
            speakTasbeeh(if (ar) item.textAr else item.textEn)
        }
        addAct(Strings.tr(store.appLanguage, "↩️ السابق", "↩️ Prev")) {
            val prev = if (selIdx > 0) selIdx - 1 else list.lastIndex
            if (adhkarCategory == 0) store.selectedTasbeehIndex = prev else adhkarCatIdx = prev
            tasbeehSessionCount = 0
            renderTab(2)
        }
        addAct(Strings.tr(store.appLanguage, "التالي ◀", "Next ▶")) {
            val nxt = (selIdx + 1) % list.size
            if (adhkarCategory == 0) store.selectedTasbeehIndex = nxt else adhkarCatIdx = nxt
            tasbeehSessionCount = 0
            renderTab(2)
        }
        readCard.addView(actStrip)
        dhikrScroll.addView(readCard)
        fixedRoot.addView(dhikrScroll)

        // 3. FIXED BOTTOM TASBEEH DOCK (Never moves even when Dhikr is very long!)
        val beadCard = makeCard().apply {
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val statsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(6))
        }
        val totalAdhkarTv = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "الذكر: ${selIdx + 1} / ${list.size}", "Dhikr: ${selIdx + 1} / ${list.size}")
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val countTv = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "التكرار: $tasbeehSessionCount / ${item.target}", "Count: $tasbeehSessionCount / ${item.target}")
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981"))
            setPadding(0, 0, dp(8), 0)
        }
        // Compact Bead / Circular Mode Toggle right in the stats bar!
        val modeToggleBtn = Button(this).apply {
            text = if (store.tasbeehStyleMode == 0) (Strings.tr(store.appLanguage, "⭕ دائري", "⭕ Ring")) else (Strings.tr(store.appLanguage, "📿 خرز", "📿 Beads"))
            textSize = 11f; isAllCaps = false; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0284C7", "#0EA5E9", 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(30))
            setPadding(dp(10), 0, dp(10), 0)
            setOnClickListener {
                store.tasbeehStyleMode = if (store.tasbeehStyleMode == 0) 1 else 0
                renderTab(2)
            }
        }
        statsRow.addView(totalAdhkarTv); statsRow.addView(countTv); statsRow.addView(modeToggleBtn)
        beadCard.addView(statsRow)

        val onAdhkarTap: () -> Unit = {
            tasbeehSessionCount++
            store.totalTasbeehCount = store.totalTasbeehCount + 1
            countTv.text = Strings.tr(store.appLanguage, "التكرار: $tasbeehSessionCount / ${item.target}", "Count: $tasbeehSessionCount / ${item.target}")
            if (tasbeehSessionCount >= item.target) {
                vibrateDhikr(true)
                if (adhkarCategory > 0 && selIdx < list.lastIndex) {
                    adhkarCatIdx = selIdx + 1
                    tasbeehSessionCount = 0
                    renderTab(2)
                } else {
                    val missionKey = when (adhkarCategory) {
                        1 -> "morning_adhkar"
                        2 -> "evening_adhkar"
                        3 -> "sleep_adhkar"
                        else -> "adhkar_cat_$adhkarCategory"
                    }
                    if (store.completeDailyMissionOnce(missionKey, 5)) {
                        Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "🎉 أتممت الورد! +5 نقاط طاعة", "🎉 Wird completed! +5 pts"), Toast.LENGTH_SHORT).show()
                    }
                    if (adhkarCategory == 0) tasbeehSessionCount = 0
                    Toast.makeText(
                        this@MainActivity,
                        Strings.tr(store.appLanguage, "ما شاء الله! أتممت الأذكار بنجاح", "MashaAllah! Completed!"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                vibrateDhikr(false)
            }
        }

        if (store.tasbeehStyleMode == 1) {
            val circView = CircularTasbeehView(this).apply {
                isFreeMode = false
                isDarkMode = isUiDark()
                currentCount = tasbeehSessionCount
                targetCount = item.target
                accentColor = Color.parseColor(if (activeSeason() == "RAMADAN") "#F5D061" else "#10B981")
                layoutParams = LinearLayout.LayoutParams(dp(168), dp(168)).apply { gravity = Gravity.CENTER_HORIZONTAL }
                onCounterTapped = {
                    onAdhkarTap()
                    currentCount = tasbeehSessionCount
                }
            }
            beadCard.addView(circView)
        } else {
            val beadView = BeadTasbeehView(this).apply {
                beadTheme = store.selectedBeadTheme
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(148))
                onBeadTapped = onAdhkarTap
            }
            beadCard.addView(beadView)

            val themeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(4), 0, 0) }
            val themeLabels = if (ar) listOf("⚪ لؤلؤي", "🔵 سماوي", "🟢 زمردي", "🟡 ذهبي") else listOf("⚪ Pearl", "🔵 Blue", "🟢 Green", "🟡 Gold")
            themeLabels.forEachIndexed { tIdx, lbl ->
                val sel = (store.selectedBeadTheme == tIdx)
                themeRow.addView(Button(this).apply {
                    text = lbl; isAllCaps = false; textSize = 10.5f
                    background = if (sel) gradientBg("#0284C7", "#0369A1", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                    setTextColor(if (sel) Color.WHITE else Color.parseColor(btnNeutralFg()))
                    layoutParams = LinearLayout.LayoutParams(0, dp(30), 1f).apply { marginStart = dp(2); marginEnd = dp(2) }
                    setOnClickListener { store.selectedBeadTheme = tIdx; renderTab(2) }
                })
            }
            beadCard.addView(themeRow)
        }

        fixedRoot.addView(beadCard)
        return fixedRoot
    }

    private fun dayLabel(dow: Int, ar: Boolean): String = when (dow) {
        Calendar.SATURDAY -> Strings.tr(store.appLanguage, "السبت", "Sat")
        Calendar.SUNDAY -> Strings.tr(store.appLanguage, "الأحد", "Sun")
        Calendar.MONDAY -> Strings.tr(store.appLanguage, "الإثنين", "Mon")
        Calendar.TUESDAY -> Strings.tr(store.appLanguage, "الثلاثاء", "Tue")
        Calendar.WEDNESDAY -> Strings.tr(store.appLanguage, "الأربعاء", "Wed")
        Calendar.THURSDAY -> Strings.tr(store.appLanguage, "الخميس", "Thu")
        Calendar.FRIDAY -> Strings.tr(store.appLanguage, "الجمعة", "Fri")
        else -> ""
    }

    // --- Tab 3: Day-by-Day Weekly Task Planner (Start->End Time + Done/Missed Checkboxes + Edit) ---
    private fun openScheduleTaskDialog(existing: ScheduleItem?) {
        val ar = store.isArabic
        var startH = existing?.hour ?: 16
        var startM = existing?.minute ?: 0
        var endH = if (existing != null && existing.endHour >= 0) existing.endHour else ((startH + 1) % 24)
        var endM = if (existing != null && existing.endMinute >= 0) existing.endMinute else startM
        val allDays = listOf(
            Calendar.SATURDAY, Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY,
            Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY
        )
        val selectedDays = linkedSetOf<Int>()
        if (existing != null && existing.days.isNotEmpty()) {
            selectedDays.addAll(existing.days)
        } else {
            selectedDays.add(selectedScheduleDay)
        }

        val dlgBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(12), dp(18), dp(12)) }
        val titleIn = EditText(this).apply {
            hint = Strings.tr(store.appLanguage, "اسم المهمة أو الدرس (مثلاً: درس دراسات / ركوب عربية)", "Task or lesson title")
            if (existing != null) setText(existing.title)
        }
        fun fmtHm(h: Int, m: Int): String {
            val c = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m) }
            return PrayerCalculator.formatExactTime(c.timeInMillis, ar)
        }

        val timeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
        }
        val startBtn = Button(this).apply {
            text = (Strings.tr(store.appLanguage, "من: ", "From: ")) + fmtHm(startH, startM)
            isAllCaps = false; textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(4) }
            setOnClickListener {
                TimePickerDialog(this@MainActivity, { _, h, m ->
                    startH = h; startM = m
                    text = (Strings.tr(store.appLanguage, "من: ", "From: ")) + fmtHm(h, m)
                }, startH, startM, false).show()
            }
        }
        val endBtn = Button(this).apply {
            text = (Strings.tr(store.appLanguage, "إلى: ", "To: ")) + fmtHm(endH, endM)
            isAllCaps = false; textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginStart = dp(4) }
            setOnClickListener {
                TimePickerDialog(this@MainActivity, { _, h, m ->
                    endH = h; endM = m
                    text = (Strings.tr(store.appLanguage, "إلى: ", "To: ")) + fmtHm(h, m)
                }, endH, endM, false).show()
            }
        }
        // In RTL (Arabic/Urdu): put "إلى" on LEFT and "من" on RIGHT so reading right-to-left is "من ... إلى ..."!
        if (Strings.isRtl(store.appLanguage)) {
            timeRow.addView(endBtn); timeRow.addView(startBtn)
        } else {
            timeRow.addView(startBtn); timeRow.addView(endBtn)
        }

        val daysHeader = TextView(this).apply {
            text = Strings.tr(store.appLanguage, "📅 أيام المهمة (متاح حتى كل أيام الأسبوع): ${selectedDays.size} / 7", "📅 Task Days (up to all 7 days): ${selectedDays.size} / 7")
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            setPadding(0, dp(10), 0, dp(6))
        }
        fun refreshDayCount() {
            daysHeader.text = Strings.tr(store.appLanguage, "📅 أيام المهمة (متاح حتى كل أيام الأسبوع): ${selectedDays.size} / 7", "📅 Task Days (up to all 7 days): ${selectedDays.size} / 7")
        }
        fun makeDayChip(dow: Int): TextView {
            val isSel = dow in selectedDays
            return TextView(this).apply {
                text = dayLabel(dow, ar); gravity = Gravity.CENTER; textSize = 12f; setTypeface(null, Typeface.BOLD)
                setPadding(dp(6), dp(8), dp(6), dp(8))
                background = if (isSel) gradientBg("#059669", "#10B981", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (isSel) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(3); marginEnd = dp(3); bottomMargin = dp(6)
                }
                setOnClickListener {
                    if (dow in selectedDays) {
                        selectedDays.remove(dow)
                        background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                        setTextColor(Color.parseColor(btnNeutralFg()))
                    } else {

                        selectedDays.add(dow)
                        background = gradientBg("#059669", "#10B981", 10)
                        setTextColor(Color.WHITE)
                    }
                    refreshDayCount()
                }
            }
        }
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in 0..3) row1.addView(makeDayChip(allDays[i]))
        for (i in 4..6) row2.addView(makeDayChip(allDays[i]))

        val allWeekBtn = Button(this).apply {
            text = Strings.tr(store.appLanguage, "✅ تحديد كل أيام الأسبوع (7 أيام)", "✅ Select All 7 Days")
            isAllCaps = false; textSize = 11.5f
            setOnClickListener {
                selectedDays.clear(); selectedDays.addAll(allDays)
                for (r in listOf(row1, row2)) {
                    for (ci in 0 until r.childCount) {
                        val v = r.getChildAt(ci) as? TextView ?: continue
                        v.background = gradientBg("#059669", "#10B981", 10)
                        v.setTextColor(Color.WHITE)
                    }
                }
                refreshDayCount()
            }
        }
        dlgBox.addView(titleIn); dlgBox.addView(timeRow); dlgBox.addView(daysHeader); dlgBox.addView(row1); dlgBox.addView(row2); dlgBox.addView(allWeekBtn)

        val dlg = AlertDialog.Builder(this)
            .setTitle(if (existing == null) (Strings.tr(store.appLanguage, "➕ إضافة مهمة جديدة", "➕ New Task")) else (Strings.tr(store.appLanguage, "✏️ تعديل المهمة", "✏️ Edit Task")))
            .setView(dlgBox)
            .setPositiveButton(s("save"), null)
            .setNegativeButton(s("cancel"), null)
            .create()
        dlg.show()
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val t = titleIn.text.toString().trim()
            if (t.isEmpty()) {
                Toast.makeText(this, Strings.tr(store.appLanguage, "اكتب اسم المهمة أولاً", "Enter task title"), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedDays.isEmpty()) {
                Toast.makeText(this, Strings.tr(store.appLanguage, "اختر يومًا واحدًا على الأقل", "Select at least 1 day"), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val orderedDays = allDays.filter { it in selectedDays }
            val items = store.getScheduleItems()
            val wasSmartItem = existing != null && com.muslimtimekeeper.app.core.SmartStudyScheduler.isSmartStudyItem(existing)
            if (existing == null) {
                items.add(ScheduleItem("manual_${System.currentTimeMillis()}", t, startH, startM, true, "", orderedDays, endH, endM, "", ""))
            } else {
                val editedId = if (wasSmartItem) {
                    "manual_${System.currentTimeMillis()}"
                } else {
                    existing.id.ifBlank { "manual_${System.currentTimeMillis()}" }
                }
                val updatedItem = existing.copy(id = editedId, title = t, hour = startH, minute = startM, days = orderedDays, endHour = endH, endMinute = endM)
                val idx = items.indexOfFirst { it.id == existing.id }
                if (idx >= 0) {
                    items[idx] = updatedItem
                } else {
                    val fallbackIdx = items.indexOfFirst { it.title == existing.title && it.hour == existing.hour && it.minute == existing.minute }
                    if (fallbackIdx >= 0) items[fallbackIdx] = updatedItem else items.add(updatedItem)
                }
            }
            store.saveScheduleItems(items)
            com.muslimtimekeeper.app.core.MonthlyRewardsViewModel.refreshFromSchedule()
            if (!store.isAdultPostStudy() && store.smartStudyAutoEnabled && (existing == null || !wasSmartItem)) {
                val created = com.muslimtimekeeper.app.core.SmartStudyScheduler.rebuildSmartStudySchedule(store, store.isArabic)
                if (created > 0) {
                    Toast.makeText(
                        this,
                        if (store.isArabic) "✅ تم الحفظ وتحديث جدول المذاكرة ($created حصة)!" else "✅ Saved & updated study plan ($created sessions)!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        if (store.isArabic) (if (existing == null) "✅ تم إضافة المهمة بنجاح" else "✅ تم حفظ تعديل المهمة") else "✅ Saved!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                Toast.makeText(
                    this,
                    if (store.isArabic) (if (existing == null) "✅ تم إضافة المهمة بنجاح" else "✅ تم حفظ تعديل المهمة") else "✅ Saved!",
                    Toast.LENGTH_SHORT
                ).show()
            }
            dlg.dismiss()
            renderTab(3)
        }
    }

    private fun buildScheduleTab(): View {
        val ar = store.isArabic
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(12), dp(12), dp(24)) }

        val today = store.todayStr()
        val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val allDays = listOf(
            Calendar.SATURDAY, Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY,
            Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY
        )

        val hdrCard = makeCard(
            if (ar) "📅 مهام يوم ${dayLabel(selectedScheduleDay, true)}" + (if (selectedScheduleDay == todayDow) " (اليوم)" else "")
            else "📅 ${dayLabel(selectedScheduleDay, false)} Tasks" + (if (selectedScheduleDay == todayDow) " (Today)" else "")
        )
        val dayRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(4)) }
        val dayRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(8)) }
        for (i in allDays.indices) {
            val dow = allDays[i]
            val isSel = (dow == selectedScheduleDay)
            val isToday = (dow == todayDow)
            val chip = TextView(this).apply {
                text = dayLabel(dow, ar) + (if (isToday) " •" else "")
                gravity = Gravity.CENTER; textSize = 12f; setTypeface(null, Typeface.BOLD)
                setPadding(dp(4), dp(8), dp(4), dp(8))
                background = if (isSel) gradientBg("#059669", "#10B981", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (isSel) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                setOnClickListener { selectedScheduleDay = dow; renderTab(3) }
            }
            if (i < 4) dayRow1.addView(chip) else dayRow2.addView(chip)
        }
        hdrCard.addView(dayRow1); hdrCard.addView(dayRow2)

        val curLead = store.scheduleReminderMinutes
        hdrCard.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "🔔 وقت التذكير (رسالة + هزاز) قبل كل مهمة:", "🔔 Reminder before tasks (Alert + Vibrate):")
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol()); setPadding(0, dp(2), 0, dp(6))
        })
        val remRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        for ((mins, lbl) in listOf(5 to (Strings.tr(store.appLanguage, "5 د", "5m")), 10 to (Strings.tr(store.appLanguage, "10 د", "10m")), 30 to (Strings.tr(store.appLanguage, "نصف ساعة", "30m")), 60 to (Strings.tr(store.appLanguage, "ساعة", "1h")))) {
            val active = (curLead == mins)
            remRow.addView(Button(this).apply {
                text = lbl; isAllCaps = false; textSize = 11.5f; setTypeface(null, Typeface.BOLD)
                background = if (active) gradientBg("#0284C7", "#0EA5E9", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (active) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { marginStart = dp(2); marginEnd = dp(2) }
                setOnClickListener { store.scheduleReminderMinutes = mins; vibrateDhikr(false); renderTab(3) }
            })
        }
        hdrCard.addView(remRow)

        hdrCard.addView(makeBtn(
            Strings.tr(store.appLanguage, "➕ إضافة مهمة ليوم ${dayLabel(selectedScheduleDay, true)}", "➕ Add Task for ${dayLabel(selectedScheduleDay, false)}"),
            "#059669", "#10B981"
        ) { openScheduleTaskDialog(null) })
        col.addView(hdrCard)

        // Note: Do NOT auto-rebuild smart study tasks during renderTab(); rebuild only on explicit user actions so edits & deletions persist.

        // 1.0 Smart Auto-Study Planner Card (Hidden for adults age >= 23 who finished school/college!)
        if (!store.isAdultPostStudy()) run {
            val allSched = store.getScheduleItems()
            val manualOnly = allSched.filterNot { com.muslimtimekeeper.app.core.SmartStudyScheduler.isSmartStudyItem(it) }
            val smartCountAll = allSched.count { com.muslimtimekeeper.app.core.SmartStudyScheduler.isSmartStudyItem(it) }
            val (daySummary, _) = com.muslimtimekeeper.app.core.SmartStudyScheduler.planDay(store, selectedScheduleDay, manualOnly, ar)
            val targetDayName = if (ar) com.muslimtimekeeper.app.core.SmartStudyScheduler.arabicDayName(daySummary.targetDayDow)
                else com.muslimtimekeeper.app.core.SmartStudyScheduler.englishDayName(daySummary.targetDayDow)
            val curDayName = if (ar) com.muslimtimekeeper.app.core.SmartStudyScheduler.arabicDayName(selectedScheduleDay)
                else com.muslimtimekeeper.app.core.SmartStudyScheduler.englishDayName(selectedScheduleDay)

            fun fmtMin(m: Int): String {
                val h = m / 60; val rm = m % 60
                return if (ar) {
                    when {
                        h > 0 && rm > 0 -> "$h س $rm د"
                        h > 0 -> "$h س"
                        else -> "$rm د"
                    }
                } else {
                    when {
                        h > 0 && rm > 0 -> "${h}h ${rm}m"
                        h > 0 -> "${h}h"
                        else -> "${rm}m"
                    }
                }
            }

            val smartCard = makeCard(
                if (ar) "🧠 المخطط الذكي التلقائي للمذاكرة"
                else "🧠 Smart Auto-Study Planner",
                "#D4AF37"
            )

            // Timing mode toggle: Night-Before (Tomorrow's lessons) vs Same-Day (Today's lessons)
            val timingRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            val isSameDay = (store.smartStudyTimingMode == "SAME_DAY")
            timingRow.addView(Button(this).apply {
                text = if (ar) "🌙 مذاكرة مواد الغد ليلاً" else "🌙 Study Tomorrow's"
                isAllCaps = false; textSize = 11.5f; setTypeface(null, Typeface.BOLD)
                background = if (!isSameDay) gradientBg("#06382B", "#0C5944", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (!isSameDay) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(4) }
                setOnClickListener {
                    store.smartStudyTimingMode = "NIGHT_BEFORE"
                    com.muslimtimekeeper.app.core.SmartStudyScheduler.rebuildSmartStudySchedule(store, ar)
                    renderTab(3)
                }
            })
            timingRow.addView(Button(this).apply {
                text = if (ar) "📘 مذاكرة دروس اليوم ليلاً" else "📘 Review Today's"
                isAllCaps = false; textSize = 11.5f; setTypeface(null, Typeface.BOLD)
                background = if (isSameDay) gradientBg("#06382B", "#0C5944", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (isSameDay) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginStart = dp(4) }
                setOnClickListener {
                    store.smartStudyTimingMode = "SAME_DAY"
                    com.muslimtimekeeper.app.core.SmartStudyScheduler.rebuildSmartStudySchedule(store, ar)
                    renderTab(3)
                }
            })
            smartCard.addView(timingRow)

            // Live daily time analysis banner (reads ONLY actual user schedule)
            val todayLessonsStr = if (daySummary.todayLessons.isEmpty()) {
                if (ar) "لا توجد دروس مسجلة" else "No lessons"
            } else daySummary.todayLessons.joinToString("، ")

            val statsLine = if (ar) {
                "📚 دروس يوم $curDayName الفعلية: $todayLessonsStr (${fmtMin(daySummary.lessonMinutesToday)})\n" +
                "🕌 وقت الصلاة: ${fmtMin(daySummary.prayerMinutesToday)}   •   🌙 الفراغ المسائي: ${fmtMin(daySummary.eveningFreeMinutes)}"
            } else {
                "📚 Actual $curDayName Lessons: $todayLessonsStr (${fmtMin(daySummary.lessonMinutesToday)})\n" +
                "🕌 Prayers: ${fmtMin(daySummary.prayerMinutesToday)}   •   🌙 Free Evening: ${fmtMin(daySummary.eveningFreeMinutes)}"
            }
            smartCard.addView(TextView(this).apply {
                text = statsLine
                textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
                setPadding(0, 0, 0, dp(6))
            })

            // Intensity Toggle: Normal Days (1x) vs Exam Days (2x Double Study)
            val modeRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            val isDoubledNow = store.smartStudyExamBoost || store.isExamModeCurrentlyActive() || store.examModeActive
            modeRow.addView(Button(this).apply {
                text = if (ar) "📘 أيام عادية (1×)" else "📘 Normal (1×)"
                isAllCaps = false; textSize = 12f; setTypeface(null, Typeface.BOLD)
                background = if (!isDoubledNow) gradientBg("#06382B", "#0C5944", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (!isDoubledNow) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(4) }
                setOnClickListener {
                    store.smartStudyExamBoost = false
                    if (store.smartStudyAutoEnabled) {
                        com.muslimtimekeeper.app.core.SmartStudyScheduler.rebuildSmartStudySchedule(store, ar)
                    }
                    renderTab(3)
                }
            })
            modeRow.addView(Button(this).apply {
                text = if (ar) "🔥 أيام الامتحانات (ضعف 2×)" else "🔥 Exam Mode (2×)"
                isAllCaps = false; textSize = 12f; setTypeface(null, Typeface.BOLD)
                background = if (isDoubledNow) gradientBg("#B45309", "#D4AF37", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(if (isDoubledNow) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginStart = dp(4) }
                setOnClickListener {
                    store.smartStudyExamBoost = true
                    if (store.smartStudyAutoEnabled) {
                        com.muslimtimekeeper.app.core.SmartStudyScheduler.rebuildSmartStudySchedule(store, ar)
                    }
                    Toast.makeText(
                        this@MainActivity,
                        if (ar) "🔥 تم مضاعفة وقت المذاكرة الليلي (2×) لفترة المراجعات والامتحانات!" else "🔥 Doubled study time (2×) for exam revision!",
                        Toast.LENGTH_SHORT
                    ).show()
                    renderTab(3)
                }
            })
            smartCard.addView(modeRow)

            // Auto-sync toggle switch
            val swAutoSmart = Switch(this).apply {
                text = if (ar) "⚡ تحديث المذاكرة تلقائياً فور إضافة أو حذف أي درس" else "⚡ Auto-update study tasks when adding/deleting lessons"
                isChecked = store.smartStudyAutoEnabled
                setTextColor(textPrimary()); textSize = 12f
                setOnCheckedChangeListener { _, checked ->
                    store.smartStudyAutoEnabled = checked
                    if (checked) {
                        com.muslimtimekeeper.app.core.SmartStudyScheduler.rebuildSmartStudySchedule(store, ar)
                        renderTab(3)
                    }
                }
            }
            smartCard.addView(swAutoSmart)

            smartCard.addView(makeBtn(
                if (ar) "✨ قراءة دروس الجدول وتحديث المذاكرة الآن" else "✨ Sync Study Plan From My Lessons",
                "#06382B", "#0C5944"
            ) {
                val count = com.muslimtimekeeper.app.core.SmartStudyScheduler.rebuildSmartStudySchedule(store, ar)
                Toast.makeText(
                    this,
                    if (count > 0) {
                        if (ar) "✅ تم قراءة دروسك وتنظيم $count حصة مذاكرة ليلية دون تعارض مع الصلاة!"
                        else "✅ Scheduled $count smart study sessions from your lessons!"
                    } else {
                        if (ar) "⚠️ أضف دروسك في الجدول أولاً ليتم توليد مواعيد المذاكرة لها"
                        else "⚠️ Add your lessons first to generate study sessions"
                    },
                    Toast.LENGTH_LONG
                ).show()
                renderTab(3)
            })

            if (smartCountAll > 0) {
                smartCard.addView(makeBtn(
                    if (ar) "🗑️ مسح مهام المذاكرة التلقائية فقط ($smartCountAll)" else "🗑️ Clear Auto Study Tasks ($smartCountAll)",
                    "#7F1D1D", "#B91C1C"
                ) {
                    store.smartStudyAutoEnabled = false
                    com.muslimtimekeeper.app.core.SmartStudyScheduler.clearSmartStudyTasks(store)
                    Toast.makeText(this, if (ar) "✅ تم مسح مهام المذاكرة التلقائية مع إبقاء دروسك كما هي" else "✅ Cleared auto study tasks", Toast.LENGTH_SHORT).show()
                    renderTab(3)
                })
            }

            col.addView(smartCard)
        }

        // 1A. Live Task Progress Bar (0%..100%) + 7-Day Completion Vertical Column Chart!
        val dayItemsForPct = store.getScheduleItems().filter { (it.days.isEmpty() || selectedScheduleDay in it.days) && (!store.isAdultPostStudy() || !com.muslimtimekeeper.app.core.SmartStudyScheduler.isSmartStudyItem(it)) }
        val pctScopeKey = if (selectedScheduleDay == todayDow) today else "${today}_dow_$selectedScheduleDay"
        val prayerKeys6 = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha", "Salawat100")
        val donePrayersCount = prayerKeys6.count { store.getPrayerTaskStatus(pctScopeKey, it) == "done" }
        val excusedPrayersCount = prayerKeys6.count { store.getPrayerTaskStatus(pctScopeKey, it) == "excused" }
        val doneCustomCount = dayItemsForPct.count { it.statusDate == today && it.statusState == "done" }
        val excusedCustomCount = dayItemsForPct.count { it.statusDate == today && it.statusState == "excused" }
        val totalDayTasks = maxOf(1, (6 - excusedPrayersCount) + (dayItemsForPct.size - excusedCustomCount))
        val doneDayTasks = donePrayersCount + doneCustomCount
        val dayPct = if (totalDayTasks > 0) (doneDayTasks * 100) / totalDayTasks else 0
        if (selectedScheduleDay == todayDow) {
            store.recordTaskDayPct(today, dayPct)
        }

        val progCard = makeCard(Strings.tr(store.appLanguage, "📊 نسبة إنجاز مهام اليوم ($dayPct%)", "📊 Today's Task Progress ($dayPct%)"))
        progCard.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "أنجزت $doneDayTasks من $totalDayTasks مهمة ($dayPct%)", "Completed $doneDayTasks of $totalDayTasks tasks ($dayPct%)")
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981"))
        })
        progCard.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = dayPct
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)).apply { topMargin = dp(6); bottomMargin = dp(10) }
        })

        // 7-Day Vertical Column Bar Chart (Yesterday vs Today vs Last 7 Days!)
        progCard.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "📈 مقارنة الإنجاز خلال آخر 7 أيام (أمس واليوم):", "📈 7-Day Completion History (Columns):")
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol()); setPadding(0, 0, 0, dp(6))
        })
        val chartRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(104))
        }
        val sdfKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val calIter = Calendar.getInstance()
        for (offset in 6 downTo 0) {
            calIter.timeInMillis = System.currentTimeMillis() - offset * 86_400_000L
            val dKey = sdfKey.format(calIter.time)
            val pctVal = if (offset == 0) store.getTaskDayPct(today) else store.getTaskDayPct(dKey)
            val barH = dp(8 + (pctVal * 56) / 100)
            val barCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = dp(2); marginEnd = dp(2) }
            }
            barCol.addView(TextView(this).apply {
                text = "$pctVal%"; textSize = 9.5f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (pctVal == 100) Color.parseColor("#10B981") else textMuted()); gravity = Gravity.CENTER
            })
            barCol.addView(View(this).apply {
                val c1 = when {
                    pctVal >= 100 -> "#059669"
                    pctVal >= 50 -> "#0284C7"
                    pctVal > 0 -> "#D97706"
                    else -> "#334155"
                }
                val c2 = when {
                    pctVal >= 100 -> "#10B981"
                    pctVal >= 50 -> "#38BDF8"
                    pctVal > 0 -> "#F59E0B"
                    else -> "#475569"
                }
                background = gradientBg(c1, c2, 8)
                layoutParams = LinearLayout.LayoutParams(dp(20), barH).apply { topMargin = dp(2); bottomMargin = dp(3) }
            })
            val lblTxt = when (offset) {
                0 -> Strings.tr(store.appLanguage, "اليوم", "Today")
                1 -> Strings.tr(store.appLanguage, "أمس", "Yest")
                else -> dayLabel(calIter.get(Calendar.DAY_OF_WEEK), ar).take(3)
            }
            barCol.addView(TextView(this).apply {
                text = lblTxt; textSize = 9.5f; setTypeface(null, if (offset == 0) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (offset == 0) accentCol() else textMuted()); gravity = Gravity.CENTER
            })
            chartRow.addView(barCol)
        }
        progCard.addView(chartRow)
        col.addView(progCard)

        // 1B. Fixed 5 Daily Prayers Card for EVERY day in the schedule (with customizable duration: 15/20/30/45 min)
        val fixedPrayersCard = makeCard(Strings.tr(store.appLanguage, "🕌 الصلوات الخمس الثابتة في الجدول", "🕌 Fixed 5 Daily Prayers"))
        val pDurRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        pDurRow.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "⏱️ مدة الصلاة:", "⏱️ Duration:")
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
        })
        for (pMins in listOf(15, 20, 30, 45)) {
            val active = (store.prayerDurationMinutes == pMins)
            pDurRow.addView(Button(this).apply {
                text = Strings.tr(store.appLanguage, "$pMins د", "${pMins}m")
                isAllCaps = false; textSize = 11f; setTypeface(null, Typeface.BOLD)
                background = if (active) gradientBg("#059669", "#10B981", 8) else gradientBg(btnNeutralBg(), btnNeutralBg(), 8)
                setTextColor(if (active) Color.WHITE else Color.parseColor(btnNeutralFg()))
                layoutParams = LinearLayout.LayoutParams(0, dp(32), 1f).apply { marginStart = dp(2); marginEnd = dp(2) }
                setOnClickListener {
                    store.prayerDurationMinutes = pMins
                    renderTab(3)
                }
            })
        }
        fixedPrayersCard.addView(pDurRow)

        val todayPrayers = PrayerCalculator.calculateToday(store.latitude, store.longitude, store.timezoneOffset)
        val pDurMs = store.prayerDurationMinutes * 60_000L
        val statusScopeKey = if (selectedScheduleDay == todayDow) today else "${today}_dow_$selectedScheduleDay"
        for ((pKey, pCal) in todayPrayers) {
            val pStart = PrayerCalculator.formatExactTime(pCal.timeInMillis, ar)
            val pEnd = PrayerCalculator.formatExactTime(pCal.timeInMillis + pDurMs, ar)
            val pStatus = store.getPrayerTaskStatus(statusScopeKey, pKey)
            val pDone = (pStatus == "done")
            val pMissed = (pStatus == "missed")
            val pExcused = (pStatus == "excused")
            val pLoc = PrayerCalculator.localizedName(pKey, ar)

            val pRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(7), dp(8), dp(7))
                background = gradientBg(if (isUiDark()) "#280F172A" else "#28E2E8F0", if (isUiDark()) "#280F172A" else "#28E2E8F0", 10)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
            }
            val pInfo = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            pInfo.addView(TextView(this).apply {
                text = when {
                    pDone -> "✅ " + (Strings.tr(store.appLanguage, "صلاة $pLoc", "$pLoc Prayer"))
                    pExcused -> "🟡 " + (Strings.tr(store.appLanguage, "صلاة $pLoc (معذور — لا تنقص نسبتك)", "$pLoc Prayer (Excused)"))
                    pMissed -> "❌ " + (Strings.tr(store.appLanguage, "صلاة $pLoc", "$pLoc Prayer"))
                    else -> "🕌 " + (Strings.tr(store.appLanguage, "صلاة $pLoc", "$pLoc Prayer"))
                }
                if (pDone) paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                textSize = 14f; setTypeface(null, Typeface.BOLD)
                setTextColor(when {
                    pDone -> Color.parseColor("#10B981")
                    pExcused -> Color.parseColor("#F59E0B")
                    pMissed -> Color.parseColor("#EF4444")
                    else -> textPrimary()
                })
            })
            pInfo.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "⏰ من $pStart إلى $pEnd", "⏰ $pStart - $pEnd")
                textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            })
            pRow.addView(pInfo)

            val btnPDone = TextView(this).apply {
                text = "✓"; gravity = Gravity.CENTER; textSize = 17f; setTypeface(null, Typeface.BOLD)
                background = if (pDone) gradientBg("#059669", "#10B981", 9) else gradientBg(btnNeutralBg(), btnNeutralBg(), 9)
                setTextColor(if (pDone) Color.WHITE else Color.parseColor("#10B981"))
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(5) }
                setOnClickListener {
                    if (pDone) {
                        Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "تم إنجاز هذه الصلاة وإقفالها ✓", "Already completed & locked ✓"), Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    showCurvedNeonDialog(
                        title = Strings.tr(store.appLanguage, "🤲 الأمانة والصدق مع الله ✨", "🤲 Honesty Before Allah ✨"),
                        message = Strings.tr(store.appLanguage, "تذكّر أن الله يراك ويعلم ما في قلبك 🤍\nلا تسجّل أنك صليت «صلاة $pLoc» إلا إذا أدّيتها فعلًا بخشوع وإتقان، ولا تخدع نفسك.", "Remember Allah sees you 🤍 Only mark $pLoc Prayer as done if you truly prayed it."),
                        neonHex = "#10B981",
                        positiveText = Strings.tr(store.appLanguage, "✅ نعم، صليت بحمد الله", "✅ Yes, I prayed"),
                        negativeText = Strings.tr(store.appLanguage, "❌ لم أصلِّ بعد", "❌ Not yet")
                    ) {
                        store.setPrayerTaskStatus(statusScopeKey, pKey, "done")
                        checkAndAwardFivePrayersMission(statusScopeKey, true)
                        vibrateDhikr(true)
                        renderTab(3)
                    }
                }
            }
            val btnPMiss = TextView(this).apply {
                text = "✕"; gravity = Gravity.CENTER; textSize = 16f; setTypeface(null, Typeface.BOLD)
                background = if (pMissed) gradientBg("#DC2626", "#EF4444", 9) else gradientBg(btnNeutralBg(), btnNeutralBg(), 9)
                setTextColor(if (pMissed) Color.WHITE else Color.parseColor("#EF4444"))
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
                setOnClickListener {
                    if (pDone) {
                        Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "لا يمكن التغيير بعد إتمام الصلاة ✓", "Locked once completed ✓"), Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    if (pMissed || pExcused) {
                        store.setPrayerTaskStatus(statusScopeKey, pKey, "")
                        vibrateDhikr(false)
                        renderTab(3)
                    } else {
                        val exBox = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(20), dp(18), dp(20), dp(16))
                            background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#F59E0B", 26)
                        }
                        exBox.addView(TextView(this@MainActivity).apply {
                            text = Strings.tr(store.appLanguage, "🕌 هل تأخرت عن صلاة $pLoc لعذر؟", "🕌 Excuse for $pLoc Prayer?")
                            textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F59E0B"))
                            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8))
                        })
                        exBox.addView(TextView(this@MainActivity).apply {
                            text = Strings.tr(store.appLanguage, "اكتب عذرك ليقيّمه «مسلم AI» (مثل: في الدرس وقت الأذان / مريض / نسيان)، أو اختر عدم وجود عذر لتفعيل التبنيد 4 ساعات فورًا:", "Enter your excuse for Muslim AI to evaluate, or trigger the 4h ban immediately:")
                            textSize = 12.5f; setTextColor(textPrimary()); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(10))
                        })
                        val exInput = EditText(this@MainActivity).apply {
                            hint = Strings.tr(store.appLanguage, "اكتب السبب هنا (مثال: كنت في الدرس وقت الأذان)...", "Write your reason...")
                            setTextColor(textPrimary()); setHintTextColor(textMuted())
                            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14)
                            setPadding(dp(12), dp(9), dp(12), dp(9))
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                        }
                        val quickRow = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                        }
                        listOf("في الدرس وقت الأذان", "مريض أو متعب", "نسيان غير متعمد").forEach { qEx ->
                            quickRow.addView(TextView(this@MainActivity).apply {
                                text = qEx; textSize = 10.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                                background = gradientBg("#0284C7", "#0EA5E9", 12)
                                setPadding(dp(8), dp(5), dp(8), dp(5))
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(4) }
                                setOnClickListener { exInput.setText(qEx) }
                            })
                        }
                        exBox.addView(quickRow)
                        exBox.addView(exInput)

                        val exDlg = AlertDialog.Builder(this@MainActivity).setView(exBox).create()
                        exDlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

                        val bEval = TextView(this@MainActivity).apply {
                            text = Strings.tr(store.appLanguage, "🤖 تقييم العذر بـ مسلم AI", "🤖 Evaluate Excuse with Muslim AI")
                            gravity = Gravity.CENTER; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                            background = gradientBg("#059669", "#10B981", 16)
                            setPadding(dp(14), dp(10), dp(14), dp(10))
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                            setOnClickListener {
                                val reasonTxt = exInput.text.toString().trim()
                                exDlg.dismiss()
                                Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "⏳ مسلم AI يقيّم عذرك...", "⏳ Evaluating excuse..."), Toast.LENGTH_SHORT).show()
                                Thread {
                                    val (accepted, verdictMsg) = MuslimAiEngine.evaluatePrayerExcuse(reasonTxt, ar)
                                    uiHandler.post {
                                        if (accepted) {
                                            store.setPrayerTaskStatus(statusScopeKey, pKey, "excused")
                                            renderTab(3)
                                            showCurvedNeonDialog(
                                                title = Strings.tr(store.appLanguage, "✅ عذر مقبول — معذور", "✅ Excuse Accepted"),
                                                message = verdictMsg,
                                                neonHex = "#10B981",
                                                positiveText = Strings.tr(store.appLanguage, "🤲 سأصليها فور انتهاء العذر", "🤲 Understood")
                                            ) { }
                                        } else {
                                            store.setPrayerTaskStatus(statusScopeKey, pKey, "missed")
                                            vibrateDhikr(false)
                                            renderTab(3)
                                            Toast.makeText(this@MainActivity, verdictMsg, Toast.LENGTH_LONG).show()
                                            activateFourHourPrayerBan(pLoc)
                                        }
                                    }
                                }.start()
                            }
                        }
                        val bNoExcuse = TextView(this@MainActivity).apply {
                            text = Strings.tr(store.appLanguage, "⛔ لم أصلِّ بدون عذر (تبنيد 4 ساعات فورًا)", "⛔ No Excuse (Instant 4h Ban)")
                            gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                            background = gradientBg("#DC2626", "#EF4444", 16)
                            setPadding(dp(14), dp(10), dp(14), dp(10))
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                            setOnClickListener {
                                exDlg.dismiss()
                                store.setPrayerTaskStatus(statusScopeKey, pKey, "missed")
                                vibrateDhikr(false)
                                renderTab(3)
                                activateFourHourPrayerBan(pLoc)
                            }
                        }
                        exBox.addView(bEval)
                        exBox.addView(bNoExcuse)
                        exDlg.show()
                    }
                }
            }
            pRow.addView(btnPDone); pRow.addView(btnPMiss)
            fixedPrayersCard.addView(pRow)
        }
        // Fixed 6th Daily Worship Task: Daily 100x Salawat on the Prophet ﷺ!
        val salStatus = store.getPrayerTaskStatus(statusScopeKey, "Salawat100")
        val salDone = (salStatus == "done")
        val salMissed = (salStatus == "missed")
        val salRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = gradientBg(if (isUiDark()) "#33064E3B" else "#33A7F3D0", if (isUiDark()) "#33064E3B" else "#33A7F3D0", 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) }
        }
        val salInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                adhkarCategory = 7; adhkarCatIdx = 0; tasbeehSessionCount = 0; adhkarMenuOpen = false
                renderTab(2)
            }
        }
        salInfo.addView(TextView(this).apply {
            text = when {
                salDone -> "✅ " + (Strings.tr(store.appLanguage, "ورد الصلاة على النبي ﷺ (100 مرة)", "Daily Salawat Wird (100x)"))
                salMissed -> "❌ " + (Strings.tr(store.appLanguage, "ورد الصلاة على النبي ﷺ (100 مرة)", "Daily Salawat Wird (100x)"))
                else -> "💚 " + (Strings.tr(store.appLanguage, "ورد الصلاة على النبي ﷺ (100 مرة)", "Daily Salawat Wird (100x)"))
            }
            if (salDone) paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            textSize = 14f; setTypeface(null, Typeface.BOLD)
            setTextColor(when {
                salDone -> Color.parseColor("#10B981")
                salMissed -> Color.parseColor("#EF4444")
                else -> textPrimary()
            })
        })
        salInfo.addView(TextView(this).apply {
            text = Strings.tr(store.appLanguage, "📿 ثابت يومياً • اضغط هنا لفتح السبحة والعدّ", "📿 Daily fixed wird • Tap to open counter")
            textSize = 11f; setTextColor(accentCol())
        })
        salRow.addView(salInfo)
        salRow.addView(TextView(this).apply {
            text = "✓"; gravity = Gravity.CENTER; textSize = 17f; setTypeface(null, Typeface.BOLD)
            background = if (salDone) gradientBg("#059669", "#10B981", 9) else gradientBg(btnNeutralBg(), btnNeutralBg(), 9)
            setTextColor(if (salDone) Color.WHITE else Color.parseColor("#10B981"))
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(5) }
            setOnClickListener {
                if (salDone) {
                    Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "تم إنجاز ورد اليوم وإقفاله ✓", "Completed & locked ✓"), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                store.setPrayerTaskStatus(statusScopeKey, "Salawat100", "done")
                if (store.completeDailyMissionOnce("salawat_wird", 5)) {
                    Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "💚 ما شاء الله! أتممت ورد الصلاة على النبي ﷺ (+5 نقاط)", "💚 Salawat Wird complete! (+5 pts)"), Toast.LENGTH_SHORT).show()
                }
                vibrateDhikr(true)
                renderTab(3)
            }
        })
        salRow.addView(TextView(this).apply {
            text = "✕"; gravity = Gravity.CENTER; textSize = 16f; setTypeface(null, Typeface.BOLD)
            background = if (salMissed) gradientBg("#DC2626", "#EF4444", 9) else gradientBg(btnNeutralBg(), btnNeutralBg(), 9)
            setTextColor(if (salMissed) Color.WHITE else Color.parseColor("#EF4444"))
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            setOnClickListener {
                if (salDone) {
                    Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "لا يمكن التغيير بعد إتمام الورد ✓", "Locked once completed ✓"), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                store.setPrayerTaskStatus(statusScopeKey, "Salawat100", if (salMissed) "" else "missed")
                vibrateDhikr(false)
                renderTab(3)
            }
        })
        fixedPrayersCard.addView(salRow)
        col.addView(fixedPrayersCard)

        val dayItems = store.getScheduleItems().filter { it.days.isEmpty() || selectedScheduleDay in it.days }
        if (dayItems.isEmpty()) {
            val emptyCard = makeCard()
            emptyCard.addView(TextView(this).apply {
                text = Strings.tr(store.appLanguage, "لا توجد مهام مسجلة ليوم ${dayLabel(selectedScheduleDay, true)} — اضغط الزر أعلاه لإضافة أول مهمة!", "No tasks scheduled for ${dayLabel(selectedScheduleDay, false)} — tap above to add one!")
                textSize = 13.5f; setTextColor(textMuted()); gravity = Gravity.CENTER; setPadding(dp(8), dp(18), dp(8), dp(18))
            })
            col.addView(emptyCard)
        } else {
            for (item in dayItems) {
                val curStatus = if (item.statusDate == today) item.statusState else ""
                val isDone = (curStatus == "done")
                val isMissed = (curStatus == "missed")
                val isExcused = (curStatus == "excused")

                val itemCard = makeCard()
                val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }

                val cStart = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, item.hour); set(Calendar.MINUTE, item.minute) }
                val startStr = PrayerCalculator.formatExactTime(cStart.timeInMillis, ar)
                val timeStr = if (item.endHour >= 0 && item.endMinute >= 0) {
                    val cEnd = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, item.endHour); set(Calendar.MINUTE, item.endMinute) }
                    val endStr = PrayerCalculator.formatExactTime(cEnd.timeInMillis, ar)
                    Strings.tr(store.appLanguage, "⏰ من $startStr إلى $endStr", "⏰ $startStr - $endStr")
                } else {
                    "⏰ $startStr"
                }

                val infoCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                infoCol.addView(TextView(this).apply {
                    text = when {
                        isDone -> "✅ ${item.title}"
                        isExcused -> "🟡 ${item.title} " + (Strings.tr(store.appLanguage, "(معذور — المدرس غاب/ظرف)", "(Excused)"))
                        isMissed -> "❌ ${item.title}"
                        else -> item.title
                    }
                    if (isDone) paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                    textSize = 15.5f; setTypeface(null, Typeface.BOLD)
                    setTextColor(when {
                        isDone -> Color.parseColor("#10B981")
                        isExcused -> Color.parseColor("#F59E0B")
                        isMissed -> Color.parseColor("#EF4444")
                        else -> textPrimary()
                    })
                })
                infoCol.addView(TextView(this).apply {
                    text = timeStr; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
                    setPadding(0, dp(3), 0, 0)
                })
                top.addView(infoCol)

                val btnCheckDone = TextView(this).apply {
                    text = "✓"; gravity = Gravity.CENTER; textSize = 18f; setTypeface(null, Typeface.BOLD)
                    background = if (isDone) gradientBg("#059669", "#10B981", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                    setTextColor(if (isDone) Color.WHITE else Color.parseColor("#10B981"))
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(6) }
                    setOnClickListener {
                        if (isDone) {
                            Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "تم إنجاز هذه المهمة وإقفالها ✓", "Already completed & locked ✓"), Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                        val updated = store.getScheduleItems().map {
                            if (it.id == item.id) it.copy(doneDate = today, statusDate = today, statusState = "done") else it
                        }
                        store.saveScheduleItems(updated)
                        com.muslimtimekeeper.app.core.MonthlyRewardsViewModel.refreshFromSchedule()
                        val todaysTasks = updated.filter { it.enabled && (it.days.isEmpty() || todayDow in it.days) }
                        if (todaysTasks.isNotEmpty() && todaysTasks.all { it.doneDate == today || (it.statusDate == today && (it.statusState == "done" || it.statusState == "excused")) }) {
                            if (store.completeDailyMissionOnce("schedule_100", 10)) {
                                Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "🎯 ما شاء الله! أتممت جدولك اليوم 100% (+10 نقاط طاعة)", "🎯 100% Schedule Complete! (+10 pts)"), Toast.LENGTH_LONG).show()
                            }
                        }
                        vibrateDhikr(true)
                        renderTab(3)
                    }
                }
                val btnCheckMiss = TextView(this).apply {
                    text = "✕"; gravity = Gravity.CENTER; textSize = 17f; setTypeface(null, Typeface.BOLD)
                    background = if (isMissed) gradientBg("#DC2626", "#EF4444", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                    setTextColor(if (isMissed) Color.WHITE else Color.parseColor("#EF4444"))
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
                    setOnClickListener {
                        if (isDone) {
                            Toast.makeText(this@MainActivity, Strings.tr(store.appLanguage, "لا يمكن التغيير بعد إتمام المهمة ✓", "Locked once completed ✓"), Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                        if (isMissed || isExcused) {
                            val updated = store.getScheduleItems().map {
                                if (it.id == item.id) it.copy(doneDate = "", statusDate = "", statusState = "") else it
                            }
                            store.saveScheduleItems(updated)
                            com.muslimtimekeeper.app.core.MonthlyRewardsViewModel.refreshFromSchedule()
                            vibrateDhikr(false)
                            renderTab(3)
                        } else {
                            val tBox = LinearLayout(this@MainActivity).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(20), dp(18), dp(20), dp(16))
                                background = NeonGlassStyle.curvedNeonCard(this@MainActivity, isUiDark(), "#F59E0B", 26)
                            }
                            tBox.addView(TextView(this@MainActivity).apply {
                                text = Strings.tr(store.appLanguage, "📝 سبب عدم إتمام «${item.title}»", "📝 Reason for «${item.title}»")
                                textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F59E0B"))
                                gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8))
                            })
                            tBox.addView(TextView(this@MainActivity).apply {
                                text = Strings.tr(store.appLanguage, "اختر السبب بصدق 🤍: إذا كان المدرس غاب أو اعتذر لن تقل نسبتك المئوية أبدًا!", "Choose honestly 🤍: Teacher absence won't lower your percentage!")
                                textSize = 13f; setTextColor(textPrimary()); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(14))
                            })
                            val tDlg = AlertDialog.Builder(this@MainActivity).setView(tBox).create()
                            tDlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

                            tBox.addView(TextView(this@MainActivity).apply {
                                text = Strings.tr(store.appLanguage, "🏫 المدرس غاب / اعتذر (عذر — لا يقلّل النسبة)", "🏫 Teacher Absent (Excused)")
                                gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                                background = gradientBg("#D97706", "#F59E0B", 16)
                                setPadding(dp(14), dp(10), dp(14), dp(10))
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                                setOnClickListener {
                                    tDlg.dismiss()
                                    val updated = store.getScheduleItems().map {
                                        if (it.id == item.id) it.copy(doneDate = "", statusDate = today, statusState = "excused") else it
                                    }
                                    store.saveScheduleItems(updated)
                                    com.muslimtimekeeper.app.core.MonthlyRewardsViewModel.refreshFromSchedule()
                                    vibrateDhikr(true)
                                    renderTab(3)
                                }
                            })
                            tBox.addView(TextView(this@MainActivity).apply {
                                text = Strings.tr(store.appLanguage, "❌ لم أذهب / تقصير مني", "❌ I Skipped It")
                                gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                                background = gradientBg("#DC2626", "#EF4444", 16)
                                setPadding(dp(14), dp(10), dp(14), dp(10))
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                                setOnClickListener {
                                    tDlg.dismiss()
                                    val updated = store.getScheduleItems().map {
                                        if (it.id == item.id) it.copy(doneDate = "", statusDate = today, statusState = "missed") else it
                                    }
                                    store.saveScheduleItems(updated)
                                    com.muslimtimekeeper.app.core.MonthlyRewardsViewModel.refreshFromSchedule()
                                    vibrateDhikr(false)
                                    renderTab(3)
                                }
                            })
                            tDlg.show()
                        }
                    }
                }
                top.addView(btnCheckDone); top.addView(btnCheckMiss)
                itemCard.addView(top)

                val rowBtns = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
                }
                rowBtns.addView(Button(this).apply {
                    text = Strings.tr(store.appLanguage, "✏️ تعديل", "✏️ Edit")
                    isAllCaps = false; textSize = 12f
                    background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10); setTextColor(Color.parseColor(btnNeutralFg()))
                    layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { marginEnd = dp(6) }
                    setOnClickListener { openScheduleTaskDialog(item) }
                })
                rowBtns.addView(Button(this).apply {
                    text = s("remove"); isAllCaps = false; textSize = 12f
                    background = gradientBg("#DC2626", "#EF4444", 10); setTextColor(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f)
                    setOnClickListener {
                        val currentList = store.getScheduleItems()
                        var removed = false
                        val updated = currentList.filter { cur ->
                            if (!removed && cur.id == item.id) {
                                removed = true
                                false
                            } else true
                        }
                        val finalUpdated = if (removed) updated else currentList.filterNot {
                            it.title == item.title && it.hour == item.hour && it.minute == item.minute
                        }
                        store.saveScheduleItems(finalUpdated)
                        com.muslimtimekeeper.app.core.MonthlyRewardsViewModel.refreshFromSchedule()
                        if (!store.isAdultPostStudy() && store.smartStudyAutoEnabled && !com.muslimtimekeeper.app.core.SmartStudyScheduler.isSmartStudyItem(item)) {
                            com.muslimtimekeeper.app.core.SmartStudyScheduler.rebuildSmartStudySchedule(store, store.isArabic)
                        }
                        Toast.makeText(this@MainActivity, if (store.isArabic) "🗑️ تم حذف المهمة" else "🗑️ Task deleted", Toast.LENGTH_SHORT).show()
                        renderTab(3)
                    }
                })
                itemCard.addView(rowBtns)
                col.addView(itemCard)
            }
        }
        // 2. Daily Screen Time Progress Card (Clean modern style)
        val dailyTimerCard = makeCard()
        val swDailyTimer = Switch(this).apply {
            text = if (store.isArabic) "⏱️ تفعيل مؤقت الوقت اليومي (اختياري للكبار)" else "⏱️ Enable Daily Phone Timer (Optional)"
            setTextColor(textPrimary())
            setPadding(0, 0, 0, dp(8))
        }
        bindProtectedSwitch(swDailyTimer, { store.dailyTimerEnabled }) { checked ->
            store.dailyTimerEnabled = checked
            if (checked) {
                try { ContextCompat.startForegroundService(this, Intent(this, GuardianService::class.java)) } catch (_: Exception) { }
            } else {
                store.isPhoneLockedToday = false
                store.lockReason = ""
            }
            renderTab(3)
        }
        dailyTimerCard.addView(swDailyTimer)
        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        topRow.addView(TextView(this).apply {
            text = "⏱️  ${s("daily_limit")} (${store.dailyPhoneLimitMinutes} ${s("minutes")})"
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        livePctTv = TextView(this).apply { text = "0%"; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981")) }
        topRow.addView(livePctTv)
        dailyTimerCard.addView(topRow)

        val schedLiveTimeTv = TextView(this).apply {
            text = if (store.dailyTimerEnabled) "00:00:00" else (if (store.isArabic) "مغلق" else "OFF")
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            setPadding(0, dp(4), 0, dp(2))
        }
        liveTimerTv = schedLiveTimeTv
        dailyTimerCard.addView(schedLiveTimeTv)
        liveBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)).apply { topMargin = dp(8); bottomMargin = dp(14) }
        }
        dailyTimerCard.addView(liveBar)

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (delta in listOf(-30, -15, 15, 30)) {
            val b = Button(this).apply {
                text = if (delta > 0) "+${delta}m" else "${delta}m"
                background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(Color.parseColor(btnNeutralFg())); isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                setOnClickListener {
                    requireParentPin {
                        store.dailyPhoneLimitMinutes = (store.dailyPhoneLimitMinutes + delta).coerceIn(15, 720)
                        renderTab(3)
                    }
                }
            }
            btnRow.addView(b)
        }
        dailyTimerCard.addView(btnRow)
        col.addView(dailyTimerCard)

        // 3. Bedtime Lock Card (Automatic Overnight Sleep Schedule)
        val bedCard = makeCard(if (store.isArabic) "🌙 وضع النوم التلقائي (Bedtime Lock)" else "🌙 Bedtime Lock (Auto Sleep)", "#818CF8")
        val swBed = Switch(this).apply {
            text = if (store.isArabic) "قفل الهاتف تلقائياً وقت النوم (المكالمات الطارئة متاحة)" else "Auto-lock phone during bedtime (Emergency calls allowed)"
            setTextColor(textPrimary())
        }
        bindProtectedSwitch(swBed, { store.bedtimeEnabled }) { checked ->
            store.bedtimeEnabled = checked; renderTab(3)
        }
        bedCard.addView(swBed)

        val bedTimeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(6)) }
        fun addHourCtrl(label: String, hourVal: Int, onChange: (Int) -> Unit) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4); marginEnd = dp(4) }
            }
            box.addView(TextView(this).apply { text = label; textSize = 11f; setTextColor(textMuted()); gravity = Gravity.CENTER })
            box.addView(TextView(this).apply { text = String.format(Locale.US, "%02d:00", hourVal); textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#818CF8")); gravity = Gravity.CENTER })
            val bRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            val bMinus = Button(this).apply {
                text = "-"; isAllCaps = false; textSize = 13f
                background = gradientBg("#1E293B", "#1E293B", 8); setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, dp(32), 1f).apply { marginEnd = dp(4) }
                setOnClickListener { requireParentPin { onChange((hourVal + 23) % 24); renderTab(3) } }
            }
            val bPlus = Button(this).apply {
                text = "+"; isAllCaps = false; textSize = 13f
                background = gradientBg("#1E293B", "#1E293B", 8); setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, dp(32), 1f)
                setOnClickListener { requireParentPin { onChange((hourVal + 1) % 24); renderTab(3) } }
            }
            bRow.addView(bMinus); bRow.addView(bPlus)
            box.addView(bRow)
            bedTimeRow.addView(box)
        }
        addHourCtrl(if (store.isArabic) "بداية النوم" else "Sleep Start", store.bedtimeStartHour) { store.bedtimeStartHour = it }
        addHourCtrl(if (store.isArabic) "الاستيقاظ" else "Wake Up", store.bedtimeEndHour) { store.bedtimeEndHour = it }
        bedCard.addView(bedTimeRow)

        val btnSleepTime = makeBtn(
            if (store.isArabic) "⏰ تحديد ميعاد النوم بدقة (${String.format(Locale.US, "%02d:%02d", store.bedtimeStartHour, store.bedtimeStartMinute)})"
            else "⏰ Set Exact Bedtime (${String.format(Locale.US, "%02d:%02d", store.bedtimeStartHour, store.bedtimeStartMinute)})",
            btnNeutralBg(), btnNeutralBg(), btnNeutralFg()
        ) {
            TimePickerDialog(this, { _, h, m ->
                store.bedtimeStartHour = h
                store.bedtimeStartMinute = m
                renderTab(3)
            }, store.bedtimeStartHour, store.bedtimeStartMinute, false).show()
        }
        bedCard.addView(btnSleepTime)

        val swSleepAdhkar = Switch(this).apply {
            text = if (store.isArabic) "📿 تذكير بأذكار النوم والدلائل قبل الميعاد بـ 10 و5 دقائق" else "📿 Remind Sleep Adhkar & Evidence 10m & 5m before bedtime"
            isChecked = store.sleepAdhkarReminderEnabled
            setTextColor(textPrimary())
            setPadding(0, dp(8), 0, 0)
            setOnCheckedChangeListener { _, checked -> store.sleepAdhkarReminderEnabled = checked }
        }
        bedCard.addView(swSleepAdhkar)
        col.addView(bedCard)

        scroll.addView(col)
        return scroll
    }

    // --- Tab 5: Management Hub (Apps + Internet Data Quota + Safety & OTA) ---
    private fun buildManageTab(): View {
        val ar = store.isArabic
        if (manageSubTab < 0) {
            return ComposeView(this).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                setContent {
                    MiqatTheme(
                        darkTheme = isUiDark(),
                        isRtl = Strings.isRtl(store.appLanguage),
                        seasonalTheme = currentSeasonalTheme()
                    ) {
                        com.muslimtimekeeper.app.ui.compose.screens.ManageHubComposeScreen(
                            store = store,
                            onSelectSubTab = { chosen ->
                                manageSubTab = chosen
                                renderTab(5)
                            }
                        )
                    }
                }
            }
        }

        if (manageSubTab == 3) {
            return ComposeView(this).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                setContent {
                    com.muslimtimekeeper.app.ui.compose.screens.MonthlyRewardsRootScreen(
                        store = store,
                        initialParentMode = false,
                        onBack = {
                            manageSubTab = -1
                            renderTab(5)
                        }
                    )
                }
            }
        }

        val wrapper = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val activeTitle = when (manageSubTab) {
            0 -> if (ar) "📱 مواقيت التطبيقات" else "📱 App Timers"
            1 -> if (ar) "📶 إدارة الشبكة والبيانات" else "📶 Network & Data"
            else -> if (ar) "⚙️ إعدادات التطبيق والأمان" else "⚙️ Settings & Safety"
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(6))
        }
        topRow.addView(Button(this).apply {
            text = if (ar) "→ مركز الإدارة" else "← Management Hub"
            isAllCaps = false; textSize = 12f; setTypeface(null, Typeface.BOLD)
            background = gradientBg("#06382B", "#0C5944", 12)
            setTextColor(Color.parseColor("#F3E5AB"))
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener { manageSubTab = -1; renderTab(5) }
        })
        topRow.addView(TextView(this).apply {
            text = activeTitle
            textSize = 15f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(btnNeutralFg()))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        wrapper.addView(topRow)

        val content = when (manageSubTab) {
            0 -> buildAppsTab()
            1 -> buildDataTab()
            else -> buildSafetyTab()
        }
        content.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        wrapper.addView(content)
        return wrapper
    }

    // --- Tab 4: Device Internet Data Quota (GB Ring, Consumed, Remaining, %, Auto Cut-off) ---
    private fun formatDataMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) String.format(Locale.US, "%.2f GB", mb / 1024.0)
        else String.format(Locale.US, "%.0f MB", mb)
    }

    private fun buildDataTab(): View {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(24)) }

        val limitBytes = maxOf(1L, store.dataLimitMb.toLong() * 1024L * 1024L)
        val usedBytes = store.dataUsedBytes
        val remBytes = maxOf(0L, limitBytes - usedBytes)
        val ratio = (usedBytes.toDouble() / limitBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        val pct = (ratio * 100f).toInt()

        // 1. Main Circular Quota Gauge Card
        val gaugeCard = makeCard(if (store.isArabic) "📶 استهلاك الإنترنت لهذا الجهاز" else "📶 Device Internet Data Quota", "#10B981")

        val ringFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(210), dp(210)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(6); bottomMargin = dp(14)
            }
        }
        val ring = DataQuotaRingView(this).apply { setQuota(ratio, isUiDark()) }
        val centerBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        }
        centerBox.addView(TextView(this).apply {
            text = "$pct%"
            textSize = 32f; setTypeface(null, Typeface.BOLD)
            setTextColor(if (pct >= 95) Color.parseColor("#EF4444") else if (pct >= 75) Color.parseColor("#F59E0B") else Color.parseColor("#10B981"))
        })
        centerBox.addView(TextView(this).apply {
            text = if (store.isArabic) "نسبة الاستهلاك" else "USED"
            textSize = 11.5f; setTextColor(textMuted())
        })
        ringFrame.addView(ring); ringFrame.addView(centerBox)
        gaugeCard.addView(ringFrame)

        // 3 Stat Pills: Consumed | Remaining | Total Quota
        val statsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun addStat(lbl: String, valStr: String, colHex: String) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14)
                setPadding(dp(8), dp(10), dp(8), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4); marginEnd = dp(4) }
            }
            box.addView(TextView(this).apply { text = valStr; textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor(colHex)); gravity = Gravity.CENTER })
            box.addView(TextView(this).apply { text = lbl; textSize = 10.5f; setTextColor(textMuted()); gravity = Gravity.CENTER })
            statsRow.addView(box)
        }
        addStat(if (store.isArabic) "المستهلك" else "Used", formatDataMb(usedBytes), "#F59E0B")
        addStat(if (store.isArabic) "المتبقي" else "Remaining", formatDataMb(remBytes), "#10B981")
        addStat(if (store.isArabic) "الباقة" else "Limit", formatDataMb(limitBytes), btnNeutralFg())
        gaugeCard.addView(statsRow)
        val backupCard = makeCard(if (store.isArabic) "💾 النسخ الاحتياطي (.mtk) والفئة العمرية" else "💾 Backup (.mtk) & Account Role")
        val roleStr = if (store.isParentRole) {
            if (store.isArabic) "👨‍👩‍👦 الوضع الحالي: والد / كبير (${if (store.userAge > 0) store.userAge else 18}+ سنة) — قيود الأطفال مخفية"
            else "👨‍👩‍👦 Current Role: Parent / Adult (16+)"
        } else {
            if (store.isArabic) "👦 الوضع الحالي: طفل / طالب (${if (store.userAge > 0) store.userAge else 15} سنة) — المراقبة مفعّلة"
            else "👦 Current Role: Child / Student (≤ 15)"
        }
        backupCard.addView(TextView(this).apply {
            text = roleStr; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            setPadding(0, 0, 0, dp(8))
        })
        val bRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bRow.addView(TextView(this).apply {
            text = if (store.isArabic) "💾 تصدير (.mtk)" else "💾 Export (.mtk)"
            gravity = Gravity.CENTER; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#059669", "#10B981", 14); setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
            setOnClickListener {
                val fn = "MuslimTimeKeeper_Backup_${java.text.SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.mtk"
                exportMtkLauncher.launch(fn)
            }
        })
        bRow.addView(TextView(this).apply {
            text = if (store.isArabic) "📂 استيراد (.mtk)" else "📂 Import (.mtk)"
            gravity = Gravity.CENTER; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0284C7", "#0EA5E9", 14); setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { importMtkLauncher.launch(arrayOf("*/*")) }
        })
        backupCard.addView(bRow)
        backupCard.addView(TextView(this).apply {
            text = if (store.isArabic) "👥 تغيير الفئة العمرية (طفل ≤ 15 / والد 16+)" else "👥 Change Age Group / Role"
            gravity = Gravity.CENTER; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14); setPadding(dp(10), dp(9), dp(10), dp(9))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
            setOnClickListener { requireParentPin { promptAgeAndRole() } }
        })
        col.addView(backupCard)

        // Family Cloud Sync & Google Sign-In Card (Firebase RTDB)
        val famCard = makeCard(if (store.isArabic) "☁️ حساب جوجل والربط العائلي (الوالد والطفل)" else "☁️ Google Sign-In & Family Cloud")
        val emailStatus = if (store.googleEmail.isNotBlank()) "📧 ${store.googleEmail}" else (if (store.isArabic) "لم يتم ربط حساب جوجل بعد" else "Not signed in with Google yet")
        famCard.addView(TextView(this).apply {
            text = emailStatus; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, 0, 0, dp(8))
        })
        if (store.googleEmail.isBlank()) {
            famCard.addView(TextView(this).apply {
                text = if (store.isArabic) "🔵 تسجيل الدخول / اختيار حساب جوجل" else "🔵 Sign in with Google Account"
                gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#2563EB", "#3B82F6", 14); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                setOnClickListener { launchGoogleAccountSignIn() }
            })
        } else {
            famCard.addView(TextView(this).apply {
                text = if (store.isArabic) "🚪 تسجيل الخروج من الحساب" else "🚪 Sign Out"
                gravity = Gravity.CENTER; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#DC2626", "#EF4444", 14); setPadding(dp(12), dp(9), dp(12), dp(9))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                setOnClickListener {
                    store.googleEmail = ""
                    store.familyCode = ""
                    Toast.makeText(this@MainActivity, if (store.isArabic) "✅ تم تسجيل الخروج بنجاح" else "✅ Signed out", Toast.LENGTH_SHORT).show()
                    renderTab(5)
                }
            })
        }
        if (store.isParentRole) {
            if (store.googleEmail.isBlank()) {
                famCard.addView(TextView(this).apply {
                    text = if (store.isArabic) "🔐 شرط الوالد: يجب تسجيل الدخول بحساب جوجل أعلاه لفتح المراقبة وإظهار QR Code العائلة" else "🔐 Parent Requirement: Sign in with Google above to unlock monitoring & Family QR Code"
                    textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A"))
                    setPadding(0, 0, 0, dp(8))
                })
            }
            famCard.addView(TextView(this).apply {
                text = if (store.isArabic) "👨‍👩‍👦 فتح لوحة متابعة الأبناء عن بُعد (التطبيقات وفك التبنيد)" else "👨‍👩‍👦 Open Remote Child Monitor Dashboard"
                gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#059669", "#10B981", 14); setPadding(dp(12), dp(11), dp(12), dp(11))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                setOnClickListener { openParentRemoteDashboard() }
            })
            famCard.addView(TextView(this).apply {
                text = if (store.isArabic) "📱 عرض QR Code وكود العائلة لربط هاتف الابن" else "📱 Show Family QR Code to Pair Child Phone"
                gravity = Gravity.CENTER; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#0284C7", "#0EA5E9", 14); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                setOnClickListener {
                    if (store.googleEmail.isBlank()) {
                        openParentRemoteDashboard()
                    } else {
                        val fc = store.familyCode.ifBlank { com.muslimtimekeeper.app.core.FamilyCloudSync.generateFamilyCode().also { store.familyCode = it } }
                        ParentCommandCenterDialog.showFamilyQrDialog(this@MainActivity, store, fc)
                    }
                }
            })
        } else {
            val codeInfo = if (store.familyCode.length >= 4) "🔗 مرتبط بكود الوالد: ${store.familyCode} (مزامنة تلقائية عند فتح الإنترنت ✅)" else "🔗 غير مربوط بهاتف الوالد بعد — لا يشترط تسجيل جوجل للابن"
            famCard.addView(TextView(this).apply {
                text = codeInfo; textSize = 12f; setTextColor(Color.parseColor("#FDE68A")); setPadding(0, 0, 0, dp(8))
            })
            famCard.addView(TextView(this).apply {
                text = if (store.isArabic) "📷 مسح QR Code من هاتف الوالد للربط الفوري" else "📷 Scan Parent's QR Code to Link Instantly"
                gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#7C3AED", "#8B5CF6", 14); setPadding(dp(12), dp(11), dp(12), dp(11))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                setOnClickListener { launchFamilyQrScanner() }
            })
            val cRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            cRow.addView(TextView(this).apply {
                text = if (store.isArabic) "🔗 ربط بكود الوالد" else "🔗 Link Parent Code"
                gravity = Gravity.CENTER; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#D97706", "#F59E0B", 14); setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                setOnClickListener {
                    val lBox = makeMiqatDialogCard("#D4AF37")
                    lBox.addView(TextView(this@MainActivity).apply {
                        text = if (store.isArabic) "🔗 الربط بحساب الوالد" else "🔗 Link to Parent"
                        textSize = 17f; setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.parseColor(if (isUiDark()) "#F5D77A" else "#064E3B"))
                        gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(12))
                    })
                    val inp = EditText(this@MainActivity).apply {
                        inputType = InputType.TYPE_CLASS_NUMBER
                        hint = if (store.isArabic) "أدخل كود الوالد (6 أرقام)" else "Enter 6-digit Parent Code"
                        setText(store.familyCode)
                        setTextColor(textPrimary()); setHintTextColor(textMuted())
                        background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
                        setPadding(dp(14), dp(10), dp(14), dp(10))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
                    }
                    lBox.addView(inp)
                    val lDlg = AlertDialog.Builder(this@MainActivity).setView(lBox).setCancelable(true).create()
                    lDlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
                    val lRow = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
                    lRow.addView(TextView(this@MainActivity).apply {
                        text = if (store.isArabic) "ربط ومزامنة" else "Link & Sync"
                        gravity = Gravity.CENTER; textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                        background = gradientBg("#064E3B", "#10B981", 14); setPadding(dp(14), dp(11), dp(14), dp(11))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                        setOnClickListener {
                            val c = inp.text.toString().trim()
                            lDlg.dismiss()
                            if (c.length >= 4) {
                                store.familyCode = c
                                Thread {
                                    val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.uploadChildTelemetry(this@MainActivity, store)
                                    uiHandler.post {
                                        Toast.makeText(this@MainActivity, if (ok) "✅ تم الربط والمزامنة مع هاتف الوالد بنجاح!" else "⚠️ تحقق من الإنترنت", Toast.LENGTH_LONG).show()
                                        renderTab(5)
                                    }
                                }.start()
                            }
                        }
                    })
                    lRow.addView(TextView(this@MainActivity).apply {
                        text = if (store.isArabic) "إلغاء" else "Cancel"
                        gravity = Gravity.CENTER; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
                        background = gradientBg(btnNeutralBg(), btnNeutralBg(), 14); setPadding(dp(14), dp(11), dp(14), dp(11))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) }
                        setOnClickListener { lDlg.dismiss() }
                    })
                    lBox.addView(lRow)
                    lDlg.show()
                }
            })
            cRow.addView(TextView(this).apply {
                text = if (store.isArabic) "☁️ مزامنة الآن" else "☁️ Sync Now"
                gravity = Gravity.CENTER; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradientBg("#059669", "#10B981", 14); setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    Thread {
                        val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.uploadChildTelemetry(this@MainActivity, store)
                        uiHandler.post { Toast.makeText(this@MainActivity, if (ok) "✅ تمت المزامنة مع السحابة!" else "⚠️ أدخل كود الوالد أولًا أو تحقق من الإنترنت", Toast.LENGTH_SHORT).show() }
                    }.start()
                }
            })
            famCard.addView(cRow)
        }
        col.addView(famCard)
        col.addView(gaugeCard)

        // 1.5. Wi-Fi vs Mobile Data Breakdown + Per-App Internet Consumption Monitor
        val netMonitorCard = makeCard(
            if (store.isArabic) "📡 الواي فاي وبيانات الهاتف واستهلاك التطبيقات"
            else "📡 Wi-Fi, Mobile Data & Per-App Usage",
            "#D4AF37"
        )
        var monitorWeekly = false
        val periodRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        val btnNetToday = Button(this).apply {
            text = if (store.isArabic) "📅 اليوم" else "📅 Today"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(4) }
        }
        val btnNetWeek = Button(this).apply {
            text = if (store.isArabic) "📆 هذا الأسبوع (7 أيام)" else "📆 This Week (7d)"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginStart = dp(4) }
        }
        periodRow.addView(btnNetToday)
        periodRow.addView(btnNetWeek)
        netMonitorCard.addView(periodRow)

        // Wi-Fi & Mobile Side-by-Side Tiles
        val splitRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        val wifiValTv = TextView(this).apply {
            text = "..."
            textSize = 15.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#10B981")); gravity = Gravity.CENTER
        }
        val mobileValTv = TextView(this).apply {
            text = "..."
            textSize = 15.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#D4AF37")); gravity = Gravity.CENTER
        }
        val wifiBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = solidBg(if (isUiDark()) "#0E2A22" else "#ECFDF5", 14, "#10B981")
            setPadding(dp(10), dp(12), dp(10), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(5) }
            addView(TextView(this@MainActivity).apply {
                text = if (store.isArabic) "📶 استهلاك الواي فاي" else "📶 Wi-Fi Usage"
                textSize = 11.5f; setTextColor(textMuted()); gravity = Gravity.CENTER
            })
            addView(wifiValTv)
        }
        val mobileBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = solidBg(if (isUiDark()) "#261E0A" else "#FFFBEB", 14, "#D4AF37")
            setPadding(dp(10), dp(12), dp(10), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(5) }
            addView(TextView(this@MainActivity).apply {
                text = if (store.isArabic) "📱 بيانات الهاتف" else "📱 Mobile Data"
                textSize = 11.5f; setTextColor(textMuted()); gravity = Gravity.CENTER
            })
            addView(mobileValTv)
        }
        splitRow.addView(wifiBox)
        splitRow.addView(mobileBox)
        netMonitorCard.addView(splitRow)

        val totalSplitTv = TextView(this).apply {
            text = if (store.isArabic) "جاري حساب استهلاك الشبكة والتطبيقات..." else "Calculating network & app usage..."
            textSize = 12f; setTextColor(textMuted()); gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(8))
        }
        netMonitorCard.addView(totalSplitTv)

        val appSearchNetIn = EditText(this).apply {
            hint = if (store.isArabic) "🔍 ابحث عن تطبيق لعرض استهلاكه..." else "🔍 Search app data usage..."
            textSize = 12.5f; setTextColor(textPrimary()); setHintTextColor(textMuted())
            background = solidBg(if (isUiDark()) "#102820" else "#F7F3EB", 12, "#D4AF37")
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        netMonitorCard.addView(appSearchNetIn)

        val appsNetListContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        netMonitorCard.addView(appsNetListContainer)

        var lastLoadedApps: List<com.muslimtimekeeper.app.core.AppNetworkUsageItem> = emptyList()

        fun renderFilteredNetApps(query: String) {
            appsNetListContainer.removeAllViews()
            val q = query.trim().lowercase(Locale.ROOT)
            val filtered = if (q.isEmpty()) lastLoadedApps else lastLoadedApps.filter {
                it.appName.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q)
            }
            if (filtered.isEmpty()) {
                appsNetListContainer.addView(TextView(this@MainActivity).apply {
                    text = if (store.isArabic) "لا توجد بيانات استهلاك تطبيقات مطابقة لهذه الفترة."
                    else "No matching app network usage for this period."
                    textSize = 12f; setTextColor(textMuted()); gravity = Gravity.CENTER
                    setPadding(dp(8), dp(10), dp(8), dp(10))
                })
                return
            }
            val maxBytes = filtered.first().totalBytes.coerceAtLeast(1L)
            for (item in filtered.take(15)) {
                val row = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(6) }
                }
                val topLine = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                }
                topLine.addView(TextView(this@MainActivity).apply {
                    text = item.appName
                    textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
                    maxLines = 1
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                topLine.addView(TextView(this@MainActivity).apply {
                    text = com.muslimtimekeeper.app.core.NetworkDataMonitorHelper.formatDataSize(item.totalBytes, store.isArabic)
                    textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
                })
                row.addView(topLine)

                val wStr = com.muslimtimekeeper.app.core.NetworkDataMonitorHelper.formatDataSize(item.wifiBytes, store.isArabic)
                val mStr = com.muslimtimekeeper.app.core.NetworkDataMonitorHelper.formatDataSize(item.mobileBytes, store.isArabic)
                row.addView(TextView(this@MainActivity).apply {
                    text = if (store.isArabic) "📶 واي فاي: $wStr   •   📱 بيانات: $mStr"
                    else "📶 Wi-Fi: $wStr   •   📱 Mobile: $mStr"
                    textSize = 11.5f; setTextColor(textMuted()); setPadding(0, dp(3), 0, dp(5))
                })

                // Dual-color proportional bar (Emerald = Wi-Fi, Gold = Mobile)
                val barTrack = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    background = solidBg(if (isUiDark()) "#1E293B" else "#E2E8F0", 6)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6))
                }
                val totalFrac = (item.totalBytes.toFloat() / maxBytes.toFloat()).coerceIn(0.05f, 1f)
                val wifiShare = if (item.totalBytes > 0L) (item.wifiBytes.toFloat() / item.totalBytes.toFloat()) * totalFrac else 0f
                val mobShare = (totalFrac - wifiShare).coerceAtLeast(0f)
                if (wifiShare > 0.005f) {
                    barTrack.addView(View(this@MainActivity).apply {
                        setBackgroundColor(Color.parseColor("#10B981"))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, wifiShare)
                    })
                }
                if (mobShare > 0.005f) {
                    barTrack.addView(View(this@MainActivity).apply {
                        setBackgroundColor(Color.parseColor("#D4AF37"))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, mobShare)
                    })
                }
                val remShare = (1f - wifiShare - mobShare).coerceAtLeast(0f)
                if (remShare > 0.005f) {
                    barTrack.addView(View(this@MainActivity).apply {
                        setBackgroundColor(Color.TRANSPARENT)
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, remShare)
                    })
                }
                row.addView(barTrack)
                appsNetListContainer.addView(row)
            }
        }

        appSearchNetIn.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderFilteredNetApps(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        fun refreshNetMonitor(weekly: Boolean) {
            monitorWeekly = weekly
            btnNetToday.background = if (!weekly) gradientBg("#06382B", "#0C5944", 12) else gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
            btnNetToday.setTextColor(if (!weekly) Color.WHITE else Color.parseColor(btnNeutralFg()))
            btnNetWeek.background = if (weekly) gradientBg("#06382B", "#0C5944", 12) else gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
            btnNetWeek.setTextColor(if (weekly) Color.WHITE else Color.parseColor(btnNeutralFg()))
            totalSplitTv.text = if (store.isArabic) "⏳ جاري قراءة إحصائيات الشبكة..." else "⏳ Reading network statistics..."

            Thread {
                val report = com.muslimtimekeeper.app.core.NetworkDataMonitorHelper.queryUsageReport(this@MainActivity, weekly)
                uiHandler.post {
                    val ar = store.isArabic
                    wifiValTv.text = com.muslimtimekeeper.app.core.NetworkDataMonitorHelper.formatDataSize(report.summary.wifiBytes, ar)
                    mobileValTv.text = com.muslimtimekeeper.app.core.NetworkDataMonitorHelper.formatDataSize(report.summary.mobileBytes, ar)
                    val totStr = com.muslimtimekeeper.app.core.NetworkDataMonitorHelper.formatDataSize(report.summary.totalBytes, ar)
                    totalSplitTv.text = if (report.permissionMissing) {
                        if (ar) "⚠️ فعّل صلاحية «الوصول للاستخدام» لعرض استهلاك الواي فاي والبيانات بدقة"
                        else "⚠️ Grant Usage Access permission to view exact Wi-Fi & Mobile usage"
                    } else {
                        val periodLbl = if (weekly) (if (ar) "آخر 7 أيام" else "Last 7 Days") else (if (ar) "اليوم" else "Today")
                        if (ar) "📊 إجمالي استهلاك ($periodLbl): $totStr • ${report.apps.size} تطبيق"
                        else "📊 Total ($periodLbl): $totStr • ${report.apps.size} apps"
                    }
                    lastLoadedApps = report.apps
                    renderFilteredNetApps(appSearchNetIn.text?.toString() ?: "")
                }
            }.start()
        }

        btnNetToday.setOnClickListener { refreshNetMonitor(false) }
        btnNetWeek.setOnClickListener { refreshNetMonitor(true) }
        refreshNetMonitor(false)

        col.addView(netMonitorCard)

        // 2. Enable Data Cut-off + Adjust GB Quota Card
        val ctrlCard = makeCard(if (store.isArabic) "⚙️ التحكم في الباقة وقطع الإنترنت" else "⚙️ Quota Limit & Auto Cut-Off")
        val swQuota = Switch(this).apply {
            text = if (store.isArabic) "قطع الإنترنت تلقائياً عند انتهاء الجيجات (يتطلب موافقة الوالدين)" else "Block internet automatically when quota ends (Parent PIN)"
            setTextColor(textPrimary())
        }
        bindProtectedSwitch(swQuota, { store.dataLimitEnabled }) { checked ->
            store.dataLimitEnabled = checked
            if (checked) {
                val prep = VpnService.prepare(this@MainActivity)
                if (prep != null) vpnLauncher.launch(prep)
            } else if (store.isInternetBlockedByQuota) {
                store.isInternetBlockedByQuota = false
                startService(Intent(this@MainActivity, SafeDnsVpnService::class.java).apply { action = if (store.webSafetyEnabled) "SAFE_DNS" else "STOP_VPN" })
            }
            manageSubTab = 1; renderTab(5)
        }
        ctrlCard.addView(swQuota)

        ctrlCard.addView(TextView(this).apply {
            text = if (store.isArabic) "\nتعديل حد الباقة المسموح لهذا الجهاز:" else "\nAdjust allowed data quota:"
            setTextColor(textMuted()); textSize = 12.5f
        })
        val adjRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, dp(6)) }
        for (pair in listOf(Pair("-500MB", -512), Pair("+500MB", 512), Pair("+1GB", 1024), Pair("+5GB", 5120))) {
            val b = Button(this).apply {
                text = pair.first
                background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                setTextColor(Color.parseColor(btnNeutralFg())); isAllCaps = false; textSize = 12f
                layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                setOnClickListener {
                    requireParentPin {
                        store.dataLimitMb = (store.dataLimitMb + pair.second).coerceIn(100, 512000)
                        if (store.dataUsedBytes < store.dataLimitMb.toLong() * 1024L * 1024L && store.isInternetBlockedByQuota) {
                            store.isInternetBlockedByQuota = false
                            startService(Intent(this@MainActivity, SafeDnsVpnService::class.java).apply { action = if (store.webSafetyEnabled) "SAFE_DNS" else "STOP_VPN" })
                        }
                        run { manageSubTab = 1; renderTab(5) }
                    }
                }
            }
            adjRow.addView(b)
        }
        ctrlCard.addView(adjRow)

        ctrlCard.addView(makeBtn(if (store.isArabic) "🔄 تصفير عداد الاستهلاك وفتح الإنترنت" else "🔄 Reset Data Counter & Restore Internet", "#059669", "#10B981") {
            requireParentPin {
                store.dataUsedBytes = 0L
                store.isInternetBlockedByQuota = false
                startService(Intent(this, SafeDnsVpnService::class.java).apply { action = if (store.webSafetyEnabled) "SAFE_DNS" else "STOP_VPN" })
                Toast.makeText(this, if (store.isArabic) "تم تصفير استهلاك الإنترنت!" else "Data usage reset!", Toast.LENGTH_SHORT).show()
                run { manageSubTab = 1; renderTab(5) }
            }
        })
        col.addView(ctrlCard)

        scroll.addView(col)
        pendingManageScrollTarget?.let { target ->
            val targetView = when (target) {
                "quota" -> ctrlCard
                "family" -> famCard
                else -> null
            }
            if (targetView != null) {
                pendingManageScrollTarget = null
                scroll.post { scroll.smoothScrollTo(0, (targetView.top - dp(12)).coerceAtLeast(0)) }
            }
        }
        return scroll
    }

    // --- Tab 3: Safety, Permissions & In-App OTA Update ---
    private fun buildSafetyTab(): View {
        val ar = store.isArabic
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(24)) }

        // 0A. User Profile & Account Editing Card (Name, Manual Photo Picker, Age/Role — centralized in Settings!)
        val profileCard = makeCard(
            if (ar) "👤 الملف الشخصي والحساب" else "👤 Profile & Account",
            "#D4AF37"
        )
        val profTopRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val profAvatar = makeSenderAvatarView(true, 58).apply {
            layoutParams = LinearLayout.LayoutParams(dp(58), dp(58)).apply { marginEnd = dp(12) }
        }
        val profInfoCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        profInfoCol.addView(TextView(this).apply {
            text = store.userName.ifBlank { if (ar) "مستخدم ميقات المسلم" else "Miqat User" }
            textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
        })
        val ageBadgeText = if (store.userAge > 0) {
            if (ar) "العمر: ${store.userAge} سنة" + (if (store.isAdultPostStudy()) " (وضع الكبار — بدون مذاكرة)" else "")
            else "Age: ${store.userAge}"
        } else {
            if (ar) "اضغط أدناه لتحديد العمر والفئة" else "Tap below to set age & role"
        }
        profInfoCol.addView(TextView(this).apply {
            text = ageBadgeText
            textSize = 12f; setTextColor(accentCol())
        })
        profTopRow.addView(profAvatar)
        profTopRow.addView(profInfoCol)
        profileCard.addView(profTopRow)

        val nameInput = EditText(this).apply {
            setText(store.userName)
            hint = if (ar) "اكتب اسمك هنا (يدعم الأسماء الطويلة)..." else "Enter your full name..."
            setTextColor(textPrimary()); setHintTextColor(textMuted())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        profileCard.addView(nameInput)
        profileCard.addView(makeBtn(if (ar) "💾 حفظ الاسم" else "💾 Save Name", "#064E3B", "#10B981") {
            val nm = nameInput.text.toString().trim()
            if (nm.isNotEmpty()) {
                store.userName = nm
                invalidateTabCache()
                Toast.makeText(this, if (ar) "✅ تم تحديث الاسم بنجاح!" else "✅ Name updated!", Toast.LENGTH_SHORT).show()
                buildShell()
                renderTab(5)
            }
        })
        val photoBtnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        photoBtnRow.addView(Button(this).apply {
            text = if (ar) "📷 اختيار صورة" else "📷 Pick Photo"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0284C7", "#0EA5E9", 12)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(5) }
            setOnClickListener { avatarPickerLauncher.launch("image/*") }
        })
        photoBtnRow.addView(Button(this).apply {
            text = if (ar) "🗑️ حذف الصورة" else "🗑️ Remove Photo"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(5) }
            setOnClickListener {
                try { java.io.File(filesDir, "user_avatar.jpg").delete() } catch (_: Exception) { }
                try { java.io.File(filesDir, "user_avatar_google.jpg").delete() } catch (_: Exception) { }
                store.userAvatarPath = ""
                cachedAvatarKey = ""
                cachedAvatarBmp = null
                invalidateTabCache()
                Toast.makeText(this@MainActivity, if (ar) "✅ تم حذف الصورة الشخصية" else "✅ Photo removed", Toast.LENGTH_SHORT).show()
                buildShell()
                renderTab(5)
            }
        })
        profileCard.addView(photoBtnRow)

        // v5.5.3: Change Gender ("مسلم" / "مسلمة") right inside Settings next to Name & Photo
        profileCard.addView(TextView(this).apply {
            text = if (ar) "👤 النوع (مسلم / مسلمة):" else "👤 Gender (Muslim / Muslimah):"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary())
            setPadding(0, dp(10), 0, dp(6))
        })
        val genderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        val curMale = (store.userGender != "female")
        fun makeGenderBtn(label: String, active: Boolean, targetGender: String): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = if (active) gradientBg("#047857", "#10B981", 12) else gradientBg(btnNeutralBg(), btnNeutralBg(), 12)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (targetGender == "male") marginEnd = dp(5) else marginStart = dp(5)
                }
                addView(TextView(this@MainActivity).apply {
                    text = if (active) "✅ $label" else label
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(if (active) Color.WHITE else textPrimary())
                })
                setOnClickListener {
                    store.userGender = targetGender
                    invalidateTabCache()
                    Toast.makeText(
                        this@MainActivity,
                        if (ar) (if (targetGender == "male") "✅ تم التغيير إلى: مسلم" else "✅ تم التغيير إلى: مسلمة") else "✅ Gender updated",
                        Toast.LENGTH_SHORT
                    ).show()
                    buildShell()
                    renderTab(5)
                }
            }
        }
        genderRow.addView(makeGenderBtn(if (ar) "مسلم" else "Muslim", curMale, "male"))
        genderRow.addView(makeGenderBtn(if (ar) "مسلمة" else "Muslimah", !curMale, "female"))
        profileCard.addView(genderRow)

        profileCard.addView(makeBtn(if (ar) "👥 تعديل العمر والفئة العمرية" else "👥 Edit Age & Account Role", "#B45309", "#D4AF37") {
            promptAgeAndRole()
        })
        col.addView(profileCard)

        // 0B. Prayer Audio Settings Card (Custom Adhan & Iqama Muezzin/Reciter + Local Audio Picker!)
        val audioCard = makeCard(
            if (ar) "🕌 إعدادات أصوات الصلاة (الأذان والإقامة)" else "🕌 Prayer Audio Settings (Adhan & Iqama)",
            "#10B981"
        )
        audioCard.addView(TextView(this).apply {
            text = (if (ar) "🎙️ صوت الأذان الحالي: " else "🎙️ Current Adhan: ") +
                com.muslimtimekeeper.app.core.PrayerAudioManager.currentLabel(store, isIqama = false)
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            setPadding(0, 0, 0, dp(6))
        })
        val adhanRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        adhanRow.addView(Button(this).apply {
            text = if (ar) "🔊 تغيير صوت الأذان" else "🔊 Change Adhan"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#064E3B", "#10B981", 12)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1.4f).apply { marginEnd = dp(5) }
            setOnClickListener { openAudioReciterPickerDialog(isIqama = false) }
        })
        adhanRow.addView(Button(this).apply {
            text = if (ar) "▶️ معاينة" else "▶️ Play"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#B45309", "#D4AF37", 12)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 0.7f)
            setOnClickListener { playPrayerPreviewAudio(isIqama = false) }
        })
        audioCard.addView(adhanRow)

        audioCard.addView(TextView(this).apply {
            text = (if (ar) "📢 صوت الإقامة الحالي: " else "📢 Current Iqama: ") +
                com.muslimtimekeeper.app.core.PrayerAudioManager.currentLabel(store, isIqama = true)
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(accentCol())
            setPadding(0, dp(2), 0, dp(6))
        })
        val iqamaRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
        }
        iqamaRow.addView(Button(this).apply {
            text = if (ar) "📢 تغيير صوت الإقامة" else "📢 Change Iqama"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#0284C7", "#0EA5E9", 12)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1.4f).apply { marginEnd = dp(5) }
            setOnClickListener { openAudioReciterPickerDialog(isIqama = true) }
        })
        iqamaRow.addView(Button(this).apply {
            text = if (ar) "▶️ معاينة" else "▶️ Play"
            isAllCaps = false; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradientBg("#B45309", "#D4AF37", 12)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 0.7f)
            setOnClickListener { playPrayerPreviewAudio(isIqama = true) }
        })
        audioCard.addView(iqamaRow)

        audioCard.addView(makeBtn(if (ar) "⏹️ إيقاف المعاينة الصوتية" else "⏹️ Stop Audio Preview", btnNeutralBg(), btnNeutralBg(), btnNeutralFg()) {
            try { testPlayer?.stop(); testPlayer?.release() } catch (_: Exception) { }
            testPlayer = null
            prayerWaveView?.isPlayingWave = false
        })
        col.addView(audioCard)

        val webCard = makeCard(s("web_title"), "#10B981")
        webCard.addView(TextView(this).apply { text = s("web_desc"); setTextColor(textMuted()); textSize = 13.5f })
        webCard.addView(makeBtn(s("enable_dns"), "#059669", "#10B981") {
            requireParentPin {
                val prep = VpnService.prepare(this)
                if (prep != null) vpnLauncher.launch(prep)
                else { startService(Intent(this, SafeDnsVpnService::class.java)); store.webSafetyEnabled = true; renderTab(5) }
            }
        })
        webCard.addView(makeBtn(s("disable_dns"), btnNeutralBg(), btnNeutralBg(), btnNeutralFg()) {
            requireParentPin { startService(Intent(this, SafeDnsVpnService::class.java).apply { action = "STOP_VPN" }); store.webSafetyEnabled = false; renderTab(5) }
        })
        col.addView(webCard)

        val permCard = makeCard(s("perm_title"), "#F59E0B")
        permCard.addView(makeBtn(s("perm_usage"), btnNeutralBg(), btnNeutralBg(), btnNeutralFg()) { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) })
        permCard.addView(makeBtn(s("perm_overlay"), btnNeutralBg(), btnNeutralBg(), btnNeutralFg()) { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) })
        permCard.addView(makeBtn(s("perm_admin"), "#059669", "#10B981") {
            val comp = ComponentName(this, DeviceAdminProtectionReceiver::class.java)
            startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply { putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp) })
        })
        permCard.addView(makeBtn(if (store.isArabic) "4️⃣ صلاحية عدم الإزعاج (للوضع الصامت في المسجد)" else "4️⃣ Grant Do Not Disturb Access (Mosque Auto-Silent)", btnNeutralBg(), btnNeutralBg(), btnNeutralFg()) {
            try { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) } catch (_: Exception) { }
        })
        col.addView(permCard)

        val pinCard = makeCard(s("pin_title"))
        val newPinIn = EditText(this).apply { hint = s("new_pin_hint"); setTextColor(textPrimary()); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        pinCard.addView(newPinIn)
        pinCard.addView(makeBtn(s("update_pin"), "#D97706", "#F59E0B") {
            requireParentPin(forcePin = true) { val np = newPinIn.text.toString().trim(); if (np.length >= 4) { store.updatePin(np); newPinIn.text.clear(); Toast.makeText(this, "OK!", Toast.LENGTH_SHORT).show() } }
        })
        pinCard.addView(makeBtn(s("allow_uninstall"), "#DC2626", "#EF4444") {
            requireParentPin(forcePin = true) {
                val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                val comp = ComponentName(this, DeviceAdminProtectionReceiver::class.java)
                if (dpm.isAdminActive(comp)) dpm.removeActiveAdmin(comp)
            }
        })
        col.addView(pinCard)

        // Seasonal themes are controlled exclusively by the Developer via Developer Mode + Cloud Sync.

        // OTA Update Card
        val updCard = makeCard(if (store.isArabic) "🔄 تحديث التطبيق تلقائياً (OTA)" else "🔄 In-App Auto-Update (OTA)", "#0284C7")
        val repoIn = EditText(this).apply { hint = UpdateManager.DEFAULT_REPO; setTextColor(textPrimary()); setText(store.updateRepo.ifBlank { UpdateManager.DEFAULT_REPO }) }
        updCard.addView(repoIn)
        updCard.addView(TextView(this).apply {
            text = (if (store.isArabic) "الإصدار الحالي: v" else "Current Version: v") + UpdateManager.getCurrentVersionName(this@MainActivity) + (if (store.isDeveloperMode) "  🛠️" else "")
            setTextColor(textMuted()); textSize = 12.5f; setPadding(0, dp(6), 0, dp(6))
            setOnClickListener {
                val now = System.currentTimeMillis()
                if (now - devLastTapMs > 2500L) devVersionTapCount = 0
                devLastTapMs = now
                devVersionTapCount++
                if (devVersionTapCount >= 7) {
                    devVersionTapCount = 0
                    if (store.isDeveloperMode) {
                        openDeveloperModePage()
                    } else {
                        AstrolabeDevLoginDialog.show(this@MainActivity, store) { unlockedSlot ->
                            store.isDeveloperMode = true
                            store.activeDeveloperSlot = unlockedSlot
                            val devAcc = store.getDevAccount(unlockedSlot)
                            val devName = devAcc.nameAr.ifBlank { devAcc.nameEn }.ifBlank { "#$unlockedSlot" }
                            Toast.makeText(
                                this@MainActivity,
                                if (store.isArabic) "🔭 أهلاً بك يا $devName (المطور #$unlockedSlot)!" else "🔭 Welcome $devName (Developer #$unlockedSlot)!",
                                Toast.LENGTH_SHORT
                            ).show()
                            openDeveloperModePage()
                        }
                    }
                }
            }
        })
        updCard.addView(makeBtn(if (store.isArabic) "🚀 التحقق من التحديثات وتنزيلها" else "🚀 Check & Install Update", "#0284C7", "#0369A1") {
            val repo = repoIn.text.toString().trim(); store.updateRepo = repo
            if (!repo.contains("/")) return@makeBtn
            showMiqatDialog(
                title = if (store.isArabic) "📋 إرشادات مهمة قبل تحديث التطبيق" else "📋 Important Pre-Update Instructions",
                message = if (store.isArabic) "يرجى قبل تحديث التطبيق الدخول إلى مدير الملفات ← قسم ملفات APK (أو التنزيلات) وحذف أي ملف APK متبقٍ خاص بالتطبيق من إصدارات سابقة أو حديثة، حتى يتم التثبيت بنجاح بدون خطأ تحليل الحزمة.\n\nهل قمت بحذف الملفات القديمة وتريد المتابعة الآن؟" else "Before updating, please open your File Manager -> APK files (or Downloads) and delete any old or previous APK files for this app so the update installs smoothly without package parsing errors.\n\nProceed with checking for updates now?",
                positiveText = if (store.isArabic) "نعم، متابعة التحديث" else "Yes, Continue",
                negativeText = s("cancel")
            ) {
                if (updateInProgress) return@showMiqatDialog
                updateInProgress = true
                val checkSpinner = showLoadingSpinnerDialog(
                    if (store.isArabic) "جاري البحث عن أحدث إصدار..." else "Checking for updates..."
                )
                Thread {
                    val res = UpdateManager.checkLatestReleaseDetailed(this, repo)
                    uiHandler.post {
                        updateInProgress = false
                        try { checkSpinner.dismiss() } catch (_: Exception) { }
                        val rel = res.release
                        if (rel == null) {
                            val msg = if (res.error != null) {
                                if (store.isArabic) "تعذر التحقق من التحديث: ${res.error}" else "Update check failed: ${res.error}"
                            } else {
                                if (store.isArabic) "أنت على أحدث إصدار (الحالي: v${UpdateManager.getCurrentVersionName(this)} — الأحدث على السيرفر: ${res.latestRemoteTag ?: "لا يوجد Release"})" else "Up to date (v${UpdateManager.getCurrentVersionName(this)}, latest: ${res.latestRemoteTag ?: "none"})"
                            }
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                        } else showMiqatDialog(
                            title = if (store.isArabic) "🚀 تحديث جديد (${rel.versionTag})" else "🚀 New Update (${rel.versionTag})",
                            message = if (store.isArabic) "هل تريد تحميل وتثبيت التحديث الآن؟" else "Download and install now?",
                            positiveText = if (store.isArabic) "تحديث الآن" else "Update Now",
                            negativeText = s("cancel")
                        ) {
                            launchApkUpdate(rel.apkDownloadUrl, rel.apkSizeBytes)
                        }
                    }
                }.start()
            }
        })
        updCard.addView(makeBtn(if (store.isArabic) "🎓 عرض الديمو التعليمي للتطبيق" else "🎓 Replay App Demo Tour", "#7C3AED", "#6D28D9") {
            showAppDemoDialog(afterDemoContinueSetup = false)
        })
        col.addView(updCard)

        if (store.isDeveloperMode) {
            col.addView(makeBtn("🔭 فتح صفحة وضع المطور الخاص بي", "#06382B", "#0C5944") {
                openDeveloperModePage()
            })
        }

        scroll.addView(col)
        pendingManageScrollTarget?.let { target ->
            pendingManageScrollTarget = null
            val targetView = when (target) {
                "web" -> webCard
                "update" -> updCard
                else -> null
            }
            if (targetView != null) {
                scroll.post { scroll.smoothScrollTo(0, (targetView.top - dp(12)).coerceAtLeast(0)) }
            }
        }
        return scroll
    }

    /**
     * Dedicated Full-Screen Developer Mode Page ("وضع المطور الخاص بي").
     * Preserves 100% of Developer features + adds Astrolabe PIN & Custom Gesture management.
     * Automatically locks & closes when the user leaves the app (onStop).
     */
    private fun openDeveloperModePage() {
        val ar = store.isArabic
        try { activeDevPageDialog?.dismiss() } catch (_: Exception) { }
        val dlg = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#04140F")))
        activeDevPageDialog = dlg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#04140F"))
            layoutDirection = if (Strings.isRtl(store.appLanguage)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }

        // Top Observatory Emerald & Gold Header
        val hdr = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = gradientBg("#06382B", "#0C5944", 0)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        hdr.addView(TextView(this).apply {
            text = "← خروج آمن"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F5D77A"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#22D4AF37"))
                setStroke(dp(1), Color.parseColor("#D4AF37"))
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setOnClickListener {
                dlg.dismiss()
                activeDevPageDialog = null
            }
        })
        hdr.addView(TextView(this).apply {
            text = "🔭 وضع المطور الخاص بي"
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        hdr.addView(TextView(this).apply {
            text = "🔎 فحص"
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F5D77A"))
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnClickListener { openDeveloperInspectorDialog() }
        })
        root.addView(hdr)

        val sc = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val pageCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(28))
        }

        // Security & Multi-Developer Astrolabe Management (Primary #1 + Backup #2 & #3)
        val curDevSlot = store.activeDeveloperSlot
        val curDevAcc = store.getDevAccount(curDevSlot)
        val curDevDisp = curDevAcc.nameAr.ifBlank { curDevAcc.nameEn }.ifBlank { "المطور #$curDevSlot" }

        // Developer-Only AI Model API Key Configuration (Hidden from Regular Users)
        MuslimAiEngine.setApiKey(store.muslimAiApiKey)
        val aiDevCard = makeCard("🤖 مفتاح API لنماذج الذكاء الاصطناعي (للمطورين)", "#38BDF8")
        val aiStatusTv = TextView(this).apply {
            text = "الحالة الحالية: ${MuslimAiEngine.activeProviderLabel(true)}\n" +
                "• يدعم مفاتيح: Google Gemini (AIza...) أو Groq (gsk_...) أو OpenRouter (sk-or-...) أو OpenAI (sk-...)."
            textSize = 12f; setTextColor(textMuted()); setPadding(0, 0, 0, dp(8))
        }
        val aiKeyIn = EditText(this).apply {
            hint = "الصق مفتاح الـ API هنا..."
            setText(store.muslimAiApiKey)
            setTextColor(textPrimary())
            setHintTextColor(textMuted())
            setSingleLine(true)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0B2420"))
                setStroke(dp(1), Color.parseColor("#38BDF8"))
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        val aiBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        aiBtnRow.addView(makeBtn("💾 حفظ وتفعيل المفتاح", "#059669", "#10B981") {
            val k = aiKeyIn.text?.toString()?.trim().orEmpty()
            store.muslimAiApiKey = k
            MuslimAiEngine.setApiKey(k)
            aiStatusTv.text = "الحالة الحالية: ${MuslimAiEngine.activeProviderLabel(true)}\n" +
                "• يدعم مفاتيح: Google Gemini (AIza...) أو Groq (gsk_...) أو OpenRouter (sk-or-...) أو OpenAI (sk-...)."
            Toast.makeText(
                this,
                if (k.isNotBlank()) "✅ تم تفعيل ${MuslimAiEngine.activeProviderLabel(true)}" else "تم مسح المفتاح والرجوع للوضع المدمج",
                Toast.LENGTH_SHORT
            ).show()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        })
        aiBtnRow.addView(makeBtn("🗑️ مسح", "#DC2626", "#EF4444") {
            aiKeyIn.setText("")
            store.muslimAiApiKey = ""
            MuslimAiEngine.setApiKey("")
            aiStatusTv.text = "الحالة الحالية: ${MuslimAiEngine.activeProviderLabel(true)}\n" +
                "• يدعم مفاتيح: Google Gemini (AIza...) أو Groq (gsk_...) أو OpenRouter (sk-or-...) أو OpenAI (sk-...)."
            Toast.makeText(this, "تم مسح مفتاح الـ API", Toast.LENGTH_SHORT).show()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        })
        aiDevCard.addView(aiStatusTv)
        aiDevCard.addView(aiKeyIn)
        aiDevCard.addView(aiBtnRow)
        pageCol.addView(aiDevCard)

        // ── v5.5.0 Advanced App-Level Developer Controls (Strictly Separate from User Personal Data) ──
        val appCtrlCard = makeCard("🛠️ صلاحيات المطور المتقدمة (تحكم كامل بالتطبيق بعيداً عن بيانات المستخدم)", "#0EA5E9")
        appCtrlCard.addView(TextView(this).apply {
            text = "تُعدّل هذه اللوحة إعدادات التطبيق العامة والنصوص والميزات فقط، دون أي وصول أو مساس ببيانات المستخدم الشخصية."
            textSize = 12f
            setTextColor(textMuted())
            setPadding(0, 0, 0, dp(8))
        })

        // A. First-Launch Welcome / Sadaqah Jariyah Popup (Editable Message & Developer Name)
        val swWelcomePopup = Switch(this).apply {
            text = "🕌 إظهار نافذة الرسالة الترحيبية (صدقة جارية) عند فتح التطبيق لأول مرة"
            isChecked = store.devWelcomePopupEnabled
            setTextColor(textPrimary())
            setPadding(0, dp(4), 0, dp(6))
            setOnCheckedChangeListener { _, checked -> store.devWelcomePopupEnabled = checked }
        }
        appCtrlCard.addView(swWelcomePopup)

        appCtrlCard.addView(TextView(this).apply {
            text = "🤲 نص نافذة الرسالة الترحيبية (تظهر للمستخدم مرة واحدة عند فتح التطبيق):"
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); setPadding(0, dp(4), 0, dp(4))
        })
        val welcomeMsgIn = EditText(this).apply {
            hint = "صدقة جارية على روح جدتي، ادعوا لها بالرحمة والمغفرة 🤲"
            setText(store.devWelcomePopupMessage)
            minLines = 2
            maxLines = 4
            setTextColor(textPrimary())
            setHintTextColor(textMuted())
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        appCtrlCard.addView(welcomeMsgIn)

        appCtrlCard.addView(TextView(this).apply {
            text = "✍️ اسم المطور في التوقيع (مع تحيات المطور: ...):"
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); setPadding(0, dp(2), 0, dp(4))
        })
        val welcomeAuthorIn = EditText(this).apply {
            hint = "أنس نايت"
            setText(store.devWelcomePopupAuthor)
            setSingleLine(true)
            setTextColor(textPrimary())
            setHintTextColor(textMuted())
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        appCtrlCard.addView(welcomeAuthorIn)

        val welcomeBtnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        welcomeBtnRow.addView(makeBtn("👁️ معاينة الرسالة الآن", "#047857", "#10B981", "#FFFFFF") {
            store.devWelcomePopupMessage = welcomeMsgIn.text.toString().trim()
            store.devWelcomePopupAuthor = welcomeAuthorIn.text.toString().trim()
            showDevWelcomePopup(forcePreview = true)
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        })
        welcomeBtnRow.addView(makeBtn("🔄 إعادة إظهارها", "#D97706", "#F59E0B", "#FFFFFF") {
            store.devWelcomePopupSeenHash = ""
            Toast.makeText(this, "✅ ستظهر الرسالة الترحيبية مجدداً عند الفتح القادم", Toast.LENGTH_SHORT).show()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        })
        appCtrlCard.addView(welcomeBtnRow)

        // A2. Optional Home Top Banner
        appCtrlCard.addView(TextView(this).apply {
            text = "📢 شريط تنبيه اختياري أعلى الصفحة الرئيسية (اتركه فارغاً لإخفائه):"
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); setPadding(0, dp(4), 0, dp(4))
        })
        val bannerIn = EditText(this).apply {
            hint = "مثال: رمضان مبارك — تحديث جديد متاح الآن!"
            setText(store.devAnnouncementBanner)
            setTextColor(textPrimary())
            setHintTextColor(textMuted())
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        appCtrlCard.addView(bannerIn)

        // B. Custom Privacy Policy & Terms Override
        appCtrlCard.addView(TextView(this).apply {
            text = "📜 نص إضافي مخصص لسياسة الخصوصية والشروط (يظهر في شاشة الترحيب):"
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); setPadding(0, dp(4), 0, dp(4))
        })
        val privacyIn = EditText(this).apply {
            hint = "اكتب أي بنود إضافية لسياسة الخصوصية أو الشروط..."
            setText(store.devCustomPrivacyTerms)
            minLines = 2
            maxLines = 5
            setTextColor(textPrimary())
            setHintTextColor(textMuted())
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        appCtrlCard.addView(privacyIn)

        val saveAppTextsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        saveAppTextsRow.addView(makeBtn("💾 حفظ نصوص التطبيق", "#0284C7", "#0EA5E9", "#FFFFFF") {
            store.devWelcomePopupMessage = welcomeMsgIn.text.toString().trim()
            store.devWelcomePopupAuthor = welcomeAuthorIn.text.toString().trim()
            store.devAnnouncementBanner = bannerIn.text.toString().trim()
            store.devCustomPrivacyTerms = privacyIn.text.toString().trim()
            cachedComposeTabs.clear()
            Toast.makeText(this, "✅ تم حفظ نصوص التطبيق بنجاح!", Toast.LENGTH_SHORT).show()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        })
        saveAppTextsRow.addView(makeBtn("🧹 تصفير النصوص", "#64748B", "#475569", "#FFFFFF") {
            store.devAnnouncementBanner = ""
            store.devCustomPrivacyTerms = ""
            bannerIn.setText("")
            privacyIn.setText("")
            cachedComposeTabs.clear()
            Toast.makeText(this, "✅ تم إرجاع النصوص الافتراضية", Toast.LENGTH_SHORT).show()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        })
        appCtrlCard.addView(saveAppTextsRow)

        // C. App Feature Flags & Defaults
        val swExamFlag = Switch(this).apply {
            text = "🎓 إتاحة ميزة وضع الامتحان في التطبيق"
            isChecked = store.examFeatureEnabled
            setTextColor(textPrimary())
            setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, checked ->
                store.examFeatureEnabled = checked
                cachedComposeTabs.clear()
            }
        }
        val swVisionFlag = Switch(this).apply {
            text = "📷 تفعيل قراءة صور جدول الامتحانات التلقائية (AI Vision)"
            isChecked = store.devAiVisionEnabled
            setTextColor(textPrimary())
            setPadding(0, dp(4), 0, dp(8))
            setOnCheckedChangeListener { _, checked ->
                store.devAiVisionEnabled = checked
            }
        }
        appCtrlCard.addView(swExamFlag)
        appCtrlCard.addView(swVisionFlag)

        val devActionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        devActionsRow.addView(makeBtn("🎬 تجربة التسجيل الأول والشروط والجنس", "#059669", "#10B981", "#FFFFFF") {
            showComposeOnboardingFlow()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        })
        devActionsRow.addView(makeBtn("🔄 تحديث الكاش والواجهات", "#7C3AED", "#8B5CF6", "#FFFFFF") {
            cachedComposeTabs.clear()
            Toast.makeText(this, "✅ تم تحديث كاش الواجهات بنجاح", Toast.LENGTH_SHORT).show()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        appCtrlCard.addView(devActionsRow)
        pageCol.addView(appCtrlCard)

        val secCard = makeCard("🔐 أمان الإسطرلاب وإدارة المطورين (3 مطورين)", "#D4AF37")
        val myGest = store.getDevAstrolabeGesture(curDevSlot)
        val myPinSet = store.getDevAstrolabePin(curDevSlot).length == 4
        val roleTitle = when (curDevSlot) {
            1 -> "👑 المطور الأول (الأساسي)"
            2 -> "🛠️ المطور الثاني (احتياطي 1)"
            else -> "🛠️ المطور الثالث (احتياطي 2)"
        }
        secCard.addView(TextView(this).apply {
            text = "$roleTitle: $curDevDisp\n" +
                "• باسورد الإسطرلاب (PIN): ${if (myPinSet) "مفعّل (4 أرقام) ✅" else "غير محدد"}\n" +
                "• شفرة الإسطرلاب (12 قطاع): ${if (myGest.isNotBlank()) "مسجّلة ✅ (${myGest.replace("-", " ➔ ")}°)" else "غير مسجّلة بعد"}\n" +
                "🔒 يُغلق وضع المطور تلقائياً بمجرد خروجك من التطبيق."
            textSize = 12f; setTextColor(textMuted()); setPadding(0, 0, 0, dp(10))
        })

        fun promptChangeSlotPin(slotNum: Int) {
            val acc = store.getDevAccount(slotNum)
            val nm = acc.nameAr.ifBlank { acc.nameEn }.ifBlank { "المطور #$slotNum" }
            val pinIn = EditText(this).apply {
                hint = "أدخل 4 أرقام جديدة (مثلاً 2026)"
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                maxLines = 1
            }
            AlertDialog.Builder(this)
                .setTitle("🔑 تغيير باسورد الإسطرلاب — $nm (#$slotNum)")
                .setMessage("اختر رمزاً مكوّناً من 4 أرقام خاصاً بهذا المطور للدخول عبر الإسطرلاب:")
                .setView(pinIn)
                .setPositiveButton("💾 حفظ الباسورد") { _, _ ->
                    val newPin = pinIn.text.toString().filter { it.isDigit() }
                    if (newPin.length == 4) {
                        store.setDevAstrolabePin(slotNum, newPin)
                        Toast.makeText(this, "✅ تم حفظ باسورد المطور #$slotNum بنجاح!", Toast.LENGTH_LONG).show()
                        openDeveloperModePage()
                    } else {
                        Toast.makeText(this, "⚠️ يرجى إدخال 4 أرقام بالضبط", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }

        fun recordSlotAstrolabeCipher(slotNum: Int) {
            AstrolabeDevLoginDialog.show(
                activity = this,
                store = store,
                targetSlot = slotNum,
                recordGestureOnly = true,
                onGestureRecorded = { _ ->
                    Toast.makeText(this, "✅ تم حفظ شفرة الإسطرلاب للمطور #$slotNum بنجاح!", Toast.LENGTH_LONG).show()
                    openDeveloperModePage()
                }
            )
        }

        fun openDevProfileEditor(slotNum: Int) {
            val existing = store.getDevAccount(slotNum)
            val form = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(14), dp(18), dp(8))
            }
            val arNameIn = EditText(this@MainActivity).apply {
                hint = "الاسم بالعربية (مثال: أحمد علي)"
                setText(existing.nameAr)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME
            }
            val enNameIn = EditText(this@MainActivity).apply {
                hint = "الاسم بالإنجليزية (مثال: Ahmed Ali)"
                setText(existing.nameEn)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME
            }
            val pinIn = EditText(this@MainActivity).apply {
                hint = if (existing.astrolabePin.length == 4) "باسورد جديد (4 أرقام — اتركه فارغاً للإبقاء)" else "باسورد الإسطرلاب (4 أرقام)"
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                maxLines = 1
            }
            form.addView(TextView(this@MainActivity).apply { text = "الاسم بالعربية:"; textSize = 12f; setTypeface(null, Typeface.BOLD) })
            form.addView(arNameIn)
            form.addView(TextView(this@MainActivity).apply { text = "الاسم بالإنجليزية:"; textSize = 12f; setTypeface(null, Typeface.BOLD); setPadding(0, dp(6), 0, 0) })
            form.addView(enNameIn)
            form.addView(TextView(this@MainActivity).apply { text = "باسورد الإسطرلاب (4 أرقام):"; textSize = 12f; setTypeface(null, Typeface.BOLD); setPadding(0, dp(6), 0, 0) })
            form.addView(pinIn)

            val b = AlertDialog.Builder(this@MainActivity)
                .setTitle("👤 إعداد المطور #$slotNum")
                .setView(form)
                .setPositiveButton("💾 حفظ") { _, _ ->
                    val nAr = arNameIn.text.toString().trim()
                    val nEn = enNameIn.text.toString().trim()
                    val rawPin = pinIn.text.toString().filter { it.isDigit() }
                    if (nAr.isBlank() && nEn.isBlank()) {
                        Toast.makeText(this@MainActivity, "⚠️ أدخل الاسم بالعربية أو الإنجليزية", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    val finalPin = when {
                        rawPin.length == 4 -> rawPin
                        rawPin.isNotEmpty() -> {
                            Toast.makeText(this@MainActivity, "⚠️ الباسورد يجب أن يكون 4 أرقام بالضبط", Toast.LENGTH_SHORT).show()
                            return@setPositiveButton
                        }
                        existing.astrolabePin.length == 4 -> existing.astrolabePin
                        else -> {
                            Toast.makeText(this@MainActivity, "⚠️ أدخل باسورد (4 أرقام) للمطور الجديد", Toast.LENGTH_SHORT).show()
                            return@setPositiveButton
                        }
                    }
                    if (slotNum == 1) {
                        store.savePrimaryDevName(nAr, nEn)
                        store.setDevAstrolabePin(1, finalPin)
                    } else {
                        store.saveBackupDevAccount(
                            slot = slotNum,
                            nameAr = nAr,
                            nameEn = nEn,
                            passHash = store.sha256DevPass(finalPin),
                            enabled = true,
                            astrolabePin = finalPin,
                            astrolabeGesture = existing.astrolabeGesture
                        )
                    }
                    Toast.makeText(this@MainActivity, "✅ تم حفظ بيانات وباسورد المطور #$slotNum بنجاح!", Toast.LENGTH_LONG).show()
                    openDeveloperModePage()
                }
                .setNegativeButton("إلغاء", null)
            if (slotNum in 2..3 && existing.enabled) {
                b.setNeutralButton("🗑️ حذف المطور") { _, _ ->
                    store.clearBackupDevAccount(slotNum)
                    Toast.makeText(this@MainActivity, "🗑️ تم حذف المطور #$slotNum", Toast.LENGTH_SHORT).show()
                    openDeveloperModePage()
                }
            }
            b.show()
        }

        // Quick Actions for Current Developer
        secCard.addView(makeBtn("🔑 تغيير باسوردي الخاص (المطور #$curDevSlot)", "#0C5944", "#149672") {
            promptChangeSlotPin(curDevSlot)
        })
        secCard.addView(makeBtn("🧭 تسجيل / تعديل شفرة الإسطرلاب الخاصة بي (12 قطاع)", "#B45309", "#D4AF37") {
            recordSlotAstrolabeCipher(curDevSlot)
        })
        if (myGest.isNotBlank()) {
            secCard.addView(makeBtn("🗑️ مسح شفرة الإسطرلاب الخاصة بي", "#7F1D1D", "#B91C1C") {
                store.setDevAstrolabeGesture(curDevSlot, "")
                Toast.makeText(this, "✅ تم مسح شفرة الإسطرلاب", Toast.LENGTH_SHORT).show()
                openDeveloperModePage()
            })
        }

        // Primary Developer (#1) can manage all 3 Developer Slots (Name + PIN + Astrolabe Cipher)
        if (curDevSlot == 1) {
            secCard.addView(TextView(this).apply {
                text = "👥 إدارة المطورين (المطور الأول + مطورَين احتياطيين) — لكل مطور باسورده وشفرته:"
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F5D77A"))
                setPadding(0, dp(12), 0, dp(6))
            })
            for (slotNum in listOf(1, 2, 3)) {
                val acc = store.getDevAccount(slotNum)
                val roleLbl = when (slotNum) {
                    1 -> "👑 المطور الأول (الأساسي)"
                    2 -> "🛠️ المطور الثاني (احتياطي 1)"
                    else -> "🛠️ المطور الثالث (احتياطي 2)"
                }
                val disp = listOf(acc.nameAr, acc.nameEn).filter { it.isNotBlank() }.joinToString(" / ").ifBlank { "غير مفعّل بعد" }
                val gestInfo = if (acc.astrolabeGesture.isNotBlank()) "شفرة: ${acc.astrolabeGesture.replace("-", "➔")}° ✅" else "بدون شفرة إسطرلاب"
                val pinInfo = if (acc.astrolabePin.length == 4) "PIN: **** ✅" else "بدون PIN"

                val slotBox = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = solidBg(if (acc.enabled) "#0B2920" else "#121C1A", 14, if (acc.enabled) "#D4AF37" else "#334155")
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                }
                slotBox.addView(TextView(this).apply {
                    text = "$roleLbl — $disp"
                    textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                })
                slotBox.addView(TextView(this).apply {
                    text = if (acc.enabled) "$pinInfo  •  $gestInfo" else "اضغط «إعداد» لإضافة هذا المطور وباسورده وشفرته"
                    textSize = 11.5f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(2), 0, dp(8))
                })
                val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                btnRow.addView(Button(this).apply {
                    text = if (acc.enabled) "✏️ الاسم والـ PIN" else "➕ إعداد المطور #$slotNum"
                    isAllCaps = false; textSize = 11.5f; setTypeface(null, Typeface.BOLD)
                    background = gradientBg("#0284C7", "#0EA5E9", 10); setTextColor(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(4) }
                    setOnClickListener { openDevProfileEditor(slotNum) }
                })
                if (acc.enabled) {
                    btnRow.addView(Button(this).apply {
                        text = "🧭 شفرة الإسطرلاب"
                        isAllCaps = false; textSize = 11.5f; setTypeface(null, Typeface.BOLD)
                        background = gradientBg("#B45309", "#D4AF37", 10); setTextColor(Color.WHITE)
                        layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginStart = dp(4) }
                        setOnClickListener { recordSlotAstrolabeCipher(slotNum) }
                    })
                }
                slotBox.addView(btnRow)
                secCard.addView(slotBox)
            }
        }
        pageCol.addView(secCard)

        // All Existing Developer Mode Features (100% Preserved!)
            val devCard = makeCard("🛠️ لوحة اختبار المطور (وضع خاص بالمطور فقط)", "#F59E0B")
            devCard.addView(TextView(this).apply {
                text = "وضع المطور نشط — يمكنك الآن معاينة كل المستويات الـ 10 والدروع وتجربة النقاط قبل النشر للمستخدمين."
                textSize = 12f; setTextColor(textMuted()); setPadding(0, 0, 0, dp(8))
            })
            devCard.addView(TextView(this).apply {
                text = "🌙 التحكم الحصري بثيمات رمضان والعيد (يُطبّق فوراً ويُنشر سحابياً لجميع المستخدمين):"
                textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A"))
                setPadding(0, dp(4), 0, dp(6))
            })
            val devSeasonRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            val devSeasons = listOf(
                "NORMAL" to "✨ عادي",
                "AUTO" to "🔄 تلقائي",
                "RAMADAN" to "🏮 رمضان",
                "EID" to "🎉 العيد"
            )
            for ((sCode, sLbl) in devSeasons) {
                val isAct = (store.seasonThemeOverride == sCode)
                devSeasonRow.addView(Button(this).apply {
                    text = sLbl; isAllCaps = false; textSize = 11.5f; setTypeface(null, Typeface.BOLD)
                    background = if (isAct) gradientBg("#D97706", "#F59E0B", 10) else gradientBg(btnNeutralBg(), btnNeutralBg(), 10)
                    setTextColor(if (isAct) Color.WHITE else Color.parseColor(btnNeutralFg()))
                    layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginStart = dp(2); marginEnd = dp(2) }
                    setOnClickListener {
                        store.seasonThemeOverride = sCode
                        invalidateTabCache()
                        buildShell()
                        renderTab(currentTab)
                        openDeveloperModePage()
                        Thread {
                            val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.publishAllGlobalDevConfig(season = sCode, khatmahEnabled = store.khatmahSystemEnabled, ramadanGmEnabled = store.ramadanGmEnabled, examFeatureEnabled = store.examFeatureEnabled)
                            uiHandler.post {
                                Toast.makeText(
                                    this@MainActivity,
                                    if (ok) "✅ تم تفعيل ثيم ($sLbl) محلياً وسحابياً لكل المستخدمين!" else "✅ تم تفعيل ثيم ($sLbl) على جهازك (حدّث قواعد فايربيس للنشر السحابي)",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }.start()
                    }
                })
            }
            devCard.addView(devSeasonRow)
            val khOn = store.khatmahSystemEnabled
            devCard.addView(makeBtn(
                if (khOn) "📖 نظام الختمات للجميع: مفعّل ✅ (اضغط لإغلاقه عن الكل)" else "📖 نظام الختمات للجميع: مغلق 🔒 (اضغط لتفعيله للكل)",
                if (khOn) "#059669" else "#475569",
                if (khOn) "#10B981" else "#334155"
            ) {
                val newVal = !store.khatmahSystemEnabled
                store.khatmahSystemEnabled = newVal
                val curY = findFirstScrollView(contentContainer.getChildAt(0))?.scrollY ?: 0
                buildShell()
                renderTab(currentTab)
                openDeveloperModePage()
                if (curY > 0) findFirstScrollView(contentContainer.getChildAt(0))?.let { sv -> sv.post { sv.scrollTo(0, curY) } }
                Thread {
                    val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.publishAllGlobalDevConfig(season = store.seasonThemeOverride, khatmahEnabled = newVal, ramadanGmEnabled = store.ramadanGmEnabled, examFeatureEnabled = store.examFeatureEnabled)
                    uiHandler.post {
                        val baseMsg = if (newVal) "✅ تم تفعيل نظام الختمات" else "🔒 تم إيقاف نظام الختمات"
                        Toast.makeText(
                            this@MainActivity,
                            if (ok) "$baseMsg وتعميمه سحابياً على جميع الهواتف!" else "$baseMsg محلياً فقط — السحابة رفضت التحديث (${com.muslimtimekeeper.app.core.FamilyCloudSync.lastSyncError ?: "تحقق من قواعد Firebase"})",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }.start()
            })

            val gmOn = store.ramadanGmEnabled
            devCard.addView(makeBtn(
                if (gmOn) "🌙 مستويات جراند ماستر للجميع: مفعّلة ✅ (اضغط لإغلاقها عن الكل)" else "🌙 مستويات جراند ماستر للجميع: مغلقة 🔒 (اضغط لتفعيلها للكل)",
                if (gmOn) "#D97706" else "#7C3AED",
                if (gmOn) "#F59E0B" else "#6D28D9"
            ) {
                val newVal = !store.ramadanGmEnabled
                store.ramadanGmEnabled = newVal
                renderTab(currentTab)
                openDeveloperModePage()
                Thread {
                    val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.publishAllGlobalDevConfig(season = store.seasonThemeOverride, khatmahEnabled = store.khatmahSystemEnabled, ramadanGmEnabled = newVal, examFeatureEnabled = store.examFeatureEnabled)
                    uiHandler.post {
                        val baseMsg = if (newVal) "✅ تم تفعيل مستويات جراند ماستر" else "🔒 تم إغلاق مستويات جراند ماستر"
                        Toast.makeText(
                            this@MainActivity,
                            if (ok) "$baseMsg وتعميمها سحابياً على جميع الهواتف!" else "$baseMsg محلياً (تحقق من اتصال الإنترنت)",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }.start()
            })

            devCard.addView(makeBtn("👁️ استعراض جميع المستويات الـ 10 + جراند ماستر (1 إلى 5)", "#D97706", "#F59E0B") {
                openDeveloperInspectorDialog()
            })
            val ptsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, 0) }
            ptsRow.addView(makeBtn("+250 نقطة", "#059669", "#10B981") {
                store.addObediencePoints(250)
                Toast.makeText(this, "نقاطك الآن: ${store.obediencePoints}", Toast.LENGTH_SHORT).show()
            }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(4) } })
            ptsRow.addView(makeBtn("+1000 نقطة", "#0284C7", "#0EA5E9") {
                store.addObediencePoints(1000)
                val gmNow = RanksManager.getEffectiveRamadanGmPoints(store.obediencePoints, store.ramadanGmPoints); Toast.makeText(this, if (store.ramadanGmEnabled && gmNow >= 500) "نقاطك: ${store.obediencePoints} • جراند ماستر ${RanksManager.getCurrentRamadanGmLevel(gmNow)} ($gmNow نقطة رمضانية)" else "نقاطك الآن: ${store.obediencePoints} (المستوى ${RanksManager.getCurrentLevel(store.obediencePoints)})", Toast.LENGTH_SHORT).show()
            }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(4) } })
            ptsRow.addView(makeBtn("تصفير", "#DC2626", "#B91C1C") {
                store.obediencePoints = 0; store.todayObediencePoints = 0; store.ramadanGmPoints = 0
                Toast.makeText(this, "تم تصفير النقاط إلى 0", Toast.LENGTH_SHORT).show()
            }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(40), 0.8f) })
            devCard.addView(ptsRow)
            val exVis = store.examFeatureEnabled
            devCard.addView(makeBtn(
                if (exVis) "📚 إظهار وضع الامتحان للمستخدمين: ظاهر ✅ (اضغط لإخفائه عن الكل)" else "📚 إظهار وضع الامتحان للمستخدمين: مخفي 🔒 (اضغط لإظهاره للكل)",
                if (exVis) "#059669" else "#475569",
                if (exVis) "#10B981" else "#334155"
            ) {
                val newVal = !store.examFeatureEnabled
                store.examFeatureEnabled = newVal
                val curY = findFirstScrollView(contentContainer.getChildAt(0))?.scrollY ?: 0
                buildShell()
                renderTab(currentTab)
                openDeveloperModePage()
                if (curY > 0) findFirstScrollView(contentContainer.getChildAt(0))?.let { sv -> sv.post { sv.scrollTo(0, curY) } }
                Thread {
                    val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.publishAllGlobalDevConfig(season = store.seasonThemeOverride, khatmahEnabled = store.khatmahSystemEnabled, ramadanGmEnabled = store.ramadanGmEnabled, examFeatureEnabled = newVal)
                    uiHandler.post {
                        val baseMsg = if (newVal) "✅ تم إظهار وضع الامتحان للمستخدمين" else "🔒 تم إخفاء وضع الامتحان عن المستخدمين"
                        Toast.makeText(
                            this@MainActivity,
                            if (ok) "$baseMsg وتعميمه سحابياً على جميع الهواتف!" else "$baseMsg محلياً فقط — السحابة رفضت التحديث (${com.muslimtimekeeper.app.core.FamilyCloudSync.lastSyncError ?: "تحقق من قواعد Firebase"})",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }.start()
            })
            devCard.addView(makeBtn("☁️ رفع ومزامنة كل إعدادات المطور للسحابة الآن", "#0284C7", "#0EA5E9") {
                Thread {
                    val ok = com.muslimtimekeeper.app.core.FamilyCloudSync.publishAllGlobalDevConfig(
                        season = store.seasonThemeOverride,
                        khatmahEnabled = store.khatmahSystemEnabled,
                        ramadanGmEnabled = store.ramadanGmEnabled,
                        examFeatureEnabled = store.examFeatureEnabled
                    )
                    val err = com.muslimtimekeeper.app.core.FamilyCloudSync.lastSyncError
                    uiHandler.post {
                        Toast.makeText(
                            this@MainActivity,
                            if (ok) "✅ تم رفع كل الإعدادات للسحابة بنجاح وستُطبّق على كل الهواتف!" else "⚠️ تعذر الرفع للسحابة ($err) — افتح قواعد Firebase لـ app_config",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }.start()
            })
            devCard.addView(makeBtn("🔒 إغلاق وضع المطور (العودة كمستخدم عادي)", "#475569", "#334155") {
                store.isDeveloperMode = false
                devPreviewLevel = 0
                Toast.makeText(this, "تم إغلاق وضع المطور — عاد التطبيق لوضع المستخدم العادي", Toast.LENGTH_SHORT).show()
                try { activeDevPageDialog?.dismiss() } catch (_: Exception) { }
                activeDevPageDialog = null
                renderTab(currentTab)
            })
        pageCol.addView(devCard)

        sc.addView(pageCol)
        root.addView(sc)
        root.alpha = 0f
        root.translationY = dp(20).toFloat()
        dlg.setContentView(root)
        dlg.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dlg.show()
        val devStartTy = dp(20).toFloat()
        SmoothFrameAnim.run(root, 280L, onUpdate = { raw ->
            val e = SmoothFrameAnim.easeOutCubic(raw)
            root.alpha = e
            root.translationY = devStartTy * (1f - e)
        })
    }

    private fun openDeveloperInspectorDialog() {
        val sc = ScrollView(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(20))
            setBackgroundColor(bgCanvas())
        }
        box.addView(TextView(this).apply {
            text = "🛠️ معاينة المطور: جميع المستويات الـ 10 والدروع"
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F59E0B"))
            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(12))
        })
        for (lvl in RanksManager.levels) {
            val lCard = makeCard("المستوى ${lvl.level}: ${lvl.nameAr}", "#0284C7")
            for (rStart in 0 until lvl.badges.size step 2) {
                val bRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                }
                for (bi in rStart until minOf(rStart + 2, lvl.badges.size)) {
                    val b = lvl.badges[bi]
                    val tile = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                        background = solidBg(if (isUiDark()) "#1E293B" else "#F1F5F9", 12, "#F59E0B")
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                    }
                    tile.addView(ImageView(this).apply {
                        setImageResource(RanksManager.getDrawableResId(this@MainActivity, b.drawableName))
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        layoutParams = LinearLayout.LayoutParams(dp(58), dp(58)).apply { bottomMargin = dp(4) }
                    })
                    tile.addView(TextView(this).apply {
                        text = "${b.indexInLevel}. ${b.titleAr}"
                        textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(textPrimary()); gravity = Gravity.CENTER
                    })
                    tile.addView(TextView(this).apply {
                        text = "${b.requiredTotal} نقطة (${b.drawableName})"
                        textSize = 10.5f; setTextColor(Color.parseColor("#38BDF8")); gravity = Gravity.CENTER
                    })
                    bRow.addView(tile)
                }
                lCard.addView(bRow)
            }
            box.addView(lCard)
        }
        box.addView(TextView(this).apply {
            text = "🌙 معاينة المطور: مستويات رمضان الأسطورية (جراند ماستر 1 إلى 5 — 2000 نقطة/مستوى)"
            textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE047"))
            gravity = Gravity.CENTER; setPadding(0, dp(14), 0, dp(10))
        })
        for (gmLvl in RanksManager.ramadanGrandMasterLevels) {
            val gCard = makeCard(gmLvl.nameAr, "#F59E0B")
            for (rStart in 0 until gmLvl.badges.size step 2) {
                val bRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                }
                for (bi in rStart until minOf(rStart + 2, gmLvl.badges.size)) {
                    val b = gmLvl.badges[bi]
                    val tile = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                        background = solidBg("#2E1065", 12, "#F59E0B")
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                    }
                    tile.addView(ImageView(this).apply {
                        setImageResource(RanksManager.getDrawableResId(this@MainActivity, b.drawableName))
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)).apply { bottomMargin = dp(4) }
                    })
                    tile.addView(TextView(this).apply {
                        text = "${b.indexInLevel}. ${b.titleAr}"
                        textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                    })
                    tile.addView(TextView(this).apply {
                        text = "${b.requiredTotal} نقطة رمضانية (${b.drawableName})"
                        textSize = 10.5f; setTextColor(Color.parseColor("#FDE68A")); gravity = Gravity.CENTER
                    })
                    bRow.addView(tile)
                }
                gCard.addView(bRow)
            }
            box.addView(gCard)
        }
        sc.addView(box)
        AlertDialog.Builder(this)
            .setView(sc)
            .setPositiveButton("إغلاق", null)
            .show()
    }

    override fun onDestroy() {
        autoLocationListener?.let { try { (getSystemService(Context.LOCATION_SERVICE) as LocationManager).removeUpdates(it) } catch (_: Exception) {} }
        autoLocationListener = null
        uiHandler.removeCallbacks(liveClockRunnable); testPlayer?.release(); try { tasbeehTts?.stop(); tasbeehTts?.shutdown() } catch (_: Exception) { }; super.onDestroy()
    }
}
