package com.muslimtimekeeper.app.core

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

data class RemoteAppStat(
    val appName: String,
    val packageName: String,
    val todayMinutes: Int,
    val weeklyMinutes: Int
)

data class RemoteRestrictedApp(
    val appName: String,
    val packageName: String,
    val limitMinutes: Int,
    val isFullyBlocked: Boolean
)

data class RemoteChildReport(
    val childId: String,
    val name: String,
    val age: Int,
    val email: String,
    val lastSeenMs: Long,
    val todayTotalMinutes: Int,
    val weeklyTotalMinutes: Int,
    val isBanned: Boolean,
    val banRemainingMinutes: Int,
    val prayers: Map<String, String>,
    val apps: List<RemoteAppStat>,
    val restrictedApps: List<RemoteRestrictedApp> = emptyList(),
    val examModeActive: Boolean = false,
    val examGrade: String = ""
)

object FamilyCloudSync {
    const val RTDB_BASE = "https://muslim-keep-time-default-rtdb.firebaseio.com"
    const val GITHUB_CONFIG_FALLBACK = "https://raw.githubusercontent.com/Anas-crack/Mekat-Al-Muslim/main/app_config.json"
    private val CODE_REGEX = Regex("^[0-9]{6}$")
    private val ID_REGEX = Regex("^[a-zA-Z0-9_-]{3,64}$")

    @Volatile
    var lastSyncError: String? = null

    private fun sanitizeCode(code: String): String? {
        val c = code.trim()
        return if (CODE_REGEX.matches(c)) c else null
    }

    private fun sanitizeChildId(id: String): String {
        val cleaned = id.replace(Regex("[^a-zA-Z0-9_-]"), "").take(60)
        return if (ID_REGEX.matches(cleaned)) cleaned else "child_${cleaned.padEnd(4, '0')}"
    }

    private fun httpJson(urlStr: String, method: String = "GET", body: String? = null): String? {
        var conn: HttpURLConnection? = null
        return try {
            val finalUrl = if (method == "GET") {
                val sep = if (urlStr.contains("?")) "&" else "?"
                "$urlStr${sep}_cb=${System.currentTimeMillis()}"
            } else urlStr
            conn = (URL(finalUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                useCaches = false
                connectTimeout = 10000
                readTimeout = 12000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", "MuslimTimeKeeper/5.4.1")
                if (body != null) {
                    doOutput = true
                    OutputStreamWriter(outputStream, Charsets.UTF_8).use { it.write(body) }
                }
            }
            val code = conn.responseCode
            if (code in 200..299) {
                lastSyncError = null
                conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            } else {
                lastSyncError = "HTTP $code"
                null
            }
        } catch (e: Exception) {
            lastSyncError = e.message ?: "Network error"
            null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) { }
        }
    }

    fun generateFamilyCode(): String {
        val rnd = java.security.SecureRandom()
        return (100000 + rnd.nextInt(900000)).toString()
    }

    /**
     * Global Cloud Seasonal Theme Sync (controlled strictly by Developer Mode).
     * Allows the developer to switch Ramadan / Eid / Normal remotely for ALL users!
     */
    fun fetchGlobalSeason(): String? {
        val raw = httpJson("$RTDB_BASE/app_config/global_season.json", "GET") ?: return null
        val cleaned = raw.trim().trim('"').uppercase(Locale.US)
        return if (cleaned in listOf("AUTO", "NORMAL", "RAMADAN", "EID")) cleaned else null
    }

    fun fetchKhatmahEnabled(): Boolean? {
        val raw = httpJson("$RTDB_BASE/app_config/khatmah_enabled.json", "GET") ?: return null
        val t = raw.trim().lowercase(Locale.US)
        return when (t) {
            "true" -> true
            "false" -> false
            else -> null
        }
    }

    fun publishKhatmahEnabled(enabled: Boolean): Boolean {
        return httpJson("$RTDB_BASE/app_config/khatmah_enabled.json", "PUT", if (enabled) "true" else "false") != null
    }

    data class GlobalDevConfig(
        val season: String?,
        val khatmahEnabled: Boolean?,
        val ramadanGmEnabled: Boolean?,
        val examFeatureEnabled: Boolean?
    )

