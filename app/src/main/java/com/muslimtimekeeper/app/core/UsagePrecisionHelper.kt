package com.muslimtimekeeper.app.core

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.util.Calendar

data class PreciseUsageResult(
    val appDurationsMs: Map<String, Long>,
    val totalMs: Long,
    val windowStartMs: Long,
    val windowEndMs: Long
)

/**
 * High-precision Android usage calculator:
 * - Daily window: strictly 00:00:00 (12:00 AM today) -> now, auto-resetting every midnight.
 * - Weekly window: strictly Friday 00:00:00 -> next Friday 00:00:00, auto-resetting every Friday at 12:00 AM.
 * Uses UsageStatsManager.queryEvents() foreground session pairing (ACTIVITY_RESUMED -> PAUSED/STOPPED)
 * for high accuracy, with graceful fallback if OEM blocks event logs.
 */
object UsagePrecisionHelper {

    fun getTodayMidnightMillis(nowMs: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Returns the timestamp of the most recent Friday at 00:00:00.000 (inclusive of today if today is Friday).
     */
    fun getCurrentFridayWeekStartMillis(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2, ..., Fri=6, Sat=7
        val daysSinceFriday = (dow - Calendar.FRIDAY + 7) % 7
        cal.add(Calendar.DAY_OF_YEAR, -daysSinceFriday)
        return cal.timeInMillis
    }

    fun queryDailyPrecise(context: Context, store: PrefsStore, nowMs: Long = System.currentTimeMillis()): PreciseUsageResult {
        val startOfDay = getTodayMidnightMillis(nowMs)
        // Only apply manual dailyResetMillis if it happened TODAY (after today's 12:00 AM)
        val fromMs = if (store.dailyResetMillis > startOfDay && store.dailyResetMillis < nowMs) {
            store.dailyResetMillis
        } else {
            startOfDay
        }
        return queryWindowPrecise(context, fromMs, nowMs, isDaily = true)
    }

    fun queryWeeklyFridayPrecise(context: Context, store: PrefsStore, nowMs: Long = System.currentTimeMillis()): PreciseUsageResult {
        val fridayStart = getCurrentFridayWeekStartMillis(nowMs)
        val fromMs = if (store.weeklyResetMillis > fridayStart && store.weeklyResetMillis < nowMs) {
            store.weeklyResetMillis
        } else {
            fridayStart
        }
        return queryWindowPrecise(context, fromMs, nowMs, isDaily = false)
    }

    fun queryPreviousFridayWeekPrecise(context: Context, nowMs: Long = System.currentTimeMillis()): PreciseUsageResult {
        val thisFriday = getCurrentFridayWeekStartMillis(nowMs)
        val prevFriday = thisFriday - 7L * 24L * 60L * 60L * 1000L
        return queryWindowPrecise(context, prevFriday, thisFriday, isDaily = false)
    }

    private fun queryWindowPrecise(
        context: Context,
        fromMs: Long,
        toMs: Long,
        isDaily: Boolean
    ): PreciseUsageResult {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return PreciseUsageResult(emptyMap(), 0L, fromMs, toMs)

        val selfPkg = context.packageName
        val appDurations = mutableMapOf<String, Long>()

        try {
            val events = usm.queryEvents(fromMs, toMs)
            if (events != null) {
                val ev = UsageEvents.Event()
                val activeStart = mutableMapOf<String, Long>()
                val lastSeenPkg = mutableMapOf<String, Boolean>()

                while (events.hasNextEvent()) {
                    events.getNextEvent(ev)
                    val pkg = ev.packageName ?: continue
                    if (pkg == selfPkg || isSystemNoisePackage(pkg)) continue
                    val ts = ev.timeStamp.coerceIn(fromMs, toMs)

                    @Suppress("DEPRECATION")
                    when (ev.eventType) {
                        UsageEvents.Event.ACTIVITY_RESUMED,
                        UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                            // Close any other lingering session for a different app to prevent double-counting
                            val iter = activeStart.entries.iterator()
                            while (iter.hasNext()) {
                                val (otherPkg, otherStart) = iter.next()
                                if (otherPkg != pkg) {
                                    val dur = (ts - otherStart).coerceAtLeast(0L)
                                    if (dur in 1000L..(6L * 3600_000L)) {
                                        appDurations[otherPkg] = (appDurations[otherPkg] ?: 0L) + dur
                                    }
                                    iter.remove()
                                }
                            }
                            if (!activeStart.containsKey(pkg)) {
                                activeStart[pkg] = ts
                            }
                            lastSeenPkg[pkg] = true
                        }
                        UsageEvents.Event.ACTIVITY_PAUSED,
                        UsageEvents.Event.ACTIVITY_STOPPED,
                        UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                            val start = activeStart.remove(pkg)
                            if (start != null) {
                                val dur = (ts - start).coerceAtLeast(0L)
                                if (dur in 1000L..(6L * 3600_000L)) {
                                    appDurations[pkg] = (appDurations[pkg] ?: 0L) + dur
                                }
                            } else if (lastSeenPkg[pkg] != true && (ts - fromMs) in 1000L..(2L * 3600_000L)) {
                                // App was already open across the midnight/window boundary
                                appDurations[pkg] = (appDurations[pkg] ?: 0L) + (ts - fromMs)
                            }
                            lastSeenPkg[pkg] = true
                        }
                        UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                        UsageEvents.Event.KEYGUARD_SHOWN,
                        UsageEvents.Event.DEVICE_SHUTDOWN -> {
                            // Screen turned off -> close all open foreground sessions immediately
                            for ((openPkg, start) in activeStart) {
                                val dur = (ts - start).coerceAtLeast(0L)
                                if (dur in 1000L..(6L * 3600_000L)) {
                                    appDurations[openPkg] = (appDurations[openPkg] ?: 0L) + dur
                                }
                            }
                            activeStart.clear()
                        }
                    }
                }

                // Close any currently open session up to toMs (capped to 30m safety bound)
                for ((openPkg, start) in activeStart) {
                    val dur = (toMs - start).coerceIn(0L, 30L * 60_000L)
                    if (dur >= 1000L) {
                        appDurations[openPkg] = (appDurations[openPkg] ?: 0L) + dur
                    }
                }
            }
        } catch (_: Exception) {
        }

