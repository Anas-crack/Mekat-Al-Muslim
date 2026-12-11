package com.muslimtimekeeper.app.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.muslimtimekeeper.app.core.*
import com.muslimtimekeeper.app.service.GuardianService
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : FlutterActivity() {
    private val CHANNEL = "com.muslimtimekeeper.app/native"
    private lateinit var store: PrefsStore
    private val uiHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = PrefsStore(this)
        uiHandler.post {
            try {
                ContextCompat.startForegroundService(this, Intent(this, GuardianService::class.java))
            } catch (_: Exception) { }
        }
        Thread {
            val remoteSeason = FamilyCloudSync.fetchGlobalSeason()
            if (remoteSeason != null && remoteSeason != store.seasonThemeOverride) {
                store.seasonThemeOverride = remoteSeason
            }
        }.start()
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        if (!::store.isInitialized) store = PrefsStore(this)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            when (call.method) {
                "getDashboardState" -> {
                    result.success(buildDashboardJson().toString())
                }
                "setSetting" -> {
                    val key = call.argument<String>("key") ?: ""
                    val value = call.argument<Any>("value")
                    applySetting(key, value)
                    result.success(buildDashboardJson().toString())
                }
                "addPoints" -> {
                    val pts = call.argument<Int>("points") ?: 0
                    store.addObediencePoints(pts)
                    result.success(buildDashboardJson().toString())
                }
                "resetPoints" -> {
                    store.obediencePoints = 0
                    store.todayObediencePoints = 0
                    store.ramadanGmPoints = 0
                    result.success(buildDashboardJson().toString())
                }
                "incrementTasbeeh" -> {
                    val isFree = call.argument<Boolean>("isFree") ?: true
                    store.totalTasbeehCount = store.totalTasbeehCount + 1
                    var awarded = false
                    if (isFree) {
                        store.freeTasbeehCount = store.freeTasbeehCount + 1
                        if (store.freeTasbeehCount % 100 == 0) {
                            store.addObediencePoints(5)
                            store.completeDailyMissionOnce("tasbeeh_100", 0)
                            awarded = true
                        }
                    }
                    val resp = buildDashboardJson()
                    resp.put("awarded100", awarded)
                    result.success(resp.toString())
                }
                "completeMission" -> {
                    val missionKey = call.argument<String>("key") ?: ""
                    val pts = call.argument<Int>("points") ?: 5
                    val awarded = store.completeDailyMissionOnce(missionKey, pts)
                    val resp = buildDashboardJson()
                    resp.put("awarded", awarded)
                    result.success(resp.toString())
                }
                "setPrayerStatus" -> {
                    val pKey = call.argument<String>("prayerKey") ?: ""
                    val status = call.argument<String>("status") ?: ""
                    val today = store.todayStr()
                    store.setPrayerTaskStatus(today, pKey, status)
                    var fiveAwarded = false
                    if (status == "done") {
                        store.addObediencePoints(5)
                        val allFive = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").all {
                            store.getPrayerTaskStatus(today, it) == "done"
                        }
                        if (allFive && store.completeDailyMissionOnce("five_prayers", 5)) {
                            fiveAwarded = true
                        }
                    } else if (status == "missed") {
                        val banMs = 4L * 60L * 60L * 1000L
                        store.prayerBanUntilMs = System.currentTimeMillis() + banMs
                        try {
                            startActivity(Intent(this, LockOverlayActivity::class.java).apply {
                                putExtra("LOCK_MODE", "PRAYER_BAN")
                                putExtra("LOCK_REASON", if (store.isArabic) "⛔ تم تفعيل حظر الهاتف لمدة 4 ساعات بسبب فوات الصلاة." else "⛔ 4-Hour Phone Ban activated due to missed prayer.")
                                putExtra("DURATION_MS", banMs)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            })
                        } catch (_: Exception) { }
                    }
                    // Update today's task percentage
                    val keys6 = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha", "Salawat100")
                    val done6 = keys6.count { store.getPrayerTaskStatus(today, it) == "done" }
                    store.recordTaskDayPct(today, (done6 * 100) / 6)

                    val resp = buildDashboardJson()
                    resp.put("fiveAwarded", fiveAwarded)
                    result.success(resp.toString())
                }
                "recordMushafPage" -> {
                    val page = (call.argument<Int>("page") ?: 1).coerceIn(1, 604)
                    store.lastMushafPage = page
                    val quranAwarded = store.completeDailyMissionOnce("quran_wird", 5)
                    var khatmahAwarded = false
                    if (store.recordKhatmahPageRead(page)) {
                        val totP = store.khatmahTargetCount * 604
                        val dTarget = ((totP + store.khatmahTargetDays - 1) / store.khatmahTargetDays).coerceAtLeast(1)
                        if (store.khatmahTodayPagesRead >= dTarget && store.completeDailyMissionOnce("khatmah_daily", 5)) {
                            if (activeSeason() == "RAMADAN") store.addRamadanGmPoints(80)
                            khatmahAwarded = true
                        }
                    }
                    val resp = buildDashboardJson()
                    resp.put("quranAwarded", quranAwarded)
                    resp.put("khatmahAwarded", khatmahAwarded)
                    result.success(resp.toString())
                }
                "getAdhkarCategory" -> {
                    val cat = call.argument<Int>("category") ?: 1
                    result.success(buildAdhkarCategoryJson(cat).toString())
                }
                "getRanksData" -> {
                    result.success(buildRanksJson().toString())
                }
                "askMuslimAi" -> {
                    val q = call.argument<String>("question") ?: ""
                    val ar = store.isArabic
                    Thread {
                        val ans = MuslimAiEngine.answerOnline(q, ar)
                        uiHandler.post { result.success(ans) }
                    }.start()
                }
                "fetchOnThisDay" -> {
                    val ar = store.isArabic
                    val hijri = PrayerCalculator.formatHijriDate(ar, store.hijriOffsetDays)
                    Thread {
                        val ans = MuslimAiEngine.fetchOnThisDayIslamicEvent(hijri, ar)
                        uiHandler.post {
                            val obj = JSONObject()
                            obj.put("hijriDate", hijri)
                            obj.put("content", ans)
                            result.success(obj.toString())
                        }
                    }.start()
                }
                "verifyDevPasscode" -> {
                    val code = (call.argument<String>("code") ?: "").trim().lowercase(Locale.US)
                    val hash = MessageDigest.getInstance("SHA-256")
                        .digest(code.toByteArray(Charsets.UTF_8))
                        .joinToString("") { "%02x".format(it) }
                    val expected = "9f1b973e9e4cb8dc2c105e6a41b7de56c0d39d65d6a4e93c4d3e37c2f3c4c4f4"
                    val ok = (code == "2026#anas" || hash == expected)
                    if (ok) store.isDeveloperMode = true
                    result.success(ok)
                }
                "publishSeason" -> {
                    val season = call.argument<String>("season") ?: "AUTO"
                    store.seasonThemeOverride = season
                    Thread {
                        val ok = FamilyCloudSync.publishGlobalSeason(season)
                        uiHandler.post { result.success(ok) }
                    }.start()
                }
                else -> result.notImplemented()
            }
        }
    }

    private fun activeSeason(): String =
        PrayerCalculator.getActiveSeason(store.hijriOffsetDays, store.seasonThemeOverride)

    private fun applySetting(key: String, value: Any?) {
        when (key) {
            "isDarkMode" -> store.isDarkMode = (value as? Boolean) ?: true
            "isArabic" -> store.appLanguage = if ((value as? Boolean) == true) "ar" else "en"
            "userName" -> store.userName = (value as? String) ?: ""
            "dailyTimerEnabled" -> {
                val en = (value as? Boolean) ?: false
                store.dailyTimerEnabled = en
                if (en) {
                    try {
                        ContextCompat.startForegroundService(this, Intent(this, GuardianService::class.java))
                    } catch (_: Exception) { }
                } else {
                    store.isPhoneLockedToday = false
                    store.lockReason = ""
                }
            }
            "dailyPhoneLimitMinutes" -> store.dailyPhoneLimitMinutes = ((value as? Number)?.toInt() ?: 180).coerceIn(15, 720)
            "bedtimeEnabled" -> store.bedtimeEnabled = (value as? Boolean) ?: false
            "bedtimeStartHour" -> store.bedtimeStartHour = ((value as? Number)?.toInt() ?: 23).coerceIn(0, 23)
            "bedtimeEndHour" -> store.bedtimeEndHour = ((value as? Number)?.toInt() ?: 6).coerceIn(0, 23)
            "seasonThemeOverride" -> store.seasonThemeOverride = (value as? String) ?: "AUTO"
            "khatmahSystemEnabled" -> store.khatmahSystemEnabled = (value as? Boolean) ?: false
            "ramadanGmEnabled" -> store.ramadanGmEnabled = (value as? Boolean) ?: false
            "isDeveloperMode" -> store.isDeveloperMode = (value as? Boolean) ?: false
            "lastMushafPage" -> store.lastMushafPage = ((value as? Number)?.toInt() ?: 1).coerceIn(1, 604)
            "mushafBookmarkPage" -> store.mushafBookmarkPage = ((value as? Number)?.toInt() ?: 0).coerceIn(0, 604)
            "mushafNightMode" -> store.mushafNightMode = (value as? Boolean) ?: false
            "khatmahTargetCount" -> store.khatmahTargetCount = ((value as? Number)?.toInt() ?: 1).coerceIn(1, 10)
            "khatmahTargetDays" -> store.khatmahTargetDays = ((value as? Number)?.toInt() ?: 30).coerceIn(3, 365)
            "webSafetyEnabled" -> store.webSafetyEnabled = (value as? Boolean) ?: false
        }
    }

    private fun buildDashboardJson(): JSONObject {
        val ar = store.isArabic
        val today = store.todayStr()
        val pts = store.obediencePoints
        val effGmPts = RanksManager.getEffectiveRamadanGmPoints(pts, store.ramadanGmPoints)
        val season = activeSeason()
        val showGm = (store.ramadanGmEnabled || season == "RAMADAN") && effGmPts >= 500

        val curLvl = if (showGm) RanksManager.getCurrentRamadanGmLevel(effGmPts) else RanksManager.getCurrentLevel(pts)
        val curLvlDef = if (showGm) RanksManager.ramadanGrandMasterLevels[curLvl - 1] else RanksManager.getCurrentLevelDef(pts)
        val activeBadge = if (showGm) RanksManager.getActiveRamadanGmBadge(effGmPts) else RanksManager.getActiveBadge(pts)

        val todayPrayers = PrayerCalculator.calculateToday(store.latitude, store.longitude, store.timezoneOffset)
        val nextP = PrayerCalculator.getNextPrayer(store.latitude, store.longitude, store.timezoneOffset, ar)
        val pFmt = SimpleDateFormat("hh:mm", Locale.US)
        val prayersObj = JSONObject()
        val prayerStatusObj = JSONObject()
        for (pk in listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")) {
            val cal = todayPrayers[pk]
            prayersObj.put(pk, if (cal != null) pFmt.format(cal.time) else "--:--")
            prayerStatusObj.put(pk, store.getPrayerTaskStatus(today, pk))
        }
        prayerStatusObj.put("Salawat100", store.getPrayerTaskStatus(today, "Salawat100"))

        val doneMissions = JSONArray()
        for (m in DuaData.dailyTaatakMissions) {
            if (store.isDailyMissionDone(m.key)) doneMissions.put(m.key)
        }
        if (store.isDailyMissionDone("khatmah_daily")) doneMissions.put("khatmah_daily")

        val weekHistory = JSONArray()
        val sdfKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val calIter = Calendar.getInstance()
        for (offset in 6 downTo 0) {
            calIter.timeInMillis = System.currentTimeMillis() - offset * 86_400_000L
            val dKey = sdfKey.format(calIter.time)
            weekHistory.put(if (offset == 0) store.getTaskDayPct(today) else store.getTaskDayPct(dKey))
        }

        return JSONObject().apply {
            put("userName", store.userName.ifBlank { if (ar) "أنس" else "Anas" })
            put("isDarkMode", store.isDarkMode)
            put("isArabic", ar)
            put("activeSeason", season)
            put("seasonThemeOverride", store.seasonThemeOverride)
            put("hijriDate", PrayerCalculator.formatHijriDate(ar, store.hijriOffsetDays))
            put("obediencePoints", pts)
            put("todayObediencePoints", store.todayObediencePoints)
            put("ramadanGmPoints", effGmPts)
            put("ramadanGmEnabled", store.ramadanGmEnabled)
            put("khatmahSystemEnabled", store.khatmahSystemEnabled)
            put("showGmHero", showGm)
            put("currentLevel", curLvl)
            put("currentLevelNameAr", curLvlDef.nameAr)
            put("currentLevelNameEn", curLvlDef.nameEn)
            put("activeBadgeTitleAr", activeBadge.titleAr)
            put("activeBadgeTitleEn", activeBadge.titleEn)
            put("activeBadgeDrawable", activeBadge.drawableName)
            put("totalTasbeehCount", store.totalTasbeehCount)
            put("freeTasbeehCount", store.freeTasbeehCount)
            put("dailyTimerEnabled", store.dailyTimerEnabled)
            put("dailyPhoneLimitMinutes", store.dailyPhoneLimitMinutes)
            put("phoneSecondsUsedToday", store.phoneSecondsUsedToday)
            put("bedtimeEnabled", store.bedtimeEnabled)
            put("bedtimeStartHour", store.bedtimeStartHour)
            put("bedtimeEndHour", store.bedtimeEndHour)
            put("todayTaskPct", store.getTaskDayPct(today))
            put("weekHistory", weekHistory)
            put("nextPrayerName", nextP.first)
            put("nextPrayerMs", nextP.second)
            put("maghribMs", todayPrayers["Maghrib"]?.timeInMillis ?: 0L)
            put("todayPrayers", prayersObj)
            put("prayerStatuses", prayerStatusObj)
            put("doneMissions", doneMissions)
            put("lastMushafPage", store.lastMushafPage)
            put("mushafBookmarkPage", store.mushafBookmarkPage)
            put("mushafNightMode", store.mushafNightMode)
            put("khatmahTargetCount", store.khatmahTargetCount)
            put("khatmahTargetDays", store.khatmahTargetDays)
            put("khatmahPagesRead", store.khatmahPagesRead)
            put("khatmahTodayPagesRead", store.khatmahTodayPagesRead)
            put("isDeveloperMode", store.isDeveloperMode)
            put("webSafetyEnabled", store.webSafetyEnabled)
            put("familyCode", store.familyCode)
            put("appRulesCount", store.getAppRules().size)
            put("qiblaBearing", PrayerCalculator.calculateQiblaBearing(store.latitude, store.longitude).toDouble())
        }
    }

    private fun buildAdhkarCategoryJson(cat: Int): JSONArray {
        val arr = JSONArray()
        if (cat == 9) {
            for ((dhikr, fadl) in DuaData.propheticFreeTasbeeh) {
                arr.put(JSONObject().apply {
                    put("titleAr", dhikr)
                    put("textAr", dhikr)
                    put("fadlAr", fadl)
                    put("target", 100)
                })
            }
            return arr
        }
        if (cat == 10) {
            for (w in DuaData.fiveDuaWirds) {
                arr.put(JSONObject().apply {
                    put("id", w.id)
                    put("titleAr", w.titleAr)
                    put("titleEn", w.titleEn)
                    put("icon", w.icon)
                    put("duas", JSONArray(w.duas))
                })
            }
            return arr
        }
        val list = when (cat) {
            0 -> AdhkarData.tasbeehLibrary
            1 -> AdhkarData.morningAdhkar
            2 -> AdhkarData.eveningAdhkar
            3 -> AdhkarData.sleepAdhkar
            4 -> AdhkarData.wakingAdhkar
            5 -> AdhkarData.hisnSimpleAdhkar
            6 -> AdhkarData.postPrayerAdhkarTasbeeh
            7 -> AdhkarData.salawatWird
            else -> AdhkarData.morningAdhkar
        }
        for (item in list) {
            arr.put(JSONObject().apply {
                put("titleAr", item.titleAr)
                put("titleEn", item.titleEn)
                put("textAr", item.textAr)
                put("textEn", item.textEn)
                put("fadlAr", item.fadlAr)
                put("fadlEn", item.fadlEn)
                put("target", item.target)
            })
        }
        return arr
    }

    private fun buildRanksJson(): JSONObject {
        fun encodeLevels(levels: List<LevelDef>): JSONArray {
            val out = JSONArray()
            for (l in levels) {
                val bArr = JSONArray()
                for (b in l.badges) {
                    bArr.put(JSONObject().apply {
                        put("titleAr", b.titleAr)
                        put("titleEn", b.titleEn)
                        put("reqAr", b.reqAr)
                        put("requiredTotal", b.requiredTotal)
                        put("drawableName", b.drawableName)
                    })
                }
                out.put(JSONObject().apply {
                    put("level", l.level)
                    put("nameAr", l.nameAr)
                    put("nameEn", l.nameEn)
                    put("badges", bArr)
                })
            }
            return out
        }
        return JSONObject().apply {
            put("levels", encodeLevels(RanksManager.levels))
            put("ramadanLevels", encodeLevels(RanksManager.ramadanGrandMasterLevels))
        }
    }
}
