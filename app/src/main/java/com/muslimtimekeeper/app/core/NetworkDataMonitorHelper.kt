package com.muslimtimekeeper.app.core

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import java.util.Calendar
import java.util.Locale

data class NetworkUsageSummary(
    val wifiBytes: Long,
    val mobileBytes: Long
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

data class AppNetworkUsageItem(
    val packageName: String,
    val appName: String,
    val uid: Int,
    val wifiBytes: Long,
    val mobileBytes: Long
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

data class NetworkUsageReport(
    val summary: NetworkUsageSummary,
    val apps: List<AppNetworkUsageItem>,
    val permissionMissing: Boolean = false
)

object NetworkDataMonitorHelper {

    fun formatDataSize(bytes: Long, isAr: Boolean): String {
        val safe = bytes.coerceAtLeast(0L)
        val kb = safe / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> {
                val v = String.format(Locale.US, "%.2f", gb)
                if (isAr) "$v جيجابايت" else "$v GB"
            }
            mb >= 1.0 -> {
                val v = String.format(Locale.US, "%.1f", mb)
                if (isAr) "$v ميجابايت" else "$v MB"
            }
            kb >= 1.0 -> {
                val v = String.format(Locale.US, "%.0f", kb)
                if (isAr) "$v كيلوبايت" else "$v KB"
            }
            else -> {
                if (isAr) "$safe بايت" else "$safe B"
            }
        }
    }

    fun formatDataSizeShort(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        val kb = safe / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$safe B"
        }
    }

    @Suppress("DEPRECATION")
    fun queryUsageReport(context: Context, isWeekly: Boolean): NetworkUsageReport {
        val now = System.currentTimeMillis()
        val startMs = if (isWeekly) {
            now - 7L * 24L * 60L * 60L * 1000L
        } else {
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
            ?: return NetworkUsageReport(NetworkUsageSummary(0L, 0L), emptyList(), permissionMissing = true)

        var wifiTotal = 0L
        var mobileTotal = 0L
        var permDenied = false

        try {
            val wifiBucket = nsm.querySummaryForDevice(ConnectivityManager.TYPE_WIFI, "", startMs, now)
            if (wifiBucket != null) {
                wifiTotal = (wifiBucket.rxBytes + wifiBucket.txBytes).coerceAtLeast(0L)
            }
        } catch (_: SecurityException) {
            permDenied = true
        } catch (_: Exception) {
        }

        try {
            val mobileBucket = nsm.querySummaryForDevice(ConnectivityManager.TYPE_MOBILE, null, startMs, now)
            if (mobileBucket != null) {
                mobileTotal = (mobileBucket.rxBytes + mobileBucket.txBytes).coerceAtLeast(0L)
            }
        } catch (_: SecurityException) {
            permDenied = true
        } catch (_: Exception) {
        }

        val wifiByUid = HashMap<Int, Long>()
        val mobileByUid = HashMap<Int, Long>()

        try {
            val stats = nsm.querySummary(ConnectivityManager.TYPE_WIFI, "", startMs, now)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val b = (bucket.rxBytes + bucket.txBytes).coerceAtLeast(0L)
                if (b > 0L) {
                    wifiByUid[bucket.uid] = (wifiByUid[bucket.uid] ?: 0L) + b
                }
            }
            stats.close()
        } catch (_: SecurityException) {
            permDenied = true
        } catch (_: Exception) {
        }

        try {
            val stats = nsm.querySummary(ConnectivityManager.TYPE_MOBILE, null, startMs, now)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val b = (bucket.rxBytes + bucket.txBytes).coerceAtLeast(0L)
                if (b > 0L) {
                    mobileByUid[bucket.uid] = (mobileByUid[bucket.uid] ?: 0L) + b
                }
            }
            stats.close()
        } catch (_: SecurityException) {
            permDenied = true
        } catch (_: Exception) {
        }

        // Fallback totals from summed UID buckets if device summary returned 0
        val summedWifi = wifiByUid.values.sum()
        val summedMobile = mobileByUid.values.sum()
        if (wifiTotal == 0L && summedWifi > 0L) wifiTotal = summedWifi
        if (mobileTotal == 0L && summedMobile > 0L) mobileTotal = summedMobile

        val allUids = HashSet<Int>().apply {
            addAll(wifiByUid.keys)
            addAll(mobileByUid.keys)
        }

        val pm = context.packageManager
        val uidToPkgInfo = HashMap<Int, Pair<String, String>>()
        try {
            val installed = pm.getInstalledApplications(0)
            for (ai in installed) {
                if (!uidToPkgInfo.containsKey(ai.uid)) {
                    val label = try {
                        pm.getApplicationLabel(ai).toString()
                    } catch (_: Exception) {
                        ai.packageName.substringAfterLast('.')
                    }
                    uidToPkgInfo[ai.uid] = Pair(ai.packageName, label)
                }
            }
        } catch (_: Exception) {
        }

        val items = mutableListOf<AppNetworkUsageItem>()
        for (uid in allUids) {
            val w = wifiByUid[uid] ?: 0L
            val m = mobileByUid[uid] ?: 0L
            if (w + m < 10_240L) continue // Skip tiny <10KB noise
            val info = uidToPkgInfo[uid]
            val pkg = info?.first ?: "uid_$uid"
            val name = info?.second ?: when (uid) {
                NetworkStats.Bucket.UID_TETHERING -> "نقطة الاتصال (Hotspot)"
                NetworkStats.Bucket.UID_REMOVED -> "تطبيقات محذوفة"
                1000 -> "نظام أندرويد"
                else -> "تطبيق النظام ($uid)"
            }
            items.add(AppNetworkUsageItem(pkg, name, uid, w, m))
        }

        items.sortByDescending { it.totalBytes }

        return NetworkUsageReport(
            summary = NetworkUsageSummary(wifiBytes = wifiTotal, mobileBytes = mobileTotal),
            apps = items.take(25),
            permissionMissing = permDenied && wifiTotal == 0L && mobileTotal == 0L && items.isEmpty()
        )
    }
}