        // Safe fallback if queryEvents returned empty (some OEMs restrict event logs beyond 24h)
        if (appDurations.isEmpty()) {
            try {
                if (isDaily) {
                    val agg = usm.queryAndAggregateUsageStats(fromMs, toMs) ?: emptyMap()
                    for ((pkg, u) in agg) {
                        if (u.totalTimeInForeground >= 15_000L && pkg != selfPkg && !isSystemNoisePackage(pkg)) {
                            appDurations[pkg] = u.totalTimeInForeground
                        }
                    }
                } else {
                    val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, fromMs, toMs) ?: emptyList()
                    for (u in stats) {
                        if (u.lastTimeStamp < fromMs) continue
                        if (u.totalTimeInForeground >= 15_000L && u.packageName != selfPkg && !isSystemNoisePackage(u.packageName)) {
                            appDurations[u.packageName] = (appDurations[u.packageName] ?: 0L) + u.totalTimeInForeground
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        // Filter out micro-glances < 15 seconds for clean reporting
        val cleaned = appDurations.filterValues { it >= 15_000L }
        val totalMs = cleaned.values.sum()
        return PreciseUsageResult(
            appDurationsMs = cleaned,
            totalMs = totalMs,
            windowStartMs = fromMs,
            windowEndMs = toMs
        )
    }

    private fun isSystemNoisePackage(pkg: String): Boolean {
        val p = pkg.lowercase()
        return p == "android" ||
            p == "com.android.systemui" ||
            p.contains("launcher") ||
            p.contains("trebuchet") ||
            p.contains("miui.home") ||
            p.contains("sec.android.app.launcher") ||
            p.contains("inputmethod") ||
            p.contains("permissioncontroller")
    }
}
