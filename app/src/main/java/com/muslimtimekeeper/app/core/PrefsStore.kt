package com.muslimtimekeeper.app.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AppRule(
    val packageName: String,
    val displayName: String,
    val dailyLimitMinutes: Int = 60,
    var secondsUsedToday: Int = 0,
    var reopenAttempts: Int = 0,
    var graceUsedDate: String = ""
)

data class ScheduleItem(
    val id: String,
    val title: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val doneDate: String = "",
    val days: List<Int> = emptyList(),
    val endHour: Int = -1,
    val endMinute: Int = -1,
    val statusDate: String = "",
    val statusState: String = "" // "done", "missed", or ""
)

data class FajrCallContact(
    val id: String,
    val name: String,
    val phone: String,
    val enabled: Boolean = true
)

data class DevAccount(
    val slot: Int,
    val nameAr: String,
    val nameEn: String,
    val passHash: String,
    val enabled: Boolean,
    val astrolabePin: String = "1448",
    val astrolabeGesture: String = ""
)

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("mtk_prefs", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains("pin_hash")) {
            prefs.edit().putString("pin_hash", hashPin("1234")).apply()
        }
        ensureToday()
    }

    private fun hashPin(pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest("MTK_ANDROID_2026:$pin".toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String): Boolean = hashPin(pin) == prefs.getString("pin_hash", "")
    fun updatePin(newPin: String) = prefs.edit().putString("pin_hash", hashPin(newPin)).apply()
    fun isUsingDefaultPin(): Boolean = verifyPin("1234")

    fun todayStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun ensureToday() {
        val today = todayStr()
        val prevDate = prefs.getString("usage_date", "") ?: ""
        if (prevDate != today) {
            if (prevDate.isNotEmpty()) {
                recordDayStats(prevDate, prefs.getInt("phone_seconds_used", 0), prefs.getLong("data_used_today_bytes", 0L))
            }
            prefs.edit()
                .putString("usage_date", today)
                .putInt("phone_seconds_used", 0)
                .putLong("data_used_today_bytes", 0L)
                .putBoolean("is_phone_locked_today", false)
                .putString("lock_reason", "")
                .apply()
            val rules = getAppRules().map { it.copy(secondsUsedToday = 0, reopenAttempts = 0) }
            saveAppRules(rules)
        }
    }

    fun recordDayStats(dateKey: String, screenSec: Int, dataBytes: Long) {
        try {
            val raw = prefs.getString("daily_history_json", "{}") ?: "{}"
            val obj = JSONObject(raw)
            val entry = JSONObject().apply {
                put("sec", screenSec)
                put("bytes", dataBytes)
            }
            obj.put(dateKey, entry)
            // Keep last 21 days to keep prefs lightweight
            val keys = mutableListOf<String>()
            val it = obj.keys()
            while (it.hasNext()) keys.add(it.next())
            keys.sort()
            while (keys.size > 21) {
                obj.remove(keys.removeAt(0))
            }
            prefs.edit().putString("daily_history_json", obj.toString()).apply()
        } catch (_: Exception) { }
    }

    fun getDailyHistoryMap(): Map<String, Pair<Int, Long>> {
        val map = mutableMapOf<String, Pair<Int, Long>>()
        try {
            val raw = prefs.getString("daily_history_json", "{}") ?: "{}"
            val obj = JSONObject(raw)
            val it = obj.keys()
            while (it.hasNext()) {
                val k = it.next()
                val e = obj.optJSONObject(k) ?: continue
                map[k] = Pair(e.optInt("sec", 0), e.optLong("bytes", 0L))
            }
        } catch (_: Exception) { }
        // Always include live today stats
        map[todayStr()] = Pair(phoneSecondsUsedToday, dataUsedTodayBytes)
        return map
    }

    var userName: String
        get() = prefs.getString("user_name", "") ?: ""
        set(v) = prefs.edit().putString("user_name", v).apply()

    var isDarkMode: Boolean
        get() = prefs.getBoolean("is_dark_mode", true)
        set(v) = prefs.edit().putBoolean("is_dark_mode", v).apply()

    var appLanguage: String
        get() = prefs.getString("app_language", if (prefs.getBoolean("is_arabic", true)) "ar" else "en") ?: "ar"
        set(v) = prefs.edit().putString("app_language", v).putBoolean("is_arabic", v == "ar").apply()

    val lang: String get() = appLanguage

    var languageChosen: Boolean
        get() = prefs.getBoolean("language_chosen", false)
        set(v) = prefs.edit().putBoolean("language_chosen", v).apply()

    var autoLocationEnabled: Boolean
        get() = prefs.getBoolean("auto_location_enabled", true)
        set(v) = prefs.edit().putBoolean("auto_location_enabled", v).apply()

    var isArabic: Boolean
        get() = appLanguage == "ar"
        set(v) { appLanguage = if (v) "ar" else "en" }

    var dailyTimerEnabled: Boolean
        get() = prefs.getBoolean("daily_timer_enabled", true)
        set(v) = prefs.edit().putBoolean("daily_timer_enabled", v).apply()

    fun getTodayTasbeehCount(): Int {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        return if (prefs.getString("today_tasbeeh_date", "") == today) prefs.getInt("today_tasbeeh_count", 0) else 0
    }

    fun incrementTodayTasbeehCount(): Int {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val next = getTodayTasbeehCount() + 1
        prefs.edit().putString("today_tasbeeh_date", today).putInt("today_tasbeeh_count", next).apply()
        return next
    }

    // --- Astrolabe Developer Security ---
    var devAstrolabePin: String
        get() = prefs.getString("dev_astrolabe_pin", "1448") ?: "1448"
        set(v) = prefs.edit().putString("dev_astrolabe_pin", v.filter { it.isDigit() }.take(4).ifBlank { "1448" }).apply()

    var devAstrolabeGesture: String
        get() = prefs.getString("dev_astrolabe_gesture", "") ?: ""
        set(v) = prefs.edit().putString("dev_astrolabe_gesture", v.trim()).apply()

    // --- Adhkar & Free Tasbeeh State Persistence (survives Dark/Light theme switch!) ---
    var activeAdhkarSectionId: Int
        get() = prefs.getInt("active_adhkar_section_id", -2) // -2 = Hub, -1 = Free Tasbeeh, 0..6 = Section
        set(v) = prefs.edit().putInt("active_adhkar_section_id", v).apply()

    fun getAdhkarSectionIndex(sectionId: Int): Int {
        val d = todayDateKey()
        if (prefs.getString("adhkar_state_date", "") != d) return 0
        return prefs.getInt("adhkar_sec_idx_$sectionId", 0).coerceAtLeast(0)
    }

    fun setAdhkarSectionIndex(sectionId: Int, idx: Int) {
        prefs.edit()
            .putString("adhkar_state_date", todayDateKey())
            .putInt("adhkar_sec_idx_$sectionId", idx.coerceAtLeast(0))
            .apply()
    }

    fun getAdhkarItemCount(sectionId: Int, itemIdx: Int): Int {
        val d = todayDateKey()
        if (prefs.getString("adhkar_state_date", "") != d) return 0
        return prefs.getInt("adhkar_cnt_${sectionId}_$itemIdx", 0).coerceAtLeast(0)
    }

    fun setAdhkarItemCount(sectionId: Int, itemIdx: Int, count: Int) {
        prefs.edit()
            .putString("adhkar_state_date", todayDateKey())
            .putInt("adhkar_cnt_${sectionId}_$itemIdx", count.coerceAtLeast(0))
            .apply()
    }

    var freeTasbeehSavedCount: Int
        get() {
            val d = todayDateKey()
            return if (prefs.getString("free_tasbeeh_date", "") == d) prefs.getInt("free_tasbeeh_cnt", 0) else 0
        }
        set(v) = prefs.edit().putString("free_tasbeeh_date", todayDateKey()).putInt("free_tasbeeh_cnt", v.coerceAtLeast(0)).apply()

    var freeTasbeehPhraseIdx: Int
        get() = prefs.getInt("free_tasbeeh_phrase_idx", 0).coerceAtLeast(0)
        set(v) = prefs.edit().putInt("free_tasbeeh_phrase_idx", v.coerceAtLeast(0)).apply()

    var freeTasbeehTargetMode: Int
        get() = prefs.getInt("free_tasbeeh_target_mode", 33)
        set(v) = prefs.edit().putInt("free_tasbeeh_target_mode", v).apply()

    var totalTasbeehCount: Int
        get() = prefs.getInt("total_tasbeeh_count", 0)
        set(v) = prefs.edit().putInt("total_tasbeeh_count", v).apply()

    var selectedBeadTheme: Int
        get() = prefs.getInt("selected_bead_theme", 0)
        set(v) = prefs.edit().putInt("selected_bead_theme", v).apply()

    var selectedTasbeehIndex: Int
        get() = prefs.getInt("selected_tasbeeh_idx", 0)
        set(v) = prefs.edit().putInt("selected_tasbeeh_idx", v).apply()

    var dailyPhoneLimitMinutes: Int
        get() = prefs.getInt("daily_phone_limit_min", 180)
        set(v) = prefs.edit().putInt("daily_phone_limit_min", v).apply()

    var maxReopenAttempts: Int
        get() = prefs.getInt("max_reopen_attempts", 2)
        set(v) = prefs.edit().putInt("max_reopen_attempts", v).apply()

    var phoneSecondsUsedToday: Int
        get() { ensureToday(); return prefs.getInt("phone_seconds_used", 0) }
        set(v) = prefs.edit().putInt("phone_seconds_used", v).apply()

    var dataUsedTodayBytes: Long
        get() { ensureToday(); return prefs.getLong("data_used_today_bytes", 0L) }
        set(v) = prefs.edit().putLong("data_used_today_bytes", v).apply()

    var isPhoneLockedToday: Boolean
        get() { ensureToday(); return prefs.getBoolean("is_phone_locked_today", false) }
        set(v) = prefs.edit().putBoolean("is_phone_locked_today", v).apply()

    var lockReason: String
        get() = prefs.getString("lock_reason", "") ?: ""
        set(v) = prefs.edit().putString("lock_reason", v).apply()

    var prayerLockEnabled: Boolean
        get() = prefs.getBoolean("prayer_lock_enabled", true)
        set(v) = prefs.edit().putBoolean("prayer_lock_enabled", v).apply()

    var seasonThemeOverride: String
        get() = prefs.getString("season_theme_override", "AUTO") ?: "AUTO"
        set(v) { prefs.edit().putString("season_theme_override", v).commit() }

    var hijriOffsetDays: Int
        get() = prefs.getInt("hijri_offset_days", 0)
        set(v) = prefs.edit().putInt("hijri_offset_days", v.coerceIn(-2, 2)).apply()

    var iqamaAudioEnabled: Boolean
        get() = prefs.getBoolean("iqama_audio_enabled", true)
        set(v) = prefs.edit().putBoolean("iqama_audio_enabled", v).apply()

    var iqamaDelayMinutes: Int
        get() = prefs.getInt("iqama_delay_minutes", 15)
        set(v) = prefs.edit().putInt("iqama_delay_minutes", v.coerceIn(5, 30)).apply()

    var adhanAudioEnabled: Boolean
        get() = prefs.getBoolean("adhan_audio_enabled", true)
        set(v) = prefs.edit().putBoolean("adhan_audio_enabled", v).apply()

    var mosqueAutoSilentEnabled: Boolean
        get() = prefs.getBoolean("mosque_auto_silent", true)
        set(v) = prefs.edit().putBoolean("mosque_auto_silent", v).apply()

    var savedRingerMode: Int
        get() = prefs.getInt("saved_ringer_mode", -1)
        set(v) = prefs.edit().putInt("saved_ringer_mode", v).apply()

    var postPrayerAdhkarEnabled: Boolean
        get() = prefs.getBoolean("post_prayer_adhkar_enabled", true)
        set(v) = prefs.edit().putBoolean("post_prayer_adhkar_enabled", v).apply()

    var pendingAdhkarPrayerKey: String
        get() = prefs.getString("pending_adhkar_prayer_key", "") ?: ""
        set(v) = prefs.edit().putString("pending_adhkar_prayer_key", v).apply()

    var lastAdhkarCompletedKey: String
        get() = prefs.getString("last_adhkar_completed_key", "") ?: ""
        set(v) = prefs.edit().putString("last_adhkar_completed_key", v).apply()

    var bedtimeEnabled: Boolean
        get() = prefs.getBoolean("bedtime_enabled", false)
        set(v) = prefs.edit().putBoolean("bedtime_enabled", v).apply()

    var bedtimeStartMinute: Int
        get() = prefs.getInt("bedtime_start_min", 0)
        set(v) = prefs.edit().putInt("bedtime_start_min", v).apply()

    var sleepAdhkarReminderEnabled: Boolean
        get() = prefs.getBoolean("sleep_adhkar_rem_enabled", true)
        set(v) = prefs.edit().putBoolean("sleep_adhkar_rem_enabled", v).apply()

    var scheduleReminderMinutes: Int
        get() = prefs.getInt("schedule_reminder_minutes", 5)
        set(v) = prefs.edit().putInt("schedule_reminder_minutes", v.coerceIn(5, 60)).apply()

    var lastMushafPage: Int
        get() = prefs.getInt("last_mushaf_page", 1)
        set(v) = prefs.edit().putInt("last_mushaf_page", v.coerceIn(1, 604)).apply()

    var mushafNightMode: Boolean
        get() = prefs.getBoolean("mushaf_night_mode", false)
        set(v) = prefs.edit().putBoolean("mushaf_night_mode", v).apply()

    fun getScheduleItems(): MutableList<ScheduleItem> {
        val raw = prefs.getString("daily_schedule_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<ScheduleItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val daysArr = o.optJSONArray("days")
            val daysList = mutableListOf<Int>()
            if (daysArr != null) {
                for (dIdx in 0 until daysArr.length()) {
                    daysList.add(daysArr.optInt(dIdx))
                }
            }
            list.add(
                ScheduleItem(
                    id = o.optString("id", "${i}"),
                    title = o.optString("title", ""),
                    hour = o.optInt("h", 16),
                    minute = o.optInt("m", 0),
                    enabled = o.optBoolean("en", true),
                    doneDate = o.optString("done", ""),
                    days = daysList,
                    endHour = o.optInt("eh", -1),
                    endMinute = o.optInt("em", -1),
                    statusDate = o.optString("sdate", o.optString("done", "")),
                    statusState = o.optString("sstate", if (o.optString("done", "").isNotEmpty()) "done" else "")
                )
            )
        }
        return list.sortedBy { it.hour * 60 + it.minute }.toMutableList()
    }

    fun saveScheduleItems(items: List<ScheduleItem>) {
        val arr = JSONArray()
        for (it in items) {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("h", it.hour)
                put("m", it.minute)
                put("en", it.enabled)
                put("done", it.doneDate)
                put("days", JSONArray().apply { it.days.forEach { d -> put(d) } })
                put("eh", it.endHour)
                put("em", it.endMinute)
                put("sdate", it.statusDate)
                put("sstate", it.statusState)
            })
        }
        prefs.edit().putString("daily_schedule_json", arr.toString()).commit()
    }

    var bedtimeStartHour: Int
        get() = prefs.getInt("bedtime_start_hour", 23)
        set(v) = prefs.edit().putInt("bedtime_start_hour", v).apply()

    var bedtimeEndHour: Int
        get() = prefs.getInt("bedtime_end_hour", 6)
        set(v) = prefs.edit().putInt("bedtime_end_hour", v).apply()

    var prayerDurationMinutes: Int
        get() = prefs.getInt("prayer_duration_min", 30)
        set(v) = prefs.edit().putInt("prayer_duration_min", v).apply()

    var cityName: String
        get() = prefs.getString("city_name", "Zagazig (Al-Sharqia)") ?: "Zagazig (Al-Sharqia)"
        set(v) = prefs.edit().putString("city_name", v).apply()

    var latitude: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("lat", java.lang.Double.doubleToRawLongBits(30.5877)))
        set(v) = prefs.edit().putLong("lat", java.lang.Double.doubleToRawLongBits(v)).apply()

    var longitude: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("lon", java.lang.Double.doubleToRawLongBits(31.5020)))
        set(v) = prefs.edit().putLong("lon", java.lang.Double.doubleToRawLongBits(v)).apply()

    var timezoneOffset: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("tz", java.lang.Double.doubleToRawLongBits(2.0)))
        set(v) = prefs.edit().putLong("tz", java.lang.Double.doubleToRawLongBits(v)).apply()

    var dismissedUpdateTag: String
        get() = prefs.getString("dismissed_update_tag", "") ?: ""
        set(v) = prefs.edit().putString("dismissed_update_tag", v.trim()).apply()

    var updateRepo: String
        get() {
            val saved = (prefs.getString("update_repo", UpdateManager.DEFAULT_REPO) ?: "").trim()
            if (saved.isBlank() || saved.equals("Anas-crack/Muslim-keep-time", ignoreCase = true)) {
                prefs.edit().putString("update_repo", UpdateManager.DEFAULT_REPO).apply()
                return UpdateManager.DEFAULT_REPO
            }
            return saved
        }
        set(v) = prefs.edit().putString("update_repo", v.trim().ifBlank { UpdateManager.DEFAULT_REPO }).apply()

    var dataLimitEnabled: Boolean
        get() = prefs.getBoolean("data_limit_enabled", false)
        set(v) = prefs.edit().putBoolean("data_limit_enabled", v).apply()

    var dataLimitMb: Int
        get() = prefs.getInt("data_limit_mb", 2048) // Default 2 GB
        set(v) = prefs.edit().putInt("data_limit_mb", v).apply()

    var dataUsedBytes: Long
        get() = prefs.getLong("data_used_bytes", 0L)
        set(v) = prefs.edit().putLong("data_used_bytes", v).apply()

    var lastTrafficSnapshot: Long
        get() = prefs.getLong("last_traffic_snapshot", -1L)
        set(v) = prefs.edit().putLong("last_traffic_snapshot", v).apply()

    var isInternetBlockedByQuota: Boolean
        get() = prefs.getBoolean("internet_blocked_quota", false)
        set(v) = prefs.edit().putBoolean("internet_blocked_quota", v).apply()

    var webSafetyEnabled: Boolean
        get() = prefs.getBoolean("web_safety_enabled", false)
        set(v) = prefs.edit().putBoolean("web_safety_enabled", v).apply()

    fun getAppRules(): MutableList<AppRule> {
        val raw = prefs.getString("app_rules_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<AppRule>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                AppRule(
                    packageName = o.getString("pkg"),
                    displayName = o.getString("name"),
                    dailyLimitMinutes = o.optInt("limit", 60),
                    secondsUsedToday = o.optInt("used", 0),
                    reopenAttempts = o.optInt("viol", 0)
                )
            )
        }
        return list
    }

    fun saveAppRules(rules: List<AppRule>) {
        val arr = JSONArray()
        for (r in rules) {
            arr.put(JSONObject().apply {
                put("pkg", r.packageName)
                put("name", r.displayName)
                put("limit", r.dailyLimitMinutes)
                put("used", r.secondsUsedToday)
                put("viol", r.reopenAttempts)
            })
        }
        prefs.edit().putString("app_rules_json", arr.toString()).apply()
    }

    fun resetAllToday() {
        prefs.edit()
            .putInt("phone_seconds_used", 0)
            .putBoolean("is_phone_locked_today", false)
            .putString("lock_reason", "")
            .putString("pending_adhkar_prayer_key", "")
            .apply()
        saveAppRules(getAppRules().map { it.copy(secondsUsedToday = 0, reopenAttempts = 0) })
    }

    fun getPrayerTaskStatus(dateOrDayKey: String, prayerKey: String): String {
        return prefs.getString("prayer_task_${dateOrDayKey}_$prayerKey", "") ?: ""
    }

    fun setPrayerTaskStatus(dateOrDayKey: String, prayerKey: String, status: String) {
        prefs.edit().putString("prayer_task_${dateOrDayKey}_$prayerKey", status).apply()
    }

    fun recordTaskDayPct(dateStr: String, pct: Int) {
        prefs.edit().putInt("task_pct_$dateStr", pct.coerceIn(0, 100)).apply()
    }

    fun getTaskDayPct(dateStr: String): Int {
        return prefs.getInt("task_pct_$dateStr", 0).coerceIn(0, 100)
    }

    var dailyResetMillis: Long
        get() = prefs.getLong("daily_reset_ms", 0L)
        set(v) = prefs.edit().putLong("daily_reset_ms", v).apply()

    var weeklyResetMillis: Long
        get() = prefs.getLong("weekly_reset_ms", 0L)
        set(v) = prefs.edit().putLong("weekly_reset_ms", v).apply()

    private fun currentIsoWeek(): String {
        val c = Calendar.getInstance()
        return "${c.get(Calendar.YEAR)}-W${c.get(Calendar.WEEK_OF_YEAR)}"
    }

    fun ensureCurrentWeek() {
        val wk = currentIsoWeek()
        val saved = prefs.getString("last_iso_week", "") ?: ""
        if (saved != wk) {
            val startOfWeekMs = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            prefs.edit()
                .putString("last_iso_week", wk)
                .putString("daily_history_json", "{}")
                .putLong("weekly_reset_ms", startOfWeekMs)
                .apply()
        }
    }

    fun resetTodayUsageOnly() {
        val now = System.currentTimeMillis()
        phoneSecondsUsedToday = 0
        dataUsedTodayBytes = 0L
        isPhoneLockedToday = false
        lockReason = ""
        dailyResetMillis = now
        val rules = getAppRules()
        for (r in rules) { r.secondsUsedToday = 0; r.reopenAttempts = 0; r.graceUsedDate = "" }
        saveAppRules(rules)
    }

    fun resetWeeklyUsage() {
        val now = System.currentTimeMillis()
        prefs.edit()
            .putString("daily_history_json", "{}")
            .putString("last_iso_week", currentIsoWeek())
            .putLong("weekly_reset_ms", now)
            .apply()
        resetTodayUsageOnly()
    }

    fun canUseFiveMinGrace(pkg: String): Boolean {
        if (pkg.isBlank()) return false
        val rule = getAppRules().firstOrNull { it.packageName.equals(pkg, ignoreCase = true) } ?: return false
        return rule.graceUsedDate != todayStr()
    }

    fun grantFiveMinGrace(pkg: String): Boolean {
        if (pkg.isBlank()) return false
        val rules = getAppRules()
        val rule = rules.firstOrNull { it.packageName.equals(pkg, ignoreCase = true) } ?: return false
        if (rule.graceUsedDate == todayStr()) return false
        rule.graceUsedDate = todayStr()
        // Give 5 full extra minutes (300s) before blocking again
        val limitSec = rule.dailyLimitMinutes * 60
        rule.secondsUsedToday = maxOf(0, limitSec - 300)
        rule.reopenAttempts = 0
        saveAppRules(rules)
        return true
    }

    var prayerBanUntilMs: Long
        get() = prefs.getLong("prayer_ban_until_ms", 0L)
        set(v) = prefs.edit().putLong("prayer_ban_until_ms", v).apply()

    var scheduleWarnedDate: String
        get() = prefs.getString("schedule_warned_date", "") ?: ""
        set(v) = prefs.edit().putString("schedule_warned_date", v).apply()

    var userAvatarPath: String
        get() = prefs.getString("user_avatar_path", "") ?: ""
        set(v) = prefs.edit().putString("user_avatar_path", v).apply()

    var lastAdhanPlayedKey: String
        get() = prefs.getString("last_adhan_played_key", "") ?: ""
        set(v) = prefs.edit().putString("last_adhan_played_key", v).apply()

    var lastIqamaPlayedKey: String
        get() = prefs.getString("last_iqama_played_key", "") ?: ""
        set(v) = prefs.edit().putString("last_iqama_played_key", v).apply()

    var userAge: Int
        get() = prefs.getInt("user_age", 0)
        set(v) {
            prefs.edit().putInt("user_age", v).apply()
            if (v > 20 && examModeActive) {
                examModeActive = false
            }
        }

    var userRole: String
        get() = prefs.getString("user_role", "") ?: ""
        set(v) = prefs.edit().putString("user_role", v).apply()

    val isParentRole: Boolean
        get() = userRole == "parent" || userAge >= 16

    fun exportToMtkJson(): String {
        val root = org.json.JSONObject()
        root.put("format", "MTK_BACKUP_V1")
        root.put("exported_at", System.currentTimeMillis())
        val data = org.json.JSONObject()
        for ((k, v) in prefs.all) {
            if (v == null) continue
            val entry = org.json.JSONObject()
            when (v) {
                is Boolean -> { entry.put("t", "b"); entry.put("v", v) }
                is Int -> { entry.put("t", "i"); entry.put("v", v) }
                is Long -> { entry.put("t", "l"); entry.put("v", v) }
                is Float -> { entry.put("t", "f"); entry.put("v", v.toDouble()) }
                is String -> { entry.put("t", "s"); entry.put("v", v) }
                else -> continue
            }
            data.put(k, entry)
        }
        root.put("prefs", data)
        return root.toString(2)
    }

    fun importFromMtkJson(raw: String): Boolean {
        return try {
            val root = org.json.JSONObject(raw)
            if (root.optString("format") != "MTK_BACKUP_V1") return false
            val data = root.optJSONObject("prefs") ?: return false
            val ed = prefs.edit()
            val keys = data.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val entry = data.optJSONObject(k) ?: continue
                when (entry.optString("t")) {
                    "b" -> ed.putBoolean(k, entry.optBoolean("v"))
                    "i" -> ed.putInt(k, entry.optInt("v"))
                    "l" -> ed.putLong(k, entry.optLong("v"))
                    "f" -> ed.putFloat(k, entry.optDouble("v").toFloat())
                    "s" -> ed.putString(k, entry.optString("v"))
                }
            }
            ed.apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    var googleEmail: String
        get() = prefs.getString("google_email", "") ?: ""
        set(v) = prefs.edit().putString("google_email", v).apply()

    var familyCode: String
        get() = prefs.getString("family_code", "") ?: ""
        set(v) = prefs.edit().putString("family_code", v).apply()

    val deviceChildId: String
        get() {
            var id = prefs.getString("device_child_id", "") ?: ""
            if (id.isEmpty()) {
                id = "child_" + java.util.UUID.randomUUID().toString().take(8)
                prefs.edit().putString("device_child_id", id).apply()
            }
            return id
        }

    var lastRemoteCmdTs: Long
        get() = prefs.getLong("last_remote_cmd_ts", 0L)
        set(v) = prefs.edit().putLong("last_remote_cmd_ts", v).apply()

    // --- Obedience Points (نقاط طاعتك) & Onboarding / Privacy Terms ---
    var obediencePoints: Int
        get() = prefs.getInt("obedience_points_total", 0)
        set(v) = prefs.edit().putInt("obedience_points_total", v.coerceAtLeast(0)).apply()

    var todayObediencePoints: Int
        get() {
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            val savedDay = prefs.getString("obedience_points_day", "") ?: ""
            return if (savedDay == today) prefs.getInt("obedience_points_today", 0) else 0
        }
        set(v) {
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            prefs.edit()
                .putString("obedience_points_day", today)
                .putInt("obedience_points_today", v.coerceAtLeast(0))
                .apply()
        }

    fun addObediencePoints(delta: Int): Int {
        if (delta <= 0) return obediencePoints
        val next = obediencePoints + delta
        obediencePoints = next
        todayObediencePoints = todayObediencePoints + delta
        return next
    }

    var termsAccepted: Boolean
        get() = prefs.getBoolean("terms_privacy_accepted", false)
        set(v) = prefs.edit().putBoolean("terms_privacy_accepted", v).apply()

    var onboardingDemoDone: Boolean
        get() = prefs.getBoolean("onboarding_demo_done", false)
        set(v) = prefs.edit().putBoolean("onboarding_demo_done", v).apply()


    fun todayDateKey(): String {
        return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }

    fun isDailyMissionDone(missionKey: String): Boolean {
        return prefs.getBoolean("daily_mission_${todayDateKey()}_$missionKey", false)
    }

    /**
     * Marks a daily mission done for today. Returns true ONLY on the first completion today (awards +5 pts once).
     */
    fun completeDailyMissionOnce(missionKey: String, pts: Int = 5): Boolean {
        val k = "daily_mission_${todayDateKey()}_$missionKey"
        if (prefs.getBoolean(k, false)) return false
        prefs.edit().putBoolean(k, true).apply()
        addObediencePoints(pts)
        return true
    }

    fun getFreeTasbeehCount(dhikrIndex: Int): Int = prefs.getInt("free_tasbeeh_item_$dhikrIndex", 0)
    fun setFreeTasbeehCount(dhikrIndex: Int, count: Int) = prefs.edit().putInt("free_tasbeeh_item_$dhikrIndex", count.coerceAtLeast(0)).apply()

    var freeTasbeehCount: Int
        get() = prefs.getInt("free_tasbeeh_count", 0)
        set(v) = prefs.edit().putInt("free_tasbeeh_count", v.coerceAtLeast(0)).apply()


    // 0 = Bead Tasbeeh (سبحة خرز), 1 = Circular Segmented Counter (عداد دائري مقسم)
    var tasbeehStyleMode: Int
        get() = prefs.getInt("tasbeeh_style_mode", 0)
        set(v) = prefs.edit().putInt("tasbeeh_style_mode", v.coerceIn(0, 1)).apply()

    // Secret Developer Mode (unlocked via 7 taps on version + dev PIN)
    var devPassHash: String
        get() = (prefs.getString("dev_pass_hash", "d71627e3f249f1b5d9006f8db22da9fc1a11f4d264e7bebac31b40ca38d902a6") ?: "").ifBlank { "d71627e3f249f1b5d9006f8db22da9fc1a11f4d264e7bebac31b40ca38d902a6" }
        set(v) = prefs.edit().putString("dev_pass_hash", v).apply()

    var isDeveloperMode: Boolean
        get() = prefs.getBoolean("secret_developer_mode_enabled", false)
        set(v) = prefs.edit().putBoolean("secret_developer_mode_enabled", v).apply()

    var activeDeveloperSlot: Int
        get() = prefs.getInt("active_dev_slot", 1).coerceIn(1, 3)
        set(v) = prefs.edit().putInt("active_dev_slot", v.coerceIn(1, 3)).apply()

    fun sha256DevPass(raw: String): String {
        val cleaned = raw.trim().lowercase(java.util.Locale.US)
        return java.security.MessageDigest.getInstance("SHA-256")
            .digest(cleaned.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun getDevAstrolabePin(slot: Int): String {
        if (slot == 1) return devAstrolabePin.ifBlank { "1448" }
        val s = slot.coerceIn(2, 3)
        return prefs.getString("dev_${s}_astrolabe_pin", "") ?: ""
    }

    fun setDevAstrolabePin(slot: Int, pin: String) {
        val clean = pin.filter { it.isDigit() }.take(4)
        if (slot == 1) {
            devAstrolabePin = clean.ifBlank { "1448" }
            return
        }
        val s = slot.coerceIn(2, 3)
        prefs.edit().putString("dev_${s}_astrolabe_pin", clean).apply()
    }

    fun getDevAstrolabeGesture(slot: Int): String {
        if (slot == 1) return devAstrolabeGesture.trim()
        val s = slot.coerceIn(2, 3)
        return (prefs.getString("dev_${s}_astrolabe_gesture", "") ?: "").trim()
    }

    fun setDevAstrolabeGesture(slot: Int, pattern: String) {
        val clean = pattern.trim()
        if (slot == 1) {
            devAstrolabeGesture = clean
            return
        }
        val s = slot.coerceIn(2, 3)
        prefs.edit().putString("dev_${s}_astrolabe_gesture", clean).apply()
    }

    fun getDevAccount(slot: Int): DevAccount {
        if (slot == 1) {
            val nAr = (prefs.getString("dev_1_name_ar", "أنس محمد") ?: "أنس محمد").ifBlank { "أنس محمد" }
            val nEn = (prefs.getString("dev_1_name_en", "Anas Mohamed") ?: "Anas Mohamed").ifBlank { "Anas Mohamed" }
            return DevAccount(
                slot = 1,
                nameAr = nAr,
                nameEn = nEn,
                passHash = devPassHash,
                enabled = true,
                astrolabePin = getDevAstrolabePin(1),
                astrolabeGesture = getDevAstrolabeGesture(1)
            )
        }
        val s = slot.coerceIn(2, 3)
        val enabled = prefs.getBoolean("dev_${s}_enabled", false)
        val nAr = prefs.getString("dev_${s}_name_ar", "") ?: ""
        val nEn = prefs.getString("dev_${s}_name_en", "") ?: ""
        val pHash = prefs.getString("dev_${s}_pass_hash", "") ?: ""
        val pin = getDevAstrolabePin(s)
        val gest = getDevAstrolabeGesture(s)
        val active = enabled && (pin.length == 4 || gest.isNotBlank() || pHash.isNotBlank()) && (nAr.isNotBlank() || nEn.isNotBlank())
        return DevAccount(s, nAr, nEn, pHash, active, pin, gest)
    }

    fun savePrimaryDevName(nameAr: String, nameEn: String) {
        prefs.edit()
            .putString("dev_1_name_ar", nameAr.trim().ifBlank { "أنس محمد" })
            .putString("dev_1_name_en", nameEn.trim().ifBlank { "Anas Mohamed" })
            .apply()
    }

    fun saveBackupDevAccount(
        slot: Int,
        nameAr: String,
        nameEn: String,
        passHash: String,
        enabled: Boolean = true,
        astrolabePin: String? = null,
        astrolabeGesture: String? = null
    ) {
        if (slot !in 2..3) return
        val ed = prefs.edit()
            .putBoolean("dev_${slot}_enabled", enabled)
            .putString("dev_${slot}_name_ar", nameAr.trim())
            .putString("dev_${slot}_name_en", nameEn.trim())
            .putString("dev_${slot}_pass_hash", passHash.trim())
        if (astrolabePin != null) {
            ed.putString("dev_${slot}_astrolabe_pin", astrolabePin.filter { it.isDigit() }.take(4))
        }
        if (astrolabeGesture != null) {
            ed.putString("dev_${slot}_astrolabe_gesture", astrolabeGesture.trim())
        }
        ed.apply()
    }

    fun clearBackupDevAccount(slot: Int) {
        if (slot !in 2..3) return
        prefs.edit()
            .putBoolean("dev_${slot}_enabled", false)
            .remove("dev_${slot}_name_ar")
            .remove("dev_${slot}_name_en")
            .remove("dev_${slot}_pass_hash")
            .remove("dev_${slot}_astrolabe_pin")
            .remove("dev_${slot}_astrolabe_gesture")
            .apply()
    }


    // --- Mushaf Bookmark (العلامة في المصحف) ---
    var mushafBookmarkPage: Int
        get() = prefs.getInt("mushaf_bookmark_page", 0)
        set(v) = prefs.edit().putInt("mushaf_bookmark_page", v.coerceIn(0, 604)).apply()

    // --- Developer-Controlled Khatmah System (نظام الختمات لموسم رمضان) ---
    var khatmahSystemEnabled: Boolean
        get() = prefs.getBoolean("khatmah_system_enabled", true)
        set(v) { prefs.edit().putBoolean("khatmah_system_enabled", v).commit() }

    var khatmahActive: Boolean
        get() = prefs.getBoolean("khatmah_active", false)
        set(v) = prefs.edit().putBoolean("khatmah_active", v).apply()

    var khatmahTargetCount: Int
        get() = prefs.getInt("khatmah_target_count", 1)
        set(v) = prefs.edit().putInt("khatmah_target_count", v.coerceIn(1, 20)).apply()

    var khatmahTargetDays: Int
        get() = prefs.getInt("khatmah_target_days", 30)
        set(v) = prefs.edit().putInt("khatmah_target_days", v.coerceIn(1, 365)).apply()

    var khatmahPagesRead: Int
        get() = prefs.getInt("khatmah_pages_read", 0)
        set(v) = prefs.edit().putInt("khatmah_pages_read", v.coerceAtLeast(0)).apply()

    var khatmahStartDayMs: Long
        get() = prefs.getLong("khatmah_start_day_ms", 0L)
        set(v) = prefs.edit().putLong("khatmah_start_day_ms", v).apply()


    // --- Automatic Khatmah Per-Page Tracker (يحسب الصفحات المقروءة تلقائياً بدون تكرار) ---
    var khatmahTodayPagesRead: Int
        get() {
            val today = todayDateKey()
            val saved = prefs.getString("khatmah_today_day", "") ?: ""
            return if (saved == today) prefs.getInt("khatmah_today_pages", 0) else 0
        }
        set(v) {
            prefs.edit()
                .putString("khatmah_today_day", todayDateKey())
                .putInt("khatmah_today_pages", v.coerceAtLeast(0))
                .apply()
        }

    /**
     * Automatically records a unique Mushaf page read today when a Khatmah plan is active.
     * Returns true if this was a newly counted page today.
     */
    fun recordKhatmahPageRead(page: Int): Boolean {
        if (!khatmahActive || page !in 1..604) return false
        val today = todayDateKey()
        val setKey = "khatmah_seen_pages_$today"
        val existing = prefs.getStringSet(setKey, emptySet())?.toMutableSet() ?: mutableSetOf()
        val pStr = page.toString()
        if (existing.contains(pStr)) return false
        existing.add(pStr)
        val totalTarget = khatmahTargetCount * 604
        prefs.edit().putStringSet(setKey, existing).apply()
        khatmahTodayPagesRead = existing.size
        khatmahPagesRead = (khatmahPagesRead + 1).coerceAtMost(totalTarget)
        return true
    }

    // --- Ramadan Grand Master Legendary Points (5 Levels x 2000 pts = 10,000 pts across 30 days) ---
    var ramadanGmPoints: Int
        get() = prefs.getInt("ramadan_gm_points", 0)
        set(v) = prefs.edit().putInt("ramadan_gm_points", v.coerceAtLeast(0)).apply()

    fun addRamadanGmPoints(delta: Int): Int {
        if (delta <= 0) return ramadanGmPoints
        val next = (ramadanGmPoints + delta).coerceAtMost(10000)
        ramadanGmPoints = next
        return next
    }


    // Developer toggle for Ramadan Grand Master Levels
    var ramadanGmEnabled: Boolean
        get() = prefs.getBoolean("ramadan_gm_enabled", false)
        set(v) { prefs.edit().putBoolean("ramadan_gm_enabled", v).commit() }


    // --- Exam Mode & Study Hub (وضع الامتحان والمذاكرة) ---
    // Global Developer visibility switch (synced via Firebase): controls whether Exam Mode is shown/hidden for all users
    var examFeatureEnabled: Boolean
        get() = prefs.getBoolean("exam_feature_enabled", true)
        set(v) { prefs.edit().putBoolean("exam_feature_enabled", v).commit() }

    var examSetupDone: Boolean
        get() = prefs.getBoolean("exam_setup_done", false)
        set(v) = prefs.edit().putBoolean("exam_setup_done", v).apply()

    var examModeActive: Boolean
        get() = prefs.getBoolean("exam_mode_active", false)
        set(v) = prefs.edit().putBoolean("exam_mode_active", v).apply()

    var examGrade: String
        get() = prefs.getString("exam_grade", "") ?: ""
        set(v) = prefs.edit().putString("exam_grade", v.trim()).apply()

    // Education Track in Exam Mode: "GENERAL" (التعليم العام) vs "AZHAR" (التعليم الأزهري)
    var examEducationTrack: String
        get() = prefs.getString("exam_education_track", "GENERAL") ?: "GENERAL"
        set(v) = prefs.edit().putString("exam_education_track", if (v.uppercase(Locale.US) == "AZHAR") "AZHAR" else "GENERAL").apply()

    // Smart Auto-Study Schedule settings
    var smartStudyAutoEnabled: Boolean
        get() = prefs.getBoolean("smart_study_auto_enabled", true)
        set(v) = prefs.edit().putBoolean("smart_study_auto_enabled", v).apply()

    var smartStudyExamBoost: Boolean
        get() = prefs.getBoolean("smart_study_exam_boost", false)
        set(v) = prefs.edit().putBoolean("smart_study_exam_boost", v).apply()

    // "NIGHT_BEFORE" (مذاكرة مواد الغد ليلاً) or "SAME_DAY" (مراجعة دروس اليوم ليلاً)
    var smartStudyTimingMode: String
        get() = prefs.getString("smart_study_timing_mode", "NIGHT_BEFORE") ?: "NIGHT_BEFORE"
        set(v) = prefs.edit().putString("smart_study_timing_mode", if (v == "SAME_DAY") "SAME_DAY" else "NIGHT_BEFORE").apply()

    var examStartMs: Long
        get() = prefs.getLong("exam_start_ms", 0L)
        set(v) = prefs.edit().putLong("exam_start_ms", v).apply()

    var examDaysCount: Int
        get() = prefs.getInt("exam_days_count", 5).coerceIn(1, 30)
        set(v) = prefs.edit().putInt("exam_days_count", v.coerceIn(1, 30)).apply()

    var examEndMs: Long
        get() = prefs.getLong("exam_end_ms", 0L)
        set(v) = prefs.edit().putLong("exam_end_ms", v).apply()

    var examScheduleJson: String
        get() = prefs.getString("exam_schedule_json", "[]") ?: "[]"
        set(v) = prefs.edit().putString("exam_schedule_json", v).apply()

    var examFbSecondsToday: Int
        get() = prefs.getInt("exam_fb_seconds_today", 0).coerceAtLeast(0)
        set(v) = prefs.edit().putInt("exam_fb_seconds_today", v.coerceAtLeast(0)).apply()

    var examFbDateStr: String
        get() = prefs.getString("exam_fb_date_str", "") ?: ""
        set(v) = prefs.edit().putString("exam_fb_date_str", v).apply()

    // Last calendar date seen in TearOffCalendarDialog (triggers automatic tear-off animation on new day)
    var lastCalendarSeenDate: String
        get() = prefs.getString("last_calendar_seen_date", "") ?: ""
        set(v) = prefs.edit().putString("last_calendar_seen_date", v).apply()

    // Exact voice passphrase for parent login gate (normalized exact match)
    var parentVoicePassphrase: String
        get() = prefs.getString("parent_voice_passphrase", "") ?: ""
        set(v) = prefs.edit().putString("parent_voice_passphrase", v.trim()).apply()

    var examChildAge: Int
        get() = prefs.getInt("exam_child_age", 0)
        set(v) = prefs.edit().putInt("exam_child_age", v).apply()

    var devPinFailedAttempts: Int
        get() = prefs.getInt("dev_pin_failed_attempts", 0)
        set(v) = prefs.edit().putInt("dev_pin_failed_attempts", v).apply()

    var devPinLockoutUntilMs: Long
        get() = prefs.getLong("dev_pin_lockout_until_ms", 0L)
        set(v) = prefs.edit().putLong("dev_pin_lockout_until_ms", v).apply()

    fun hashDevSecret(secret: String, slot: Int): String {
        return try {
            val md = java.security.MessageDigest.getInstance("SHA-256")
            val salt = "MiqatDevVault_v553_Slot_${slot}_AnasKnight"
            val bytes = md.digest((salt + "::" + secret.trim()).toByteArray(Charsets.UTF_8))
            bytes.joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            ""
        }
    }

    var examModeTarget: String
        get() = prefs.getString("exam_mode_target", "") ?: ""
        set(v) = prefs.edit().putString("exam_mode_target", v).apply()

    var devCustomPrivacyTerms: String
        get() = prefs.getString("dev_custom_privacy_terms", "") ?: ""
        set(v) = prefs.edit().putString("dev_custom_privacy_terms", v).apply()

    var devAnnouncementBanner: String
        get() = prefs.getString("dev_announcement_banner", "") ?: ""
        set(v) = prefs.edit().putString("dev_announcement_banner", v).apply()

    var devWelcomePopupEnabled: Boolean
        get() = prefs.getBoolean("dev_welcome_popup_enabled", true)
        set(v) = prefs.edit().putBoolean("dev_welcome_popup_enabled", v).apply()

    var devWelcomePopupMessage: String
        get() = prefs.getString(
            "dev_welcome_popup_message",
            "صدقة جارية على روح جدتي، ادعوا لها بالرحمة والمغفرة 🤲"
        ) ?: "صدقة جارية على روح جدتي، ادعوا لها بالرحمة والمغفرة 🤲"
        set(v) = prefs.edit().putString("dev_welcome_popup_message", v).apply()

    var devWelcomePopupAuthor: String
        get() = prefs.getString("dev_welcome_popup_author", "أنس نايت") ?: "أنس نايت"
        set(v) = prefs.edit().putString("dev_welcome_popup_author", v).apply()

    var devWelcomePopupSeenHash: String
        get() = prefs.getString("dev_welcome_popup_seen_hash", "") ?: ""
        set(v) = prefs.edit().putString("dev_welcome_popup_seen_hash", v).apply()

    var devAiVisionEnabled: Boolean
        get() = prefs.getBoolean("dev_ai_vision_enabled", true)
        set(v) = prefs.edit().putBoolean("dev_ai_vision_enabled", v).apply()

    fun isEligibleForExamMode(): Boolean {
        // v5.5.0: Adults (>20) can also opt-in to Exam Mode for themselves or for their child ("لنفسي / لابني")
        return examFeatureEnabled
    }

    fun isExamModeScheduledUpcoming(): Boolean {
        if (!isEligibleForExamMode() || !examSetupDone || !examModeActive) return false
        return examStartMs > 0L && System.currentTimeMillis() < examStartMs
    }

    fun isExamModeCurrentlyActive(): Boolean {
        if (!isEligibleForExamMode() || !examSetupDone || !examModeActive) return false
        if (examStartMs <= 0L || examEndMs <= 0L) return false // Never lock until student actually sets exam dates!
        val now = System.currentTimeMillis()
        if (now < examStartMs) {
            return false // Do NOT lock games before exam start date!
        }
        if (now > examEndMs) {
            examModeActive = false // Auto-close Exam Mode once exams end!
            return false
        }
        return true
    }

    // Persistent Muslim AI conversation history (JSON array of {u, t, d, ms})
    var muslimAiChatJson: String
        get() = prefs.getString("muslim_ai_chat_json", "[]") ?: "[]"
        set(v) = prefs.edit().putString("muslim_ai_chat_json", v).apply()

    var muslimAiSessionsJson: String
        get() = prefs.getString("muslim_ai_sessions_json", "[]") ?: "[]"
        set(v) { prefs.edit().putString("muslim_ai_sessions_json", v).commit() }

    fun clearMuslimAiChat() {
        prefs.edit().remove("muslim_ai_chat_json").apply()
    }

    var muslimAiApiKey: String
        get() = prefs.getString("muslim_ai_api_key", "") ?: ""
        set(v) { prefs.edit().putString("muslim_ai_api_key", v.trim()).commit() }

    var muslimAiDeepMode: Boolean
        get() = prefs.getBoolean("muslim_ai_deep_mode", false)
        set(v) { prefs.edit().putBoolean("muslim_ai_deep_mode", v).commit() }

    var tasbeehBeadColorIdx: Int
        get() = prefs.getInt("tasbeeh_bead_color_idx", 0)
        set(v) { prefs.edit().putInt("tasbeeh_bead_color_idx", v).commit() }


    // --- Adult Post-Study Check (Age >= 23: hide study/exam schedule features) ---
    fun isAdultPostStudy(): Boolean = userAge >= 23

    // --- Fajr Wake-Up Call List (قائمة الفجر) ---
    var fajrCallListEnabled: Boolean
        get() = prefs.getBoolean("fajr_call_list_enabled", false)
        set(v) { prefs.edit().putBoolean("fajr_call_list_enabled", v).commit() }

    var lastFajrAutoCallDate: String
        get() = prefs.getString("last_fajr_auto_call_date", "") ?: ""
        set(v) { prefs.edit().putString("last_fajr_auto_call_date", v).commit() }

    fun getFajrCallContacts(): MutableList<FajrCallContact> {
        val list = mutableListOf<FajrCallContact>()
        try {
            val raw = prefs.getString("fajr_call_list_json", "[]") ?: "[]"
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val phone = o.optString("phone", "").trim()
                if (phone.isNotBlank()) {
                    list.add(
                        FajrCallContact(
                            id = o.optString("id", "fc_$i"),
                            name = o.optString("name", "").trim(),
                            phone = phone,
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        } catch (_: Exception) { }
        return list
    }

    fun saveFajrCallContacts(items: List<FajrCallContact>) {
        val arr = JSONArray()
        for (it in items) {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("phone", it.phone)
                put("enabled", it.enabled)
            })
        }
        prefs.edit().putString("fajr_call_list_json", arr.toString()).commit()
    }

    // --- Custom Adhan & Iqama Reciter / Audio Selection ---
    var adhanAudioMode: String
        get() = prefs.getString("adhan_audio_mode", "default") ?: "default"
        set(v) { prefs.edit().putString("adhan_audio_mode", v.ifBlank { "default" }).commit() }

    var adhanCustomPath: String
        get() = prefs.getString("adhan_custom_path", "") ?: ""
        set(v) { prefs.edit().putString("adhan_custom_path", v.trim()).commit() }

    var iqamaAudioMode: String
        get() = prefs.getString("iqama_audio_mode", "default") ?: "default"
        set(v) { prefs.edit().putString("iqama_audio_mode", v.ifBlank { "default" }).commit() }

    var iqamaCustomPath: String
        get() = prefs.getString("iqama_custom_path", "") ?: ""
        set(v) { prefs.edit().putString("iqama_custom_path", v.trim()).commit() }


    // --- New Compose Onboarding Flow State ---
    var onboardingCompleted: Boolean
        get() = prefs.getBoolean("onboarding_completed_v2", false)
        set(v) { prefs.edit().putBoolean("onboarding_completed_v2", v).commit() }

    var userGender: String
        get() = prefs.getString("user_gender", "male") ?: "male"
        set(v) { prefs.edit().putString("user_gender", if (v == "female") "female" else "male").commit() }


    // --- Monthly Rewards & Prize Points System (4 Weeks x 10 Points = 40 Points) ---
    var monthlyRewardsPoints: Int
        get() = prefs.getInt("monthly_rewards_points", 30).coerceIn(0, 40)
        set(v) { prefs.edit().putInt("monthly_rewards_points", v.coerceIn(0, 40)).commit() }

    var monthlyRewardsCompletedWeeksCsv: String
        get() = prefs.getString("monthly_rewards_weeks_csv", "1,2,3") ?: "1,2,3"
        set(v) { prefs.edit().putString("monthly_rewards_weeks_csv", v).commit() }

    var monthlyRewardsPrayerDone: Boolean
        get() = prefs.getBoolean("monthly_rewards_prayer_done", false)
        set(v) { prefs.edit().putBoolean("monthly_rewards_prayer_done", v).commit() }

    var monthlyRewardsAdhkarDone: Boolean
        get() = prefs.getBoolean("monthly_rewards_adhkar_done", false)
        set(v) { prefs.edit().putBoolean("monthly_rewards_adhkar_done", v).commit() }

    var monthlyRewardsStudyDone: Boolean
        get() = prefs.getBoolean("monthly_rewards_study_done", false)
        set(v) { prefs.edit().putBoolean("monthly_rewards_study_done", v).commit() }

    var monthlyRewardsPendingReview: Boolean
        get() = prefs.getBoolean("monthly_rewards_pending_review", false)
        set(v) { prefs.edit().putBoolean("monthly_rewards_pending_review", v).commit() }

    var monthlyRewardsGiftText: String
        get() = prefs.getString("monthly_rewards_gift_text", "هدية شهرية مميزة ومصروف إضافي 🎉") ?: "هدية شهرية مميزة ومصروف إضافي 🎉"
        set(v) { prefs.edit().putString("monthly_rewards_gift_text", v).commit() }

    var monthlyRewardsGiftHidden: Boolean
        get() = prefs.getBoolean("monthly_rewards_gift_hidden", true)
        set(v) { prefs.edit().putBoolean("monthly_rewards_gift_hidden", v).commit() }

    var monthlyRewardsGiftOpened: Boolean
        get() = prefs.getBoolean("monthly_rewards_gift_opened", false)
        set(v) { prefs.edit().putBoolean("monthly_rewards_gift_opened", v).commit() }

    var monthlyRewardsChildName: String
        get() = prefs.getString("monthly_rewards_child_name", "عمر") ?: "عمر"
        set(v) { prefs.edit().putString("monthly_rewards_child_name", v.ifBlank { "عمر" }).commit() }
}