    fun fetchGlobalDevConfig(): GlobalDevConfig? {
        val fbRaw = httpJson("$RTDB_BASE/app_config.json", "GET")?.trim()
        val raw = if (!fbRaw.isNullOrEmpty() && fbRaw != "null") {
            fbRaw
        } else {
            httpJson(GITHUB_CONFIG_FALLBACK, "GET")?.trim()
        } ?: return null
        val t = raw.trim()
        if (t.isEmpty() || t == "null") return null
        return try {
            val obj = JSONObject(t)
            val seasonRaw = obj.optString("global_season", "").trim().uppercase(Locale.US)
            val season = if (seasonRaw in listOf("AUTO", "NORMAL", "RAMADAN", "EID")) seasonRaw else null
            val kh = if (obj.has("khatmah_enabled") && !obj.isNull("khatmah_enabled")) obj.optBoolean("khatmah_enabled") else null
            val gm = if (obj.has("ramadan_gm_enabled") && !obj.isNull("ramadan_gm_enabled")) obj.optBoolean("ramadan_gm_enabled") else null
            val ex = if (obj.has("exam_feature_enabled") && !obj.isNull("exam_feature_enabled")) obj.optBoolean("exam_feature_enabled") else null
            GlobalDevConfig(season, kh, gm, ex)
        } catch (_: Exception) {
            null
        }
    }

    fun publishGlobalSeason(season: String): Boolean {
        val s = season.trim().uppercase(Locale.US)
        if (s !in listOf("AUTO", "NORMAL", "RAMADAN", "EID")) return false
        return httpJson("$RTDB_BASE/app_config/global_season.json", "PUT", "\"$s\"") != null
    }

    fun publishRamadanGmEnabled(enabled: Boolean): Boolean {
        return httpJson("$RTDB_BASE/app_config/ramadan_gm_enabled.json", "PUT", if (enabled) "true" else "false") != null
    }

    fun publishExamFeatureEnabled(enabled: Boolean): Boolean {
        return httpJson("$RTDB_BASE/app_config/exam_feature_enabled.json", "PUT", if (enabled) "true" else "false") != null
    }

    fun publishAllGlobalDevConfig(
        season: String,
        khatmahEnabled: Boolean,
        ramadanGmEnabled: Boolean,
        examFeatureEnabled: Boolean
    ): Boolean {
        val obj = JSONObject().apply {
            put("global_season", season.trim().uppercase(Locale.US))
            put("khatmah_enabled", khatmahEnabled)
            put("ramadan_gm_enabled", ramadanGmEnabled)
            put("exam_feature_enabled", examFeatureEnabled)
            put("updatedAt", System.currentTimeMillis())
        }
        val payload = obj.toString()
        if (httpJson("$RTDB_BASE/app_config.json", "PUT", payload) != null) return true
        // Retry once on transient network hiccup
        return httpJson("$RTDB_BASE/app_config.json", "PUT", payload) != null
    }

    /**
     * Collects real per-app usage for Today & Last 7 Days from UsageStatsManager
     * and uploads a clean JSON telemetry snapshot to Firebase RTDB (includes `updatedAt` matching Firebase Rules!).
     */
    fun uploadChildTelemetry(context: Context, store: PrefsStore): Boolean {
        val code = sanitizeCode(store.familyCode) ?: return false
        if (store.isParentRole) return false
        val childId = sanitizeChildId(store.deviceChildId)

        val todayApps = mutableMapOf<String, Long>()
        val weekApps = mutableMapOf<String, Long>()
        try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val calToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val statsToday = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, calToday.timeInMillis, now)
            statsToday?.forEach { st ->
                if (st.totalTimeInForeground > 60_000L && st.packageName != context.packageName) {
                    todayApps[st.packageName] = (todayApps[st.packageName] ?: 0L) + st.totalTimeInForeground
                }
            }
            val weekStart = now - 7L * 86_400_000L
            val statsWeek = usm.queryUsageStats(UsageStatsManager.INTERVAL_WEEKLY, weekStart, now)
            statsWeek?.forEach { st ->
                if (st.totalTimeInForeground > 60_000L && st.packageName != context.packageName) {
                    weekApps[st.packageName] = (weekApps[st.packageName] ?: 0L) + st.totalTimeInForeground
                }
            }
        } catch (_: Exception) { }

        val pm = context.packageManager
        // Auto-discover ALL installed launchable apps & games on the child's device immediately upon pairing
        val installedLabels = LinkedHashMap<String, String>()
        try {
            val launchIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = pm.queryIntentActivities(launchIntent, 0)
            val skipCore = setOf(
                context.packageName,
                "com.android.settings",
                "com.android.dialer",
                "com.google.android.dialer",
                "com.android.contacts",
                "com.google.android.contacts",
                "com.android.deskclock",
                "com.google.android.deskclock",
                "com.android.calculator2",
                "com.google.android.calculator",
                "com.android.systemui",
                "com.android.vending"
            )
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg in skipCore || pkg.startsWith("com.android.launcher") || pkg.contains("miui.home") || pkg.contains("sec.android.app.launcher")) continue
                val ai = ri.activityInfo?.applicationInfo
                val isUserApp = ai != null && ((ai.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)
                val isPopularPreinstalled = pkg.contains("youtube") || pkg.contains("chrome") || pkg.contains("facebook") || pkg.contains("instagram") || pkg.contains("tiktok") || pkg.contains("snapchat") || pkg.contains("whatsapp") || pkg.contains("telegram") || pkg.contains("netflix") || pkg.contains("game")
                if (isUserApp || isPopularPreinstalled) {
                    val lbl = try { ri.loadLabel(pm).toString().trim() } catch (_: Exception) { pkg.substringAfterLast('.') }
                    if (lbl.isNotBlank()) installedLabels[pkg] = lbl
                }
            }
        } catch (_: Exception) { }

        val allPkgs = (todayApps.keys + weekApps.keys + installedLabels.keys).distinct()
            .filter { it != context.packageName }

        val labelByPkg = HashMap<String, String>(allPkgs.size)
        for (pkg in allPkgs) {
            labelByPkg[pkg] = installedLabels[pkg] ?: try {
                val ai = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(ai).toString().trim().ifBlank { pkg.substringAfterLast('.') }
            } catch (_: Exception) {
                pkg.substringAfterLast('.')
            }
        }

        // Used apps first (sorted by today's minutes desc), then ALL other installed apps alphabetically
        val sortedPkgs = allPkgs.sortedWith(
            compareByDescending<String> { todayApps[it] ?: 0L }
                .thenByDescending { weekApps[it] ?: 0L }
                .thenBy { (labelByPkg[it] ?: it).lowercase(Locale.US) }
        ).take(120)

        val appsArr = JSONArray()
        var totalTodayMin = 0
        var totalWeekMin = 0
        for (pkg in sortedPkgs) {
            val tMin = ((todayApps[pkg] ?: 0L) / 60_000L).toInt()
            val wMin = maxOf(tMin, ((weekApps[pkg] ?: 0L) / 60_000L).toInt())
            totalTodayMin += tMin
            totalWeekMin += wMin
            val appLabel = labelByPkg[pkg] ?: pkg.substringAfterLast('.')
            appsArr.put(JSONObject().apply {
                put("appName", appLabel.take(60))
                put("pkg", pkg.take(120))
                put("todayMin", tMin)
                put("weekMin", wMin)
            })
        }

        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val prayersObj = JSONObject()
        for (pk in listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")) {
            prayersObj.put(pk, store.getPrayerTaskStatus(todayKey, pk))
        }

        val nowMs = System.currentTimeMillis()
        val banRemMs = maxOf(0L, store.prayerBanUntilMs - nowMs)
        val restrictedArr = JSONArray()
        try {
            for (rule in store.getAppRules()) {
                val fullyBlocked = (rule.dailyLimitMinutes <= 1 && rule.secondsUsedToday >= 60)
                restrictedArr.put(JSONObject().apply {
                    put("appName", rule.displayName.ifBlank { rule.packageName.substringAfterLast('.') }.take(60))
                    put("pkg", rule.packageName.take(120))
                    put("limitMin", rule.dailyLimitMinutes)
                    put("blocked", fullyBlocked)
                })
            }
        } catch (_: Exception) { }

        val payload = JSONObject().apply {
            put("childId", childId)
            put("name", store.userName.ifBlank { "طفل" }.take(60))
            put("updatedAt", nowMs) // Matches Firebase Rules `.validate` strictly!
            put("lastSeenMs", nowMs)
            put("age", if (store.userAge > 0) store.userAge else 15)
            put("email", store.googleEmail.take(100))
            put("todayTotalMin", maxOf(totalTodayMin, store.phoneSecondsUsedToday / 60))
            put("weeklyTotalMin", maxOf(totalWeekMin, totalTodayMin))
            put("isBanned", banRemMs > 0L)
            put("banRemainingMin", (banRemMs / 60_000L).toInt())
            put("prayers", prayersObj)
            put("apps", appsArr)
            put("restrictedApps", restrictedArr)
            put("examModeActive", store.isExamModeCurrentlyActive())
            put("examGrade", store.examGrade)
        }

        val url = "$RTDB_BASE/families/$code/children/$childId.json"
        return httpJson(url, "PUT", payload.toString()) != null
    }

    /**
     * Child polls Firebase RTDB for remote commands issued by Parent (UNBAN, ADD_30_MIN, LIMIT_APP, SET_DATA_LIMIT).
     */
    fun pollAndExecuteRemoteCommand(store: PrefsStore): String? {
        val code = sanitizeCode(store.familyCode) ?: return null
        if (store.isParentRole) return null
        val childId = sanitizeChildId(store.deviceChildId)
        val url = "$RTDB_BASE/families/$code/commands/$childId.json"
        val raw = httpJson(url, "GET") ?: return null
        if (raw == "null" || raw.length < 5) return null
        return try {
            val obj = JSONObject(raw)
            val action = obj.optString("action", "")
            val ts = obj.optLong("ts", 0L)
            if (action.isEmpty() || ts <= store.lastRemoteCmdTs) return null

            when (action) {
                "UNBAN" -> {
                    store.prayerBanUntilMs = 0L
                    store.isPhoneLockedToday = false
                }
                "ADD_30_MIN" -> {
                    store.dailyPhoneLimitMinutes = (store.dailyPhoneLimitMinutes + 30).coerceAtMost(720)
                    store.isPhoneLockedToday = false
                }
                "LIMIT_APP" -> {
                    val pkg = obj.optString("pkg", "")
                    val appName = obj.optString("appName", pkg)
                    val mins = obj.optInt("minutes", 30).coerceIn(0, 360)
                    if (pkg.isNotEmpty()) {
                        val list = store.getAppRules().toMutableList()
                        list.removeAll { it.packageName.equals(pkg, ignoreCase = true) }
                        if (mins == 0) {
                            list.add(AppRule(pkg, appName, 1, secondsUsedToday = 9999))
                        } else {
                            list.add(AppRule(pkg, appName, mins))
                        }
                        store.saveAppRules(list)
                    }
                }
                "UNBLOCK_APP" -> {
                    val pkg = obj.optString("pkg", "")
                    if (pkg.isNotEmpty()) {
                        val list = store.getAppRules().toMutableList()
                        list.removeAll { it.packageName.equals(pkg, ignoreCase = true) }
                        store.saveAppRules(list)
                    }
                }
                "LOCK_PHONE_CUSTOM" -> {
                    val mins = obj.optInt("minutes", 30).coerceIn(1, 5_256_000)
                    store.prayerBanUntilMs = System.currentTimeMillis() + mins.toLong() * 60_000L
                    store.isPhoneLockedToday = true
                }
                "BLOCK_INTERNET" -> {
                    store.dataLimitEnabled = true
                    store.dataLimitMb = 1
                }
                "UNBLOCK_INTERNET" -> {
                    store.dataLimitEnabled = false
                }
                "SET_DATA_LIMIT" -> {
                    val mb = obj.optInt("minutes", 0)
                    if (mb <= 0) {
                        store.dataLimitEnabled = false
                    } else {
                        store.dataLimitEnabled = true
                        store.dataLimitMb = mb.coerceIn(50, 500_000)
                    }
                }
                "ENABLE_EXAM_MODE" -> {
                    val days = obj.optInt("minutes", 7).coerceIn(1, 30)
                    val grade = obj.optString("appName", "").trim()
                    val calStart = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }
                    val startMs = calStart.timeInMillis
                    store.examFeatureEnabled = true
                    store.examSetupDone = true
                    store.examModeActive = true
                    store.examDaysCount = days
                    store.examStartMs = startMs
                    store.examEndMs = startMs + days * 86_400_000L
                    if (grade.isNotEmpty()) store.examGrade = grade
                }
                "DISABLE_EXAM_MODE" -> {
                    store.examModeActive = false
                }
            }
            store.lastRemoteCmdTs = ts
            httpJson(url, "DELETE")
            action
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Syncs persistent parent_restrictions and parent_exam from Firebase RTDB to the child device.
     * Ensures that if the parent blocked multiple apps or toggled Exam Mode while the child was offline,
     * EVERY rule is enforced immediately the second the child reconnects to the internet.
     */
    fun syncChildPersistentStateFromCloud(store: PrefsStore): Boolean {
        val code = sanitizeCode(store.familyCode) ?: return false
        if (store.isParentRole) return false
        val childId = sanitizeChildId(store.deviceChildId)
        var changed = false
        try {
            val prRaw = httpJson("$RTDB_BASE/families/$code/parent_restrictions/$childId.json", "GET")
            if (prRaw != null && prRaw != "null" && prRaw.length >= 2) {
                val root = JSONObject(prRaw)
                val existing = store.getAppRules().toMutableList()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val ro = root.optJSONObject(k) ?: continue
                    val pkg = ro.optString("pkg", "").trim()
                    if (pkg.isEmpty()) continue
                    val appName = ro.optString("appName", pkg.substringAfterLast('.'))
                    val blocked = ro.optBoolean("blocked", false)
                    val limitMin = ro.optInt("limitMin", 30).coerceIn(1, 360)
                    val current = existing.firstOrNull { it.packageName.equals(pkg, ignoreCase = true) }
                    if (blocked) {
                        if (current == null || current.dailyLimitMinutes != 1 || current.secondsUsedToday < 9000) {
                            existing.removeAll { it.packageName.equals(pkg, ignoreCase = true) }
                            existing.add(AppRule(pkg, appName, 1, secondsUsedToday = 9999))
                            changed = true
                        }
                    } else {
                        if (current == null || current.dailyLimitMinutes != limitMin) {
                            val usedSec = current?.secondsUsedToday ?: 0
                            existing.removeAll { it.packageName.equals(pkg, ignoreCase = true) }
                            existing.add(AppRule(pkg, appName, limitMin, secondsUsedToday = usedSec))
                            changed = true
                        }
                    }
                }
                if (changed) store.saveAppRules(existing)
            }
        } catch (_: Exception) { }

        try {
            val peRaw = httpJson("$RTDB_BASE/families/$code/parent_exam/$childId.json", "GET")
            if (peRaw != null && peRaw != "null" && peRaw.length >= 2) {
                val eo = JSONObject(peRaw)
                if (eo.optBoolean("active", false) && !store.isExamModeCurrentlyActive()) {
                    val days = eo.optInt("days", 7).coerceIn(1, 30)
                    val grade = eo.optString("grade", "").trim()
                    val calStart = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }
                    val startMs = calStart.timeInMillis
                    store.examFeatureEnabled = true
                    store.examSetupDone = true
                    store.examModeActive = true
                    store.examDaysCount = days
                    store.examStartMs = startMs
                    store.examEndMs = startMs + days * 86_400_000L
                    if (grade.isNotEmpty()) store.examGrade = grade
                    changed = true
                }
            }
        } catch (_: Exception) { }
        return changed
    }

    /**
     * Real-time Firebase RTDB Server-Sent Events (SSE) listener for instant (<1s) parent commands.
     * Blocks on the current background thread while connected; returns cleanly on disconnect/stop.
     */
    fun listenForRemoteCommandsRealtime(
        store: PrefsStore,
        isRunning: () -> Boolean,
        onCommandExecuted: (String) -> Unit
    ) {
        val code = sanitizeCode(store.familyCode) ?: return
        if (store.isParentRole) return
        val childId = sanitizeChildId(store.deviceChildId)
        val urlStr = "$RTDB_BASE/families/$code/commands/$childId.json"
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9000
                readTimeout = 45000
                setRequestProperty("Accept", "text/event-stream")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "MuslimTimeKeeper/5.2.5")
            }
            if (conn.responseCode !in 200..299) return
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (isRunning()) {
                    val line = reader.readLine() ?: break
                    if (line.startsWith("data:")) {
                        val dataPart = line.removePrefix("data:").trim()
                        if (dataPart.isNotEmpty() && dataPart != "null" && dataPart.contains("\"action\"")) {
                            val executed = pollAndExecuteRemoteCommand(store)
                            if (executed != null) {
                                onCommandExecuted(executed)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            try { conn?.disconnect() } catch (_: Exception) { }
        }
    }

    /**
     * Parent deletes/removes a child from family monitoring cleanly across all RTDB nodes.
     */
    fun removeChild(familyCode: String, childId: String): Boolean {
        val code = sanitizeCode(familyCode) ?: return false
        val safeCid = sanitizeChildId(childId)
        val okMain = httpJson("$RTDB_BASE/families/$code/children/$safeCid.json", "DELETE") != null
        httpJson("$RTDB_BASE/families/$code/commands/$safeCid.json", "DELETE")
        httpJson("$RTDB_BASE/families/$code/parent_restrictions/$safeCid.json", "DELETE")
        httpJson("$RTDB_BASE/families/$code/parent_exam/$safeCid.json", "DELETE")
        return okMain
    }

    /**
     * Parent fetches all linked children's live reports from Firebase RTDB.
     */
    fun fetchLinkedChildren(familyCode: String): List<RemoteChildReport> {
        val code = sanitizeCode(familyCode) ?: return emptyList()
        val raw = httpJson("$RTDB_BASE/families/$code/children.json", "GET") ?: return emptyList()
        if (raw == "null" || raw.length < 5) return emptyList()
        val parentRestRoot = try {
            val pr = httpJson("$RTDB_BASE/families/$code/parent_restrictions.json", "GET")
            if (pr != null && pr != "null" && pr.length >= 2) JSONObject(pr) else null
        } catch (_: Exception) { null }
        val parentExamRoot = try {
            val pe = httpJson("$RTDB_BASE/families/$code/parent_exam.json", "GET")
            if (pe != null && pe != "null" && pe.length >= 2) JSONObject(pe) else null
        } catch (_: Exception) { null }
        val out = mutableListOf<RemoteChildReport>()
        try {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val cid = keys.next()
                val c = root.optJSONObject(cid) ?: continue
                val pMap = mutableMapOf<String, String>()
                c.optJSONObject("prayers")?.let { po ->
                    val pk = po.keys()
                    while (pk.hasNext()) {
                        val k = pk.next()
                        pMap[k] = po.optString(k, "")
                    }
                }
                val apps = mutableListOf<RemoteAppStat>()
                c.optJSONArray("apps")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val ao = arr.optJSONObject(i) ?: continue
                        apps.add(RemoteAppStat(
                            ao.optString("appName", ""),
                            ao.optString("pkg", ""),
                            ao.optInt("todayMin", 0),
                            ao.optInt("weekMin", 0)
                        ))
                    }
                }
                val restricted = mutableListOf<RemoteRestrictedApp>()
                c.optJSONArray("restrictedApps")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val ro = arr.optJSONObject(i) ?: continue
                        val pkg = ro.optString("pkg", "")
                        if (pkg.isNotEmpty()) {
                            restricted.add(RemoteRestrictedApp(
                                appName = ro.optString("appName", pkg.substringAfterLast('.')),
                                packageName = pkg,
                                limitMinutes = ro.optInt("limitMin", 0),
                                isFullyBlocked = ro.optBoolean("blocked", false)
                            ))
                        }
                    }
                }
                // Merge persistent parent_restrictions so locked apps NEVER vanish when Parent re-opens the panel
                val mergedRest = LinkedHashMap<String, RemoteRestrictedApp>()
                for (r in restricted) mergedRest[r.packageName.lowercase(Locale.US)] = r
                parentRestRoot?.optJSONObject(cid)?.let { prChild ->
                    val pkKeys = prChild.keys()
                    while (pkKeys.hasNext()) {
                        val k = pkKeys.next()
                        val ro = prChild.optJSONObject(k) ?: continue
                        val pkg = ro.optString("pkg", "")
                        if (pkg.isNotEmpty()) {
                            mergedRest[pkg.lowercase(Locale.US)] = RemoteRestrictedApp(
                                appName = ro.optString("appName", pkg.substringAfterLast('.')),
                                packageName = pkg,
                                limitMinutes = ro.optInt("limitMin", 1),
                                isFullyBlocked = ro.optBoolean("blocked", true)
                            )
                        }
                    }
                }
                val pExamObj = parentExamRoot?.optJSONObject(cid)
                val examActiveMerged = if (pExamObj != null && pExamObj.has("active")) {
                    pExamObj.optBoolean("active", false) || c.optBoolean("examModeActive", false)
                } else {
                    c.optBoolean("examModeActive", false)
                }
                val examGradeMerged = c.optString("examGrade", "").ifBlank { pExamObj?.optString("grade", "") ?: "" }

                out.add(RemoteChildReport(
                    childId = cid,
                    name = c.optString("name", "طفل"),
                    age = c.optInt("age", 15),
                    email = c.optString("email", ""),
                    lastSeenMs = c.optLong("lastSeenMs", c.optLong("updatedAt", 0L)),
                    todayTotalMinutes = c.optInt("todayTotalMin", 0),
                    weeklyTotalMinutes = c.optInt("weeklyTotalMin", 0),
                    isBanned = c.optBoolean("isBanned", false),
                    banRemainingMinutes = c.optInt("banRemainingMin", 0),
                    prayers = pMap,
                    apps = apps,
                    restrictedApps = mergedRest.values.toList(),
                    examModeActive = examActiveMerged,
                    examGrade = examGradeMerged
                ))
            }
        } catch (_: Exception) { }
        return out
    }

    /**
     * Parent sends an instant remote command to a child device (UNBAN, ADD_30_MIN, LIMIT_APP, SET_DATA_LIMIT).
     */
    fun sendRemoteCommand(familyCode: String, childId: String, action: String, pkg: String = "", appName: String = "", minutes: Int = 30): Boolean {
        val code = sanitizeCode(familyCode) ?: return false
        val safeCid = sanitizeChildId(childId)
        val payload = JSONObject().apply {
            put("action", action)
            put("ts", System.currentTimeMillis())
            if (pkg.isNotEmpty()) put("pkg", pkg.take(120))
            if (appName.isNotEmpty()) put("appName", appName.take(60))
            put("minutes", minutes)
        }
        val ok = httpJson("$RTDB_BASE/families/$code/commands/$safeCid.json", "PUT", payload.toString()) != null
        if (ok) {
            val safePkg = pkg.replace(Regex("[^A-Za-z0-9_-]"), "_").take(80)
            when (action) {
                "LIMIT_APP" -> if (safePkg.isNotEmpty()) {
                    val rObj = JSONObject().apply {
                        put("pkg", pkg.take(120))
                        put("appName", appName.take(60))
                        put("limitMin", if (minutes == 0) 1 else minutes)
                        put("blocked", minutes == 0)
                        put("ts", System.currentTimeMillis())
                    }
                    httpJson("$RTDB_BASE/families/$code/parent_restrictions/$safeCid/$safePkg.json", "PUT", rObj.toString())
                }
                "UNBLOCK_APP" -> if (safePkg.isNotEmpty()) {
                    httpJson("$RTDB_BASE/families/$code/parent_restrictions/$safeCid/$safePkg.json", "DELETE")
                }
                "ENABLE_EXAM_MODE" -> {
                    val eObj = JSONObject().apply {
                        put("active", true)
                        put("days", minutes.coerceIn(1, 30))
                        put("grade", appName.take(60))
                        put("ts", System.currentTimeMillis())
                    }
                    httpJson("$RTDB_BASE/families/$code/parent_exam/$safeCid.json", "PUT", eObj.toString())
                }
                "DISABLE_EXAM_MODE" -> {
                    httpJson("$RTDB_BASE/families/$code/parent_exam/$safeCid.json", "DELETE")
                }
            }
        }
        return ok
    }
}
